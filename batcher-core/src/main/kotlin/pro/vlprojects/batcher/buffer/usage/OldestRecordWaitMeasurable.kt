package pro.vlprojects.batcher.buffer.usage

import pro.vlprojects.batcher.usage.UsageMeasurable
import java.time.Duration

public interface OldestRecordWaitMeasurable : UsageMeasurable {
    // Read on every scrape too: must be cheap.
    public fun measureOldestRecordWait(): Duration
}
