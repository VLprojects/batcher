package pro.vlprojects.batcher.buffer.dispatch

import pro.vlprojects.batcher.usage.UsageMeasurable
import java.time.Duration

public interface DispatchPolicy<in U : UsageMeasurable> {

    public val name: String

    public val checkInterval: Duration

    public fun requiresDispatch(buffer: U): Boolean
}
