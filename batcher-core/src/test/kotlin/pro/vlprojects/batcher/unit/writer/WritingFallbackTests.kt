package pro.vlprojects.batcher.unit.writer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.unit.TestRecord
import pro.vlprojects.batcher.writer.fallback.ShutdownPeriodExpired

class WritingFallbackTests {

    @Test
    fun `a single record reaches the fallback as a collection of one, with its reason`() {
        val fallback = RecordingWritingFallback()
        val record = TestRecord("not written")

        fallback.handle(record, ShutdownPeriodExpired)

        assertEquals(listOf(listOf(record) to ShutdownPeriodExpired), fallback.handled)
    }
}
