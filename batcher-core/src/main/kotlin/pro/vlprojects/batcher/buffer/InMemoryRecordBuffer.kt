package pro.vlprojects.batcher.buffer

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.LifecycleStatus
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.admission.AdmissionPolicy
import pro.vlprojects.batcher.buffer.usage.BufferUsage
import java.util.UUID
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

public class InMemoryRecordBuffer<R : Record<*>>(
    public val batchSize: Int,
    private val usages: List<BufferUsage<R, *>>,
    private val admissionPolicies: List<AdmissionPolicy<R>>,
) : RecordBuffer<R> {

    private val logger = LoggerFactory.getLogger(InMemoryRecordBuffer::class.java)

    private val lock = ReentrantLock()

    private var status = LifecycleStatus.PENDING

    // Records in the order offered: the pulled ones stay at the head until acknowledged.
    private val queue = ArrayDeque<R>()

    // The size of every batch pulled and not acknowledged, in the order pulled.
    private val pulledBatchSizes = LinkedHashMap<UUID, Int>()

    init {
        require(batchSize > 0) { "Batch size must be positive, [batchSize: $batchSize]" }
    }

    override fun start(): Unit = lock.withLock { status = status.transit(to = LifecycleStatus.PROCESSING) }

    override fun stop(): Unit = lock.withLock {
        status = status.transit(to = LifecycleStatus.STOPPED)

        if (queue.isNotEmpty()) {
            logger.atWarn().log { "Record buffer stopped with records left, [records: ${queue.size}]" }
        }
    }

    override fun offer(records: Collection<R>): Boolean = lock.withLock {
        checkProcessing()

        val admitted = admissionPolicies.all { policy -> policy.admits(records) }

        if (admitted) {
            queue.addAll(records)
            usages.forEach { usage -> usage.refresh(adding = records) }
        }

        admitted
    }

    // Batches pulled before and not acknowledged come again first, with the same id.
    override fun pull(): List<Batch<R>> = lock.withLock {
        checkProcessing()
        markPulled()

        toPulledBatches()
    }

    // Pull applies no policy either, so a flush hands over the same.
    override fun flush(): List<Batch<R>> = pull()

    override fun acknowledge(batch: Batch<R>): Unit = lock.withLock {
        checkProcessing()

        val size = requireNotNull(pulledBatchSizes[batch.id]) { "Batch is not pulled, [batch: $batch]" }
        val from = resolveOffset(batch.id)
        val records = queue.subList(from, from + size)

        usages.forEach { usage -> usage.refresh(removing = records) }
        records.clear()
        pulledBatchSizes.remove(batch.id)
    }

    override fun toString(): String =
        "InMemoryRecordBuffer[batchSize: $batchSize, usages: $usages, admissionPolicies: $admissionPolicies]"

    private fun checkProcessing() = check(status.isProcessing()) {
        "Record buffer is not processing, [status: $status]"
    }

    private fun markPulled() {
        val unpulled = queue.size - pulledBatchSizes.values.sum()

        (0 until unpulled step batchSize).forEach { offset ->
            pulledBatchSizes[UUID.randomUUID()] = minOf(batchSize, unpulled - offset)
        }
    }

    private fun toPulledBatches(): List<Batch<R>> {
        var from = 0

        return pulledBatchSizes.map { (id, size) ->
            val records = queue.subList(from, from + size).toList()
            from += size

            Batch.of(records, id)
        }
    }

    private fun resolveOffset(batchId: UUID) = pulledBatchSizes
        .entries
        .takeWhile { (id, _) -> id != batchId }
        .sumOf { (_, size) -> size }
}
