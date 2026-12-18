package pro.vlprojects.batcher.buffer.limiter

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.usage.RecordCountUsage

public class RecordCountCapacityLimiter(
    public val capacity: Int,
) : BufferLimiter<Record<*>, RecordCountUsage> {

    override val name: String = "record-count-capacity"

    init {
        require(capacity > 0) { "Capacity must be positive, [capacity: $capacity]" }
    }

    override fun isExceeded(usage: RecordCountUsage): Boolean = usage.countRecords() > capacity

    override fun admits(usage: RecordCountUsage, records: Collection<Record<*>>): Boolean =
        usage.countRecords() + records.size <= capacity

    override fun toString(): String = "RecordCountCapacityLimiter[capacity: $capacity]"
}
