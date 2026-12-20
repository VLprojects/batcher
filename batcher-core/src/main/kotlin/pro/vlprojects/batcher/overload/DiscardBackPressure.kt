package pro.vlprojects.batcher.overload

import org.slf4j.LoggerFactory
import org.slf4j.event.Level
import pro.vlprojects.batcher.Record

public class DiscardBackPressure(
    private val level: Level,
) : BackPressure<Record<*>> {

    private val logger = LoggerFactory.getLogger(javaClass)

    override fun deflect(records: Collection<Record<*>>) {
        logger
            .atLevel(level)
            .log { "Records are discarded, [records: ${records.size}]" }
    }
}
