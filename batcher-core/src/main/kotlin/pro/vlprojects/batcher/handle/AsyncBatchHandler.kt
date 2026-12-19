package pro.vlprojects.batcher.handle

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.LifecycleStatus.*
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.overflow.OverflowPolicy
import pro.vlprojects.batcher.handle.overflow.SynchronousOverflowPolicy
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

// A queued batch is acknowledged in the buffer and never dispatched again: only a recovering delegate is accepted.
public class AsyncBatchHandler<R : Record<*>>(
    private val delegate: RecoveringBatchHandler<R>,
    private val queueCapacity: Int,
    threadFactory: ThreadFactory,
    private val overflowPolicies: List<OverflowPolicy<R>> = listOf(SynchronousOverflowPolicy()),
) : BatchHandler<R> {

    private val logger = LoggerFactory.getLogger(AsyncBatchHandler::class.java)

    // Before the queue: it would throw on a capacity below one with no message of its own.
    init {
        require(queueCapacity > 0) { "Queue capacity must be positive, [queueCapacity: $queueCapacity]" }
    }

    private val executor = ThreadPoolExecutor(
        1,
        1,
        0,
        TimeUnit.NANOSECONDS,
        ArrayBlockingQueue(queueCapacity),
        threadFactory,
        ThreadPoolExecutor.AbortPolicy(),
    )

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

        executor
            .runCatching { execute { handleAsynchronously(batch) } }
            .onFailure { failure -> overflow(batch, failure) }
    }

    private fun checkHandlerIsProcessing() = check(status.isProcessing()) {
        "Async batch handler is not processing, [status: $status]"
    }

    private fun overflow(batch: Batch<R>, failure: Throwable) {
        if (failure !is RejectedExecutionException) {
            throw failure
        }

        val applied = overflowPolicies.any { policy -> applyPolicy(policy, batch) }

        if (!applied) {
            throw RejectedExecutionException("Batch queue is full, [batch: $batch, queueCapacity: $queueCapacity]")
        }
    }

    private fun applyPolicy(policy: OverflowPolicy<R>, batch: Batch<R>) = policy
        .runCatching { onOverflow(batch, delegate) }
        .onFailure { failure -> logPolicyFailure(policy, batch, failure) }
        .isSuccess

    private fun logPolicyFailure(policy: OverflowPolicy<R>, batch: Batch<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Overflow policy failed, [policy: ${policy::class.simpleName}, batch: $batch]" }

    private fun handleAsynchronously(batch: Batch<R>) {
        delegate
            .runCatching { handle(batch) }
            .onFailure { failure -> logLostBatch(batch, failure) }
    }

    private fun logLostBatch(batch: Batch<R>, failure: Throwable) {
        failure.restoreInterruption()

        logger
            .atError()
            .setCause(failure)
            .log { "Queued batch is lost, no recovery policy recovered it, [batch: $batch]" }
    }
}

public fun <R : Record<*>> RecoveringBatchHandler<R>.async(
    queueCapacity: Int,
    threadFactory: ThreadFactory,
    overflowPolicies: List<OverflowPolicy<R>> = listOf(SynchronousOverflowPolicy()),
): AsyncBatchHandler<R> = AsyncBatchHandler(this, queueCapacity, threadFactory, overflowPolicies)
