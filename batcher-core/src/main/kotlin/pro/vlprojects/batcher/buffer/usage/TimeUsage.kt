package pro.vlprojects.batcher.buffer.usage

import pro.vlprojects.batcher.Record
import java.time.Duration
import java.time.Instant
import java.time.InstantSource
import java.util.concurrent.atomic.AtomicReference

public class TimeUsage(
    private val instantSource: InstantSource = InstantSource.system(),
) : BufferUsage<Record<*>, Duration> {

    // Records leave out of order and share acceptance times, so the oldest needs every time with its count.
    private val acceptanceTimes = SortedMultiset<Instant>()

    private val oldestAcceptedAt = AtomicReference<Instant?>()

    override fun measure(): Duration = oldestAcceptedAt
        .get()
        .let(::measureSince)

    override fun estimate(add: Collection<Record<*>>, remove: Collection<Record<*>>): Duration {
        val oldestLeft = remove
            .map(Record<*>::acceptedAt)
            .let(acceptanceTimes::firstOrNullAfterRemoving)
        val oldestAdded = add.minOfOrNull(Record<*>::acceptedAt)

        return listOfNotNull(oldestLeft, oldestAdded)
            .minOrNull()
            .let(::measureSince)
    }

    override fun track(add: Collection<Record<*>>, remove: Collection<Record<*>>) {
        add.forEach { record -> acceptanceTimes.add(record.acceptedAt) }
        remove.forEach { record -> acceptanceTimes.remove(record.acceptedAt) }
        oldestAcceptedAt.set(acceptanceTimes.firstOrNull())
    }

    private fun measureSince(acceptedAt: Instant?) = acceptedAt
        ?.let { oldest -> Duration.between(oldest, instantSource.instant()) }
        ?: Duration.ZERO
}
