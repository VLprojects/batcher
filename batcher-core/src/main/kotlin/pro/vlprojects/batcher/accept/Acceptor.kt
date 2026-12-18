package pro.vlprojects.batcher.accept

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure

public class Acceptor<R : Record<*>>(
    private val buffer: RecordBuffer<R>,
    private val backPressures: List<AcceptBackPressure<R>>,
) {

    private val logger = LoggerFactory.getLogger(Acceptor::class.java)

    public fun open(): Unit = buffer.open()

    public fun close(): Unit = buffer.close()

    public fun accept(record: R): Unit = listOf(record).let(::accept)

    public fun accept(records: Collection<R>) {
        if (!buffer.offer(records)) {
            applyBackPressure(records)
        }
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
