package pro.vlprojects.batcher.buffer.usage

import java.util.TreeMap

// The JDK has no multiset: a count per element on TreeMap, as Guava's TreeMultiset does.
internal class SortedMultiset<E : Comparable<E>> {

    private val counts = TreeMap<E, Int>()

    fun add(
        element: E,
        occurrences: Int,
    ) {
        counts.merge(element, occurrences, Int::plus)
    }

    fun remove(
        element: E,
        occurrences: Int,
    ) {
        counts.computeIfPresent(element) { _, count -> (count - occurrences).takeIf { left -> left > 0 } }
    }

    fun firstOrNull(): E? = counts.firstEntry()?.key

    fun firstOrNullAfterRemoving(occurrences: Map<E, Int>): E? = counts
        .entries
        .firstOrNull { (element, count) -> count > occurrences.getOrDefault(element, 0) }
        ?.key
}
