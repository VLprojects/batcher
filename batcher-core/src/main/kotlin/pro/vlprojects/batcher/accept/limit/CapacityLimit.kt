package pro.vlprojects.batcher.accept.limit

import pro.vlprojects.batcher.accept.usage.RecordCountUsage

public class CapacityLimit(
    public val capacity: Int,
) : BufferLimit<RecordCountUsage> {

    override val name: String = "capacity"

    init {
        require(capacity > 0) { "Capacity must be positive, [capacity: $capacity]" }
    }

    override fun isExceeded(usage: RecordCountUsage): Boolean = usage.countRecords() >= capacity

    override fun toString(): String = "CapacityLimit[capacity: $capacity]"
}
