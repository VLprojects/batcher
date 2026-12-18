package pro.vlprojects.batcher.accept.backpressure

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.limiter.BufferLimiter

public data object RejectBackPressure : AcceptBackPressure<Record<*>> {
    override fun handle(records: Collection<Record<*>>, limiter: BufferLimiter<*>): Nothing =
        throw BufferLimitExceededException(limiter, records.size)
}
