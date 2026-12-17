package pro.vlprojects.batcher.unit.buffer

import pro.vlprojects.batcher.buffer.usage.OldestRecordWaitMeasurable
import java.time.Duration

class FixedOldestRecordWait(
    private val wait: Duration,
) : OldestRecordWaitMeasurable {
    override fun measureOldestRecordWait() = wait
}
