package pro.vlprojects.batcher.buffer.usage

import java.util.TreeMap

// The JDK has no multiset: a count per element on TreeMap, as Guava's TreeMultiset does.
internal class SortedMultiset<E : Comparable<E>> {

    private val occurrences = TreeMap<E, Int>()

    fun add(element: E) {
        occurrences[element] = occurrences.getOrDefault(element, 0) + 1
    }

    fun remove(element: E) {
        val count = occurrences.getValue(element)

        when {
            count > 1 -> occurrences[element] = count - 1
            else -> occurrences.remove(element)
        }
    }

    fun firstOrNull(): E? = occurrences.firstEntry()?.key

    fun firstOrNullAfterRemoving(elements: Collection<E>): E? {
        val removedCounts = elements
            .groupingBy { element -> element }
            .eachCount()

        return occurrences
            .keys
            .firstOrNull { element -> isRetainedAfterRemoving(element, removedCounts) }
    }

    private fun isRetainedAfterRemoving(element: E, removedCounts: Map<E, Int>) =
        occurrences.getValue(element) > removedCounts.getOrDefault(element, 0)
}
