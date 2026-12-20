package pro.vlprojects.batcher

import java.util.UUID

public class Batch<out R : Record<*>> private constructor(
    public val id: UUID,
    // Keeps the given list without a defensive copy: the buffer hands over a list it no longer touches.
    public val records: List<R>,
) {

    public val size: Int
        get() = records.size

    public fun isEmpty(): Boolean = records.isEmpty()

    // Parts keep the id: the logs tie them to this batch, and nothing deduplicates by it.
    public fun chunked(size: Int): List<Batch<R>> = records
        .chunked(size)
        .map { part -> Batch(id, part) }

    override fun equals(other: Any?): Boolean = other is Batch<*> && id == other.id && records == other.records

    override fun hashCode(): Int = id.hashCode()

    // No records: a batch of thousands would flood every log line it ends up in.
    override fun toString(): String = "Batch[id: $id, size: $size]"

    public companion object Factory {

        public fun <R : Record<*>> of(
            records: List<R>,
            id: UUID = UUID.randomUUID(),
        ): Batch<R> = Batch(id, records)

        public fun empty(id: UUID): Batch<Nothing> = Batch(id, emptyList())
    }
}
