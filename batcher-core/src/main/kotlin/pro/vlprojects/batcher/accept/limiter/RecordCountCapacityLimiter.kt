package pro.vlprojects.batcher.accept.limiter

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.usage.RecordCountUsage

public class RecordCountCapacityLimiter(
    private val usage: RecordCountUsage,
    public val capacity: Int,
) : BufferLimiter<Record<*>> {

    override val name: String = "record-count-capacity"

    init {
        require(capacity > 0) { "Capacity must be positive, [capacity: $capacity]" }
    }

    override fun isExceeded(): Boolean = usage.countRecords() > capacity

    override fun admits(records: Collection<Record<*>>): Boolean =
        usage.countRecords() + records.size <= capacity

    override fun toString(): String = "RecordCountCapacityLimiter[capacity: $capacity]"
}
