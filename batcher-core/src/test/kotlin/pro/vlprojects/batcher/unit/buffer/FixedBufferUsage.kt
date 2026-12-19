package pro.vlprojects.batcher.unit.buffer

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.usage.BufferUsage

class FixedBufferUsage<V>(
    private val value: V,
) : BufferUsage<Record<*>, V> {

    override fun add(records: Collection<Record<*>>) {}

    override fun remove(records: Collection<Record<*>>) {}

    override fun measure() = value

    override fun estimate(
        adding: Collection<Record<*>>,
        removing: Collection<Record<*>>,
    ) = value
}
