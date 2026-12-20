package pro.vlprojects.batcher.unit.dispatch

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.slf4j.event.Level
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.buffer.eviction.EvictionPolicy
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.dispatch.DispatchScheduler
import pro.vlprojects.batcher.dispatch.Dispatcher
import pro.vlprojects.batcher.unit.RecordingEventsHandler
import pro.vlprojects.batcher.unit.TestRecord
import pro.vlprojects.batcher.unit.awaitUntil
import pro.vlprojects.batcher.unit.buffer.FixedEvictionPolicy
import java.time.Duration
import java.util.concurrent.CopyOnWriteArrayList

class DispatcherTests {

    private val batch = Batch.of(listOf(TestRecord("first"), TestRecord("second")))

    private val buffer = DispatchingBuffer(batch)

    private val handler = RecordingHandler()

    @Test
    fun `a required policy dispatches the batches to every handler and acknowledges them`() {
        val second = RecordingHandler()
        val dispatcher = createDispatcher(listOf(FixedEvictionPolicy(required = true)), listOf(handler, second))

        dispatcher.dispatch()

        assertEquals(listOf(batch), handler.handled)
        assertEquals(listOf(batch), second.handled)
        assertEquals(emptyList<Any>(), buffer.unacknowledged)
    }

    @Test
    fun `one required policy is enough to dispatch`() {
        val policies = listOf(FixedEvictionPolicy(required = false), FixedEvictionPolicy(required = true))
        val dispatcher = createDispatcher(policies, listOf(handler))

        dispatcher.dispatch()

        assertEquals(listOf(batch), handler.handled)
    }

    @Test
    fun `every policy that requires eviction pulls in turn`() {
        val policies = listOf(
            FixedEvictionPolicy(required = true, partial = false),
            FixedEvictionPolicy(required = false, partial = false),
            FixedEvictionPolicy(required = true, partial = true),
        )
        val dispatcher = createDispatcher(policies, listOf(handler))

        dispatcher.dispatch()

        assertEquals(listOf(false, true), buffer.pulls)
    }

    @Test
    fun `a policy is asked only after the batches of the one before it are dispatched`() {
        val policies = listOf(
            FixedEvictionPolicy(required = true, partial = false),
            FixedEvictionPolicy(required = { buffer.unacknowledged.isNotEmpty() }, partial = true),
        )
        val dispatcher = createDispatcher(policies, listOf(handler))

        dispatcher.dispatch()

        assertEquals(listOf(false), buffer.pulls)
        assertEquals(listOf(batch), handler.handled)
    }

    @Test
    fun `nothing is pulled while no policy requires eviction`() {
        val dispatcher = createDispatcher(listOf(FixedEvictionPolicy(required = false)), listOf(handler))

        dispatcher.dispatch()

        assertEquals(emptyList<Boolean>(), buffer.pulls)
        assertEquals(emptyList<Any>(), handler.handled)
    }

    @Test
    fun `a batch a handler fails on is not acknowledged and is dispatched to all again`() {
        val failing = RecordingHandler(failure = IllegalStateException("queue is full"))
        val dispatcher = createDispatcher(listOf(FixedEvictionPolicy(required = true)), listOf(handler, failing))

        dispatcher.dispatch()
        dispatcher.dispatch()

        assertEquals(listOf(batch), buffer.unacknowledged)
        assertEquals(listOf(batch, batch), handler.handled)
        assertEquals(listOf(batch, batch), failing.handled)
    }

    @Test
    fun `a batch a handler leaves records of is not acknowledged and is dispatched to all again`() {
        val leaving = RecordingHandler(unhandled = batch.records.take(1))
        val dispatcher = createDispatcher(listOf(FixedEvictionPolicy(required = true)), listOf(handler, leaving))

        dispatcher.dispatch()
        dispatcher.dispatch()

        assertEquals(listOf(batch), buffer.unacknowledged)
        assertEquals(listOf(batch, batch), handler.handled)
        assertEquals(listOf(batch, batch), leaving.handled)
    }

    @Test
    fun `stopping dispatches what is left without asking the policies`() {
        val dispatcher = createDispatcher(listOf(FixedEvictionPolicy(required = false)), listOf(handler))

        dispatcher.stop()

        assertEquals(1, buffer.flushes)
        assertEquals(listOf(batch), handler.handled)
        assertEquals(emptyList<Any>(), buffer.unacknowledged)
    }

    @Test
    fun `the dispatcher starts the handlers and stops them after the flush`() {
        val events = CopyOnWriteArrayList<String>()
        val dispatcher =
            createDispatcher(listOf(FixedEvictionPolicy(required = false)), listOf(RecordingEventsHandler(events)))

        dispatcher.stop()

        assertEquals(listOf("handler start", "handle", "handler stop"), events)
    }

    @Test
    fun `a stopped dispatcher cannot be started again`() {
        val dispatcher = createDispatcher(listOf(FixedEvictionPolicy(required = true)), listOf(handler))
        dispatcher.stop()

        assertThrows<IllegalStateException> { dispatcher.start() }
    }

    @Test
    fun `nothing is dispatched before the dispatcher is started`() {
        val dispatcher =
            Dispatcher(
                buffer,
                listOf(FixedEvictionPolicy(required = true)),
                listOf(handler),
                Level.WARN,
                scheduler = null,
            )

        dispatcher.dispatch()

        assertEquals(emptyList<Boolean>(), buffer.pulls)
    }

    @Test
    fun `nothing is dispatched once the dispatcher is stopped`() {
        val dispatcher = createDispatcher(listOf(FixedEvictionPolicy(required = true)), listOf(handler))
        dispatcher.stop()
        handler.handled.clear()

        dispatcher.dispatch()

        assertEquals(emptyList<Boolean>(), buffer.pulls)
        assertEquals(emptyList<Any>(), handler.handled)
    }

    @Test
    fun `a dispatcher with a scheduler dispatches on its own and stops the schedule before the flush`() {
        val scheduler = DispatchScheduler(Duration.ofMillis(5), testThreadFactory())
        val dispatcher =
            Dispatcher(buffer, listOf(FixedEvictionPolicy(required = true)), listOf(handler), Level.WARN, scheduler)

        dispatcher.start()

        awaitUntil { handler.handled.isNotEmpty() }
        dispatcher.stop()
        assertEquals(listOf(batch), handler.handled)
        assertEquals(1, buffer.flushes)
    }

    private fun createDispatcher(
        policies: List<EvictionPolicy>,
        handlers: List<BatchHandler<TestRecord>>,
    ) = Dispatcher(buffer, policies, handlers, Level.WARN, scheduler = null).apply { start() }
}
