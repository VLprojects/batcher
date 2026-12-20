package pro.vlprojects.batcher.overload

import pro.vlprojects.batcher.Record

// Takes the records a full stage turned away; a throw passes them to the next back pressure.
public interface BackPressure<in R : Record<*>> {
    public fun deflect(records: Collection<R>)
}
