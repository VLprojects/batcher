package pro.vlprojects.batcher.buffer.usage

import java.util.TreeMap

// The JDK has no multiset: a count per element on TreeMap, as Guava's TreeMultiset does.
internal class SortedMultiset<E : Comparable<E>> {

    private val occurrences = TreeMap<E, Int>()

    fun add(element: E) {
        occurrences.merge(element, 1, Int::plus)
    }

    fun remove(element: E) {
        occurrences.computeIfPresent(element) { _, count -> (count - 1).takeIf { left -> left > 0 } }
    }

    fun firstOrNull(): E? = occurrences.firstEntry()?.key

    fun firstOrNullAfterRemoving(elements: Collection<E>): E? {
        val removed = elements
            .groupingBy { element -> element }
            .eachCount()

        return occurrences
            .entries
            .firstOrNull { (element, count) -> count > removed.getOrDefault(element, 0) }
            ?.key
    }
}
