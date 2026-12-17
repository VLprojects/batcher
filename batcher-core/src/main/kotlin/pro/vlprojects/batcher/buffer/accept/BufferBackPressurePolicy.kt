package pro.vlprojects.batcher.buffer.accept

import pro.vlprojects.batcher.usage.UsageMeasurable

public interface BufferBackPressurePolicy<in U : UsageMeasurable> {
    public val name: String

    public fun requiresBackPressure(buffer: U): Boolean
}
