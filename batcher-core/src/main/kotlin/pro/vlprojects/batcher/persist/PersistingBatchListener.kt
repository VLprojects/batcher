package pro.vlprojects.batcher.persist

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.LifecycleStatus
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchListener
import pro.vlprojects.batcher.fallback.RecordFallback
import java.util.concurrent.ArrayBlockingQueue
import java.util.concurrent.ThreadFactory
import java.util.concurrent.ThreadPoolExecutor
import java.util.concurrent.TimeUnit
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

public class PersistingBatchListener<R : Record<*>>(
    private val persister: BatchPersister<R>,
    private val fallback: RecordFallback<R>,
    private val queueCapacity: Int,
    threadFactory: ThreadFactory,
) : BatchListener<R> {

    private val logger = LoggerFactory.getLogger(PersistingBatchListener::class.java)

    // Before the queue: it would throw on a capacity below one with no message of its own.
    init {
        require(queueCapacity > 0) { "Queue capacity must be positive, [queueCapacity: $queueCapacity]" }
    }

    // A full queue rejects the batch: the dispatcher leaves it in the buffer and dispatches it again later.
    private val executor = ThreadPoolExecutor(
        1,
        1,
        0,
        TimeUnit.NANOSECONDS,
        ArrayBlockingQueue(queueCapacity),
        threadFactory,
        ThreadPoolExecutor.AbortPolicy(),
    )

    // Start and stop come from the lifecycle thread, handle from the dispatcher.
    private val lock = ReentrantLock()

    private var status = LifecycleStatus.PENDING

    override fun start(): Unit = lock.withLock {
        status = status.transit(to = LifecycleStatus.PROCESSING)
    }

    override fun handle(batch: Batch<R>): Unit = lock.withLock {
        check(status.isProcessing()) { "Persisting listener is not processing, [status: $status, batch: $batch]" }
        executor.execute { persist(batch) }
    }

    // Waits until the queued batches are persisted or handed to the fallback; the persisting never takes this lock.
    override fun stop(): Unit = lock.withLock {
        status = status.transit(to = LifecycleStatus.STOPPED)
        executor.close()
    }

    override fun toString(): String =
        "PersistingBatchListener[persister: $persister, fallback: $fallback, queueCapacity: $queueCapacity]"

    private fun persist(batch: Batch<R>) {
        val failure = persister
            .runCatching { persist(batch) }
            .exceptionOrNull()
            ?: return

        when (failure) {
            is InterruptedException -> handleInterruption(batch.records, failure)
            else -> persistOneByOne(batch, failure)
        }
    }

    // A single statement fails for one bad record, and the persister does not say which: each record gets its own try.
    private fun persistOneByOne(batch: Batch<R>, failure: Throwable) {
        logger
            .atWarn()
            .setCause(failure)
            .log { "Batch is not persisted, persisting it record by record, [batch: $batch]" }

        batch.records.forEachIndexed { index, record ->
            val recordFailure = persistRecord(record) ?: return@forEachIndexed

            when (recordFailure) {
                is InterruptedException -> return handleInterruption(batch.records.drop(index), recordFailure)
                else -> fallBack(listOf(record), recordFailure)
            }
        }
    }

    private fun persistRecord(record: R) = record
        .let(::listOf)
        .let(Batch.Factory::of)
        .let { batch -> persister.runCatching { persist(batch) } }
        .exceptionOrNull()

    // The catch cleared the flag: whoever interrupted the thread must still see it.
    private fun handleInterruption(records: List<R>, failure: InterruptedException) {
        Thread.currentThread().interrupt()
        fallBack(records, failure)
    }

    private fun fallBack(records: List<R>, failure: Throwable) {
        fallback
            .runCatching { handle(records) }
            .onSuccess { logHandedToFallback(records, failure) }
            .onFailure { fallbackFailure -> logLost(records, failure, fallbackFailure) }
    }

    private fun logHandedToFallback(records: List<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Records are not persisted and are handed to the fallback, [size: ${records.size}]" }

    private fun logLost(records: List<R>, failure: Throwable, fallbackFailure: Throwable) {
        fallbackFailure.addSuppressed(failure)

        logger
            .atError()
            .setCause(fallbackFailure)
            .log { "Records are lost, the fallback did not take them, [size: ${records.size}]" }
    }
}
