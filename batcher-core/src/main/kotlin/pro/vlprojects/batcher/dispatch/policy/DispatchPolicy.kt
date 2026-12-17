package pro.vlprojects.batcher.dispatch.policy

import pro.vlprojects.batcher.buffer.usage.BufferUsage

public interface DispatchPolicy<in U : BufferUsage> {

    public val name: String

    public fun isReady(usage: U): Boolean
}
