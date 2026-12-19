package pro.vlprojects.batcher.buffer.usage

import pro.vlprojects.batcher.Record
import java.time.Duration
import java.time.Instant
import java.time.InstantSource
import java.util.concurrent.atomic.AtomicReference

public class RecordWaitUsage(
    private val instantSource: InstantSource = InstantSource.system(),
) : BufferUsage<Record<*>, Duration> {

    // Records leave out of order and share acceptance times, so the oldest needs every time with its count.
    private val acceptedAts = SortedMultiset<Instant>()

    private val oldestAcceptedAt = AtomicReference<Instant?>()

    override fun add(records: Collection<Record<*>>) {
        records
            .countAcceptedAts()
            .forEach(acceptedAts::add)
        oldestAcceptedAt.set(acceptedAts.firstOrNull())
    }

    override fun remove(records: Collection<Record<*>>) {
        records
            .countAcceptedAts()
            .forEach(acceptedAts::remove)
        oldestAcceptedAt.set(acceptedAts.firstOrNull())
    }

    override fun measure(): Duration = oldestAcceptedAt
        .get()
        .let(::measureWait)

    override fun estimate(
        adding: Collection<Record<*>>,
        removing: Collection<Record<*>>,
    ): Duration {
        val oldestLeft = removing
            .countAcceptedAts()
            .let(acceptedAts::firstOrNullAfterRemoving)
        val oldestAdded = adding.minOfOrNull(Record<*>::acceptedAt)

        return listOfNotNull(oldestLeft, oldestAdded)
            .minOrNull()
            .let(::measureWait)
    }

    override fun toString(): String = "RecordWaitUsage[oldestAcceptedAt: ${oldestAcceptedAt.get()}]"

    private fun measureWait(acceptedAt: Instant?) = acceptedAt
        ?.let { oldest -> Duration.between(oldest, instantSource.instant()) }
        ?: Duration.ZERO

    private fun Collection<Record<*>>.countAcceptedAts() = groupingBy(Record<*>::acceptedAt).eachCount()
}
