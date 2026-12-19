package pro.vlprojects.batcher

public interface Lifecycle {

    public fun start()

    public fun stop()

    // Public only because an interface holds it: callers never see a status, its owner alone moves it.
    public enum class Status {
        PENDING,
        PROCESSING,
        STOPPED,
        ;

        internal fun isProcessing() = this == PROCESSING

        internal fun isNotProcessing() = this != PROCESSING

        internal fun allows(next: Status) = next in TRANSITIONS.getValue(this)

        internal fun transit(to: Status): Status {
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
}
