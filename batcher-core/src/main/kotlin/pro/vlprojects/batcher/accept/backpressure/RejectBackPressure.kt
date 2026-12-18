package pro.vlprojects.batcher.accept.backpressure

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.limit.BufferLimit

public data object RejectBackPressure : AcceptBackPressure<Record<*>> {
    override fun handle(records: Collection<Record<*>>, limit: BufferLimit<*>): Nothing =
        throw BufferLimitExceededException(limit, records.size)
}
