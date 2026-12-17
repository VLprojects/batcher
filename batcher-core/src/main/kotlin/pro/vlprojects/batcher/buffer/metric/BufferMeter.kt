package pro.vlprojects.batcher.buffer.metric

import pro.vlprojects.batcher.buffer.accept.BufferBackPressurePolicy
import pro.vlprojects.batcher.buffer.dispatch.DispatchPolicy
import java.time.Duration

public interface BufferMeter {

    public fun incrementRecordAccepting(recordCount: Int, status: AcceptanceStatus) {}

    public fun watchBufferedRecords(recordCount: () -> Int) {}

    public fun watchOldestRecordWait(wait: () -> Duration) {}

    public fun incrementBatchDispatching(policy: DispatchPolicy<*>) {}

    public fun incrementBatchDispatchingOnClose() {}

    public fun incrementBackPressureApplying(recordCount: Int, policy: BufferBackPressurePolicy<*>) {}

    public fun incrementPolicyChecking(policy: DispatchPolicy<*>, status: PolicyCheckStatus) {}
}
