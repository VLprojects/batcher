package pro.vlprojects.batcher.buffer.usage

import pro.vlprojects.batcher.usage.UsageMeasurable

public interface RecordCountMeasurable : UsageMeasurable {
    // Read on every scrape too: must be cheap.
    public fun countRecords(): Int
}
