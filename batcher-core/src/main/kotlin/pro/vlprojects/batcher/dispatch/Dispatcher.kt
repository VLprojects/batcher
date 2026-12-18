package pro.vlprojects.batcher.dispatch

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.RecordBuffer
import pro.vlprojects.batcher.dispatch.policy.DispatchPolicy
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

public class Dispatcher<R : Record<*>>(
    private val buffer: RecordBuffer<R>,
    private val policies: List<DispatchPolicy>,
    private val listeners: List<BatchDispatchedListener<R>>,
) {

    private val logger = LoggerFactory.getLogger(Dispatcher::class.java)

    // One dispatch at a time: a scheduled one must not race the flush in close for the same records.
    private val lock = ReentrantLock()

    private var status = DispatcherStatus.PENDING

    public fun open(): Unit = lock.withLock { status = status.transit(to = DispatcherStatus.DISPATCHING) }

    public fun close(): Unit = lock.withLock {
        status = status.transit(to = DispatcherStatus.CLOSED)
        buffer.flush().forEach(::dispatchBatch)
    }

    // A schedule may still call this before open or after close: there is nothing to do then.
    public fun dispatch(): Unit = lock.withLock {
        val ready = status.isDispatching() && policies.any(DispatchPolicy::isReady)

        if (ready) {
            buffer.pull().forEach(::dispatchBatch)
        }
    }

    private fun dispatchBatch(batch: Batch<R>) {
        val delivered = listeners.all { listener -> deliver(listener, batch) }

        if (delivered) {
            buffer.acknowledge(batch)
        }
    }

    private fun deliver(listener: BatchDispatchedListener<R>, batch: Batch<R>) = listener
        .runCatching { handle(batch) }
        .onFailure { failure -> logDeliveryFailure(listener, batch, failure) }
        .isSuccess

    private fun logDeliveryFailure(listener: BatchDispatchedListener<R>, batch: Batch<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Batch dispatch failed, [listener: $listener, batch: $batch]" }
}
