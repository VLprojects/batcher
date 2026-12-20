package pro.vlprojects.batcher.unit.handle

fun testThreadFactory() = Thread
    .ofPlatform()
    .daemon()
    .name("test-handle")
    .factory()
