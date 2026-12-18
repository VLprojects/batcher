package pro.vlprojects.batcher.unit.dispatch

import org.junit.jupiter.api.AfterEach
import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.dispatch.DispatchScheduler
import pro.vlprojects.batcher.dispatch.Dispatcher
import pro.vlprojects.batcher.dispatch.policy.DispatchPolicy
import pro.vlprojects.batcher.unit.TestRecord
import pro.vlprojects.batcher.unit.awaitUntil
import java.time.Duration

class DispatchSchedulerTests {

    private val batch = Batch.of(listOf(TestRecord("first")))

    private val buffer = DispatchingBuffer(batch)

    private val listener = RecordingListener()

    private val threadFactory = Thread
        .ofPlatform()
        .daemon()
        .name("test-dispatch")
        .factory()

    private var scheduler: DispatchScheduler? = null

    @AfterEach
    fun stopScheduler() {
        scheduler?.runCatching(DispatchScheduler::stop)
    }

    @Test
    fun `the scheduler dispatches on its interval`() {
        startScheduler(FixedDispatchPolicy(ready = true))

        awaitUntil { listener.handled.isNotEmpty() }

        assertEquals(batch, listener.handled.first())
    }

    @Test
    fun `a failed dispatch does not cancel the schedule`() {
        val policy = CountingDispatchPolicy(failures = 2)
        startScheduler(policy)

        awaitUntil { policy.checks.get() > 3 }
    }

    @Test
    fun `the scheduler dispatches nothing once stopped`() {
        val policy = CountingDispatchPolicy()
        val started = startScheduler(policy)
        awaitUntil { policy.checks.get() > 0 }

        started.stop()
        val checks = policy.checks.get()
        Thread.sleep(50)

        assertEquals(checks, policy.checks.get())
    }

    @Test
    fun `a stopped scheduler cannot be started again`() {
        val started = startScheduler(FixedDispatchPolicy(ready = false))
        started.stop()

        assertThrows<IllegalStateException> { started.start() }
    }

    @Test
    fun `the interval must be positive`() {
        val dispatcher = Dispatcher(buffer, emptyList(), listOf(listener))

        assertThrows<IllegalArgumentException> { DispatchScheduler(dispatcher, Duration.ZERO, threadFactory) }
    }

    private fun startScheduler(policy: DispatchPolicy): DispatchScheduler {
        val dispatcher = Dispatcher(buffer, listOf(policy), listOf(listener)).apply { start() }

        return DispatchScheduler(dispatcher, Duration.ofMillis(5), threadFactory)
            .apply { start() }
            .also { started -> scheduler = started }
    }
}
