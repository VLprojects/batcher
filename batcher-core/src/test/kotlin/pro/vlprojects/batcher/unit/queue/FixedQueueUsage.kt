package pro.vlprojects.batcher.unit.queue

import pro.vlprojects.batcher.queue.QueueUsage

class FixedQueueUsage(
    override val batchCount: Int,
) : QueueUsage
