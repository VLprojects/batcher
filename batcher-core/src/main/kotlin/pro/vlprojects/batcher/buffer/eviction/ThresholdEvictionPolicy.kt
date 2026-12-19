package pro.vlprojects.batcher.buffer.eviction

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.RecordBuffer
import pro.vlprojects.batcher.buffer.usage.BufferUsage

public class ThresholdEvictionPolicy<V : Comparable<V>>(
    override val name: String,
    private val usage: BufferUsage<*, V>,
    public val threshold: V,
    public val partial: Boolean,
) : EvictionPolicy {

    override fun isEvictionRequired(): Boolean = usage.measure() >= threshold

    override fun <R : Record<*>> evict(buffer: RecordBuffer<R>): List<Batch<R>> = buffer.pull(partial)
}
