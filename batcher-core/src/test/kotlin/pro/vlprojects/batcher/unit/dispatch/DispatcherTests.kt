package pro.vlprojects.batcher.unit.dispatch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.dispatch.BatchDispatchedListener
import pro.vlprojects.batcher.dispatch.Dispatcher
import pro.vlprojects.batcher.dispatch.policy.DispatchPolicy
import pro.vlprojects.batcher.unit.TestRecord
import java.time.Duration
import java.util.concurrent.CountDownLatch
import java.util.concurrent.TimeUnit

class DispatcherTests {

    private val batch = Batch.of(listOf(TestRecord("first"), TestRecord("second")))

    private val buffer = DispatchingBuffer(batch)

    private val listener = RecordingListener()

    @Test
    fun `a ready policy dispatches the batches to every listener and acknowledges them`() {
        val second = RecordingListener()
        val dispatcher = createDispatcher(listOf(FixedDispatchPolicy(ready = true)), listOf(listener, second))

        dispatcher.dispatchReady()

        assertEquals(listOf(batch), listener.handled)
        assertEquals(listOf(batch), second.handled)
        assertEquals(emptyList<Any>(), buffer.unacknowledged)
    }

    @Test
    fun `one ready policy is enough to dispatch`() {
        val policies = listOf(FixedDispatchPolicy(ready = false), FixedDispatchPolicy(ready = true))
        val dispatcher = createDispatcher(policies, listOf(listener))

        dispatcher.dispatchReady()

        assertEquals(listOf(batch), listener.handled)
    }

    @Test
    fun `nothing is pulled while no policy is ready`() {
        val dispatcher = createDispatcher(listOf(FixedDispatchPolicy(ready = false)), listOf(listener))

        dispatcher.dispatchReady()

        assertEquals(0, buffer.pulls)
        assertEquals(emptyList<Any>(), listener.handled)
    }

    @Test
    fun `a batch a listener fails on is not acknowledged and is dispatched to all again`() {
        val failing = RecordingListener(failure = IllegalStateException("queue is full"))
        val dispatcher = createDispatcher(listOf(FixedDispatchPolicy(ready = true)), listOf(listener, failing))

        dispatcher.dispatchReady()
        dispatcher.dispatchReady()

        assertEquals(listOf(batch), buffer.unacknowledged)
        assertEquals(listOf(batch, batch), listener.handled)
        assertEquals(listOf(batch, batch), failing.handled)
    }

    @Test
    fun `closing dispatches what is left without asking the policies`() {
        val dispatcher = createDispatcher(listOf(FixedDispatchPolicy(ready = false)), listOf(listener))
        dispatcher.open()

        dispatcher.close()

        assertEquals(1, buffer.flushes)
        assertEquals(listOf(batch), listener.handled)
        assertEquals(emptyList<Any>(), buffer.unacknowledged)
    }

    @Test
    fun `an open dispatcher checks the policies on schedule`() {
        val dispatched = CountDownLatch(1)
        val listeners = listOf(BatchDispatchedListener<TestRecord> { dispatched.countDown() })
        val dispatcher = Dispatcher(buffer, listOf(FixedDispatchPolicy(ready = true)), listeners, Duration.ofMillis(10))

        dispatcher.open()

        assertTrue(dispatched.await(5, TimeUnit.SECONDS))
        dispatcher.close()
    }

    @Test
    fun `a closed dispatcher cannot be opened again`() {
        val dispatcher = createDispatcher(listOf(FixedDispatchPolicy(ready = true)), listOf(listener))
        dispatcher.close()

        assertThrows<IllegalStateException> { dispatcher.open() }
    }

    @Test
    fun `the check interval must be positive`() {
        assertThrows<IllegalArgumentException> {
            Dispatcher(buffer, emptyList(), listOf(listener), Duration.ZERO)
        }
    }

    private fun createDispatcher(
        policies: List<DispatchPolicy>,
        listeners: List<BatchDispatchedListener<TestRecord>>,
    ) = Dispatcher(buffer, policies, listeners, Duration.ofHours(1))
}
