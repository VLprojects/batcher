package pro.vlprojects.batcher.buffer.eviction

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.Buffer
import pro.vlprojects.batcher.buffer.usage.CountUsage

public class CapacityEvictionPolicy(
    private val usage: CountUsage,
    public val threshold: Int,
) : EvictionPolicy {

    override val name: String = "capacity"

    override fun isEvictionRequired(): Boolean = usage.measure() >= threshold

    override fun <R : Record<*>> evict(buffer: Buffer<R>): List<Batch<R>> = buffer.pull(partial = false)
}
