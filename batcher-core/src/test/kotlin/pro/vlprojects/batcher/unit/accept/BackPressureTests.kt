package pro.vlprojects.batcher.unit.accept

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import pro.vlprojects.batcher.accept.backpressure.DiscardBackPressure
import pro.vlprojects.batcher.accept.backpressure.FallbackBackPressure
import pro.vlprojects.batcher.accept.limiter.CapacityLimiter
import pro.vlprojects.batcher.fallback.RecordFallback
import pro.vlprojects.batcher.unit.TestRecord

class BackPressureTests {

    private val limiter = CapacityLimiter(FixedBufferUsage(), capacity = 1)

    @Test
    fun `the fallback back pressure hands the records to the fallback`() {
        val handled = mutableListOf<Collection<TestRecord>>()
        val fallback = object : RecordFallback<TestRecord> {
            override fun handle(records: Collection<TestRecord>) {
                handled.add(records)
            }
        }
        val records = listOf(TestRecord("turned away"))

        FallbackBackPressure(fallback).handle(records, limiter)

        assertEquals(listOf(records), handled)
    }

    @Test
    fun `the discard back pressure drops the records without a throw`() {
        assertDoesNotThrow { DiscardBackPressure.handle(listOf(TestRecord("dropped")), limiter) }
    }
}
