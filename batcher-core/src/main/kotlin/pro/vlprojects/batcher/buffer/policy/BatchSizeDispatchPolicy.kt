package pro.vlprojects.batcher.buffer.policy

import pro.vlprojects.batcher.buffer.usage.BufferUsage
import java.time.Duration

public class BatchSizeDispatchPolicy(
    public val batchSize: Int,
    override val checkInterval: Duration,
) : DispatchPolicy<BufferUsage> {

    override val name: String = "batch_size"

    init {
        require(batchSize > 0) { "Batch size must be positive, [batchSize: $batchSize]" }
        require(checkInterval >= MIN_CHECK_INTERVAL) {
            "Check interval must be at least a millisecond, [checkInterval: $checkInterval]"
        }
    }

    override fun isDue(usage: BufferUsage): Boolean = usage.recordCount >= batchSize

    override fun toString(): String = "BatchSizeDispatchPolicy[batchSize: $batchSize, checkInterval: $checkInterval]"
}
