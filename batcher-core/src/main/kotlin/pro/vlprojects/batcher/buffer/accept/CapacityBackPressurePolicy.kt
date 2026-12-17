package pro.vlprojects.batcher.buffer.accept

import pro.vlprojects.batcher.buffer.usage.RecordCountMeasurable

public class CapacityBackPressurePolicy(
    public val capacity: Int,
) : BufferBackPressurePolicy<RecordCountMeasurable> {

    override val name: String = "capacity"

    init {
        require(capacity > 0) { "Capacity must be positive, [capacity: $capacity]" }
    }

    override fun requiresBackPressure(buffer: RecordCountMeasurable): Boolean = buffer.countRecords() >= capacity

    override fun toString(): String = "CapacityBackPressurePolicy[capacity: $capacity]"
}
