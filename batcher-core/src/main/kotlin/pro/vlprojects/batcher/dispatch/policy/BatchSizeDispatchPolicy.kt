package pro.vlprojects.batcher.dispatch.policy

import pro.vlprojects.batcher.buffer.usage.RecordCountUsage

public class BatchSizeDispatchPolicy(
    public val batchSize: Int,
) : DispatchPolicy<RecordCountUsage> {

    override val name: String = "batch_size"

    init {
        require(batchSize > 0) { "Batch size must be positive, [batchSize: $batchSize]" }
    }

    override fun isReady(usage: RecordCountUsage): Boolean = usage.countRecords() >= batchSize

    override fun toString(): String = "BatchSizeDispatchPolicy[batchSize: $batchSize]"
}
