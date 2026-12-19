package pro.vlprojects.batcher.buffer.eviction

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.RecordBuffer
import pro.vlprojects.batcher.buffer.usage.CountUsage

public class CountEvictionPolicy(
    private val usage: CountUsage,
    public val threshold: Int,
) : EvictionPolicy {

    override val name: String = "count"

    override fun isEvictionRequired(): Boolean = usage.measure() >= threshold

    override fun <R : Record<*>> evict(buffer: RecordBuffer<R>): List<Batch<R>> = buffer.pull(partial = false)
}
