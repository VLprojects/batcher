package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.buffer.usage.CountUsage
import pro.vlprojects.batcher.buffer.usage.MemorySizeUsage
import pro.vlprojects.batcher.buffer.usage.TimeUsage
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
    fun `the count usage counts the records added and not removed`() {
        val usage = CountUsage()

        usage.track(add = listOf(first, second, third))
        usage.track(remove = listOf(second))

        assertEquals(2, usage.measure())
    }

    @Test
    fun `the count usage estimates without counting`() {
        val usage = CountUsage().apply { track(add = listOf(first)) }

        assertEquals(3, usage.estimate(add = listOf(second, third)))
        assertEquals(0, usage.estimate(remove = listOf(first)))
        assertEquals(1, usage.measure())
    }

    @Test
    fun `the memory size usage sums the sizes of the records added and not removed`() {
        val usage = createMemorySizeUsage()

        usage.track(add = listOf(first, second, third))
        usage.track(remove = listOf(second))

        assertEquals(10L, usage.measure())
    }

    @Test
    fun `the memory size usage estimates without tracking`() {
        val usage = createMemorySizeUsage().apply { track(add = listOf(first)) }

        assertEquals(16L, usage.estimate(add = listOf(second, third)))
        assertEquals(0L, usage.estimate(remove = listOf(first)))
        assertEquals(5L, usage.measure())
    }

    @Test
    fun `the time usage is zero while empty`() {
        assertEquals(Duration.ZERO, createTimeUsage().measure())
    }

    @Test
    fun `the time usage measures since the oldest record`() {
        val usage = createTimeUsage().apply { track(add = listOf(third, first)) }

        assertEquals(Duration.ofSeconds(5), usage.measure())
    }

    @Test
    fun `the oldest time stays while a record accepted at it is left`() {
        val usage = createTimeUsage().apply { track(add = listOf(first, second, third)) }

        usage.track(remove = listOf(first))

        assertEquals(Duration.ofSeconds(5), usage.measure())

        usage.track(remove = listOf(second))

        assertEquals(Duration.ofSeconds(2), usage.measure())
    }

    @Test
    fun `the time usage estimates without changing`() {
        val usage = createTimeUsage().apply { track(add = listOf(first, third)) }

        assertEquals(Duration.ofSeconds(2), usage.estimate(remove = listOf(first)))
        assertEquals(Duration.ofSeconds(7), usage.estimate(add = listOf(TestRecord("older", now.minusSeconds(7)))))
        assertEquals(Duration.ofSeconds(5), usage.measure())
    }

    private fun createTimeUsage() = TimeUsage(InstantSource.fixed(now))

    private fun createMemorySizeUsage() = MemorySizeUsage<TestRecord> { record -> record.payload.length.toLong() }
}
