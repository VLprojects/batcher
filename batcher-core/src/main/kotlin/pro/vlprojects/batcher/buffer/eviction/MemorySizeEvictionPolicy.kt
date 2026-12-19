package pro.vlprojects.batcher.buffer.eviction

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.RecordBuffer
import pro.vlprojects.batcher.buffer.usage.MemorySizeUsage

public class MemorySizeEvictionPolicy(
    private val usage: MemorySizeUsage<*>,
    public val threshold: Long,
) : EvictionPolicy {

    override val name: String = "memory-size"

    override fun isEvictionRequired(): Boolean = usage.measure() >= threshold

    // Large records may fill the memory before they make a full batch: waiting for one would not free it.
    override fun <R : Record<*>> evict(buffer: RecordBuffer<R>): List<Batch<R>> = buffer.pull(partial = true)
}
