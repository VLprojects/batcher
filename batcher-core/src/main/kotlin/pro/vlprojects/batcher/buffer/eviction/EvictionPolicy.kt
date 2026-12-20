package pro.vlprojects.batcher.buffer.eviction

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.Buffer

public interface EvictionPolicy {

    public val name: String

    public fun isEvictionRequired(): Boolean

    public fun <R : Record<*>> evict(buffer: Buffer<R>): List<Batch<R>>
}
