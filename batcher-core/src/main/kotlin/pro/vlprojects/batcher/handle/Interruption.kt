package pro.vlprojects.batcher.handle

// A catch clears the interrupt flag: whoever interrupted the thread must still see it.
internal fun Throwable.restoreInterruption() {
    if (this is InterruptedException) {
        Thread.currentThread().interrupt()
    }
}
