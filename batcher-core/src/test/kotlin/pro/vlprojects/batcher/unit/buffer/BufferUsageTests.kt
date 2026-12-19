package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.buffer.usage.RecordCountUsage
import pro.vlprojects.batcher.buffer.usage.RecordWaitUsage
import pro.vlprojects.batcher.unit.TestRecord
import java.time.Duration
import java.time.Instant
import java.time.InstantSource

class BufferUsageTests {

    private val now = Instant.parse("2026-10-21T10:00:10Z")

    private val first = TestRecord("first", acceptedAt = now.minusSeconds(5))

    private val second = TestRecord("second", acceptedAt = now.minusSeconds(5))

    private val third = TestRecord("third", acceptedAt = now.minusSeconds(2))

    @Test
    fun `the record count usage counts the records added and not removed`() {
        val usage = RecordCountUsage()

        usage.track(add = listOf(first, second, third))
        usage.track(remove = listOf(second))

        assertEquals(2, usage.measure())
    }

    @Test
    fun `the record count usage estimates without counting`() {
        val usage = RecordCountUsage().apply { track(add = listOf(first)) }

        assertEquals(3, usage.estimate(add = listOf(second, third)))
        assertEquals(0, usage.estimate(remove = listOf(first)))
        assertEquals(1, usage.measure())
    }

    @Test
    fun `the record wait usage has no wait while empty`() {
        assertEquals(Duration.ZERO, createWaitUsage().measure())
    }

    @Test
    fun `the record wait usage measures the wait of the oldest record`() {
        val usage = createWaitUsage().apply { track(add = listOf(third, first)) }

        assertEquals(Duration.ofSeconds(5), usage.measure())
    }

    @Test
    fun `the oldest time stays while a record accepted at it is left`() {
        val usage = createWaitUsage().apply { track(add = listOf(first, second, third)) }

        usage.track(remove = listOf(first))

        assertEquals(Duration.ofSeconds(5), usage.measure())

        usage.track(remove = listOf(second))

        assertEquals(Duration.ofSeconds(2), usage.measure())
    }

    @Test
    fun `the record wait usage estimates without changing`() {
        val usage = createWaitUsage().apply { track(add = listOf(first, third)) }

        assertEquals(Duration.ofSeconds(2), usage.estimate(remove = listOf(first)))
        assertEquals(Duration.ofSeconds(7), usage.estimate(add = listOf(TestRecord("older", now.minusSeconds(7)))))
        assertEquals(Duration.ofSeconds(5), usage.measure())
    }

    private fun createWaitUsage() = RecordWaitUsage(InstantSource.fixed(now))
}
