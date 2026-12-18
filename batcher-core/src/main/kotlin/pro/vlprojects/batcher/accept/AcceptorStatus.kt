package pro.vlprojects.batcher.accept

internal enum class AcceptorStatus {
    PENDING,
    ACCEPTING,
    STOPPED,
    ;

    fun isAccepting() = this == ACCEPTING

    fun allows(next: AcceptorStatus) = next in TRANSITIONS.getValue(this)

    fun transit(to: AcceptorStatus): AcceptorStatus {
        check(allows(to)) { "Acceptor status transition is not allowed, [from: $this, to: $to]" }

        return to
    }

    private companion object {
        private val TRANSITIONS = mapOf(
            PENDING to setOf(ACCEPTING, STOPPED),
            ACCEPTING to setOf(STOPPED),
            STOPPED to emptySet(),
        )
    }
}
