package pro.vlprojects.batcher.buffer.eviction

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.RecordBuffer

public interface EvictionPolicy {

    public val name: String

    public fun isEvictionRequired(): Boolean

    public fun <R : Record<*>> evict(buffer: RecordBuffer<R>): List<Batch<R>>
}
