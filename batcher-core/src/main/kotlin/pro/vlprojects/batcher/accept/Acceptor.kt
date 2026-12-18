package pro.vlprojects.batcher.accept

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure
import pro.vlprojects.batcher.accept.limiter.BufferLimiter

// Limits are soft: callers on other threads may each pass the check and overshoot by their records.
public class Acceptor<R : Record<*>>(
    private val buffer: RecordBuffer<R>,
    private val limiters: List<BufferLimiter<R>>,
    private val backPressures: List<AcceptBackPressure<R>>,
) {

    private val logger = LoggerFactory.getLogger(Acceptor::class.java)

    public fun open(): Unit = buffer.open()

    public fun close(): Unit = buffer.close()

    public fun accept(record: R): Unit = listOf(record).let(::accept)

    public fun accept(records: Collection<R>): Unit = when {
        isAcceptable(records) -> buffer.add(records)
        else -> applyBackPressure(records)
    }

    private fun isAcceptable(records: Collection<R>) = limiters.all { limiter -> limiter.hasCapacityFor(records) }

    private fun applyBackPressure(records: Collection<R>) {
        for (backPressure in backPressures) {
            try {
                backPressure.handle(records)

                return
            } catch (failure: Exception) {
                logger.warn(
                    "Back pressure failed, [backPressure: {}, records: {}]",
                    backPressure,
                    records.size,
                    failure,
                )
            }
        }

        throw RecordsNotAcceptedException(records.size)
    }
}
