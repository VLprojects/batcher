package pro.vlprojects.batcher.buffer.usage

import pro.vlprojects.batcher.Record
import java.time.Duration
import java.time.Instant
import java.time.InstantSource
import java.util.concurrent.atomic.AtomicReference

public class TimeUsage(
    private val instantSource: InstantSource = InstantSource.system(),
) : BufferUsage<Record<*>, Duration> {

    // Records leave out of order and share acceptance times, so the earliest needs every time with its count.
    private val acceptanceTimes = SortedMultiset<Instant>()

    private val earliestAcceptanceTime = AtomicReference<Instant?>()

    override fun measure(): Duration = earliestAcceptanceTime
        .get()
        .let(::measureElapsed)

    override fun estimate(add: Collection<Record<*>>, remove: Collection<Record<*>>): Duration {

        val earliestRetained = remove
            .map(Record<*>::acceptedAt)
            .let(acceptanceTimes::firstOrNullAfterRemoving)

        val earliestAdded = add.minOfOrNull(Record<*>::acceptedAt)

        return listOfNotNull(earliestRetained, earliestAdded)
            .minOrNull()
            .let(::measureElapsed)
    }

    override fun track(add: Collection<Record<*>>, remove: Collection<Record<*>>) {

        add
            .map(Record<*>::acceptedAt)
            .forEach(acceptanceTimes::add)

        remove
            .map(Record<*>::acceptedAt)
            .forEach(acceptanceTimes::remove)

        acceptanceTimes
            .firstOrNull()
            .also(earliestAcceptanceTime::set)
    }

    private fun measureElapsed(since: Instant?) = when (since) {
        null -> Duration.ZERO
        else -> Duration.between(since, instantSource.instant())
    }
}
