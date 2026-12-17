package pro.vlprojects.batcher.buffer.dispatch

import pro.vlprojects.batcher.buffer.usage.OldestRecordWaitMeasurable
import java.time.Duration

public class DurationDispatchPolicy(
    public val maxDuration: Duration,
    override val checkInterval: Duration,
) : DispatchPolicy<OldestRecordWaitMeasurable> {

    override val name: String = "duration"

    init {
        require(maxDuration.isPositive) { "Max duration must be positive, [maxDuration: $maxDuration]" }
        require(checkInterval >= MIN_CHECK_INTERVAL) {
            "Check interval must be at least a millisecond, [checkInterval: $checkInterval]"
        }
    }

    override fun requiresDispatch(buffer: OldestRecordWaitMeasurable): Boolean =
        buffer.measureOldestRecordWait() >= maxDuration

    override fun toString(): String = "DurationDispatchPolicy[maxDuration: $maxDuration, checkInterval: $checkInterval]"
}
