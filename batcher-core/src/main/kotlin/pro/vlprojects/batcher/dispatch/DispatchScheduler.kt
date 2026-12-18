package pro.vlprojects.batcher.dispatch

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.LifecycleStatus
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory
import java.util.concurrent.TimeUnit

public class DispatchScheduler(
    private val interval: Duration,
    threadFactory: ThreadFactory,
) {

    private val logger = LoggerFactory.getLogger(DispatchScheduler::class.java)

    private val executor = Executors.newSingleThreadScheduledExecutor(threadFactory)

    private var status = LifecycleStatus.PENDING

    init {
        require(interval.isPositive) { "Interval must be positive, [interval: $interval]" }
    }

    @Synchronized
    public fun start(dispatch: () -> Unit) {
        status = status.transit(to = LifecycleStatus.PROCESSING)
        val task = Runnable { dispatchSafely(dispatch) }
        val delay = interval.toNanos()
        executor.scheduleWithFixedDelay(task, delay, delay, TimeUnit.NANOSECONDS)
    }

    // Waits for the dispatch in progress.
    @Synchronized
    public fun stop() {
        status = status.transit(to = LifecycleStatus.STOPPED)
        executor.close()
    }

    // A throw would cancel every later run of the schedule.
    private fun dispatchSafely(dispatch: () -> Unit) {
        runCatching(dispatch).onFailure(::logFailure)
    }

    private fun logFailure(failure: Throwable) = logger
        .atError()
        .setCause(failure)
        .log { "Scheduled dispatch failed" }
}
