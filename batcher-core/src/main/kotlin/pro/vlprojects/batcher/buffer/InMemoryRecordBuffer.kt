package pro.vlprojects.batcher.buffer

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.LifecycleStatus
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.limiter.BufferLimiter
import pro.vlprojects.batcher.buffer.usage.RecordCountUsage
import pro.vlprojects.batcher.buffer.usage.RecordWaitUsage
import java.time.Duration
import java.time.Instant
import java.time.InstantSource
import java.util.UUID
import java.util.concurrent.atomic.AtomicInteger
import java.util.concurrent.atomic.AtomicReference
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

public class InMemoryRecordBuffer<R : Record<*>>(
    public val batchSize: Int,
    private val limiters: List<BufferLimiter<R, RecordCountUsage>>,
    private val instantSource: InstantSource = InstantSource.system(),
) : RecordBuffer<R>,
    RecordCountUsage,
    RecordWaitUsage {

    private val logger = LoggerFactory.getLogger(InMemoryRecordBuffer::class.java)

    private val lock = ReentrantLock()

    private var status = LifecycleStatus.PENDING

    // Records in the order offered: the pulled ones stay at the head until acknowledged.
    private val queue = ArrayDeque<R>()

    // The size of every batch pulled and not acknowledged, in the order pulled.
    private val pulledBatchSizes = LinkedHashMap<UUID, Int>()

    // Written under the lock and read without it: policies and scrapes must not wait for an offer.
    private val recordCount = AtomicInteger()

    private val oldestAcceptedAt = AtomicReference<Instant?>()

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

        val admitted = limiters.all { limiter -> limiter.admits(this, records) }

        if (admitted) {
            queue.addAll(records)
            refreshUsage()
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

        queue.subList(from, from + size).clear()
        pulledBatchSizes.remove(batch.id)
        refreshUsage()
    }

    override fun countRecords(): Int = recordCount.get()

    override fun measureMaxRecordWait(): Duration = oldestAcceptedAt
        .get()
        ?.let { acceptedAt -> Duration.between(acceptedAt, instantSource.instant()) }
        ?: Duration.ZERO

    override fun toString(): String = "InMemoryRecordBuffer[batchSize: $batchSize, limiters: $limiters]"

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

    private fun refreshUsage() {
        recordCount.set(queue.size)
        oldestAcceptedAt.set(queue.firstOrNull()?.acceptedAt)
    }
}
