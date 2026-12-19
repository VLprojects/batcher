package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.buffer.eviction.CountEvictionPolicy
import pro.vlprojects.batcher.buffer.eviction.MemorySizeEvictionPolicy
import pro.vlprojects.batcher.buffer.eviction.TimeEvictionPolicy
import pro.vlprojects.batcher.buffer.usage.CountUsage
import pro.vlprojects.batcher.buffer.usage.MemorySizeUsage
import pro.vlprojects.batcher.buffer.usage.TimeUsage
import pro.vlprojects.batcher.unit.TestRecord
import pro.vlprojects.batcher.unit.dispatch.DispatchingBuffer
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

class EvictionPolicyTests {

    private val now = Instant.parse("2026-10-21T10:00:10Z")

    @Test
    fun `the count policy requires eviction once the count reaches the threshold`() {
        assertFalse(CountEvictionPolicy(countRecords(1), threshold = 2).isEvictionRequired())
        assertTrue(CountEvictionPolicy(countRecords(2), threshold = 2).isEvictionRequired())
        assertTrue(CountEvictionPolicy(countRecords(3), threshold = 2).isEvictionRequired())
    }

    @Test
    fun `the memory size policy requires eviction once the memory size reaches the threshold`() {
        assertFalse(MemorySizeEvictionPolicy(measureMemorySize(9), threshold = 10).isEvictionRequired())
        assertTrue(MemorySizeEvictionPolicy(measureMemorySize(10), threshold = 10).isEvictionRequired())
    }

    @Test
    fun `the time policy requires eviction once the earliest record waits the threshold`() {
        assertFalse(TimeEvictionPolicy(waitSince(seconds = 4), threshold = Duration.ofSeconds(5)).isEvictionRequired())
        assertTrue(TimeEvictionPolicy(waitSince(seconds = 5), threshold = Duration.ofSeconds(5)).isEvictionRequired())
    }

    @Test
    fun `the count policy pulls full batches only and the memory size and time policies partial ones too`() {
        val buffer = DispatchingBuffer()

        CountEvictionPolicy(countRecords(2), threshold = 2).evict(buffer)
        MemorySizeEvictionPolicy(measureMemorySize(10), threshold = 10).evict(buffer)
        TimeEvictionPolicy(waitSince(seconds = 5), threshold = Duration.ofSeconds(5)).evict(buffer)

        assertEquals(listOf(false, true, true), buffer.pulls)
    }

    private fun countRecords(count: Int) = CountUsage().apply {
        List(count) { index -> TestRecord("record-$index") }.let { records -> track(add = records) }
    }

    private fun measureMemorySize(bytes: Int) = MemorySizeUsage<TestRecord> { record -> record.payload.length.toLong() }
        .apply { track(add = listOf(TestRecord("x".repeat(bytes)))) }

    private fun waitSince(seconds: Long) = TimeUsage(InstantSource.fixed(now)).apply {
        track(add = listOf(TestRecord("earliest", acceptedAt = now.minusSeconds(seconds))))
    }
}
