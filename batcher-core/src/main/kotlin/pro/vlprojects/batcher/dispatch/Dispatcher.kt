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
        buffer.flush().forEach(::multicast)
    }

    // A schedule may still call this before open or after close: there is nothing to do then.
    public fun dispatch() {
        lock.withLock {
            if (!status.isDispatching()) {
                return
            }

            if (policies.none(DispatchPolicy::isReady)) {
                return
            }

            buffer.pull().forEach(::multicast)
        }
    }

    private fun multicast(batch: Batch<R>) {
        val handled = listeners.all { listener -> invokeListener(listener, batch) }

        if (handled) {
            buffer.acknowledge(batch)
        }
    }

    private fun invokeListener(listener: BatchDispatchedListener<R>, batch: Batch<R>) = listener
        .runCatching { handle(batch) }
        .onFailure { failure -> logListenerFailure(listener, batch, failure) }
        .isSuccess

    private fun logListenerFailure(listener: BatchDispatchedListener<R>, batch: Batch<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Batch dispatch failed, [listener: $listener, batch: $batch]" }
}
