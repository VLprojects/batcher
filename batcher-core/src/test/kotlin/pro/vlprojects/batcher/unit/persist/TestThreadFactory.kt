package pro.vlprojects.batcher.unit.persist

fun testThreadFactory() = Thread
    .ofPlatform()
    .daemon()
    .name("test-persist")
    .factory()
