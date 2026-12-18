package pro.vlprojects.batcher.unit

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batcher
import pro.vlprojects.batcher.accept.Acceptor
import pro.vlprojects.batcher.dispatch.Dispatcher
import pro.vlprojects.batcher.unit.dispatch.FixedDispatchPolicy
import pro.vlprojects.batcher.unit.dispatch.RecordingListener

class BatcherTests {

    private val buffer = RecordingEventsBuffer()

    private val listener = RecordingListener()

    @Test
    fun `the batcher opens the buffer before it accepts records`() {
        val batcher = createBatcher()

        batcher.open()
        batcher.process(TestRecord("first"))

        assertEquals(listOf("open", "offer"), buffer.events)
    }

    @Test
    fun `records are not accepted before the batcher is open`() {
        val batcher = createBatcher()

        assertThrows<IllegalStateException> { batcher.process(TestRecord("early")) }
    }

    @Test
    fun `closing hands the records accepted before it to the listeners and closes the buffer last`() {
        val batcher = createBatcher()
        batcher.open()
        batcher.process(TestRecord("first"))

        batcher.close()

        assertEquals(listOf(listOf(TestRecord("first"))), listener.handled.map { batch -> batch.records })
        assertEquals(listOf("open", "offer", "flush", "acknowledge", "close"), buffer.events)
    }

    @Test
    fun `records are not accepted once the batcher is closed`() {
        val batcher = createBatcher()
        batcher.open()
        batcher.close()

        assertThrows<IllegalStateException> { batcher.process(TestRecord("late")) }
    }

    private fun createBatcher() = Batcher(
        buffer = buffer,
        acceptor = Acceptor(buffer, emptyList()),
        dispatcher = Dispatcher(buffer, listOf(FixedDispatchPolicy(ready = false)), listOf(listener)),
    )
}
