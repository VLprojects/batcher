package pro.vlprojects.batcher.handle

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Lifecycle.Status.*
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.overflow.OverflowPolicy
import java.util.concurrent.Executors
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.Semaphore
import java.util.concurrent.ThreadFactory
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

// A queued batch is acknowledged in the buffer and never dispatched again: only a recovering delegate is accepted.
public class AsyncBatchHandler<R : Record<*>>(
    private val delegate: RecoveringBatchHandler<R>,
    private val capacity: Int,
    threadFactory: ThreadFactory,
    private val policies: List<OverflowPolicy<R>>,
) : BatchHandler<R> {

    private val logger = LoggerFactory.getLogger(AsyncBatchHandler::class.java)

    private val executor = Executors.newSingleThreadExecutor(threadFactory)

    // The executor queue has no bound of its own: a permit per batch queued or in progress keeps it to the capacity.
    private val permits = Semaphore(capacity)

    // Start and stop come from the lifecycle thread, handle from the dispatcher.
    private val lock = ReentrantLock()

    private var status = PENDING

    init {
        require(capacity > 0) { "Capacity must be positive, [capacity: $capacity]" }
    }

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
            permits.tryAcquire() -> executor.execute { handleAsynchronously(batch) }
            else -> applyOverflowPolicies(batch)
        }
    }

    override fun handle(record: R): Unit = delegate.handle(record)

    private fun checkHandlerIsProcessing() = check(status.isProcessing()) {
        "Async batch handler is not processing, [status: $status]"
    }

    private fun applyOverflowPolicies(batch: Batch<R>) {
        val diverted = policies.any { policy -> divert(policy, batch) }

        if (diverted) {
            return
        }

        throw RejectedExecutionException("Batch queue is full, [batch: $batch, capacity: $capacity]")
    }

    private fun divert(policy: OverflowPolicy<R>, batch: Batch<R>) = policy
        .runCatching { divert(batch, delegate) }
        .onFailure { failure -> logPolicyFailure(policy, batch, failure) }
        .isSuccess

    private fun logPolicyFailure(policy: OverflowPolicy<R>, batch: Batch<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Overflow policy failed, [policy: ${policy::class.simpleName}, batch: $batch]" }

    private fun handleAsynchronously(batch: Batch<R>) {
        try {
            delegate
                .runCatching { handle(batch) }
                .onFailure(Throwable::restoreInterruption)
                .onFailure { failure -> logFailure(batch, failure) }
        } finally {
            permits.release()
        }
    }

    private fun logFailure(batch: Batch<R>, failure: Throwable) = logger
        .atError()
        .setCause(failure)
        .log { "Queued batch is lost, no recovery policy recovered it, [batch: $batch]" }
}
