package pro.vlprojects.batcher.writer

import pro.vlprojects.batcher.Batch
import pro.vlprojects.batcher.Record

public interface BatchWriter<in R : Record<*>> {
    public fun persist(batch: Batch<R>)

    public fun persist(record: R)
}
