package pro.vlprojects.batcher.buffer.admission

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.usage.CountUsage

public class CapacityAdmissionPolicy(
    private val usage: CountUsage,
    public val capacity: Int,
) : AdmissionPolicy<Record<*>> {

    override val name: String = "capacity"

    override fun isExceeded(): Boolean = usage.measure() > capacity

    override fun admits(records: Collection<Record<*>>): Boolean = usage.estimate(add = records) <= capacity
}
