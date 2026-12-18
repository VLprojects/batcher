package pro.vlprojects.batcher.unit.dispatch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.dispatch.BatchDispatchedListener
import pro.vlprojects.batcher.dispatch.Dispatcher
import pro.vlprojects.batcher.dispatch.policy.DispatchPolicy
import pro.vlprojects.batcher.unit.TestRecord

class DispatcherTests {

    private val batch = Batch.of(listOf(TestRecord("first"), TestRecord("second")))

    private val buffer = DispatchingBuffer(batch)

    private val listener = RecordingListener()

    @Test
    fun `a ready policy dispatches the batches to every listener and acknowledges them`() {
        val second = RecordingListener()
        val dispatcher = createDispatcher(listOf(FixedDispatchPolicy(ready = true)), listOf(listener, second))

        dispatcher.dispatch()

        assertEquals(listOf(batch), listener.handled)
        assertEquals(listOf(batch), second.handled)
        assertEquals(emptyList<Any>(), buffer.unacknowledged)
    }

    @Test
    fun `one ready policy is enough to dispatch`() {
        val policies = listOf(FixedDispatchPolicy(ready = false), FixedDispatchPolicy(ready = true))
        val dispatcher = createDispatcher(policies, listOf(listener))

        dispatcher.dispatch()

        assertEquals(listOf(batch), listener.handled)
    }

    @Test
    fun `nothing is pulled while no policy is ready`() {
        val dispatcher = createDispatcher(listOf(FixedDispatchPolicy(ready = false)), listOf(listener))

        dispatcher.dispatch()

        assertEquals(0, buffer.pulls)
        assertEquals(emptyList<Any>(), listener.handled)
    }

    @Test
    fun `a batch a listener fails on is not acknowledged and is dispatched to all again`() {
        val failing = RecordingListener(failure = IllegalStateException("queue is full"))
        val dispatcher = createDispatcher(listOf(FixedDispatchPolicy(ready = true)), listOf(listener, failing))

        dispatcher.dispatch()
        dispatcher.dispatch()

        assertEquals(listOf(batch), buffer.unacknowledged)
        assertEquals(listOf(batch, batch), listener.handled)
        assertEquals(listOf(batch, batch), failing.handled)
    }

    @Test
    fun `closing dispatches what is left without asking the policies`() {
        val dispatcher = createDispatcher(listOf(FixedDispatchPolicy(ready = false)), listOf(listener))

        dispatcher.close()

        assertEquals(1, buffer.flushes)
        assertEquals(listOf(batch), listener.handled)
        assertEquals(emptyList<Any>(), buffer.unacknowledged)
    }

    @Test
    fun `a closed dispatcher cannot be opened again`() {
        val dispatcher = createDispatcher(listOf(FixedDispatchPolicy(ready = true)), listOf(listener))
        dispatcher.close()

        assertThrows<IllegalStateException> { dispatcher.open() }
    }

    @Test
    fun `nothing is dispatched before the dispatcher is open`() {
        val dispatcher = Dispatcher(buffer, listOf(FixedDispatchPolicy(ready = true)), listOf(listener))

        dispatcher.dispatch()

        assertEquals(0, buffer.pulls)
    }

    @Test
    fun `nothing is dispatched once the dispatcher is closed`() {
        val dispatcher = createDispatcher(listOf(FixedDispatchPolicy(ready = true)), listOf(listener))
        dispatcher.close()
        listener.handled.clear()

        dispatcher.dispatch()

        assertEquals(0, buffer.pulls)
        assertEquals(emptyList<Any>(), listener.handled)
    }

    private fun createDispatcher(
        policies: List<DispatchPolicy>,
        listeners: List<BatchDispatchedListener<TestRecord>>,
    ) = Dispatcher(buffer, policies, listeners).apply { open() }
}
