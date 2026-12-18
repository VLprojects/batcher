package pro.vlprojects.batcher.dispatch

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.LifecycleStatus
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.RecordBuffer
import pro.vlprojects.batcher.dispatch.policy.DispatchPolicy
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

public class Dispatcher<R : Record<*>>(
    private val buffer: RecordBuffer<R>,
    private val policies: List<DispatchPolicy>,
    private val listeners: List<BatchListener<R>>,
) {

    private val logger = LoggerFactory.getLogger(Dispatcher::class.java)

    // One dispatch at a time: a scheduled one must not race the flush in stop for the same records.
    private val lock = ReentrantLock()

    private var status = LifecycleStatus.PENDING

    public fun start(): Unit = lock.withLock { status = status.transit(to = LifecycleStatus.PROCESSING) }

    public fun stop(): Unit = lock.withLock {
        status = status.transit(to = LifecycleStatus.STOPPED)
        buffer.flush().forEach(::broadcast)
    }

    // A schedule may still call this before start or after stop: there is nothing to do then.
    public fun dispatch(): Unit = lock.withLock {
        if (status.isNotProcessing()) {
            return
        }

        if (policies.none(DispatchPolicy::isReady)) {
            return
        }

        buffer.pull().forEach(::broadcast)
    }

    private fun broadcast(batch: Batch<R>) {
        val handled = listeners.all { listener -> deliver(listener, batch) }

        if (handled) {
            buffer.acknowledge(batch)
        }
    }

    private fun deliver(listener: BatchListener<R>, batch: Batch<R>) = listener
        .runCatching { handle(batch) }
        .onFailure { failure -> logFailure(listener, batch, failure) }
        .isSuccess

    private fun logFailure(listener: BatchListener<R>, batch: Batch<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Batch dispatch failed, [listener: $listener, batch: $batch]" }
}
