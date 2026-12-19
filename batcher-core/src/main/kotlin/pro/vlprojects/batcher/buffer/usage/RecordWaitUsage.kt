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

    override fun measure(): Duration = oldestAcceptedAt
        .get()
        .let(::measureWait)

    override fun estimate(
        add: Collection<Record<*>>,
        remove: Collection<Record<*>>,
    ): Duration {
        val oldestLeft = remove
            .map(Record<*>::acceptedAt)
            .let(acceptedAts::firstOrNullAfterRemoving)
        val oldestAdded = add.minOfOrNull(Record<*>::acceptedAt)

        return listOfNotNull(oldestLeft, oldestAdded)
            .minOrNull()
            .let(::measureWait)
    }

    override fun track(
        add: Collection<Record<*>>,
        remove: Collection<Record<*>>,
    ) {
        add.forEach { record -> acceptedAts.add(record.acceptedAt) }
        remove.forEach { record -> acceptedAts.remove(record.acceptedAt) }
        oldestAcceptedAt.set(acceptedAts.firstOrNull())
    }

    private fun measureWait(acceptedAt: Instant?) = acceptedAt
        ?.let { oldest -> Duration.between(oldest, instantSource.instant()) }
        ?: Duration.ZERO
}
