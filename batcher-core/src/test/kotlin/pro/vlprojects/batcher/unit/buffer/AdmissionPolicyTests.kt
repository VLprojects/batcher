package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.buffer.admission.AgeAdmissionPolicy
import pro.vlprojects.batcher.buffer.admission.CapacityAdmissionPolicy
import pro.vlprojects.batcher.buffer.usage.CountUsage
import pro.vlprojects.batcher.buffer.usage.TimeUsage
import pro.vlprojects.batcher.unit.TestRecord
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

class AdmissionPolicyTests {

    private val now = Instant.parse("2026-10-21T10:00:10Z")

    private val records = listOf(TestRecord("first", acceptedAt = now), TestRecord("second", acceptedAt = now))

    @Test
    fun `the capacity policy admits records that fit into its capacity`() {
        assertTrue(CapacityAdmissionPolicy(countRecords(1), capacity = 3).admits(records))
        assertFalse(CapacityAdmissionPolicy(countRecords(2), capacity = 3).admits(records))
    }

    @Test
    fun `the capacity policy is exceeded only past its capacity`() {
        assertFalse(CapacityAdmissionPolicy(countRecords(2), capacity = 2).isExceeded())
        assertTrue(CapacityAdmissionPolicy(countRecords(3), capacity = 2).isExceeded())
    }

    @Test
    fun `the age policy admits records while the earliest one waits within its threshold`() {
        assertTrue(AgeAdmissionPolicy(waitSince(seconds = 5), threshold = Duration.ofSeconds(5)).admits(records))
        assertFalse(AgeAdmissionPolicy(waitSince(seconds = 6), threshold = Duration.ofSeconds(5)).admits(records))
    }

    @Test
    fun `the age policy is exceeded only past its threshold`() {
        assertFalse(AgeAdmissionPolicy(waitSince(seconds = 5), threshold = Duration.ofSeconds(5)).isExceeded())
        assertTrue(AgeAdmissionPolicy(waitSince(seconds = 6), threshold = Duration.ofSeconds(5)).isExceeded())
    }

    private fun countRecords(count: Int) = CountUsage().apply {
        List(count) { index -> TestRecord("record-$index") }.let { records -> track(add = records) }
    }

    private fun waitSince(seconds: Long) = TimeUsage(InstantSource.fixed(now)).apply {
        track(add = listOf(TestRecord("earliest", acceptedAt = now.minusSeconds(seconds))))
    }
}
