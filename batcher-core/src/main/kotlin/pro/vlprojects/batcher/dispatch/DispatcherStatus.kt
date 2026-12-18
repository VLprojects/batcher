package pro.vlprojects.batcher.dispatch

internal enum class DispatcherStatus {
    PENDING,
    DISPATCHING,
    CLOSED,
    ;

    fun isDispatching() = this == DISPATCHING

    fun allows(next: DispatcherStatus) = next in TRANSITIONS.getValue(this)

    fun transit(to: DispatcherStatus): DispatcherStatus {
        check(allows(to)) { "Dispatcher status transition is not allowed, [from: $this, to: $to]" }

        return to
    }

    private companion object {
        private val TRANSITIONS = mapOf(
            PENDING to setOf(DISPATCHING, CLOSED),
            DISPATCHING to setOf(CLOSED),
            CLOSED to emptySet(),
        )
    }
}
