package pro.vlprojects.batcher.dispatch

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.RecordBuffer
import pro.vlprojects.batcher.dispatch.policy.DispatchPolicy
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.TimeUnit

public class Dispatcher<R : Record<*>>(
    private val buffer: RecordBuffer<R>,
    private val policies: List<DispatchPolicy>,
    private val listeners: List<BatchDispatchedListener<R>>,
    private val checkInterval: Duration,
) {

    private val logger = LoggerFactory.getLogger(Dispatcher::class.java)

    // Daemon: what is left at shutdown goes out in close, on the thread that closes.
    private val scheduler = Executors.newSingleThreadScheduledExecutor { task ->
        Thread(task, "batch-dispatcher").apply { isDaemon = true }
    }

    private var status = DispatcherStatus.PENDING

    init {
        require(checkInterval.isPositive) { "Check interval must be positive, [checkInterval: $checkInterval]" }
    }

    public fun open() {
        status = status.transit(to = DispatcherStatus.DISPATCHING)
        val delay = checkInterval.toNanos()
        scheduler.scheduleWithFixedDelay(::dispatchOnSchedule, delay, delay, TimeUnit.NANOSECONDS)
    }

    public fun close() {
        status = status.transit(to = DispatcherStatus.CLOSED)
        // Waits for the dispatch in progress: the flush must not race it for the same records.
        scheduler.close()
        buffer.flush().forEach(::dispatch)
    }

    internal fun dispatchReady() {
        val ready = policies.any(DispatchPolicy::isReady)

        if (ready) {
            buffer.pull().forEach(::dispatch)
        }
    }

    // A throw would cancel every later run of the schedule.
    private fun dispatchOnSchedule() {
        runCatching(::dispatchReady).onFailure(::logScheduleFailure)
    }

    private fun logScheduleFailure(failure: Throwable) = logger
        .atError()
        .setCause(failure)
        .log { "Scheduled dispatch failed" }

    private fun dispatch(batch: Batch<R>) {
        val delivered = listeners.all { listener -> deliver(listener, batch) }

        if (delivered) {
            buffer.acknowledge(batch)
        }
    }

    private fun deliver(listener: BatchDispatchedListener<R>, batch: Batch<R>) = listener
        .runCatching { handle(batch) }
        .onFailure { failure -> logDeliveryFailure(listener, batch, failure) }
        .isSuccess

    private fun logDeliveryFailure(listener: BatchDispatchedListener<R>, batch: Batch<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Batch dispatch failed, [listener: $listener, batch: $batch]" }
}
