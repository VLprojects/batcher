package pro.vlprojects.batcher.accept.limiter

import pro.vlprojects.batcher.accept.usage.RecordCountUsage

public class CapacityLimiter(
    private val usage: RecordCountUsage,
    public val capacity: Int,
) : BufferLimiter {

    override val name: String = "capacity"

    init {
        require(capacity > 0) { "Capacity must be positive, [capacity: $capacity]" }
    }

    override fun isExceededBy(recordCount: Int): Boolean = usage.countRecords() + recordCount > capacity

    override fun toString(): String = "CapacityLimiter[capacity: $capacity]"
}
