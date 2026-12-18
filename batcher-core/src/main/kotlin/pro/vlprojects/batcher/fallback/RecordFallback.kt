package pro.vlprojects.batcher.fallback

import pro.vlprojects.batcher.Record

// A throw hands the records back to the caller; a return means they are kept elsewhere or dropped on purpose.
public interface RecordFallback<in R : Record<*>> {
    public fun handle(records: Collection<R>)
}
