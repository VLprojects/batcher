package pro.vlprojects.batcher.unit

import pro.vlprojects.batcher.Record
import java.time.Instant

data class TestRecord(
    override val payload: String,
    override val acceptedAt: Instant = Instant.parse("2026-10-21T10:00:00Z"),
) : Record<String>
