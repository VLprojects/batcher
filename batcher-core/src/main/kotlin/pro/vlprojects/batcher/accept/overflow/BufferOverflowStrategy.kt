package pro.vlprojects.batcher.accept.overflow

import java.time.Duration

// Sealed: the batcher carries out each strategy itself, so it has to know every one of them.
public sealed interface BufferOverflowStrategy {

    public data object Reject : BufferOverflowStrategy

    public class Block(
        public val timeout: Duration,
    ) : BufferOverflowStrategy {

        init {
            require(timeout.isPositive) { "Block timeout must be positive, [timeout: $timeout]" }
        }

        override fun toString(): String = "Block[timeout: $timeout]"
    }
}
