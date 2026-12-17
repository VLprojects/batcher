package pro.vlprojects.batcher.queue

// Read on every enqueue and every scrape: must be cheap.
public interface QueueUsage {
    public val batchCount: Int
}
