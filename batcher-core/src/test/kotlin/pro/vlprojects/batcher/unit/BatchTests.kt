package pro.vlprojects.batcher.unit

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertFalse
import org.junit.jupiter.api.Assertions.assertNotEquals
import org.junit.jupiter.api.Assertions.assertTrue
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.Batch
import java.util.UUID

class BatchTests {

    private val id = UUID.fromString("0f8c2a4e-6b1d-4f3a-9e2c-7d5b8a1c3e6f")

    private val records = listOf(TestRecord("first"), TestRecord("second"))

    @Test
    fun `an empty batch keeps the id it is given`() {
        val batch = Batch.empty(id)

        assertTrue(batch.isEmpty())
        assertEquals(id, batch.id)
    }

    @Test
    fun `every new batch gets an id of its own`() {
        assertNotEquals(Batch.of(records).id, Batch.of(records).id)
    }

    @Test
    fun `a restored batch keeps the id it is given`() {
        assertEquals(id, Batch.of(records, id).id)
    }

    @Test
    fun `a chunked batch splits its records into parts of the given size`() {
        val third = TestRecord("third")

        val parts = Batch.of(records + third, id).chunked(2)

        assertEquals(listOf(records, listOf(third)), parts.map(Batch<TestRecord>::records))
    }

    @Test
    fun `every part of a chunked batch keeps its id`() {
        val parts = Batch.of(records, id).chunked(1)

        assertEquals(listOf(id, id), parts.map(Batch<TestRecord>::id))
    }

    @Test
    fun `batches with one id and the same records are equal`() {
        val first = Batch.of(records, id)
        val second = Batch.of(records, id)

        assertEquals(first, second)
        assertEquals(first.hashCode(), second.hashCode())
    }

    @Test
    fun `batches with different ids are not equal`() {
        assertNotEquals(Batch.of(records), Batch.of(records))
    }

    @Test
    fun `the log line of a batch carries no records`() {
        val batch = Batch.of(listOf(TestRecord("secret")))

        assertFalse("secret" in batch.toString())
    }
}
