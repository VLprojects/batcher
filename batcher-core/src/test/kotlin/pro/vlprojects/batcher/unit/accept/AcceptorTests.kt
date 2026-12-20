package pro.vlprojects.batcher.unit.accept

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.accept.AcceptanceFailedException
import pro.vlprojects.batcher.accept.Acceptor
import pro.vlprojects.batcher.overload.BackPressure
import pro.vlprojects.batcher.unit.TestRecord
import pro.vlprojects.batcher.unit.overload.RecordingBackPressure
import java.time.Duration

class AcceptorTests {

    private val buffer = RecordingBuffer(capacity = 2)

    private val backPressure = RecordingBackPressure()

    private val overflow = listOf(TestRecord("first"), TestRecord("second"), TestRecord("third"))

    @Test
    fun `records the buffer has capacity for go to the buffer`() {
        val acceptor = startAcceptor(listOf(backPressure))
        val records = listOf(TestRecord("first"), TestRecord("second"))

        acceptor.accept(records)

        assertEquals(records, buffer.added)
        assertEquals(emptyList<Any>(), backPressure.deflected)
    }

    @Test
    fun `records the buffer has no capacity for go to the back pressure all together`() {
        val acceptor = startAcceptor(listOf(backPressure))
        acceptor.accept(TestRecord("first"))
        val records = listOf(TestRecord("second"), TestRecord("third"))

        acceptor.accept(records)

        assertEquals(listOf(TestRecord("first")), buffer.added)
        assertEquals(listOf(records), backPressure.deflected)
    }

    @Test
    fun `the acceptor takes records again as soon as the buffer is freed`() {
        val acceptor = startAcceptor(listOf(backPressure))
        acceptor.accept(listOf(TestRecord("first"), TestRecord("second")))
        buffer.added.clear()

        acceptor.accept(TestRecord("resumed"))

        assertEquals(listOf(TestRecord("resumed")), buffer.added)
    }

    @Test
    fun `the buffer waits for capacity up to the offer timeout`() {
        val acceptor = Acceptor(buffer, Duration.ofSeconds(1), listOf(backPressure)).apply { start() }

        acceptor.accept(TestRecord("first"))

        assertEquals(listOf(Duration.ofSeconds(1)), buffer.timeouts)
    }

    @Test
    fun `the offer timeout must not be negative`() {
        assertThrows<IllegalArgumentException> { Acceptor(buffer, Duration.ofMillis(-1), listOf(backPressure)) }
    }

    @Test
    fun `a failed back pressure passes the records on to the next one`() {
        val failed = RecordingBackPressure(failure = IllegalStateException("fallback is down"))
        val acceptor = startAcceptor(listOf(failed, backPressure))

        acceptor.accept(overflow)

        assertEquals(listOf(overflow), failed.deflected)
        assertEquals(listOf(overflow), backPressure.deflected)
    }

    @Test
    fun `records no back pressure takes are not accepted`() {
        val acceptor = startAcceptor(listOf(RecordingBackPressure(failure = IllegalStateException("fallback is down"))))

        val rejection = assertThrows<AcceptanceFailedException> { acceptor.accept(overflow) }

        assertEquals(3, rejection.recordCount)
    }

    @Test
    fun `without back pressures the records the buffer has no capacity for are not accepted`() {
        val acceptor = startAcceptor(emptyList())

        assertThrows<AcceptanceFailedException> { acceptor.accept(overflow) }
    }

    @Test
    fun `records are not accepted before the acceptor is started`() {
        val acceptor = Acceptor(buffer, Duration.ZERO, listOf(backPressure))

        assertThrows<IllegalStateException> { acceptor.accept(TestRecord("early")) }
        assertEquals(emptyList<Any>(), buffer.added)
    }

    @Test
    fun `records are not accepted once the acceptor is stopped`() {
        val acceptor = startAcceptor(listOf(backPressure))
        acceptor.stop()

        assertThrows<IllegalStateException> { acceptor.accept(TestRecord("late")) }
        assertEquals(emptyList<Any>(), buffer.added)
        assertEquals(emptyList<Any>(), backPressure.deflected)
    }

    @Test
    fun `a stopped acceptor cannot be started again`() {
        val acceptor = startAcceptor(listOf(backPressure))
        acceptor.stop()

        assertThrows<IllegalStateException> { acceptor.start() }
    }

    @Test
    fun `the acceptor neither starts nor stops the buffer`() {
        val acceptor = startAcceptor(listOf(backPressure))
        acceptor.stop()

        assertEquals(0, buffer.starts)
        assertEquals(0, buffer.stops)
    }

    private fun startAcceptor(policies: List<BackPressure<TestRecord>>) = Acceptor(buffer, Duration.ZERO, policies)
        .apply { start() }
}
