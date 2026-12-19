package pro.vlprojects.batcher.handle

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.LifecycleStatus
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.overflow.CallerRunsOverflowPolicy
import pro.vlprojects.batcher.handle.overflow.OverflowPolicy
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.RejectedExecutionException
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

// A queued batch is acknowledged in the buffer: nobody dispatches it again, so the delegate must recover on its own.
public class AsyncBatchHandler<R : Record<*>>(
    private val delegate: BatchHandler<R>,
    private val queueCapacity: Int,
    threadFactory: ThreadFactory,
    private val overflowPolicy: OverflowPolicy<R> = CallerRunsOverflowPolicy(),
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

    private var status = LifecycleStatus.PENDING

    override fun start(): Unit = lock.withLock {
        status = status.transit(to = LifecycleStatus.PROCESSING)
        delegate.start()
    }

    override fun handle(batch: Batch<R>): Unit = lock.withLock {
        check(status.isProcessing()) { "Async batch handler is not processing, [status: $status, batch: $batch]" }

        executor
            .runCatching { execute { handleQueued(batch) } }
            .onFailure { failure -> handleOverflow(batch, failure) }
    }

    // Waits until the queued batches are handled; the queued handling never takes this lock.
    override fun stop(): Unit = lock.withLock {
        status = status.transit(to = LifecycleStatus.STOPPED)
        executor.close()
        delegate.stop()
    }

    override fun toString(): String =
        "AsyncBatchHandler[delegate: $delegate, queueCapacity: $queueCapacity, overflowPolicy: $overflowPolicy]"

    private fun handleOverflow(batch: Batch<R>, failure: Throwable) {
        if (failure !is RejectedExecutionException) {
            throw failure
        }

        overflowPolicy.handle(batch, delegate)
    }

    private fun handleQueued(batch: Batch<R>) {
        delegate
            .runCatching { handle(batch) }
            .onFailure { failure -> handleLoss(batch, failure) }
    }

    private fun handleLoss(batch: Batch<R>, failure: Throwable) {
        // The catch cleared the flag: whoever interrupted the thread must still see it.
        if (failure is InterruptedException) {
            Thread.currentThread().interrupt()
        }

        logger
            .atError()
            .setCause(failure)
            .log {
                "Queued batch is lost, the delegate failed, [delegate: $delegate, batch: $batch]"
            }
    }
}
