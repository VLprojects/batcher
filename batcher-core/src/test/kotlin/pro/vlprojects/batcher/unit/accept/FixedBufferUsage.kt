package pro.vlprojects.batcher.unit.accept

import pro.vlprojects.batcher.accept.usage.RecordCountUsage
import pro.vlprojects.batcher.accept.usage.RecordWaitUsage
import java.time.Duration

class FixedBufferUsage(
    private val recordCount: Int = 0,
    private val maxRecordWait: Duration = Duration.ZERO,
) : RecordCountUsage,
    RecordWaitUsage {

    override fun countRecords() = recordCount

    override fun measureMaxRecordWait() = maxRecordWait
}
