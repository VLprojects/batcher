package pro.vlprojects.batcher.buffer.policy

import pro.vlprojects.batcher.buffer.usage.RecordCountUsage

public class CapacityBackPressurePolicy(
    public val capacity: Int,
) : BufferBackPressurePolicy<RecordCountUsage> {

    override val name: String = "capacity"

    init {
        require(capacity > 0) { "Capacity must be positive, [capacity: $capacity]" }
    }

    override fun isSaturated(usage: RecordCountUsage): Boolean = usage.countRecords() >= capacity

    override fun toString(): String = "CapacityBackPressurePolicy[capacity: $capacity]"
}
