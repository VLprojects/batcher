package pro.vlprojects.batcher.unit.buffer

import pro.vlprojects.batcher.buffer.eviction.EvictionPolicy

class FixedEvictionPolicy(
    private val ready: Boolean,
) : EvictionPolicy {

    override val name = "fixed"

    override fun isEvictionRequired() = ready
}
