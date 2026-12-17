package pro.vlprojects.batcher.buffer.policy

import java.time.Duration

public interface DispatchPolicy<in U> {

    public val name: String

    public val checkInterval: Duration

    public fun isDue(usage: U): Boolean
}
