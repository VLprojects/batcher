package pro.vlprojects.batcher.unit.accept

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.unit.TestRecord

class RecordBufferTests {

    @Test
    fun `a collection is added record by record in its order`() {
        val buffer = RecordingBuffer()
        val records = listOf(TestRecord("first"), TestRecord("second"))

        buffer.add(records)

        assertEquals(records, buffer.added)
    }
}
