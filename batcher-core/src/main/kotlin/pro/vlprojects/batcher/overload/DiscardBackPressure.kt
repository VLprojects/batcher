package pro.vlprojects.batcher.overload

import org.slf4j.LoggerFactory
import org.slf4j.event.Level
import pro.vlprojects.batcher.Record

public class DiscardBackPressure(
    private val loggingLevel: Level,
) : BackPressure<Record<*>> {

    private val logger = LoggerFactory.getLogger(javaClass)

    override fun deflect(records: Collection<Record<*>>) {
        logger
            .atLevel(loggingLevel)
            .log { "Records are discarded, [records: ${records.size}]" }
    }
}
