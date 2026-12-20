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

    private val fourth = TestRecord("fourth")

    private val batch = Batch.of(listOf(first, second, third, fourth))

    private val failure = IllegalStateException("Insert failed")

    @Test
    fun `a single step of one handles the records one by one`() {
        val handler = ScriptedHandler()

        val unrecovered = createPolicy(1).recover(batch, failure, handler)

        assertTrue(unrecovered.isEmpty())
        assertEquals(listOf(listOf(first), listOf(second), listOf(third), listOf(fourth)), handler.handled)
    }

    @Test
    fun `a failed part is split down to the smallest size before the next part is tried`() {
        val handler = ScriptedHandler { attempt -> check(second !in attempt) { "Insert failed" } }

        val unrecovered = createPolicy(2, 1).recover(batch, failure, handler)

        assertEquals(listOf(second), unrecovered.records)
        assertEquals(listOf(listOf(first), listOf(third, fourth)), handler.handled)
        assertEquals(
            listOf(listOf(first, second), listOf(first), listOf(second), listOf(third, fourth)),
            handler.attempted,
        )
    }

    @Test
    fun `a part the handler leaves records of is split as a whole`() {
        val handler = ScriptedHandler(leaving = { attempt -> attempt.filter { record -> record == second } })

        val unrecovered = createPolicy(2, 1).recover(batch, failure = null, handler)

        assertEquals(listOf(second), unrecovered.records)
        assertEquals(
            listOf(listOf(first, second), listOf(first), listOf(second), listOf(third, fourth)),
            handler.attempted,
        )
    }

    @Test
    fun `no more steps run once every part is handled`() {
        val handler = ScriptedHandler()

        createPolicy(2, 1).recover(batch, failure, handler)

        assertEquals(listOf(listOf(first, second), listOf(third, fourth)), handler.attempted)
    }

    @Test
    fun `the records left keep the id of the failed batch`() {
        val handler = ScriptedHandler { attempt -> check(second !in attempt) { "Insert failed" } }

        val unrecovered = createPolicy(1).recover(batch, failure, handler)

        assertEquals(batch.id, unrecovered.id)
    }

    @Test
    fun `each part keeps the id of the failed batch`() {
        val handler = ScriptedHandler()

        createPolicy(1).recover(batch, failure, handler)

        assertEquals(List(4) { batch.id }, handler.ids)
    }

    @Test
    fun `an interrupted batch is left unrecovered without a split`() {
        val handler = ScriptedHandler()

        val unrecovered = createPolicy(1).recover(batch, InterruptedException(), handler)

        assertEquals(batch, unrecovered)
        assertEquals(emptyList<Any>(), handler.attempted)
    }

    @Test
    fun `an interruption in a part leaves it and the rest unrecovered and stops the steps`() {
        val handler = ScriptedHandler { attempt ->
            if (second in attempt) {
                throw InterruptedException()
            }
        }

        val unrecovered = createPolicy(1).recover(batch, failure, handler)

        assertTrue(Thread.interrupted())
        assertEquals(listOf(second, third, fourth), unrecovered.records)
        assertEquals(listOf(listOf(first)), handler.handled)
    }

    @Test
    fun `the splits must not be empty`() {
        assertThrows<IllegalArgumentException> { createPolicy() }
    }

    @Test
    fun `the split sizes must be positive`() {
        assertThrows<IllegalArgumentException> { createPolicy(0) }
    }

    @Test
    fun `the split sizes must descend`() {
        assertThrows<IllegalArgumentException> { createPolicy(10, 10) }
        assertThrows<IllegalArgumentException> { createPolicy(1, 10) }
    }

    private fun createPolicy(vararg splits: Int) = SplittingRecoveryPolicy<TestRecord>(
        splits.toList(),
    )
}
