package pro.vlprojects.batcher.dispatch.eviction

import pro.vlprojects.batcher.buffer.usage.BufferUsage

public class ThresholdEvictionPolicy<V : Comparable<V>>(
    override val name: String,
    private val usage: BufferUsage<*, V>,
    public val threshold: V,
) : EvictionPolicy {

    override fun isEvictionRequired(): Boolean = usage.measure() >= threshold

    override fun toString(): String = "ThresholdEvictionPolicy[name: $name, threshold: $threshold]"
}
