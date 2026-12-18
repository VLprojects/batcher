package pro.vlprojects.batcher.dispatch.policy

public interface DispatchPolicy {

    public val name: String

    public fun isReady(): Boolean
}
