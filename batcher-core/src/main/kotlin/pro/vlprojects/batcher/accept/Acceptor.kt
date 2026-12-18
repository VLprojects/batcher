package pro.vlprojects.batcher.accept

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure
import pro.vlprojects.batcher.accept.backpressure.RejectBackPressure
import pro.vlprojects.batcher.accept.limit.BufferLimit
import pro.vlprojects.batcher.accept.usage.BufferUsage

// Limits are soft: callers on other threads may each pass the check and overshoot by a record.
public class Acceptor<R : Record<*>, U : BufferUsage>(
    private val buffer: RecordBuffer<R>,
    private val usage: U,
    private val limits: List<BufferLimit<U>>,
    private val backPressure: AcceptBackPressure<R> = RejectBackPressure,
) {

    public fun open(): Unit = buffer.open()

    public fun close(): Unit = buffer.close()

    public fun accept(record: R): Unit = listOf(record).let(::accept)

    public fun accept(records: Collection<R>) {
        records.forEachIndexed { index, record ->
            val limit = resolveExceededLimit()

            if (limit != null) {
                backPressure.handle(records.drop(index), limit)

                return
            }

            buffer.add(record)
        }
    }

    private fun resolveExceededLimit() = limits.firstOrNull { limit -> limit.isExceeded(usage) }
}
