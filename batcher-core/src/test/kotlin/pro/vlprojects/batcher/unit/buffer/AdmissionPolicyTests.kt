package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.buffer.admission.CapacityAdmissionPolicy
import pro.vlprojects.batcher.buffer.usage.RecordCountUsage
import pro.vlprojects.batcher.unit.TestRecord

class AdmissionPolicyTests {

    private val records = listOf(TestRecord("first"), TestRecord("second"))

    @Test
    fun `the capacity policy admits records that fit into its capacity`() {
        assertTrue(CapacityAdmissionPolicy("record-count", countRecords(1), capacity = 3).admits(records))
        assertFalse(CapacityAdmissionPolicy("record-count", countRecords(2), capacity = 3).admits(records))
    }

    @Test
    fun `the capacity policy is exceeded only past its capacity`() {
        assertFalse(CapacityAdmissionPolicy("record-count", countRecords(2), capacity = 2).isExceeded())
        assertTrue(CapacityAdmissionPolicy("record-count", countRecords(3), capacity = 2).isExceeded())
    }

    private fun countRecords(count: Int) = RecordCountUsage().apply {
        List(count) { index -> TestRecord("record-$index") }.let { records -> refresh(adding = records) }
    }
}
