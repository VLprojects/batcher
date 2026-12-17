package pro.vlprojects.batcher.queue.metric

public interface QueueMeter {
    public fun watchWritingQueue(batchCount: () -> Int) {}
}
