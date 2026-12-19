package pro.vlprojects.batcher.unit.handle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.handle.recovery.DiscardRecoveryPolicy
import pro.vlprojects.batcher.handle.recovery.FallbackRecoveryPolicy
import pro.vlprojects.batcher.unit.TestRecord

class RecoveryPolicyTests {

    private val batch = Batch.of(listOf(TestRecord("first"), TestRecord("second")))

    private val failure = IllegalStateException("Insert failed")

    @Test
    fun `the fallback policy hands the whole batch to the fallback`() {
        val fallback = RecordingFallback()

        FallbackRecoveryPolicy(fallback).recover(batch, failure)

        assertEquals(listOf(batch.records), fallback.handled)
    }

    @Test
    fun `a failing fallback throws and keeps the failure of the batch`() {
        val fallback = RecordingFallback(failure = IllegalStateException("Fallback is unavailable"))

        val thrown = assertThrows<IllegalStateException> { FallbackRecoveryPolicy(fallback).recover(batch, failure) }

        assertEquals(listOf(failure), thrown.suppressed.toList())
    }

    @Test
    fun `the discard policy drops the batch without a throw`() {
        assertDoesNotThrow { DiscardRecoveryPolicy.recover(batch, failure) }
    }
}
