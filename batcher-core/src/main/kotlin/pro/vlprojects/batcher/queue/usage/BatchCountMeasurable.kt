package pro.vlprojects.batcher.queue.usage

import pro.vlprojects.batcher.usage.UsageMeasurable

public interface BatchCountMeasurable : UsageMeasurable {
    // Read on every scrape too: must be cheap.
    public fun countBatches(): Int
}
