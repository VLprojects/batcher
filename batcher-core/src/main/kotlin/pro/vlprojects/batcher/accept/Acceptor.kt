package pro.vlprojects.batcher.accept

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Lifecycle
import pro.vlprojects.batcher.Lifecycle.Status
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.Buffer
import pro.vlprojects.batcher.overload.BackPressure
import java.time.Duration
import java.util.concurrent.locks.ReentrantReadWriteLock
import kotlin.concurrent.read
import kotlin.concurrent.write

public class Acceptor<R : Record<*>>(
    private val buffer: Buffer<R>,
    // The caller's thread waits this long for capacity before the back pressure: a message broker keeps the rest.
    private val offerTimeout: Duration,
    private val policies: List<BackPressure<R>>,
) : Lifecycle {

    private val logger = LoggerFactory.getLogger(javaClass)

    // Accepts hold the read lock: stop waits for those in progress, an offer timeout at most, so no record reaches the buffer after it.
    private val lock = ReentrantReadWriteLock()

    private var status = Status.PENDING

    init {
        require(offerTimeout >= Duration.ZERO) { "Offer timeout must not be negative, [offerTimeout: $offerTimeout]" }
    }

    override fun start(): Unit = lock.write { status = status.transit(to = Status.PROCESSING) }

    override fun stop(): Unit = lock.write { status = status.transit(to = Status.STOPPED) }

    public fun accept(record: R): Unit = listOf(record).let(::accept)

    public fun accept(records: Collection<R>): Unit = lock.read {
        check(status.isProcessing()) {
            "Acceptor is not accepting records, [status: $status, records: ${records.size}]"
        }

        val offered = buffer.offer(records, offerTimeout)

        if (!offered) {
            deflectOverflow(records)
        }
    }

    private fun deflectOverflow(records: Collection<R>) {
        val deflected = policies.any { policy -> isDeflectedBy(policy, records) }

        if (!deflected) {
            throw AcceptanceFailedException(records.size)
        }
    }

    private fun isDeflectedBy(policy: BackPressure<R>, records: Collection<R>) = policy
        .runCatching { deflect(records) }
        .onFailure { failure -> logFailure(policy, records, failure) }
        .isSuccess

    private fun logFailure(policy: BackPressure<R>, records: Collection<R>, failure: Throwable) = logger
        .atWarn()
        .setCause(failure)
        .log { "Back pressure failed, [policy: ${policy::class.simpleName}, records: ${records.size}]" }
}
