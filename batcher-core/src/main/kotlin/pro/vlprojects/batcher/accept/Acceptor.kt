package pro.vlprojects.batcher.accept

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Lifecycle
import pro.vlprojects.batcher.Lifecycle.Status
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure
import pro.vlprojects.batcher.buffer.RecordBuffer
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

public class Acceptor<R : Record<*>>(
    private val buffer: RecordBuffer<R>,
    private val backPressures: List<AcceptBackPressure<R>>,
) : Lifecycle {

    private val logger = LoggerFactory.getLogger(Acceptor::class.java)

    // Accepts hold the read lock: stop waits for those in progress, so no record reaches the buffer after it.
    private val lock = ReentrantReadWriteLock()

    private var status = Status.PENDING

    override fun start(): Unit = lock.write { status = status.transit(to = Status.PROCESSING) }

    override fun stop(): Unit = lock.write { status = status.transit(to = Status.STOPPED) }

    public fun accept(record: R): Unit = listOf(record).let(::accept)

    public fun accept(records: Collection<R>): Unit = lock.read {
        check(status.isProcessing()) {
            "Acceptor is not accepting records, [status: $status, records: ${records.size}]"
        }

        val offered = buffer.offer(records)

        if (!offered) {
            pushBack(records)
        }
    }

    private fun pushBack(records: Collection<R>) {
        val applied = backPressures.any { backPressure -> applyBackPressure(backPressure, records) }

        if (!applied) {
            throw AcceptanceFailedException(records.size)
        }
    }

    private fun applyBackPressure(backPressure: AcceptBackPressure<R>, records: Collection<R>) = backPressure
        .runCatching { handle(records) }
        .onFailure { failure -> logFailure(backPressure, records, failure) }
        .isSuccess

    private fun logFailure(backPressure: AcceptBackPressure<R>, records: Collection<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Back pressure failed, [backPressure: $backPressure, records: ${records.size}]" }
}
