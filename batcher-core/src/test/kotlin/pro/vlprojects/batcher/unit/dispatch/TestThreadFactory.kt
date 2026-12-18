package pro.vlprojects.batcher.unit.dispatch

fun testThreadFactory() = Thread
    .ofPlatform()
    .daemon()
    .name("test-dispatch")
    .factory()
