package pro.vlprojects.batcher.handle

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Lifecycle.Status.*
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.overload.BackPressure
import java.time.Duration
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.Semaphore
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

// A queued batch is acknowledged in the buffer and never dispatched again: only a recovering delegate is accepted.
public class AsyncBatchHandler<R : Record<*>>(
    private val delegate: RecoveringBatchHandler<R>,
    private val capacity: Int,
    // The dispatcher waits this long for space in the queue before the back pressure.
    private val offerTimeout: Duration,
    threadFactory: ThreadFactory,
    private val policies: List<BackPressure<R>>,
) : BatchHandler<R> {

    private val logger = LoggerFactory.getLogger(javaClass)

    init {
        require(capacity > 0) { "Capacity must be positive, [capacity: $capacity]" }
        require(offerTimeout >= Duration.ZERO) { "Offer timeout must not be negative, [offerTimeout: $offerTimeout]" }
    }

    // A bounded queue rejects instead of waiting: a semaphore bounds it, as BoundedExecutor in Java Concurrency in Practice.
    private val queueSlots = Semaphore(capacity)

    private val executor = ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS, LinkedBlockingQueue(), threadFactory)

    // Start and stop come from the lifecycle thread, handle from the dispatcher.
    private val lock = ReentrantLock()

    private var status = PENDING

    override fun start(): Unit = lock.withLock {
        status = status.transit(to = PROCESSING)
        delegate.start()
    }

    // Waits until the queued batches are handled; the asynchronous handling never takes this lock.
    override fun stop(): Unit = lock.withLock {
        status = status.transit(to = STOPPED)
        executor.close()
        delegate.stop()
    }

    override fun handle(batch: Batch<R>): Unit = lock.withLock {
        checkHandlerIsProcessing()

        when {
            tryAcquireQueueSlot() -> enqueue(batch)
            else -> deflectOverflow(batch)
        }
    }

    private fun checkHandlerIsProcessing() = check(status.isProcessing()) {
        "Async batch handler is not processing, [status: $status]"
    }

    private fun tryAcquireQueueSlot() = queueSlots.tryAcquire(offerTimeout.toNanos(), TimeUnit.NANOSECONDS)

    // The slot frees as soon as the thread takes the batch: the one in progress is already out of the queue.
    private fun enqueue(batch: Batch<R>) = executor.execute {
        queueSlots.release()
        handleByDelegate(batch)
    }

    private fun deflectOverflow(batch: Batch<R>) {
        val deflected = policies.any { policy -> isDeflectedBy(policy, batch) }

        if (deflected) {
            return
        }

        throw RejectedExecutionException("Batch queue is full, [batch: $batch, capacity: $capacity]")
    }

    private fun isDeflectedBy(policy: BackPressure<R>, batch: Batch<R>) = policy
        .runCatching { deflect(batch.records) }
        .onFailure(Throwable::restoreInterruption)
        .onFailure { failure -> logPolicyFailure(policy, batch, failure) }
        .isSuccess

    private fun handleByDelegate(batch: Batch<R>) = delegate
        .runCatching { handle(batch) }
        .onFailure(Throwable::restoreInterruption)
        .onFailure { failure -> logUnrecoveredBatch(batch, failure) }

    private fun logPolicyFailure(policy: BackPressure<R>, batch: Batch<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Back pressure failed, [policy: ${policy::class.simpleName}, batch: $batch]" }

    private fun logUnrecoveredBatch(batch: Batch<R>, failure: Throwable) = logger
        .atError()
        .setCause(failure)
        .log { "Queued batch is lost, no recovery policy recovered it, [batch: $batch]" }
}
