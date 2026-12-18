package pro.vlprojects.batcher.buffer

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.LifecycleStatus
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.limiter.BufferLimiter
import pro.vlprojects.batcher.buffer.usage.RecordCountUsage
import pro.vlprojects.batcher.buffer.usage.RecordWaitUsage
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.UUID
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

public class InMemoryRecordBuffer<R : Record<*>>(
    public val batchSize: Int,
    private val limiters: List<BufferLimiter<R, InMemoryRecordBuffer<R>>>,
    private val clock: Clock = Clock.systemUTC(),
) : RecordBuffer<R>,
    RecordCountUsage,
    RecordWaitUsage {

    private val logger = LoggerFactory.getLogger(InMemoryRecordBuffer::class.java)

    private val lock = ReentrantLock()

    private var status = LifecycleStatus.PENDING

    private val queue = ArrayDeque<R>()

    // In the order pulled, so the first one holds the oldest record.
    private val inFlightBatches = LinkedHashMap<UUID, Batch<R>>()

    // Written under the lock and read without it: policies and scrapes must not wait for an offer.
    @Volatile
    private var recordCount = 0

    @Volatile
    private var oldestAcceptedAt: Instant? = null

    init {
        require(batchSize > 0) { "Batch size must be positive, [batchSize: $batchSize]" }
    }

    override fun start(): Unit = lock.withLock { status = status.transit(to = LifecycleStatus.PROCESSING) }

    override fun stop(): Unit = lock.withLock {
        status = status.transit(to = LifecycleStatus.STOPPED)

        if (recordCount > 0) {
            logger.atWarn().log { "Record buffer stopped with records left, [records: $recordCount]" }
        }
    }

    override fun offer(records: Collection<R>): Boolean = lock.withLock {
        checkProcessing()

        val admitted = limiters.all { limiter -> limiter.admits(this, records) }

        if (admitted) {
            queue.addAll(records)
            recordCount += records.size
            refreshOldestAcceptedAt()
        }

        admitted
    }

    // Batches pulled before and not acknowledged come again first, with the same id.
    override fun pull(): List<Batch<R>> = lock.withLock {
        checkProcessing()

        queue
            .chunked(batchSize)
            .map(Batch.Factory::of)
            .forEach { batch -> inFlightBatches[batch.id] = batch }
        queue.clear()

        inFlightBatches.values.toList()
    }

    // Pull applies no policy either, so a flush hands over the same.
    override fun flush(): List<Batch<R>> = pull()

    override fun acknowledge(batch: Batch<R>): Unit = lock.withLock {
        checkProcessing()

        requireNotNull(inFlightBatches.remove(batch.id)) { "Batch is not in flight, [batch: $batch]" }
        recordCount -= batch.size
        refreshOldestAcceptedAt()
    }

    override fun countRecords(): Int = recordCount

    override fun measureMaxRecordWait(): Duration = oldestAcceptedAt
        ?.let { acceptedAt -> Duration.between(acceptedAt, clock.instant()) }
        ?: Duration.ZERO

    override fun toString(): String = "InMemoryRecordBuffer[batchSize: $batchSize, limiters: $limiters]"

    private fun checkProcessing() = check(status.isProcessing()) {
        "Record buffer is not processing, [status: $status]"
    }

    // Records arrive in the order accepted, so the oldest is the first in flight or else the first queued.
    private fun refreshOldestAcceptedAt() {
        oldestAcceptedAt = inFlightBatches.values
            .firstOrNull()
            ?.records
            ?.first()
            ?.acceptedAt
            ?: queue.firstOrNull()?.acceptedAt
    }
}
