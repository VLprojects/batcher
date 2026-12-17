package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.buffer.policy.CapacityBackPressurePolicy
import pro.vlprojects.batcher.unit.TestRecord

class AcceptingFallbackTests {

    @Test
    fun `a single record reaches the fallback as a collection of one`() {
        val fallback = RecordingAcceptingFallback()
        val record = TestRecord("turned away")

        fallback.handle(record, CapacityBackPressurePolicy(capacity = 1))

        assertEquals(listOf(listOf(record)), fallback.handled)
    }
}
