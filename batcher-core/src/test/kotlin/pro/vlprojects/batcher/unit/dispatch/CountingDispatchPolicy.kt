package pro.vlprojects.batcher.unit.dispatch

import pro.vlprojects.batcher.dispatch.policy.DispatchPolicy
import java.util.concurrent.atomic.AtomicInteger

class CountingDispatchPolicy(
    private val failures: Int = 0,
) : DispatchPolicy {

    val checks = AtomicInteger()

    override val name = "counting"

    override fun isReady(): Boolean {
        val check = checks.incrementAndGet()
        check(check > failures) { "Usage is unavailable, [check: $check]" }

        return false
    }
}
