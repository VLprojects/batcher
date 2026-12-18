package pro.vlprojects.batcher.dispatch.policy

import pro.vlprojects.batcher.accept.usage.RecordCountUsage

public class SizeDispatchPolicy(
    public val batchSize: Int,
) : DispatchPolicy<RecordCountUsage> {

    override val name: String = "size"

    init {
        require(batchSize > 0) { "Batch size must be positive, [batchSize: $batchSize]" }
    }

    override fun isReady(usage: RecordCountUsage): Boolean = usage.countRecords() >= batchSize

    override fun toString(): String = "SizeDispatchPolicy[batchSize: $batchSize]"
}
