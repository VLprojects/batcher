package pro.vlprojects.batcher.unit.handle

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertSame
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertDoesNotThrow
import org.junit.jupiter.api.assertThrows
import org.slf4j.event.Level
import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.handle.recovering
import pro.vlprojects.batcher.handle.recovery.FallbackRecoveryPolicy
import pro.vlprojects.batcher.handle.recovery.SplittingRecoveryPolicy
import pro.vlprojects.batcher.unit.TestRecord

class RecoveringBatchHandlerTests {

    private val first = TestRecord("first")

    private val second = TestRecord("second")

    private val batch = Batch.of(listOf(first, second))

    private val failure = IllegalStateException("Insert failed")

    private val failingDelegate = ScriptedHandler { throw failure }

    @Test
    fun `a handled batch does not reach the policies`() {
        val delegate = ScriptedHandler()
        val policy = RecordingRecoveryPolicy()

        val unhandled = delegate
            .recovering(listOf(policy))
            .handle(batch)

        assertTrue(unhandled.isEmpty())
        assertEquals(listOf(batch.records), delegate.handled)
        assertEquals(emptyList<Any>(), policy.recovered)
    }

    @Test
    fun `the records the delegate leaves go to the first policy without a failure`() {
        val policy = RecordingRecoveryPolicy()

        val unhandled = ScriptedHandler(leaving = { listOf(second) })
            .recovering(listOf(policy))
            .handle(batch)

        assertTrue(unhandled.isEmpty())
        assertEquals(listOf(listOf(second)), policy.recovered)
        assertEquals(listOf(null), policy.failures)
    }

    @Test
    fun `the records no policy recovers from what the delegate leaves are returned`() {
        val policy = RecordingRecoveryPolicy { failed -> failed }

        val unhandled = ScriptedHandler(leaving = { listOf(second) })
            .recovering(listOf(policy))
            .handle(batch)

        assertEquals(listOf(second), unhandled.records)
        assertEquals(batch.id, unhandled.id)
    }

    @Test
    fun `a failed batch goes to the first policy with its failure`() {
        val policy = RecordingRecoveryPolicy()
        val next = RecordingRecoveryPolicy()

        failingDelegate
            .recovering(listOf(policy, next))
            .handle(batch)

        assertEquals(listOf(batch.records), policy.recovered)
        assertEquals(listOf(failure), policy.failures)
        assertEquals(emptyList<Any>(), next.recovered)
    }

    @Test
    fun `the records a policy leaves go to the next one`() {
        val policy = RecordingRecoveryPolicy { failed -> Batch.of(listOf(second), id = failed.id) }
        val next = RecordingRecoveryPolicy()

        failingDelegate
            .recovering(listOf(policy, next))
            .handle(batch)

        assertEquals(listOf(listOf(second)), next.recovered)
    }

    @Test
    fun `a failed policy leaves the whole batch to the next one`() {
        val policy = RecordingRecoveryPolicy { error("Fallback is unavailable") }
        val next = RecordingRecoveryPolicy()

        failingDelegate
            .recovering(listOf(policy, next))
            .handle(batch)

        assertEquals(listOf(batch.records), next.recovered)
    }

    @Test
    fun `records no policy recovers fail the batch with its failure`() {
        val handler = failingDelegate.recovering(
            listOf(
                RecordingRecoveryPolicy { failed ->
                    Batch.of(listOf(second), id = failed.id)
                },
            ),
        )

        val thrown = assertThrows<IllegalStateException> { handler.handle(batch) }

        assertSame(failure, thrown)
    }

    @Test
    fun `without policies a failed batch fails`() {
        assertThrows<IllegalStateException> { failingDelegate.recovering(emptyList()).handle(batch) }
    }

    @Test
    fun `recovered records do not fail the batch`() {
        val handler = failingDelegate.recovering(listOf(RecordingRecoveryPolicy()))

        val unhandled = assertDoesNotThrow { handler.handle(batch) }

        assertTrue(unhandled.isEmpty())
    }

    @Test
    fun `the splitting policy narrows a batch down to the bad record for the fallback`() {
        val third = TestRecord("third")
        val delegate = ScriptedHandler { attempt -> check(second !in attempt) { "Insert failed" } }
        val fallback = RecordingFallback()
        val policies = listOf(
            SplittingRecoveryPolicy(splits = listOf(2, 1)),
            FallbackRecoveryPolicy(fallback, Level.WARN),
        )

        delegate
            .recovering(policies)
            .handle(Batch.of(listOf(first, second, third)))

        assertEquals(listOf(listOf(first), listOf(third)), delegate.handled)
        assertEquals(listOf(listOf(second)), fallback.handled)
    }

    @Test
    fun `an interrupted batch keeps the interrupt flag`() {
        val policy = RecordingRecoveryPolicy()

        ScriptedHandler { throw InterruptedException() }
            .recovering(listOf(policy))
            .handle(batch)

        assertTrue(Thread.interrupted())
        assertEquals(listOf(batch.records), policy.recovered)
    }

    @Test
    fun `the lifecycle reaches the delegate`() {
        val delegate = ScriptedHandler()
        val handler = delegate.recovering(emptyList())

        handler.start()
        handler.stop()

        assertEquals(listOf("start", "stop"), delegate.events)
    }
}
