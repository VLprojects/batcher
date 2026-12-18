package pro.vlprojects.batcher.accept.limit

import pro.vlprojects.batcher.accept.usage.BufferUsage

public interface BufferLimit<in U : BufferUsage> {

    public val name: String

    public fun isExceeded(usage: U): Boolean
}
