package pro.vlprojects.batcher.writer.metric

public enum class RecordWritingStatus {

    PERSISTED,
    SENT_TO_FALLBACK,
    LOST,
}
