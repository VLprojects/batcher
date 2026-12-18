package pro.vlprojects.batcher.accept.backpressure

import pro.vlprojects.batcher.Record

public data object RejectBackPressure : AcceptBackPressure<Record<*>> {

    override fun isApplicable(records: Collection<Record<*>>): Boolean = true

    override fun handle(records: Collection<Record<*>>): Nothing = throw BufferLimitExceededException(records.size)
}
