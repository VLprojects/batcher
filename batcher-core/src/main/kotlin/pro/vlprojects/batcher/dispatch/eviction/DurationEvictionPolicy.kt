package pro.vlprojects.batcher.dispatch.eviction

import pro.vlprojects.batcher.buffer.usage.RecordWaitUsage
import java.time.Duration

public class DurationEvictionPolicy(
    private val usage: RecordWaitUsage,
    public val maxDuration: Duration,
) : EvictionPolicy {

    override val name: String = "duration"

    init {
        require(maxDuration.isPositive) { "Max duration must be positive, [maxDuration: $maxDuration]" }
    }

    override fun isReady(): Boolean = usage.measureMaxRecordWait() >= maxDuration

    override fun toString(): String = "DurationEvictionPolicy[maxDuration: $maxDuration]"
}
