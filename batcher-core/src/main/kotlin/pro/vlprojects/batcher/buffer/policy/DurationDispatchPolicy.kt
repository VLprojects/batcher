package pro.vlprojects.batcher.buffer.policy

import pro.vlprojects.batcher.buffer.usage.BufferUsage
import java.time.Duration

public class DurationDispatchPolicy(
    public val maxDuration: Duration,
    override val checkInterval: Duration,
) : DispatchPolicy<BufferUsage> {

    override val name: String = "duration"

    init {
        require(maxDuration.isPositive) { "Max duration must be positive, [maxDuration: $maxDuration]" }
        require(checkInterval >= MIN_CHECK_INTERVAL) {
            "Check interval must be at least a millisecond, [checkInterval: $checkInterval]"
        }
    }

    override fun isDue(usage: BufferUsage): Boolean = usage.oldestRecordWait >= maxDuration

    override fun toString(): String = "DurationDispatchPolicy[maxDuration: $maxDuration, checkInterval: $checkInterval]"
}
