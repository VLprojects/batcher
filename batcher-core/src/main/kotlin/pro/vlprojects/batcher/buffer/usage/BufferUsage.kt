package pro.vlprojects.batcher.buffer.usage

import pro.vlprojects.batcher.Record

// The buffer calls track and estimate under its own lock; measure is read from any thread without it.
public interface BufferUsage<in R : Record<*>, out V> {

    public fun measure(): V

    public fun estimate(
        add: Collection<R> = emptyList(),
        remove: Collection<R> = emptyList(),
    ): V

    public fun track(
        add: Collection<R> = emptyList(),
        remove: Collection<R> = emptyList(),
    )
}
