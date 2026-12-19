package pro.vlprojects.batcher.handle

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.overflow.OverflowPolicy
import pro.vlprojects.batcher.handle.recovery.RecoveryPolicy
import java.util.concurrent.ThreadFactory

public fun <R : Record<*>> BatchHandler<R>.recovering(policies: List<RecoveryPolicy<R>>): RecoveringBatchHandler<R> =
    RecoveringBatchHandler(this, policies)

public fun <R : Record<*>> RecoveringBatchHandler<R>.async(
    capacity: Int,
    threadFactory: ThreadFactory,
    policies: List<OverflowPolicy<R>>,
): AsyncBatchHandler<R> = AsyncBatchHandler(this, capacity, threadFactory, policies)
