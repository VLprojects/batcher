package pro.vlprojects.batcher.buffer.usage

import pro.vlprojects.batcher.Record

// The buffer calls refresh and estimate under its own lock; measure is read from any thread without it.
public interface BufferUsage<in R : Record<*>, out V> {

    public fun measure(): V

    public fun estimate(
        adding: Collection<R> = emptyList(),
        removing: Collection<R> = emptyList(),
    ): V

    public fun refresh(
        adding: Collection<R> = emptyList(),
        removing: Collection<R> = emptyList(),
    )
}
