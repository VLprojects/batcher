package pro.vlprojects.batcher.dispatch

import org.slf4j.LoggerFactory
import org.slf4j.event.Level
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Lifecycle
import pro.vlprojects.batcher.Lifecycle.Status
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.Buffer
import pro.vlprojects.batcher.buffer.eviction.EvictionPolicy
import java.util.concurrent.locks.ReentrantLock
import kotlin.concurrent.withLock

public class Dispatcher<R : Record<*>>(
    private val buffer: Buffer<R>,
    private val policies: List<EvictionPolicy>,
    private val handlers: List<BatchHandler<R>>,
    private val loggingLevel: Level,
    // Null when the caller schedules the dispatch itself.
    private val scheduler: DispatchScheduler?,
) : Lifecycle {

    private val logger = LoggerFactory.getLogger(javaClass)

    // One dispatch at a time: a scheduled one must not race the flush in stop for the same records.
    private val lock = ReentrantLock()

    private var status = Status.PENDING

    // Handlers start before the first dispatch and stop after the flush has handed them what was left.
    override fun start() {
        handlers.forEach(Lifecycle::start)
        lock.withLock { status = status.transit(to = Status.PROCESSING) }
        scheduler?.start(::dispatch)
    }

    // The scheduler stops outside the lock: it waits for the dispatch in progress, which holds the lock.
    override fun stop() {
        scheduler?.stop()
        lock.withLock {
            status = status.transit(to = Status.STOPPED)
            buffer.flush().forEach(::broadcast)
        }
        handlers.forEach(Lifecycle::stop)
    }

    // A schedule may still call this before start or after stop: there is nothing to do then.
    public fun dispatch(): Unit = lock.withLock {
        if (status.isNotProcessing()) {
            return
        }

        // Lazy on purpose: each policy is asked only after the batches of the one before it are dispatched.
        policies
            .asSequence()
            .filter(EvictionPolicy::isEvictionRequired)
            .flatMap { policy -> policy.evict(buffer) }
            .forEach(::broadcast)
    }

    private fun broadcast(batch: Batch<R>) {
        val handled = handlers.all { handler -> deliver(handler, batch) }

        if (handled) {
            buffer.acknowledge(batch)
        }
    }

    private fun deliver(handler: BatchHandler<R>, batch: Batch<R>) = handler
        .runCatching { handle(batch) }
        .onSuccess { unhandled -> logUnhandled(handler, batch, unhandled) }
        .onFailure { failure -> logFailure(handler, batch, failure) }
        .map(Batch<R>::isEmpty)
        .getOrDefault(false)

    private fun logUnhandled(handler: BatchHandler<R>, batch: Batch<R>, unhandled: Batch<R>) {
        if (unhandled.isEmpty()) {
            return
        }

        logger
            .atLevel(loggingLevel)
            .log { "Batch is not handled completely, [handler: $handler, batch: $batch, unhandled: ${unhandled.size}]" }
    }

    private fun logFailure(handler: BatchHandler<R>, batch: Batch<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Batch dispatch failed, [handler: $handler, batch: $batch]" }
}
