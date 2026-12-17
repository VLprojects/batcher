package pro.vlprojects.batcher.dispatch.policy

import pro.vlprojects.batcher.buffer.usage.RecordWaitUsage
import java.time.Duration

public class DurationDispatchPolicy(
    public val maxDuration: Duration,
    override val checkInterval: Duration,
) : DispatchPolicy<RecordWaitUsage> {

    override val name: String = "duration"

    init {
        require(maxDuration.isPositive) { "Max duration must be positive, [maxDuration: $maxDuration]" }
        require(checkInterval >= MIN_CHECK_INTERVAL) {
            "Check interval must be at least a millisecond, [checkInterval: $checkInterval]"
        }
    }

    override fun isDue(usage: RecordWaitUsage): Boolean = usage.measureMaxRecordWait() >= maxDuration

    override fun toString(): String = "DurationDispatchPolicy[maxDuration: $maxDuration, checkInterval: $checkInterval]"
}
