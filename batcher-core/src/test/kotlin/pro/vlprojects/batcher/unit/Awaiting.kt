package pro.vlprojects.batcher.unit

import org.junit.jupiter.api.Assertions.assertTrue

fun awaitUntil(condition: () -> Boolean) {
    val deadline = System.nanoTime() + 5_000_000_000

    while (!condition() && System.nanoTime() < deadline) {
        Thread.sleep(5)
    }

    assertTrue(condition())
}
