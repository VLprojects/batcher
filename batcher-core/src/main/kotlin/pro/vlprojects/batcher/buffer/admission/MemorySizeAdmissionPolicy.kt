package pro.vlprojects.batcher.buffer.admission

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.usage.MemorySizeUsage

public class MemorySizeAdmissionPolicy<R : Record<*>>(
    private val usage: MemorySizeUsage<R>,
    public val capacity: Long,
) : AdmissionPolicy<R> {

    override val name: String = "memory-size"

    override fun isExceeded(): Boolean = usage.measure() > capacity

    override fun admits(records: Collection<R>): Boolean = usage.estimate(add = records) <= capacity
}
