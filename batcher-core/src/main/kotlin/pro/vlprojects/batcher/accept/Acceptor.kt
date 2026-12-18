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
            handleOverflow(records)
        }
    }

    private fun handleOverflow(records: Collection<R>) {
        val handled = backPressures.any { backPressure -> applyBackPressure(backPressure, records) }

        if (!handled) {
            throw RecordsNotAcceptedException(records.size)
        }
    }

    private fun applyBackPressure(backPressure: AcceptBackPressure<R>, records: Collection<R>) = backPressure
        .runCatching { handle(records) }
        .onFailure { failure ->
            logger
                .atWarn()
                .setCause(failure)
                .log { "Back pressure failed, [backPressure: $backPressure, records: ${records.size}]" }
        }
        .isSuccess
}
