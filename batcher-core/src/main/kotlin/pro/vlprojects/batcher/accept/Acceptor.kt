package pro.vlprojects.batcher.accept

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure
import pro.vlprojects.batcher.accept.limiter.BufferLimiter

// Limits are soft: callers on other threads may each pass the check and overshoot by their records.
public class Acceptor<R : Record<*>>(
    private val buffer: RecordBuffer<R>,
    private val limiters: List<BufferLimiter<R>>,
    private val backPressures: List<AcceptBackPressure<R>>,
) {

    init {
        require(backPressures.isNotEmpty()) { "Acceptor needs at least one back pressure" }
    }

    public fun open(): Unit = buffer.open()

    public fun close(): Unit = buffer.close()

    public fun accept(record: R): Unit = listOf(record).let(::accept)

    public fun accept(records: Collection<R>): Unit = when {
        hasBufferCapacityFor(records) -> buffer.add(records)
        else -> applyBackPressure(records)
    }

    private fun hasBufferCapacityFor(records: Collection<R>) = limiters.all { limiter ->
        limiter.hasCapacityFor(records)
    }

    private fun applyBackPressure(records: Collection<R>) = backPressures
        .firstOrNull { backPressure -> backPressure.isApplicable(records) }
        .let { backPressure ->
            checkNotNull(backPressure) { "No back pressure is applicable, [records: ${records.size}]" }
        }
        .handle(records)
}
