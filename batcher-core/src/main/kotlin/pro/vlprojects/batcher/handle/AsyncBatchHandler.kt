package pro.vlprojects.batcher.handle

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Lifecycle.Status.*
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.overload.BackPressure
import java.util.concurrent.LinkedBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

// A queued batch is acknowledged in the buffer and never dispatched again: only a recovering delegate is accepted.
public class AsyncBatchHandler<R : Record<*>>(
    private val delegate: RecoveringBatchHandler<R>,
    private val capacity: Int,
    threadFactory: ThreadFactory,
    private val policies: List<BackPressure<R>>,
) : BatchHandler<R> {

    private val logger = LoggerFactory.getLogger(javaClass)

    init {
        require(capacity > 0) { "Capacity must be positive, [capacity: $capacity]" }
    }

    // Holds the batches waiting for the thread: the one in progress is already out of it.
    private val queue = LinkedBlockingQueue<Runnable>(capacity)

    private val executor = ThreadPoolExecutor(1, 1, 0, TimeUnit.MILLISECONDS, queue, threadFactory)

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

        if (isQueueFull()) {
            deflectOverflow(batch)
        } else {
            executor.execute { handleInBackground(batch) }
        }
    }

    // Only the dispatcher adds under this lock and the thread only takes, so the space cannot run out after the check.
    private fun isQueueFull() = queue.remainingCapacity() == 0

    private fun checkHandlerIsProcessing() = check(status.isProcessing()) {
        "Async batch handler is not processing, [status: $status]"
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

    private fun logPolicyFailure(policy: BackPressure<R>, batch: Batch<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Back pressure failed, [policy: ${policy::class.simpleName}, batch: $batch]" }

    private fun handleInBackground(batch: Batch<R>) {
        delegate
            .runCatching { handle(batch) }
            .onFailure(Throwable::restoreInterruption)
            .onFailure { failure -> logUnrecoveredBatch(batch, failure) }
    }

    private fun logUnrecoveredBatch(batch: Batch<R>, failure: Throwable) = logger
        .atError()
        .setCause(failure)
        .log { "Queued batch is lost, no recovery policy recovered it, [batch: $batch]" }
}
