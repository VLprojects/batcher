package pro.vlprojects.batcher.buffer.policy

import pro.vlprojects.batcher.buffer.usage.BufferUsage

public class CapacityBackPressurePolicy(
    public val capacity: Int,
) : BufferBackPressurePolicy<BufferUsage> {

    override val name: String = "capacity"

    init {
        require(capacity > 0) { "Capacity must be positive, [capacity: $capacity]" }
    }

    override fun isSaturated(usage: BufferUsage): Boolean = usage.recordCount >= capacity

    override fun toString(): String = "CapacityBackPressurePolicy[capacity: $capacity]"
}
