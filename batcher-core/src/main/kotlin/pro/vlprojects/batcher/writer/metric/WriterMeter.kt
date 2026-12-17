package pro.vlprojects.batcher.writer.metric

import java.time.Duration

public interface WriterMeter {
    public fun incrementBatchWriting(mode: WriteMode, duration: Duration) {}

    public fun incrementRecordWriting(recordCount: Int, status: RecordWritingStatus) {}
}
