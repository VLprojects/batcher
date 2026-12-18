package pro.vlprojects.batcher.dispatch.policy

import pro.vlprojects.batcher.buffer.usage.RecordWaitUsage
import java.time.Duration

public class DurationDispatchPolicy(
    private val usage: RecordWaitUsage,
    public val maxDuration: Duration,
) : DispatchPolicy {

    override val name: String = "duration"

    init {
        require(maxDuration.isPositive) { "Max duration must be positive, [maxDuration: $maxDuration]" }
    }

    override fun isReady(): Boolean = usage.measureMaxRecordWait() >= maxDuration

    override fun toString(): String = "DurationDispatchPolicy[maxDuration: $maxDuration]"
}
