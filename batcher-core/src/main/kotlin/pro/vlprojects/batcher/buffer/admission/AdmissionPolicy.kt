package pro.vlprojects.batcher.buffer.admission

import pro.vlprojects.batcher.Record

public interface AdmissionPolicy<in R : Record<*>> {

    public val name: String

    public fun isExceeded(): Boolean

    public fun admits(records: Collection<R>): Boolean
}
