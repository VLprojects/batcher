package pro.vlprojects.batcher.buffer.usage

import java.time.Duration

public interface RecordWaitUsage : BufferUsage {
    public fun measureMaxRecordWait(): Duration
}
