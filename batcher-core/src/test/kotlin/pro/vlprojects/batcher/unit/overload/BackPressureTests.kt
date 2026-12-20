package pro.vlprojects.batcher.unit.overload

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.slf4j.event.Level
import pro.vlprojects.batcher.fallback.Fallback
import pro.vlprojects.batcher.overload.DiscardBackPressure
import pro.vlprojects.batcher.overload.FallbackBackPressure
import pro.vlprojects.batcher.unit.TestRecord

class BackPressureTests {

    @Test
    fun `the fallback back pressure hands the records to the fallback`() {
        val handled = mutableListOf<Collection<TestRecord>>()
        val fallback = object : Fallback<TestRecord> {
            override fun handle(records: Collection<TestRecord>) {
                handled.add(records)
            }
        }
        val records = listOf(TestRecord("turned away"))

        FallbackBackPressure(fallback).deflect(records)

        assertEquals(listOf(records), handled)
    }

    @Test
    fun `the discard back pressure drops the records without a throw`() {
        assertDoesNotThrow { DiscardBackPressure(Level.WARN).deflect(listOf(TestRecord("dropped"))) }
    }
}
