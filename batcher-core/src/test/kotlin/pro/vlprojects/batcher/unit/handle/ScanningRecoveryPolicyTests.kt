package pro.vlprojects.batcher.unit.handle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.handle.recovery.ScanningRecoveryPolicy
import pro.vlprojects.batcher.unit.TestRecord

class ScanningRecoveryPolicyTests {

    private val first = TestRecord("first")

    private val second = TestRecord("second")

    private val third = TestRecord("third")

    private val batch = Batch.of(listOf(first, second, third))

    private val failure = IllegalStateException("Insert failed")

    private val nested = RecordingRecoveryPolicy()

    @Test
    fun `the records are handled one by one`() {
        val handler = ScriptedHandler()

        ScanningRecoveryPolicy(handler, nested).recover(batch, failure)

        assertEquals(listOf(listOf(first), listOf(second), listOf(third)), handler.handled)
        assertEquals(emptyList<Any>(), nested.recovered)
    }

    @Test
    fun `a record that fails on its own goes to the nested policy`() {
        val handler = ScriptedHandler { attempt -> check(attempt.records != listOf(second)) { "Insert failed" } }

        ScanningRecoveryPolicy(handler, nested).recover(batch, failure)

        assertEquals(listOf(listOf(first), listOf(third)), handler.handled)
        assertEquals(listOf(listOf(second)), nested.recovered)
    }

    @Test
    fun `an interrupted batch goes to the nested policy whole without a scan`() {
        val handler = ScriptedHandler()

        ScanningRecoveryPolicy(handler, nested).recover(batch, InterruptedException())

        assertEquals(emptyList<Any>(), handler.attempted)
        assertEquals(listOf(batch.records), nested.recovered)
    }

    @Test
    fun `an interruption during the scan hands the rest of the records to the nested policy`() {
        val handler = ScriptedHandler { attempt ->
            if (attempt.records == listOf(second)) {
                throw InterruptedException()
            }
        }

        ScanningRecoveryPolicy(handler, nested).recover(batch, failure)

        assertTrue(Thread.interrupted())
        assertEquals(listOf(listOf(first)), handler.handled)
        assertEquals(listOf(listOf(second, third)), nested.recovered)
    }

    @Test
    fun `a throw from the nested policy comes after the scan`() {
        val failingNested = RecordingRecoveryPolicy(failure = IllegalStateException("Fallback is unavailable"))
        val handler = ScriptedHandler { attempt -> check(attempt.records == listOf(third)) { "Insert failed" } }

        assertThrows<IllegalStateException> { ScanningRecoveryPolicy(handler, failingNested).recover(batch, failure) }

        assertEquals(listOf(listOf(third)), handler.handled)
        assertEquals(listOf(listOf(first), listOf(second)), failingNested.recovered)
    }
}
