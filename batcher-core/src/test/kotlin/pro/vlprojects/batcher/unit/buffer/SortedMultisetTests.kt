package pro.vlprojects.batcher.unit.buffer

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Assertions.assertNull
import org.junit.jupiter.api.Test
import pro.vlprojects.batcher.buffer.usage.SortedMultiset

class SortedMultisetTests {

    @Test
    fun `the first element is the least one`() {
        val multiset = SortedMultiset<Int>().apply {
            add(3, occurrences = 1)
            add(1, occurrences = 1)
        }

        assertEquals(1, multiset.firstOrNull())
    }

    @Test
    fun `an element stays until its last occurrence is removed`() {
        val multiset = SortedMultiset<Int>().apply {
            add(1, occurrences = 2)
            add(2, occurrences = 1)
        }

        multiset.remove(1, occurrences = 1)

        assertEquals(1, multiset.firstOrNull())

        multiset.remove(1, occurrences = 1)

        assertEquals(2, multiset.firstOrNull())
    }

    @Test
    fun `an empty multiset has no first element`() {
        assertNull(SortedMultiset<Int>().firstOrNull())
    }

    @Test
    fun `the first element after removing is found without removing`() {
        val multiset = SortedMultiset<Int>().apply {
            add(1, occurrences = 2)
            add(2, occurrences = 1)
        }

        assertEquals(1, multiset.firstOrNullAfterRemoving(mapOf(1 to 1)))
        assertEquals(2, multiset.firstOrNullAfterRemoving(mapOf(1 to 2)))
        assertNull(multiset.firstOrNullAfterRemoving(mapOf(1 to 2, 2 to 1)))
        assertEquals(1, multiset.firstOrNull())
    }
}
