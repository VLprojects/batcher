package pro.vlprojects.batcher.buffer.metric

public enum class PolicyCheckStatus {

    BATCH_DISPATCHED,
    NOT_DUE,
    BUFFER_EMPTY,
    FAILED,
}
