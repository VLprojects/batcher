package pro.vlprojects.batcher.unit.dispatch

import pro.vlprojects.batcher.dispatch.eviction.EvictionPolicy

class FixedEvictionPolicy(
    private val ready: Boolean,
) : EvictionPolicy {

    override val name = "fixed"

    override fun isEvictionRequired() = ready
}
