package pro.vlprojects.batcher.accept.usage

import java.time.Duration

public interface RecordWaitUsage : BufferUsage {
    public fun measureMaxRecordWait(): Duration
}
