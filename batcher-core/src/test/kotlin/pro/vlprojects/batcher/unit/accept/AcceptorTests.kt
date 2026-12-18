package pro.vlprojects.batcher.unit.accept

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.accept.AcceptanceFailedException
import pro.vlprojects.batcher.accept.Acceptor
import pro.vlprojects.batcher.accept.backpressure.AcceptBackPressure
import pro.vlprojects.batcher.unit.TestRecord

class AcceptorTests {

    private val buffer = RecordingBuffer(capacity = 2)

    private val backPressure = RecordingBackPressure()

    private val overflow = listOf(TestRecord("first"), TestRecord("second"), TestRecord("third"))

    @Test
    fun `records the buffer has capacity for go to the buffer`() {
        val acceptor = openAcceptor(listOf(backPressure))
        val records = listOf(TestRecord("first"), TestRecord("second"))

        acceptor.accept(records)

        assertEquals(records, buffer.added)
        assertEquals(emptyList<Any>(), backPressure.handled)
    }

    @Test
    fun `records the buffer has no capacity for go to the back pressure all together`() {
        val acceptor = openAcceptor(listOf(backPressure))
        acceptor.accept(TestRecord("first"))
        val records = listOf(TestRecord("second"), TestRecord("third"))

        acceptor.accept(records)

        assertEquals(listOf(TestRecord("first")), buffer.added)
        assertEquals(listOf(records), backPressure.handled)
    }

    @Test
    fun `the acceptor takes records again as soon as the buffer is freed`() {
        val acceptor = openAcceptor(listOf(backPressure))
        acceptor.accept(listOf(TestRecord("first"), TestRecord("second")))
        buffer.added.clear()

        acceptor.accept(TestRecord("resumed"))

        assertEquals(listOf(TestRecord("resumed")), buffer.added)
    }

    @Test
    fun `a failed back pressure passes the records on to the next one`() {
        val failed = RecordingBackPressure(failure = IllegalStateException("fallback is down"))
        val acceptor = openAcceptor(listOf(failed, backPressure))

        acceptor.accept(overflow)

        assertEquals(listOf(overflow), failed.handled)
        assertEquals(listOf(overflow), backPressure.handled)
    }

    @Test
    fun `records no back pressure takes are not accepted`() {
        val acceptor = openAcceptor(listOf(RecordingBackPressure(failure = IllegalStateException("fallback is down"))))

        val rejection = assertThrows<AcceptanceFailedException> { acceptor.accept(overflow) }

        assertEquals(3, rejection.recordCount)
    }

    @Test
    fun `without back pressures the records the buffer has no capacity for are not accepted`() {
        val acceptor = openAcceptor(emptyList())

        assertThrows<AcceptanceFailedException> { acceptor.accept(overflow) }
    }

    @Test
    fun `records are not accepted before the acceptor is open`() {
        val acceptor = Acceptor(buffer, listOf(backPressure))

        assertThrows<IllegalStateException> { acceptor.accept(TestRecord("early")) }
        assertEquals(emptyList<Any>(), buffer.added)
    }

    @Test
    fun `records are not accepted once the acceptor is closed`() {
        val acceptor = openAcceptor(listOf(backPressure))
        acceptor.close()

        assertThrows<IllegalStateException> { acceptor.accept(TestRecord("late")) }
        assertEquals(emptyList<Any>(), buffer.added)
        assertEquals(emptyList<Any>(), backPressure.handled)
    }

    @Test
    fun `a closed acceptor cannot be opened again`() {
        val acceptor = openAcceptor(listOf(backPressure))
        acceptor.close()

        assertThrows<IllegalStateException> { acceptor.open() }
    }

    @Test
    fun `the acceptor leaves the buffer open and closed as it is`() {
        val acceptor = openAcceptor(listOf(backPressure))
        acceptor.close()

        assertEquals(0, buffer.openings)
        assertEquals(0, buffer.closings)
    }

    private fun openAcceptor(backPressures: List<AcceptBackPressure<TestRecord>>) = Acceptor(buffer, backPressures)
        .apply { open() }
}
