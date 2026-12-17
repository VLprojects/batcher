package pro.vlprojects.batcher.buffer.usage

import java.time.Duration

// Read on every policy check and every scrape: must be cheap.
public interface BufferUsage {

    public val recordCount: Int

    public val oldestRecordWait: Duration
}
