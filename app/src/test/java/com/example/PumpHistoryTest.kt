package com.example

import org.junit.Assert.assertEquals
import org.junit.Test

class PumpHistoryTest {
    @Test fun sesiSampelDanCelah() {
        val log = PumpHistory.Log()
        val t = 1_000_000_000L
        assertEquals(0L, PumpHistory.track(log, t, true, 50))
        assertEquals(60_000L, PumpHistory.track(log, t + 60_000, true, 55))
        assertEquals(0L, PumpHistory.track(log, t + 90_000, false, 60))
        assertEquals(false, log.sessions.single().open)
        assertEquals(90_000L, log.days.values.sum()) // total hari ini ikut tercatat
        assertEquals(1, log.samples.size) // belum 5 menit
        // celah panjang: sesi lama ditutup di status terakhir, bukan dihitung menyala terus
        PumpHistory.track(log, t + 400_000, true, null)
        assertEquals(0L, PumpHistory.track(log, t + 4_000_000, true, 70))
        assertEquals(3, log.sessions.size)
        assertEquals(t + 400_000, log.sessions[1].off)
        assertEquals(2, log.samples.size) // level null tak dicatat
    }
}
