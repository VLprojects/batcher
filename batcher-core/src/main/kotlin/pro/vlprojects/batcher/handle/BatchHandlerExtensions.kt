package pro.vlprojects.batcher.handle

import pro.vlprojects.batcher.Record
import pro.vlprojects.batcher.dispatch.BatchHandler
import pro.vlprojects.batcher.handle.recovery.RecoveryPolicy
import pro.vlprojects.batcher.overload.BackPressure
import java.time.Duration
import java.util.concurrent.ThreadFactory

public fun <R : Record<*>> BatchHandler<R>.recovering(policies: List<RecoveryPolicy<R>>): RecoveringBatchHandler<R> =
    RecoveringBatchHandler(this, policies)

public fun <R : Record<*>> RecoveringBatchHandler<R>.async(
    capacity: Int,
    offerTimeout: Duration,
    threadFactory: ThreadFactory,
    policies: List<BackPressure<R>>,
): AsyncBatchHandler<R> = AsyncBatchHandler(this, capacity, offerTimeout, threadFactory, policies)
