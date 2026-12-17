package pro.vlprojects.batcher.unit.writer

import pro.vlprojects.batcher.unit.TestRecord
import pro.vlprojects.batcher.writer.fallback.WritingFallback
import pro.vlprojects.batcher.writer.fallback.WritingFallbackReason

class RecordingWritingFallback : WritingFallback<TestRecord> {

    val handled = mutableListOf<Pair<Collection<TestRecord>, WritingFallbackReason>>()

    override fun handle(records: Collection<TestRecord>, reason: WritingFallbackReason) {
        handled.add(records to reason)
    }
}
