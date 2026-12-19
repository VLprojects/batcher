package pro.vlprojects.batcher.unit.handle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.handle.recovery.ScanningRecoveryPolicy
import pro.vlprojects.batcher.unit.TestRecord

class ScanningRecoveryPolicyTests {

    private val first = TestRecord("first")

    private val second = TestRecord("second")

    private val third = TestRecord("third")

    private val batch = Batch.of(listOf(first, second, third))

    private val failure = IllegalStateException("Insert failed")

    private val policy = ScanningRecoveryPolicy<TestRecord>()

    @Test
    fun `the records are handled one by one`() {
        val handler = ScriptedHandler()

        val unrecovered = policy.recover(batch, failure, handler)

        assertEquals(emptyList<Any>(), unrecovered)
        assertEquals(listOf(listOf(first), listOf(second), listOf(third)), handler.handled)
    }

    @Test
    fun `a record that fails on its own is left unrecovered`() {
        val handler = ScriptedHandler { attempt -> check(attempt.records != listOf(second)) { "Insert failed" } }

        val unrecovered = policy.recover(batch, failure, handler)

        assertEquals(listOf(second), unrecovered)
        assertEquals(listOf(listOf(first), listOf(third)), handler.handled)
    }

    @Test
    fun `an interrupted batch is left unrecovered without a scan`() {
        val handler = ScriptedHandler()

        val unrecovered = policy.recover(batch, InterruptedException(), handler)

        assertEquals(batch.records, unrecovered)
        assertEquals(emptyList<Any>(), handler.attempted)
    }

    @Test
    fun `an interruption during the scan leaves the rest of the records unrecovered`() {
        val handler = ScriptedHandler { attempt ->
            if (attempt.records == listOf(second)) {
                throw InterruptedException()
            }
        }

        val unrecovered = policy.recover(batch, failure, handler)

        assertTrue(Thread.interrupted())
        assertEquals(listOf(second, third), unrecovered)
        assertEquals(listOf(listOf(first)), handler.handled)
    }
}
