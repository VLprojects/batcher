package pro.vlprojects.batcher.accept.backpressure

import org.slf4j.LoggerFactory
import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.limiter.BufferLimiter

public data object DiscardBackPressure : AcceptBackPressure<Record<*>> {

    private val logger = LoggerFactory.getLogger(DiscardBackPressure::class.java)

    override fun handle(records: Collection<Record<*>>, limiter: BufferLimiter<*>) {
        logger.warn(
            "Buffer limit is exceeded, records are discarded, [limiter: {}, records: {}]",
            limiter.name,
            records.size,
        )
    }
}
