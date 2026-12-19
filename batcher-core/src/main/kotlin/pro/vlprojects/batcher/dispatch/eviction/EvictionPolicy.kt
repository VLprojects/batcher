package pro.vlprojects.batcher.dispatch.eviction

public interface EvictionPolicy {

    public val name: String

    public fun isEvictionRequired(): Boolean
}
