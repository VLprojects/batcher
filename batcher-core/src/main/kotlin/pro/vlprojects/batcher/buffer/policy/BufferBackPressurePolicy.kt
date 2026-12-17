package pro.vlprojects.batcher.buffer.policy

import pro.vlprojects.batcher.buffer.usage.BufferUsage

// Decides when the buffer turns records away, so the source has to slow down.
public interface BufferBackPressurePolicy<in U : BufferUsage> {

    public val name: String

    public fun isSaturated(usage: U): Boolean
}
