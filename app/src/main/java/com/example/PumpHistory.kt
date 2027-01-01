package com.example

import org.json.JSONArray
import org.json.JSONObject

/** Riwayat pompa & air, dicatat SanyoService dari status MQTT. Celah saat HP mati memang tak tercatat. */
object PumpHistory {
    private const val GAP_MS = 120_000L       // tak ada status selama ini = sesi dianggap putus
    private const val SAMPLE_MS = 300_000L    // satu titik grafik tiap 5 menit
    private const val MAX_SAMPLES = 2016      // 7 hari; ponytail: JSON ~60 KB ditulis tiap 30 dtk, pindah ke berkas bila terasa
    private const val MAX_DAYS = 62
    private const val MAX_SESSIONS = 50

    data class Session(var on: Long, var off: Long, var open: Boolean)
    data class Sample(val t: Long, val level: Int)
    class Log(val sessions: MutableList<Session> = mutableListOf(), val samples: MutableList<Sample> = mutableListOf(),
              val days: java.util.TreeMap<String, Long> = java.util.TreeMap()) // yyyy-MM-dd -> lama pompa menyala (ms)

    private fun hari(t: Long) = java.text.SimpleDateFormat("yyyy-MM-dd", java.util.Locale.US).format(java.util.Date(t))

    private fun tambahHari(log: Log, t: Long, ms: Long) {
        if (ms <= 0) return
        log.days.merge(hari(t), ms) { a, b -> a + b }
        while (log.days.size > MAX_DAYS) log.days.pollFirstEntry()
    }

    /** Catat satu status. level null = sensor lepas. Mengembalikan lama pompa menyala terus (ms). */
    fun track(log: Log, now: Long, pumpOn: Boolean, level: Int?): Long {
        var cur = log.sessions.lastOrNull()?.takeIf { it.open }
        if (cur != null && now - cur.off > GAP_MS) { cur.open = false; cur = null }
        if (pumpOn) {
            if (cur == null) { cur = Session(now, now, true); log.sessions.add(cur) }
            tambahHari(log, now, now - cur.off)
            cur.off = now
        } else if (cur != null) {
            tambahHari(log, now, now - cur.off)
            cur.off = now; cur.open = false; cur = null
        }
        if (level != null && now - (log.samples.lastOrNull()?.t ?: 0L) >= SAMPLE_MS) log.samples.add(Sample(now, level))
        while (log.sessions.size > MAX_SESSIONS) log.sessions.removeAt(0)
        while (log.samples.size > MAX_SAMPLES) log.samples.removeAt(0)
        return cur?.let { now - it.on } ?: 0L
    }

    fun toJson(log: Log): String = JSONObject()
        .put("sessions", JSONArray(log.sessions.map { JSONObject().put("on", it.on).put("off", it.off).put("open", it.open) }))
        .put("samples", JSONArray(log.samples.map { JSONObject().put("t", it.t).put("level", it.level) }))
        .put("days", JSONObject(log.days as Map<*, *>))
        .toString()

    fun fromJson(json: String?): Log = try {
        val o = JSONObject(json ?: "{}")
        val log = Log()
        o.optJSONArray("sessions")?.let { a -> for (i in 0 until a.length()) a.getJSONObject(i).let { log.sessions.add(Session(it.getLong("on"), it.getLong("off"), it.optBoolean("open"))) } }
        o.optJSONArray("samples")?.let { a -> for (i in 0 until a.length()) a.getJSONObject(i).let { log.samples.add(Sample(it.getLong("t"), it.getInt("level"))) } }
        o.optJSONObject("days")?.let { d -> d.keys().forEach { log.days[it] = d.getLong(it) } }
        log
    } catch (_: Exception) { Log() }
}
