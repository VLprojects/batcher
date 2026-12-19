package pro.vlprojects.batcher.buffer.eviction

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.RecordBuffer
import pro.vlprojects.batcher.buffer.usage.TimeUsage
import java.time.Duration

public class AgeEvictionPolicy(
    private val usage: TimeUsage,
    public val threshold: Duration,
) : EvictionPolicy {

    override val name: String = "age"

    override fun isEvictionRequired(): Boolean = usage.measure() >= threshold

    // Records waiting too long leave even short of a full batch.
    override fun <R : Record<*>> evict(buffer: RecordBuffer<R>): List<Batch<R>> = buffer.pull(partial = true)
}
