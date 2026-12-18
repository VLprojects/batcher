package pro.vlprojects.batcher.dispatch.policy

import pro.vlprojects.batcher.accept.usage.RecordWaitUsage
import java.time.Duration

public class DurationDispatchPolicy(
    public val maxDuration: Duration,
) : DispatchPolicy<RecordWaitUsage> {

    override val name: String = "duration"

    init {
        require(maxDuration.isPositive) { "Max duration must be positive, [maxDuration: $maxDuration]" }
    }

    override fun isReady(usage: RecordWaitUsage): Boolean = usage.measureMaxRecordWait() >= maxDuration

    override fun toString(): String = "DurationDispatchPolicy[maxDuration: $maxDuration]"
}
