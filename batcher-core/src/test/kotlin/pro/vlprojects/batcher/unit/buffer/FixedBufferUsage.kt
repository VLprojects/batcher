package pro.vlprojects.batcher.unit.buffer

import pro.vlprojects.batcher.buffer.usage.RecordCountUsage
import pro.vlprojects.batcher.buffer.usage.RecordWaitUsage
import java.time.Duration

class FixedBufferUsage(
    private val recordCount: Int = 0,
    private val maxRecordWait: Duration = Duration.ZERO,
) : RecordCountUsage,
    RecordWaitUsage {

    override fun countRecords() = recordCount

    override fun measureMaxRecordWait() = maxRecordWait
}
