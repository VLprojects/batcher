package pro.vlprojects.batcher.unit.handle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import org.slf4j.event.Level
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.handle.recovery.DiscardRecoveryPolicy
import pro.vlprojects.batcher.handle.recovery.FallbackRecoveryPolicy
import pro.vlprojects.batcher.unit.TestRecord

class RecoveryPolicyTests {

    private val batch = Batch.of(listOf(TestRecord("first"), TestRecord("second")))

    private val failure = IllegalStateException("Insert failed")

    private val handler = ScriptedHandler()

    @Test
    fun `the fallback policy hands the whole batch to the fallback`() {
        val fallback = RecordingFallback()

        val unrecovered = FallbackRecoveryPolicy(fallback, Level.WARN).recover(batch, failure, handler)

        assertTrue(unrecovered.isEmpty())
        assertEquals(listOf(batch.records), fallback.handled)
    }

    @Test
    fun `a failing fallback fails the fallback policy`() {
        val fallback = RecordingFallback(failure = IllegalStateException("Fallback is unavailable"))

        assertThrows<IllegalStateException> {
            FallbackRecoveryPolicy(fallback, Level.WARN).recover(batch, failure, handler)
        }
    }

    @Test
    fun `the discard policy drops the batch`() {
        val unrecovered = DiscardRecoveryPolicy<TestRecord>(Level.WARN).recover(batch, failure, handler)

        assertTrue(unrecovered.isEmpty())
        assertEquals(emptyList<Any>(), handler.attempted)
    }
}
