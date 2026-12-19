package pro.vlprojects.batcher.unit.dispatch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.buffer.eviction.EvictionPolicy
import pro.vlprojects.batcher.dispatch.BatchListener
import pro.vlprojects.batcher.dispatch.DispatchScheduler
import pro.vlprojects.batcher.dispatch.Dispatcher
import pro.vlprojects.batcher.unit.TestRecord
import pro.vlprojects.batcher.unit.awaitUntil
import pro.vlprojects.batcher.unit.buffer.FixedEvictionPolicy
import java.time.Duration

class DispatcherTests {

    private val batch = Batch.of(listOf(TestRecord("first"), TestRecord("second")))

    private val buffer = DispatchingBuffer(batch)

    private val listener = RecordingListener()

    @Test
    fun `a required policy dispatches the batches to every listener and acknowledges them`() {
        val second = RecordingListener()
        val dispatcher = createDispatcher(listOf(FixedEvictionPolicy(required = true)), listOf(listener, second))

        dispatcher.dispatch()

        assertEquals(listOf(batch), listener.handled)
        assertEquals(listOf(batch), second.handled)
        assertEquals(emptyList<Any>(), buffer.unacknowledged)
    }

    @Test
    fun `one required policy is enough to dispatch`() {
        val policies = listOf(FixedEvictionPolicy(required = false), FixedEvictionPolicy(required = true))
        val dispatcher = createDispatcher(policies, listOf(listener))

        dispatcher.dispatch()

        assertEquals(listOf(batch), listener.handled)
    }

    @Test
    fun `every policy that requires eviction pulls in turn`() {
        val policies = listOf(
            FixedEvictionPolicy(required = true, partial = false),
            FixedEvictionPolicy(required = false, partial = false),
            FixedEvictionPolicy(required = true, partial = true),
        )
        val dispatcher = createDispatcher(policies, listOf(listener))

        dispatcher.dispatch()

        assertEquals(listOf(false, true), buffer.pulls)
    }

    @Test
    fun `a policy is asked only after the batches of the one before it are dispatched`() {
        val policies = listOf(
            FixedEvictionPolicy(required = true, partial = false),
            FixedEvictionPolicy(required = { buffer.unacknowledged.isNotEmpty() }, partial = true),
        )
        val dispatcher = createDispatcher(policies, listOf(listener))

        dispatcher.dispatch()

        assertEquals(listOf(false), buffer.pulls)
        assertEquals(listOf(batch), listener.handled)
    }

    @Test
    fun `nothing is pulled while no policy requires eviction`() {
        val dispatcher = createDispatcher(listOf(FixedEvictionPolicy(required = false)), listOf(listener))

        dispatcher.dispatch()

        assertEquals(emptyList<Boolean>(), buffer.pulls)
        assertEquals(emptyList<Any>(), listener.handled)
    }

    @Test
    fun `a batch a listener fails on is not acknowledged and is dispatched to all again`() {
        val failing = RecordingListener(failure = IllegalStateException("queue is full"))
        val dispatcher = createDispatcher(listOf(FixedEvictionPolicy(required = true)), listOf(listener, failing))

        dispatcher.dispatch()
        dispatcher.dispatch()

        assertEquals(listOf(batch), buffer.unacknowledged)
        assertEquals(listOf(batch, batch), listener.handled)
        assertEquals(listOf(batch, batch), failing.handled)
    }

    @Test
    fun `stopping dispatches what is left without asking the policies`() {
        val dispatcher = createDispatcher(listOf(FixedEvictionPolicy(required = false)), listOf(listener))

        dispatcher.stop()

        assertEquals(1, buffer.flushes)
        assertEquals(listOf(batch), listener.handled)
        assertEquals(emptyList<Any>(), buffer.unacknowledged)
    }

    @Test
    fun `a stopped dispatcher cannot be started again`() {
        val dispatcher = createDispatcher(listOf(FixedEvictionPolicy(required = true)), listOf(listener))
        dispatcher.stop()

        assertThrows<IllegalStateException> { dispatcher.start() }
    }

    @Test
    fun `nothing is dispatched before the dispatcher is started`() {
        val dispatcher =
            Dispatcher(buffer, listOf(FixedEvictionPolicy(required = true)), listOf(listener), scheduler = null)

        dispatcher.dispatch()

        assertEquals(emptyList<Boolean>(), buffer.pulls)
    }

    @Test
    fun `nothing is dispatched once the dispatcher is stopped`() {
        val dispatcher = createDispatcher(listOf(FixedEvictionPolicy(required = true)), listOf(listener))
        dispatcher.stop()
        listener.handled.clear()

        dispatcher.dispatch()

        assertEquals(emptyList<Boolean>(), buffer.pulls)
        assertEquals(emptyList<Any>(), listener.handled)
    }

    @Test
    fun `a dispatcher with a scheduler dispatches on its own and stops the schedule before the flush`() {
        val scheduler = DispatchScheduler(Duration.ofMillis(5), testThreadFactory())
        val dispatcher = Dispatcher(buffer, listOf(FixedEvictionPolicy(required = true)), listOf(listener), scheduler)

        dispatcher.start()

        awaitUntil { listener.handled.isNotEmpty() }
        dispatcher.stop()
        assertEquals(listOf(batch), listener.handled)
        assertEquals(1, buffer.flushes)
    }

    private fun createDispatcher(
        policies: List<EvictionPolicy>,
        listeners: List<BatchListener<TestRecord>>,
    ) = Dispatcher(buffer, policies, listeners, scheduler = null).apply { start() }
}
