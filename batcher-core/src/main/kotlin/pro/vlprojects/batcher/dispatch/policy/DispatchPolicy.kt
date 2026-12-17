package pro.vlprojects.batcher.dispatch.policy

import pro.vlprojects.batcher.buffer.usage.BufferUsage
import java.time.Duration

public interface DispatchPolicy<in U : BufferUsage> {

    public val name: String

    public val checkInterval: Duration

    public fun isDue(usage: U): Boolean
}
