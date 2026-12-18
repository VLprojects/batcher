package pro.vlprojects.batcher.accept

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure

public class Acceptor<R : Record<*>>(
    private val buffer: RecordBuffer<R>,
    private val backPressures: List<AcceptBackPressure<R>>,
) {

    private val logger = LoggerFactory.getLogger(Acceptor::class.java)

    public fun open() {
        buffer.open()
    }

    public fun close() {
        buffer.close()
    }

    public fun accept(record: R) {
        listOf(record).let(::accept)
    }

    public fun accept(records: Collection<R>) {
        val offered = buffer.offer(records)

        if (!offered) {
            applyBackPressure(records)
        }
    }

    private fun applyBackPressure(records: Collection<R>) {
        val handled = backPressures.any { backPressure -> tryHandle(backPressure, records) }

        if (!handled) {
            throw RecordsNotAcceptedException(records.size)
        }
    }

    private fun tryHandle(backPressure: AcceptBackPressure<R>, records: Collection<R>) = try {
        backPressure.handle(records)
        true
    } catch (failure: Exception) {
        logger.warn("Back pressure failed, [backPressure: {}, records: {}]", backPressure, records.size, failure)
        false
    }
}
