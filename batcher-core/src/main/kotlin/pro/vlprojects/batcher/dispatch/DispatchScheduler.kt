package pro.vlprojects.batcher.dispatch

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.LifecycleStatus
import java.time.Duration
import java.util.concurrent.Executors
import java.util.concurrent.ThreadFactory
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

public class DispatchScheduler(
    private val interval: Duration,
    threadFactory: ThreadFactory,
) {

    private val logger = LoggerFactory.getLogger(DispatchScheduler::class.java)

    private val executor = Executors.newSingleThreadScheduledExecutor(threadFactory)

    // Start and stop come from different threads: the lifecycle starts on one and shuts down on another.
    private val lock = ReentrantLock()

    private var status = LifecycleStatus.PENDING

    init {
        require(interval.isPositive) { "Interval must be positive, [interval: $interval]" }
    }

    public fun start(dispatch: () -> Unit): Unit = lock.withLock {
        status = status.transit(to = LifecycleStatus.PROCESSING)
        val task = Runnable { dispatchOnSchedule(dispatch) }
        val delay = interval.toNanos()
        executor.scheduleWithFixedDelay(task, delay, delay, TimeUnit.NANOSECONDS)
    }

    // Waits for the dispatch in progress, which never takes this lock.
    public fun stop(): Unit = lock.withLock {
        status = status.transit(to = LifecycleStatus.STOPPED)
        executor.close()
    }

    // A throw would cancel every later run of the schedule.
    private fun dispatchOnSchedule(dispatch: () -> Unit) = runCatching(dispatch).onFailure(::handleFailure)

    private fun handleFailure(failure: Throwable) {
        // The catch cleared the flag: whoever interrupted the thread must still see it.
        if (failure is InterruptedException) {
            Thread.currentThread().interrupt()
        }

        logger
            .atError()
            .setCause(failure)
            .log { "Scheduled dispatch failed" }
    }
}
