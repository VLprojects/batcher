package pro.vlprojects.batcher.unit

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Batcher
import pro.vlprojects.batcher.accept.Acceptor
import pro.vlprojects.batcher.dispatch.DispatchScheduler
import pro.vlprojects.batcher.dispatch.Dispatcher
import pro.vlprojects.batcher.unit.dispatch.FixedDispatchPolicy
import java.time.Duration

class BatcherTests {

    private val buffer = RecordingEventsBuffer()

    private val listener = RecordingEventsListener(buffer.events)

    private val batcher = Batcher(
        buffer = buffer,
        acceptor = Acceptor(buffer, emptyList()),
        dispatcher = Dispatcher(buffer, listOf(FixedDispatchPolicy(ready = false)), listOf(listener)),
        dispatchScheduler = null,
        listeners = listOf(listener),
    )

    @Test
    fun `the batcher starts the buffer and the listeners before it accepts records`() {
        batcher.start()
        batcher.process(TestRecord("first"))

        assertEquals(listOf("buffer start", "listener start", "offer"), buffer.events)
    }

    @Test
    fun `records are not accepted before the batcher is started`() {
        assertThrows<IllegalStateException> { batcher.process(TestRecord("early")) }
    }

    @Test
    fun `stopping hands what is left to the listeners before it stops them and the buffer`() {
        batcher.start()
        batcher.process(TestRecord("first"))

        batcher.stop()

        assertEquals(listOf(listOf(TestRecord("first"))), listener.handled.map(Batch<TestRecord>::records))
        assertEquals(
            listOf(
                "buffer start",
                "listener start",
                "offer",
                "flush",
                "handle",
                "acknowledge",
                "listener stop",
                "buffer stop",
            ),
            buffer.events,
        )
    }

    @Test
    fun `records are not accepted once the batcher is stopped`() {
        batcher.start()
        batcher.stop()

        assertThrows<IllegalStateException> { batcher.process(TestRecord("late")) }
    }

    @Test
    fun `a started batcher dispatches on schedule and stops the schedule before the dispatcher`() {
        val dispatcher = Dispatcher(buffer, listOf(FixedDispatchPolicy(ready = true)), listOf(listener))
        val threadFactory = Thread
            .ofPlatform()
            .daemon()
            .name("test-dispatch")
            .factory()
        val scheduled = Batcher(
            buffer = buffer,
            acceptor = Acceptor(buffer, emptyList()),
            dispatcher = dispatcher,
            dispatchScheduler = DispatchScheduler(dispatcher, Duration.ofMillis(5), threadFactory),
            listeners = listOf(listener),
        )
        scheduled.start()

        scheduled.process(TestRecord("first"))

        awaitUntil { listener.handled.isNotEmpty() }
        scheduled.stop()
        assertEquals(listOf(listOf(TestRecord("first"))), listener.handled.map(Batch<TestRecord>::records))
    }
}
