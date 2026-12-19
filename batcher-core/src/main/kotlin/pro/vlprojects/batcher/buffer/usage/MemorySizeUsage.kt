package pro.vlprojects.batcher.buffer.usage

import pro.vlprojects.batcher.Record
import java.util.concurrent.atomic.AtomicLong

public class MemorySizeUsage<in R : Record<*>>(
    private val sizeOf: (R) -> Long,
) : BufferUsage<R, Long> {

    private val size = AtomicLong()

    override fun measure(): Long = size.get()

    override fun estimate(add: Collection<R>, remove: Collection<R>): Long =
        size.get() + add.sumOf(sizeOf) - remove.sumOf(sizeOf)

    override fun track(add: Collection<R>, remove: Collection<R>) {
        size.addAndGet(add.sumOf(sizeOf) - remove.sumOf(sizeOf))
    }
}
