package pro.vlprojects.batcher.accept.backpressure

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Record

public data object DiscardBackPressure : AcceptBackPressure<Record<*>> {

    private val logger = LoggerFactory.getLogger(DiscardBackPressure::class.java)

    override fun handle(records: Collection<Record<*>>) {
        logger.atWarn().log { "Records are discarded, [records: ${records.size}]" }
    }
}
