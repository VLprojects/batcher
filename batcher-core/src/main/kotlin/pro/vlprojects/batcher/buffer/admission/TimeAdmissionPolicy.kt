package pro.vlprojects.batcher.buffer.admission

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.buffer.usage.TimeUsage
import java.time.Duration

public class TimeAdmissionPolicy(
    private val usage: TimeUsage,
    public val threshold: Duration,
) : AdmissionPolicy<Record<*>> {

    override val name: String = "time"

    override fun isExceeded(): Boolean = usage.measure() > threshold

    override fun admits(records: Collection<Record<*>>): Boolean = usage.estimate(add = records) <= threshold
}
