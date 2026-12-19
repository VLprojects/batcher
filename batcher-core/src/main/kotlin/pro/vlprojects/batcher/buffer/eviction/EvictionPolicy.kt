package pro.vlprojects.batcher.buffer.eviction

public interface EvictionPolicy {

    public val name: String

    public fun isEvictionRequired(): Boolean
}
