package pro.vlprojects.batcher.handle

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Lifecycle.Status.*
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.overload.BackPressure
import java.util.concurrent.LinkedBlockingQueue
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

    // Returns the whole batch when the queue is full and no back pressure deflects it: the dispatcher keeps it.
    override fun handle(batch: Batch<R>): Batch<R> = lock.withLock {
        checkHandlerIsProcessing()

        when {
            isQueueFull() -> deflectOverflow(batch)
            else -> enqueue(batch)
        }
    }

    private fun checkHandlerIsProcessing() = check(status.isProcessing()) {
        "Async batch handler is not processing, [status: $status]"
    }

    // Only the dispatcher adds under this lock and the thread only takes, so the space cannot run out after the check.
    private fun isQueueFull() = queue.remainingCapacity() == 0

    private fun enqueue(batch: Batch<R>): Batch<R> {
        executor.execute { handleByDelegate(batch) }

        return Batch.empty(batch.id)
    }

    private fun deflectOverflow(batch: Batch<R>): Batch<R> {
        val deflected = policies.any { policy -> isDeflectedBy(policy, batch) }

        if (deflected) {
            return Batch.empty(batch.id)
        }

        logRejectedBatch(batch)

        return batch
    }

    private fun isDeflectedBy(policy: BackPressure<R>, batch: Batch<R>) = policy
        .runCatching { deflect(batch.records) }
        .onFailure(Throwable::restoreInterruption)
        .onFailure { failure -> logPolicyFailure(policy, batch, failure) }
        .isSuccess

    private fun handleByDelegate(batch: Batch<R>) = delegate
        .runCatching { handle(batch) }
        .onSuccess { unrecovered -> logUnrecoveredRecords(batch, unrecovered) }
        .onFailure(Throwable::restoreInterruption)
        .onFailure { failure -> logUnrecoveredBatch(batch, failure) }

    private fun logRejectedBatch(batch: Batch<R>) = logger
        .atWarn()
        .log { "Batch queue is full, no back pressure deflected the batch, [batch: $batch, capacity: $capacity]" }

    private fun logPolicyFailure(policy: BackPressure<R>, batch: Batch<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Back pressure failed, [policy: ${policy::class.simpleName}, batch: $batch]" }

    private fun logUnrecoveredBatch(batch: Batch<R>, failure: Throwable) = logger
        .atError()
        .setCause(failure)
        .log { "Queued batch is lost, no recovery policy recovered it, [batch: $batch]" }

    private fun logUnrecoveredRecords(batch: Batch<R>, unrecovered: Batch<R>) {
        if (unrecovered.isEmpty()) {
            return
        }

        logger
            .atError()
            .log {
                "Queued records are lost, no recovery policy recovered them, [batch: $batch, lost: ${unrecovered.size}]"
            }
    }
}
