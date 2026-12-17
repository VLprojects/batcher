package pro.vlprojects.batcher.unit.queue

import pro.vlprojects.batcher.queue.usage.BatchCountMeasurable

class FixedBatchCount(
    private val batchCount: Int,
) : BatchCountMeasurable {
    override fun countBatches() = batchCount
}
