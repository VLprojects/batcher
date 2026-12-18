package pro.vlprojects.batcher.accept

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure

// The capacity check and the add are apart: callers on other threads may each overshoot it by their records.
public class Acceptor<R : Record<*>>(
    private val buffer: RecordBuffer<R>,
    private val backPressures: List<AcceptBackPressure<R>>,
) {

    private val logger = LoggerFactory.getLogger(Acceptor::class.java)

    public fun open(): Unit = buffer.open()

    public fun close(): Unit = buffer.close()

    public fun accept(record: R): Unit = listOf(record).let(::accept)

    public fun accept(records: Collection<R>): Unit = when {
        buffer.hasCapacityFor(records) -> buffer.add(records)
        else -> applyBackPressure(records)
    }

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
