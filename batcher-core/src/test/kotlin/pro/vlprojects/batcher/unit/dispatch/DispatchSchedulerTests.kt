package pro.vlprojects.batcher.unit.dispatch

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.dispatch.DispatchScheduler
import pro.vlprojects.batcher.unit.awaitUntil
import java.time.Duration
import java.util.concurrent.atomic.AtomicInteger

class DispatchSchedulerTests {

    private val dispatches = AtomicInteger()

    private val scheduler = DispatchScheduler(Duration.ofMillis(5), testThreadFactory())

    @AfterEach
    fun stopScheduler() {
        scheduler.runCatching(DispatchScheduler::stop)
    }

    @Test
    fun `the scheduler dispatches on its interval`() {
        scheduler.start { dispatches.incrementAndGet() }

        awaitUntil { dispatches.get() > 1 }
    }

    @Test
    fun `a failed dispatch does not cancel the schedule`() {
        scheduler.start {
            val dispatch = dispatches.incrementAndGet()
            check(dispatch > 2) { "Buffer is unavailable, [dispatch: $dispatch]" }
        }

        awaitUntil { dispatches.get() > 3 }
    }

    @Test
    fun `the scheduler dispatches nothing once stopped`() {
        scheduler.start { dispatches.incrementAndGet() }
        awaitUntil { dispatches.get() > 0 }

        scheduler.stop()
        val stoppedAt = dispatches.get()
        Thread.sleep(50)

        assertEquals(stoppedAt, dispatches.get())
    }

    @Test
    fun `a stopped scheduler cannot be started again`() {
        scheduler.stop()

        assertThrows<IllegalStateException> { scheduler.start { dispatches.incrementAndGet() } }
    }

    @Test
    fun `the interval must be positive`() {
        assertThrows<IllegalArgumentException> { DispatchScheduler(Duration.ZERO, testThreadFactory()) }
    }
}
