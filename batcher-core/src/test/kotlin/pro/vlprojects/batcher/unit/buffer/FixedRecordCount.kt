package pro.vlprojects.batcher.unit.buffer

import pro.vlprojects.batcher.buffer.usage.RecordCountMeasurable

class FixedRecordCount(
    private val recordCount: Int,
) : RecordCountMeasurable {
    override fun countRecords() = recordCount
}
