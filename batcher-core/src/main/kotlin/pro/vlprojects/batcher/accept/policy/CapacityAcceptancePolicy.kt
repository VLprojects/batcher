package pro.vlprojects.batcher.accept.policy

import pro.vlprojects.batcher.accept.usage.RecordCountUsage

public class CapacityAcceptancePolicy(
    public val capacity: Int,
) : BufferAcceptancePolicy<RecordCountUsage> {

    override val name: String = "capacity"

    init {
        require(capacity > 0) { "Capacity must be positive, [capacity: $capacity]" }
    }

    override fun accepts(usage: RecordCountUsage): Boolean = usage.countRecords() < capacity

    override fun toString(): String = "CapacityAcceptancePolicy[capacity: $capacity]"
}
