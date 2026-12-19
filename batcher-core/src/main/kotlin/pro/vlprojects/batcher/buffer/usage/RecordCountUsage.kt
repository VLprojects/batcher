package pro.vlprojects.batcher.buffer.usage

import pro.vlprojects.batcher.Record
import java.util.concurrent.atomic.AtomicInteger

public class RecordCountUsage : BufferUsage<Record<*>, Int> {

    private val count = AtomicInteger()

    override fun add(records: Collection<Record<*>>) {
        count.addAndGet(records.size)
    }

    override fun remove(records: Collection<Record<*>>) {
        count.addAndGet(-records.size)
    }

    override fun measure(): Int = count.get()

    override fun estimate(
        adding: Collection<Record<*>>,
        removing: Collection<Record<*>>,
    ): Int = count.get() + adding.size - removing.size

    override fun toString(): String = "RecordCountUsage[records: ${count.get()}]"
}
