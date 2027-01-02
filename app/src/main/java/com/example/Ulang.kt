package com.example

/** Ulangi [coba] tiap [jedaMs] sampai berhasil atau [lanjut] false. Dipakai penyambungan MQTT. */
fun ulangSampaiBerhasil(lanjut: () -> Boolean, jedaMs: Long = 5_000, coba: () -> Unit) {
    while (lanjut()) {
        try {
            coba()
            return
        } catch (e: Exception) {
            Thread.sleep(jedaMs)
        }
    }
}
