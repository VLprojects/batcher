package pro.vlprojects.batcher.unit

import java.time.Clock
import java.time.Duration
import java.time.Instant
import java.time.ZoneId
import java.time.ZoneOffset

class AdjustableClock(
    private var now: Instant = Instant.parse("2026-10-21T10:00:00Z"),
) : Clock() {

    override fun instant() = now

    override fun getZone(): ZoneId = ZoneOffset.UTC

    override fun withZone(zone: ZoneId) = this

    fun advance(duration: Duration) {
        now = now.plus(duration)
    }
}
