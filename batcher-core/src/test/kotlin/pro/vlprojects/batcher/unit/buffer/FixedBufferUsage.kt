package pro.vlprojects.batcher.unit.buffer

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.usage.BufferUsage

class FixedBufferUsage<V>(
    private val value: V,
) : BufferUsage<Record<*>, V> {

    override fun measure() = value

    override fun estimate(
        adding: Collection<Record<*>>,
        removing: Collection<Record<*>>,
    ) = value

    override fun refresh(
        adding: Collection<Record<*>>,
        removing: Collection<Record<*>>,
    ) {}
}
