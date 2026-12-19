package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.buffer.admission.CountAdmissionPolicy
import pro.vlprojects.batcher.buffer.admission.MemorySizeAdmissionPolicy
import pro.vlprojects.batcher.buffer.admission.TimeAdmissionPolicy
import pro.vlprojects.batcher.buffer.usage.CountUsage
import pro.vlprojects.batcher.buffer.usage.MemorySizeUsage
import pro.vlprojects.batcher.buffer.usage.TimeUsage
import pro.vlprojects.batcher.unit.TestRecord
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

class AdmissionPolicyTests {

    private val now = Instant.parse("2026-10-21T10:00:10Z")

    private val records = listOf(TestRecord("first", acceptedAt = now), TestRecord("second", acceptedAt = now))

    @Test
    fun `the count policy admits records that fit into its capacity`() {
        assertTrue(CountAdmissionPolicy(countRecords(1), capacity = 3).admits(records))
        assertFalse(CountAdmissionPolicy(countRecords(2), capacity = 3).admits(records))
    }

    @Test
    fun `the count policy is exceeded only past its capacity`() {
        assertFalse(CountAdmissionPolicy(countRecords(2), capacity = 2).isExceeded())
        assertTrue(CountAdmissionPolicy(countRecords(3), capacity = 2).isExceeded())
    }

    @Test
    fun `the memory size policy admits records that fit into its capacity`() {
        assertTrue(MemorySizeAdmissionPolicy(measureMemorySize(4), capacity = 15).admits(records))
        assertFalse(MemorySizeAdmissionPolicy(measureMemorySize(5), capacity = 15).admits(records))
    }

    @Test
    fun `the memory size policy is exceeded only past its capacity`() {
        assertFalse(MemorySizeAdmissionPolicy(measureMemorySize(15), capacity = 15).isExceeded())
        assertTrue(MemorySizeAdmissionPolicy(measureMemorySize(16), capacity = 15).isExceeded())
    }

    @Test
    fun `the time policy admits records while the earliest one waits within its threshold`() {
        assertTrue(TimeAdmissionPolicy(waitSince(seconds = 5), threshold = Duration.ofSeconds(5)).admits(records))
        assertFalse(TimeAdmissionPolicy(waitSince(seconds = 6), threshold = Duration.ofSeconds(5)).admits(records))
    }

    @Test
    fun `the time policy is exceeded only past its threshold`() {
        assertFalse(TimeAdmissionPolicy(waitSince(seconds = 5), threshold = Duration.ofSeconds(5)).isExceeded())
        assertTrue(TimeAdmissionPolicy(waitSince(seconds = 6), threshold = Duration.ofSeconds(5)).isExceeded())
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
