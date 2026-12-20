package pro.vlprojects.batcher.unit

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.slf4j.event.Level
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Batcher
import pro.vlprojects.batcher.accept.Acceptor
import pro.vlprojects.batcher.dispatch.Dispatcher
import pro.vlprojects.batcher.unit.buffer.FixedEvictionPolicy

class BatcherTests {

    private val buffer = RecordingEventsBuffer()

    private val handler = RecordingEventsHandler(buffer.events)

    private val batcher = Batcher(
        acceptor = Acceptor(buffer, emptyList()),
        buffer = buffer,
        dispatcher = Dispatcher(
            buffer,
            listOf(FixedEvictionPolicy(required = false)),
            listOf(handler),
            Level.WARN,
            scheduler = null,
        ),
    )

    @Test
    fun `the batcher starts the buffer and the handlers before it accepts records`() {
        batcher.start()
        batcher.process(TestRecord("first"))

        assertEquals(listOf("buffer start", "handler start", "offer"), buffer.events)
    }

    @Test
    fun `records are not accepted before the batcher is started`() {
        assertThrows<IllegalStateException> { batcher.process(TestRecord("early")) }
    }

    @Test
    fun `stopping hands what is left to the handlers before it stops them and the buffer`() {
        batcher.start()
        batcher.process(TestRecord("first"))

        batcher.stop()

        assertEquals(listOf(listOf(TestRecord("first"))), handler.handled.map(Batch<TestRecord>::records))
        assertEquals(
            listOf(
                "buffer start",
                "handler start",
                "offer",
                "flush",
                "handle",
                "acknowledge",
                "handler stop",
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
}
