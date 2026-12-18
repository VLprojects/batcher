package pro.vlprojects.batcher.accept

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure
import pro.vlprojects.batcher.accept.backpressure.RejectBackPressure
import pro.vlprojects.batcher.accept.limiter.BufferLimiter

// Limits are soft: callers on other threads may each pass the check and overshoot by their records.
public class Acceptor<R : Record<*>>(
    private val buffer: RecordBuffer<R>,
    private val limiters: List<BufferLimiter>,
    private val backPressure: AcceptBackPressure<R> = RejectBackPressure,
) {

    public fun open(): Unit = buffer.open()

    public fun close(): Unit = buffer.close()

    public fun accept(record: R): Unit = listOf(record).let(::accept)

    public fun accept(records: Collection<R>) {
        val limiter = resolveExceededLimiter(records.size)

        when (limiter) {
            null -> buffer.add(records)
            else -> backPressure.handle(records, limiter)
        }
    }

    private fun resolveExceededLimiter(recordCount: Int) = limiters
        .firstOrNull { limiter -> limiter.isExceededBy(recordCount) }
}
