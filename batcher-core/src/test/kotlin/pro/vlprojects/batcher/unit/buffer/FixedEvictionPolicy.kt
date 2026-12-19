package pro.vlprojects.batcher.unit.buffer

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.RecordBuffer
import pro.vlprojects.batcher.buffer.eviction.EvictionPolicy

class FixedEvictionPolicy(
    private val required: () -> Boolean,
    private val partial: Boolean = false,
) : EvictionPolicy {

    override val name = "fixed"

    constructor(
        required: Boolean,
        partial: Boolean = false,
    ) : this({ required }, partial)

    override fun isEvictionRequired() = required()

    override fun <R : Record<*>> evict(buffer: RecordBuffer<R>) = buffer.pull(partial)
}
