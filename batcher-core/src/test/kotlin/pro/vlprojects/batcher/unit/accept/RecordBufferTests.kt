package pro.vlprojects.batcher.unit.accept

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.unit.TestRecord

class RecordBufferTests {

    @Test
    fun `a single record is offered as a collection of one`() {
        val buffer = RecordingBuffer(capacity = 1)

        assertTrue(buffer.offer(TestRecord("first")))
        assertFalse(buffer.offer(TestRecord("second")))
        assertEquals(listOf(TestRecord("first")), buffer.added)
    }
}
