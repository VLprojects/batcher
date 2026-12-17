package pro.vlprojects.batcher

import java.util.UUID

public class Batch<out R : Record<*>> private constructor(
    public val id: UUID,
    // Keeps the given list without a defensive copy: the buffer hands over a list it no longer touches.
    public val records: List<R>,
) {

    public val size: Int
        get() = records.size

    init {
        require(records.isNotEmpty()) { "Batch must hold at least one record, [id: $id]" }
    }

    override fun equals(other: Any?): Boolean = other is Batch<*> && id == other.id && records == other.records

    override fun hashCode(): Int = id.hashCode()

    // No records: a batch of thousands would flood every log line it ends up in.
    override fun toString(): String = "Batch[id: $id, size: $size]"

    public companion object Factory {

        public fun <R : Record<*>> of(
            records: List<R>,
            id: UUID = UUID.randomUUID(),
        ): Batch<R> = Batch(id, records)
    }
}
