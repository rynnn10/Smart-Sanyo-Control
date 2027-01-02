package com.example

import org.junit.Assert.assertEquals
import org.junit.Test

class UlangTest {
    @Test
    fun gagalBeberapaKaliTetapDicobaSampaiBerhasil() {
        var n = 0
        ulangSampaiBerhasil({ true }, 0) { if (++n < 3) throw java.io.IOException("belum ada internet") }
        assertEquals(3, n)
    }

    @Test
    fun berhentiKalauSudahTidakDiminta() {
        var n = 0
        ulangSampaiBerhasil({ n < 2 }, 0) { n++; throw java.io.IOException("putus") }
        assertEquals(2, n)
    }
}
