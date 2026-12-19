package pro.vlprojects.batcher.unit.buffer

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.eviction.EvictionPolicy

class FixedEvictionPolicy(
    private val required: Boolean,
    private val partialBatches: Boolean = false,
) : EvictionPolicy {

    override val name = "fixed"

    override fun isEvictionRequired() = required

    override fun <R : Record<*>> evict(pull: (partialBatches: Boolean) -> List<Batch<R>>) = pull(partialBatches)
}
