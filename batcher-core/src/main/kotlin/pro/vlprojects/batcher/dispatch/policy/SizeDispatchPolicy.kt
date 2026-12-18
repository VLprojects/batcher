package pro.vlprojects.batcher.dispatch.policy

import pro.vlprojects.batcher.accept.usage.RecordCountUsage

public class SizeDispatchPolicy(
    private val usage: RecordCountUsage,
    public val batchSize: Int,
) : DispatchPolicy {

    override val name: String = "size"

    init {
        require(batchSize > 0) { "Batch size must be positive, [batchSize: $batchSize]" }
    }

    override fun isReady(): Boolean = usage.countRecords() >= batchSize

    override fun toString(): String = "SizeDispatchPolicy[batchSize: $batchSize]"
}
