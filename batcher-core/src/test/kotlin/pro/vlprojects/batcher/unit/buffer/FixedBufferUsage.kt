package pro.vlprojects.batcher.unit.buffer

import pro.vlprojects.batcher.buffer.BufferUsage
import java.time.Duration

class FixedBufferUsage(
    override val recordCount: Int = 0,
    override val oldestRecordWait: Duration = Duration.ZERO,
) : BufferUsage
