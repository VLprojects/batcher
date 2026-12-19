package pro.vlprojects.batcher.unit.handle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.handle.RecoveringBatchHandler
import pro.vlprojects.batcher.unit.TestRecord

class RecoveringBatchHandlerTests {

    private val batch = Batch.of(listOf(TestRecord("first"), TestRecord("second")))

    private val policy = RecordingRecoveryPolicy()

    @Test
    fun `a handled batch does not reach the policy`() {
        val delegate = ScriptedHandler()

        RecoveringBatchHandler(delegate, policy).handle(batch)

        assertEquals(listOf(batch.records), delegate.handled)
        assertEquals(emptyList<Any>(), policy.recovered)
    }

    @Test
    fun `a failed batch goes to the policy with its failure`() {
        val failure = IllegalStateException("Insert failed")

        RecoveringBatchHandler(ScriptedHandler { throw failure }, policy).handle(batch)

        assertEquals(listOf(batch.records), policy.recovered)
        assertEquals(listOf(failure), policy.failures)
    }

    @Test
    fun `a throw from the policy reaches the dispatcher`() {
        val failingPolicy = RecordingRecoveryPolicy(failure = IllegalStateException("Fallback is unavailable"))
        val handler = RecoveringBatchHandler(ScriptedHandler { error("Insert failed") }, failingPolicy)

        assertThrows<IllegalStateException> { handler.handle(batch) }
    }

    @Test
    fun `an interrupted batch keeps the interrupt flag`() {
        val handler = RecoveringBatchHandler(ScriptedHandler { throw InterruptedException() }, policy)

        handler.handle(batch)

        assertTrue(Thread.interrupted())
        assertEquals(listOf(batch.records), policy.recovered)
    }

    @Test
    fun `the lifecycle reaches the delegate`() {
        val delegate = ScriptedHandler()
        val handler = RecoveringBatchHandler(delegate, policy)

        handler.start()
        handler.stop()

        assertEquals(listOf("start", "stop"), delegate.events)
    }
}
