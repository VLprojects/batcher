package pro.vlprojects.batcher.overload

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.fallback.Fallback

public class FallbackBackPressure<in R : Record<*>>(
    private val fallback: Fallback<R>,
) : BackPressure<R> {

    override fun deflect(records: Collection<R>): Unit = fallback.handle(records)
}
