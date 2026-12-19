package pro.vlprojects.batcher.unit.handle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.handle.recovery.SplittingRecoveryPolicy
import pro.vlprojects.batcher.unit.TestRecord

class SplittingRecoveryPolicyTests {

    private val first = TestRecord("first")

    private val second = TestRecord("second")

    private val third = TestRecord("third")

    private val batch = Batch.of(listOf(first, second, third))

    private val failure = IllegalStateException("Insert failed")

    @Test
    fun `a size of one handles the records one by one`() {
        val handler = ScriptedHandler()

        val unrecovered = SplittingRecoveryPolicy<TestRecord>(size = 1).recover(batch, failure, handler)

        assertEquals(emptyList<Any>(), unrecovered)
        assertEquals(listOf(listOf(first), listOf(second), listOf(third)), handler.handled)
    }

    @Test
    fun `the batch is handled in parts of the size`() {
        val handler = ScriptedHandler()

        SplittingRecoveryPolicy<TestRecord>(size = 2).recover(batch, failure, handler)

        assertEquals(listOf(listOf(first, second), listOf(third)), handler.handled)
    }

    @Test
    fun `the records of a failed part are left unrecovered`() {
        val handler = ScriptedHandler { attempt -> check(second !in attempt) { "Insert failed" } }

        val unrecovered = SplittingRecoveryPolicy<TestRecord>(size = 2).recover(batch, failure, handler)

        assertEquals(listOf(first, second), unrecovered)
        assertEquals(listOf(listOf(third)), handler.handled)
    }

    @Test
    fun `each part keeps the id of the failed batch`() {
        val handler = ScriptedHandler()

        SplittingRecoveryPolicy<TestRecord>(size = 1).recover(batch, failure, handler)

        assertEquals(List(3) { batch.id }, handler.ids)
    }

    @Test
    fun `an interrupted batch is left unrecovered without a split`() {
        val handler = ScriptedHandler()

        val unrecovered = SplittingRecoveryPolicy<TestRecord>(size = 1).recover(batch, InterruptedException(), handler)

        assertEquals(batch.records, unrecovered)
        assertEquals(emptyList<Any>(), handler.attempted)
    }

    @Test
    fun `an interruption in a part leaves it and the rest unrecovered`() {
        val handler = ScriptedHandler { attempt ->
            if (attempt == listOf(second)) {
                throw InterruptedException()
            }
        }

        val unrecovered = SplittingRecoveryPolicy<TestRecord>(size = 1).recover(batch, failure, handler)

        assertTrue(Thread.interrupted())
        assertEquals(listOf(second, third), unrecovered)
        assertEquals(listOf(listOf(first)), handler.handled)
    }

    @Test
    fun `the part size must be positive`() {
        assertThrows<IllegalArgumentException> { SplittingRecoveryPolicy<TestRecord>(size = 0) }
    }
}
