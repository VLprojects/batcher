package pro.vlprojects.batcher.accept

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Lifecycle
import pro.vlprojects.batcher.Lifecycle.Status
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.Buffer
import pro.vlprojects.batcher.overload.BackPressure
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

public class Acceptor<R : Record<*>>(
    private val buffer: Buffer<R>,
    private val backPressures: List<BackPressure<R>>,
) : Lifecycle {

    private val logger = LoggerFactory.getLogger(javaClass)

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
            deflect(records)
        }
    }

    private fun deflect(records: Collection<R>) {
        val deflected = backPressures.any { backPressure -> deflect(backPressure, records) }

        if (!deflected) {
            throw AcceptanceFailedException(records.size)
        }
    }

    private fun deflect(backPressure: BackPressure<R>, records: Collection<R>) = backPressure
        .runCatching { deflect(records) }
        .onFailure { failure -> logFailure(backPressure, records, failure) }
        .isSuccess

    private fun logFailure(backPressure: BackPressure<R>, records: Collection<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Back pressure failed, [backPressure: ${backPressure::class.simpleName}, records: ${records.size}]" }
}
