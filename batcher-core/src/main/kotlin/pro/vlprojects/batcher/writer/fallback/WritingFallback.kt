package pro.vlprojects.batcher.writer.fallback

import pro.vlprojects.batcher.Record

// A throw counts the records as lost.
public fun interface WritingFallback<in R : Record<*>> {
    public fun handle(records: Collection<R>, reason: WritingFallbackReason)

    public fun handle(record: R, reason: WritingFallbackReason): Unit = listOf(record)
        .let { records -> handle(records, reason) }
}
