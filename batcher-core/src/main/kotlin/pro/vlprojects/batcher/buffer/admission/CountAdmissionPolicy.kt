package pro.vlprojects.batcher.buffer.admission

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.usage.CountUsage

public class CountAdmissionPolicy(
    private val usage: CountUsage,
    public val capacity: Int,
) : AdmissionPolicy<Record<*>> {

    override val name: String = "count"

    override fun isExceeded(): Boolean = usage.measure() > capacity

    override fun admits(records: Collection<Record<*>>): Boolean = usage.estimate(add = records) <= capacity
}
