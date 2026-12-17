package pro.vlprojects.batcher.buffer.policy

import pro.vlprojects.batcher.buffer.BufferUsage
import java.time.Duration

public interface DispatchPolicy {

    public val name: String

    public val checkInterval: Duration

    public fun isDue(usage: BufferUsage): Boolean
}
