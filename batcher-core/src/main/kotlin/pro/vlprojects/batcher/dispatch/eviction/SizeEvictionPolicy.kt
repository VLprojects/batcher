package pro.vlprojects.batcher.dispatch.eviction

import pro.vlprojects.batcher.buffer.usage.RecordCountUsage

public class SizeEvictionPolicy(
    private val usage: RecordCountUsage,
    public val batchSize: Int,
) : EvictionPolicy {

    override val name: String = "size"

    init {
        require(batchSize > 0) { "Batch size must be positive, [batchSize: $batchSize]" }
    }

    override fun isReady(): Boolean = usage.countRecords() >= batchSize

    override fun toString(): String = "SizeEvictionPolicy[batchSize: $batchSize]"
}
