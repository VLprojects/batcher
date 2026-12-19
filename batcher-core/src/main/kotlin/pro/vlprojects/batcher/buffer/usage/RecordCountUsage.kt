package pro.vlprojects.batcher.buffer.usage

import pro.vlprojects.batcher.Record
import java.util.concurrent.atomic.AtomicInteger

public class RecordCountUsage : BufferUsage<Record<*>, Int> {

    private val count = AtomicInteger()

    override fun measure(): Int = count.get()

    override fun estimate(
        add: Collection<Record<*>>,
        remove: Collection<Record<*>>,
    ): Int = count.get() + add.size - remove.size

    override fun track(
        add: Collection<Record<*>>,
        remove: Collection<Record<*>>,
    ) {
        count.addAndGet(add.size - remove.size)
    }
}
