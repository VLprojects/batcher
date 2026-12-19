package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.buffer.eviction.AgeEvictionPolicy
import pro.vlprojects.batcher.buffer.eviction.CapacityEvictionPolicy
import pro.vlprojects.batcher.buffer.usage.CountUsage
import pro.vlprojects.batcher.buffer.usage.TimeUsage
import pro.vlprojects.batcher.unit.TestRecord
import pro.vlprojects.batcher.unit.dispatch.DispatchingBuffer
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

class EvictionPolicyTests {

    private val now = Instant.parse("2026-10-21T10:00:10Z")

    @Test
    fun `the capacity policy requires eviction once the count reaches the threshold`() {
        assertFalse(CapacityEvictionPolicy(countRecords(1), threshold = 2).isEvictionRequired())
        assertTrue(CapacityEvictionPolicy(countRecords(2), threshold = 2).isEvictionRequired())
        assertTrue(CapacityEvictionPolicy(countRecords(3), threshold = 2).isEvictionRequired())
    }

    @Test
    fun `the age policy requires eviction once the earliest record waits the threshold`() {
        assertFalse(AgeEvictionPolicy(waitSince(seconds = 4), threshold = Duration.ofSeconds(5)).isEvictionRequired())
        assertTrue(AgeEvictionPolicy(waitSince(seconds = 5), threshold = Duration.ofSeconds(5)).isEvictionRequired())
    }

    @Test
    fun `the capacity policy pulls full batches only and the age policy partial ones too`() {
        val buffer = DispatchingBuffer()

        CapacityEvictionPolicy(countRecords(2), threshold = 2).evict(buffer)
        AgeEvictionPolicy(waitSince(seconds = 5), threshold = Duration.ofSeconds(5)).evict(buffer)

        assertEquals(listOf(false, true), buffer.pulls)
    }

    private fun countRecords(count: Int) = CountUsage().apply {
        List(count) { index -> TestRecord("record-$index") }.let { records -> track(add = records) }
    }

    private fun waitSince(seconds: Long) = TimeUsage(InstantSource.fixed(now)).apply {
        track(add = listOf(TestRecord("earliest", acceptedAt = now.minusSeconds(seconds))))
    }
}
