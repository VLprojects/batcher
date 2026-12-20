package pro.vlprojects.batcher.buffer

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Lifecycle.Status.*
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.admission.AdmissionPolicy
import pro.vlprojects.batcher.buffer.usage.BufferUsage
import java.time.Duration
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

public class InMemoryBuffer<R : Record<*>>(
    public val batchSize: Int,
    private val usages: List<BufferUsage<R, *>>,
    private val policies: List<AdmissionPolicy<R>>,
) : Buffer<R> {

    private val logger = LoggerFactory.getLogger(javaClass)

    private val lock = ReentrantLock()

    // Offers wait on it until an acknowledge frees the capacity or a stop ends the wait.
    private val notFull = lock.newCondition()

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
        notFull.signalAll()

        if (queue.isNotEmpty()) {
            logger.atWarn().log {
                "Buffer stopped and lost the records not acknowledged, [records: ${queue.size}]"
            }
        }
    }

    override fun offer(records: Collection<R>, timeout: Duration): Boolean = lock.withLock {
        checkBufferIsProcessing()

        var remaining = timeout.toNanos()

        while (isNotAdmitted(records)) {
            if (remaining <= 0) {
                return false
            }

            remaining = notFull.awaitNanos(remaining)
            checkBufferIsProcessing()
        }

        queue.addAll(records)
        usages.forEach { usage -> usage.track(add = records) }

        true
    }

    override fun pull(partial: Boolean): List<Batch<R>> = lock.withLock {
        checkBufferIsProcessing()

        when {
            queue.size >= batchSize -> queue.toBatches(partial = false)
            partial -> queue.toBatches(partial = true)
            else -> emptyList()
        }
    }

    override fun flush(): List<Batch<R>> = lock.withLock {
        checkBufferIsProcessing()

        queue.toBatches(partial = true)
    }

    override fun acknowledge(batch: Batch<R>): Unit = lock.withLock {
        checkBufferIsProcessing()

        val records = resolveRecords(batch)

        usages.forEach { usage -> usage.track(remove = records) }
        records.clear()
        notFull.signalAll()
    }

    private fun isNotAdmitted(records: Collection<R>) = policies
        .all { policy -> policy.admits(records) }
        .not()

    private fun checkBufferIsProcessing() = check(status.isProcessing()) {
        "Buffer is not processing, [status: $status]"
    }

    private fun List<R>.toBatches(partial: Boolean) = this
        .windowed(size = batchSize, step = batchSize, partialWindows = partial)
        .map(Batch.Factory::of)

    // Records of a batch lie together, at the head unless an earlier batch failed: found by identity, not equality.
    private fun resolveRecords(batch: Batch<R>): MutableList<R> {
        val from = queue.indexOfFirst { record -> record === batch.records.first() }

        require(from >= 0) { "Batch is not in the buffer, [batch: $batch]" }

        return queue.subList(from, from + batch.size)
    }
}
