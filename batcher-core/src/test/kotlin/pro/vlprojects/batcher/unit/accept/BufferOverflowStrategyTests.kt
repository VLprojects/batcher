package pro.vlprojects.batcher.unit.accept

import org.junit.jupiter.api.Assertions.assertEquals
import org.junit.jupiter.api.Test
import org.junit.jupiter.api.assertThrows
import pro.vlprojects.batcher.accept.overflow.BufferOverflowStrategy
import java.time.Duration

class BufferOverflowStrategyTests {

    @Test
    fun `a block keeps its timeout`() {
        val strategy = BufferOverflowStrategy.Block(timeout = Duration.ofSeconds(1))

        assertEquals(Duration.ofSeconds(1), strategy.timeout)
    }

    @Test
    fun `a block timeout must be positive`() {
        assertThrows<IllegalArgumentException> { BufferOverflowStrategy.Block(timeout = Duration.ZERO) }
    }
}
