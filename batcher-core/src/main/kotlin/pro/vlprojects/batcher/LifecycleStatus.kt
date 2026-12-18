package pro.vlprojects.batcher

internal enum class LifecycleStatus {
    PENDING,
    PROCESSING,
    STOPPED,
    ;

    fun isProcessing() = this == PROCESSING

    fun isNotProcessing() = this != PROCESSING

    fun allows(next: LifecycleStatus) = next in TRANSITIONS.getValue(this)

    fun transit(to: LifecycleStatus): LifecycleStatus {
        check(allows(to)) { "Lifecycle status transition is not allowed, [from: $this, to: $to]" }

        return to
    }

    private companion object {
        private val TRANSITIONS = mapOf(
            PENDING to setOf(PROCESSING, STOPPED),
            PROCESSING to setOf(STOPPED),
            STOPPED to emptySet(),
        )
    }
}
