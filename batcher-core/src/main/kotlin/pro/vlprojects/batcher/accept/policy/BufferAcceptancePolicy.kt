package pro.vlprojects.batcher.accept.policy

import pro.vlprojects.batcher.accept.usage.BufferUsage

// Decides whether the buffer takes one more record; a refusal pushes back on the source.
public interface BufferAcceptancePolicy<in U : BufferUsage> {

    public val name: String

    public fun accepts(usage: U): Boolean
}
