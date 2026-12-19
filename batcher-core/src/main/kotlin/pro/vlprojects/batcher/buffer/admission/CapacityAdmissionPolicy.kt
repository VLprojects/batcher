package pro.vlprojects.batcher.buffer.admission

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.usage.BufferUsage

public class CapacityAdmissionPolicy<R : Record<*>, V : Comparable<V>>(
    override val name: String,
    private val usage: BufferUsage<R, V>,
    public val capacity: V,
) : AdmissionPolicy<R> {

    override fun isExceeded(): Boolean = usage.measure() > capacity

    override fun admits(records: Collection<R>): Boolean = usage.estimate(adding = records) <= capacity

    override fun toString(): String = "CapacityAdmissionPolicy[name: $name, capacity: $capacity]"
}
