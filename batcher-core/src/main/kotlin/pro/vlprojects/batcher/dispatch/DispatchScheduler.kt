package pro.vlprojects.batcher.dispatch

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.LifecycleStatus
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory
import java.util.concurrent.TimeUnit

public class DispatchScheduler(
    private val dispatcher: Dispatcher<*>,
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
    public fun start() {
        status = status.transit(to = LifecycleStatus.PROCESSING)
        val delay = interval.toNanos()
        executor.scheduleWithFixedDelay(::dispatch, delay, delay, TimeUnit.NANOSECONDS)
    }

    // Waits for the dispatch in progress: the dispatcher stops with no scheduled run left.
    @Synchronized
    public fun stop() {
        status = status.transit(to = LifecycleStatus.STOPPED)
        executor.close()
    }

    // A throw would cancel every later run of the schedule.
    private fun dispatch() {
        runCatching(dispatcher::dispatch).onFailure(::logFailure)
    }

    private fun logFailure(failure: Throwable) = logger
        .atError()
        .setCause(failure)
        .log { "Scheduled dispatch failed" }
}
