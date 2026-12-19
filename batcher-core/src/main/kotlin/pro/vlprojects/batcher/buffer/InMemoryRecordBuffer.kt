package pro.vlprojects.batcher.buffer

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.LifecycleStatus.*
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.admission.AdmissionPolicy
import pro.vlprojects.batcher.buffer.usage.BufferUsage
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

public class InMemoryRecordBuffer<R : Record<*>>(
    public val batchSize: Int,
    private val usages: List<BufferUsage<R, *>>,
    private val policies: List<AdmissionPolicy<R>>,
) : RecordBuffer<R> {

    private val logger = LoggerFactory.getLogger(InMemoryRecordBuffer::class.java)

    private val lock = ReentrantLock()

    private var status = PENDING

    // Records stay here until acknowledged: those of a batch not acknowledged are cut again on the next pull.
    private val queue = ArrayDeque<R>()

    init {
        require(batchSize > 0) { "Batch size must be positive, [batchSize: $batchSize]" }
    }

    override fun start(): Unit = lock.withLock {
        status = status.transit(to = PROCESSING)
    }

    // Records still here are those of a batch the last flush failed to hand over: nothing will retry them.
    override fun stop(): Unit = lock.withLock {
        status = status.transit(to = STOPPED)

        if (queue.isNotEmpty()) {
            logger.atWarn().log {
                "Record buffer stopped and lost the records not acknowledged, [records: ${queue.size}]"
            }
        }
    }

    override fun offer(records: Collection<R>): Boolean = lock.withLock {
        checkBufferIsProcessing()

        val admitted = policies.all { policy -> policy.admits(records) }

        if (admitted) {
            queue.addAll(records)
            usages.forEach { usage -> usage.track(add = records) }
        }

        admitted
    }

    override fun pull(partialBatches: Boolean): List<Batch<R>> = lock.withLock {
        checkBufferIsProcessing()

        when {
            queue.size >= batchSize -> cutBatches(partialWindows = false)
            partialBatches -> cutBatches(partialWindows = true)
            else -> emptyList()
        }
    }

    override fun flush(): List<Batch<R>> = lock.withLock {
        checkBufferIsProcessing()

        cutBatches(partialWindows = true)
    }

    override fun acknowledge(batch: Batch<R>): Unit = lock.withLock {
        checkBufferIsProcessing()

        val records = resolveRecords(batch)

        usages.forEach { usage -> usage.track(remove = records) }
        records.clear()
    }

    private fun checkBufferIsProcessing() = check(status.isProcessing()) {
        "Record buffer is not processing, [status: $status]"
    }

    private fun cutBatches(partialWindows: Boolean) = queue
        .windowed(size = batchSize, step = batchSize, partialWindows = partialWindows)
        .map(Batch.Factory::of)

    // Records of a batch lie together, at the head unless an earlier batch failed: found by identity, not equality.
    private fun resolveRecords(batch: Batch<R>): MutableList<R> {
        val from = queue.indexOfFirst { record -> record === batch.records.first() }

        require(from >= 0) { "Batch is not in the buffer, [batch: $batch]" }

        return queue.subList(from, from + batch.size)
    }
}
