package pro.vlprojects.batcher.buffer.usage

import pro.vlprojects.batcher.Record

// The buffer calls add, remove and estimate under its own lock; measure is read from any thread without it.
public interface BufferUsage<in R : Record<*>, out V> {

    public fun add(records: Collection<R>)

    public fun remove(records: Collection<R>)

    public fun measure(): V

    public fun estimate(
        adding: Collection<R> = emptyList(),
        removing: Collection<R> = emptyList(),
    ): V
}
