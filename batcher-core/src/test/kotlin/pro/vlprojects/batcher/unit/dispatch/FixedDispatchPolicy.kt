package pro.vlprojects.batcher.unit.dispatch

import pro.vlprojects.batcher.dispatch.policy.DispatchPolicy

class FixedDispatchPolicy(
    private val ready: Boolean,
) : DispatchPolicy {

    override val name = "fixed"

    override fun isReady() = ready
}
