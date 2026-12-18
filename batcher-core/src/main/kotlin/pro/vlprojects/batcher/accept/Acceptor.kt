package pro.vlprojects.batcher.accept

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure
import pro.vlprojects.batcher.accept.backpressure.RejectBackPressure
import pro.vlprojects.batcher.accept.limit.BufferLimit
import pro.vlprojects.batcher.accept.usage.BufferUsage
import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.util.concurrent.atomic.AtomicReference

// Limits are soft: callers on other threads may each pass the check and overshoot by a record.
public class Acceptor<R : Record<*>, U : BufferUsage>(
    private val buffer: RecordBuffer<R>,
    private val usage: U,
    private val limits: List<BufferLimit<U>>,
    private val backPressure: AcceptBackPressure<R> = RejectBackPressure,
    private val pauseDuration: Duration = Duration.ZERO,
    private val clock: Clock = Clock.systemUTC(),
) {

    private val pause = AtomicReference<AcceptPause?>()

    init {
        require(!pauseDuration.isNegative) { "Pause duration must not be negative, [pauseDuration: $pauseDuration]" }
    }

    public fun open(): Unit = buffer.open()

    public fun close(): Unit = buffer.close()

    public fun accept(record: R): Unit = listOf(record).let(::accept)

    public fun accept(records: Collection<R>) {
        records.forEachIndexed { index, record ->
            val limit = resolveExceededLimit()

            if (limit != null) {
                backPressure.handle(records.drop(index), limit)

                return
            }

            buffer.add(record)
        }
    }

    private fun resolveExceededLimit(): BufferLimit<*>? = resolvePausingLimit()
        ?: limits
            .firstOrNull { limit -> limit.isExceeded(usage) }
            ?.also(::startPause)

    private fun resolvePausingLimit(): BufferLimit<*>? = pause
        .get()
        ?.takeIf { current -> clock.instant().isBefore(current.until) }
        ?.limit

    private fun startPause(limit: BufferLimit<U>) {
        if (pauseDuration.isPositive) {
            pause.set(AcceptPause(limit, clock.instant().plus(pauseDuration)))
        }
    }
}

private class AcceptPause(
    val limit: BufferLimit<*>,
    val until: Instant,
)
