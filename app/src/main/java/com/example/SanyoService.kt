package com.example

// Update: Sel 01/07/2026 22:00 - v3.0.0 | Rab 01/07/2026 - v3.4.0
// ForegroundService: MQTT monitoring latar belakang + notifikasi air + notifikasi + buzzer azan
// v3.1.0: icon notif → water droplet, simpan histori notif ke SharedPrefs, deep link ke notif center
// v3.2.0: suara azan (MediaPlayer) diputar saat waktu solat — jalan walau app tertutup
// v3.3.0: sinkron lintas device via ESP (status MQTT "prayerTimes"+"notifLog") — ESP jadi
//   sumber bersama, ganti deteksi level air lokal (debounce) yg dulu bisa beda antar device
// v3.4.0: azan tahan app ditutup total — AlarmManager exact per waktu solat (AzanScheduler)
//   + BootReceiver restart setelah HP nyala; volume azan pakai stream MEDIA (bisa diatur tombol)
// v3.6.0: tombol "Batal" di notif air kritis/penuh → override relay ke kebalikannya + matikan
//   batas otomatis arah itu (app-only), atur relay dari bilah notifikasi tanpa buka app
// v3.7.0 (Kamis 02/07/2026 15:11): toggle on/off suara azan — guard di playAdzan(), buzzer ESP tetap
// v3.8.0 (Kamis 02/07/2026 15:40): toggle on/off notifikasi; stopAzan() dari tombol notif "Matikan Azan"
//   & tombol volume HP (MediaSession remote VolumeProvider) — berlaku sekali itu, tak sentuh setelan
import android.app.Notification
import android.app.NotificationChannel
import android.app.NotificationManager
import android.app.PendingIntent
import android.app.Service
import android.content.Context
import android.content.Intent
import android.media.AudioAttributes
import android.media.MediaPlayer
import android.os.Build
import android.os.Handler
import android.os.IBinder
import android.os.Looper
import android.util.Log
import androidx.core.app.NotificationCompat
import org.eclipse.paho.client.mqttv3.*
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence

class SanyoService : Service() {

    companion object {
        const val CHANNEL_ONGOING    = "sanyo_ongoing"
        const val CHANNEL_ALERT      = "sanyo_alert"
        const val NOTIF_ONGOING      = 1
        const val NOTIF_WATER        = 2
        const val NOTIF_PRAYER       = 3
        const val PREF_PRAYER        = "prayer_times"
        const val KEY_AZAN_ENABLED   = "azan_enabled" // Kamis 02/07/2026 15:11 - v3.7.0: on/off suara azan
        const val KEY_NOTIF_ENABLED  = "notif_enabled" // Kamis 02/07/2026 15:40 - v3.8.0: on/off notifikasi
        const val PREF_NOTIF_HISTORY = "notif_history"
        const val NOTIF_HISTORY_KEY  = "notifs_json"
        const val ACTION_PLAY_AZAN   = "com.example.PLAY_AZAN"
        const val ACTION_STOP_AZAN   = "com.example.STOP_AZAN" // v3.8.0: matikan azan sekali (notif/volume)
        const val EXTRA_PRAYER_NAME  = "prayer_name"
        const val ACTION_RELAY_CANCEL = "com.example.RELAY_CANCEL" // tombol "Batal" di notif air
        const val EXTRA_CANCEL_TYPE   = "cancel_type"              // "water_low" | "water_high"
        private const val TAG             = "SanyoService"
        private const val BROKER          = "tcp://broker.emqx.io:1883"
        private const val TOPIC_STATUS    = "smartsanyo/riyan123/status"
        private const val TOPIC_CONTROL   = "smartsanyo/riyan123/control"
        private const val PRAYER_INTERVAL = 60_000L // cek tiap 1 menit
    }

    private var mqttClient: MqttClient? = null
    private var adzanPlayer: MediaPlayer? = null
    private var azanSession: android.media.session.MediaSession? = null // v3.8.0: tangkap tombol volume utk stop azan
    private val handler = Handler(Looper.getMainLooper())
    private var lastPrayerFired = ""
    private val prayerNames = listOf("Subuh", "Dzuhur", "Ashar", "Maghrib", "Isya")
    // Dedupe notifLog dari ESP vs notifikasi lokal (mis. checkPrayer() sendiri) —
    // kunci "type_menit", in-memory saja (volatile kalau service restart, sama seperti lastPrayerFired).
    private val notifSeen = LinkedHashSet<String>()
    private fun seenKey(type: String, epochSec: Long) = "${type}_${epochSec / 60}"
    private fun markSeen(key: String) {
        notifSeen.add(key)
        if (notifSeen.size > 40) notifSeen.remove(notifSeen.first())
    }

    private val prayerRunnable = object : Runnable {
        override fun run() {
            checkPrayer()
            handler.postDelayed(this, PRAYER_INTERVAL)
        }
    }

    override fun onCreate() {
        super.onCreate()
        createChannels()
        startForeground(NOTIF_ONGOING, buildOngoing())
        connectMqtt()
        handler.post(prayerRunnable)
        AzanScheduler.scheduleAll(this) // pasang alarm exact tiap waktu solat (tahan app ditutup)
    }

    override fun onStartCommand(intent: Intent?, flags: Int, startId: Int): Int {
        // Dipicu AlarmManager saat waktu solat tiba walau service sempat mati/di-swipe.
        if (intent?.action == ACTION_PLAY_AZAN) {
            val name = intent.getStringExtra(EXTRA_PRAYER_NAME) ?: "Solat"
            firePrayer(name)
            AzanScheduler.scheduleAll(this) // jadwalkan ulang utk besok
        } else if (intent?.action == ACTION_RELAY_CANCEL) {
            handleRelayCancel(intent.getStringExtra(EXTRA_CANCEL_TYPE) ?: "")
        } else if (intent?.action == ACTION_STOP_AZAN) {
            stopAzan() // v3.8.0: dari tombol notif "Matikan Azan" atau tombol volume HP
        }
        return START_STICKY
    }

    // Tombol "Batal" di notif air → override relay ke kebalikannya + matikan batas otomatis
    // arah itu (app-only) supaya ESP tidak auto-trigger ulang. Aktifkan lagi di app bila perlu.
    private fun handleRelayCancel(type: String) {
        when (type) {
            "water_low"  -> { publishOverride("OFF", "OFFENABLED_")
                notify(NOTIF_WATER, "Dibatalkan ✓ — Pompa OFF", "Batas hidup otomatis dimatikan. Aktifkan lagi di app bila perlu.", "info") }
            "water_high" -> { publishOverride("ON", "AUTO_OFF")
                notify(NOTIF_WATER, "Dibatalkan ✓ — Pompa ON", "Batas mati otomatis dimatikan. Aktifkan lagi di app bila perlu.", "info") }
        }
    }

    // Kirim perintah kontrol (QoS 1 — jalur kontrol penting) setelah MQTT siap (tunggu ≤5s).
    private fun publishOverride(vararg payloads: String) = Thread {
        var tries = 0
        while (mqttClient?.isConnected != true && tries++ < 25) Thread.sleep(200)
        payloads.forEach { p ->
            try { mqttClient?.publish(TOPIC_CONTROL, MqttMessage(p.toByteArray()).apply { qos = 1 }) } catch (_: Exception) {}
        }
    }.start()
    override fun onBind(intent: Intent?): IBinder? = null

    override fun onDestroy() {
        handler.removeCallbacks(prayerRunnable)
        try { mqttClient?.disconnect(); mqttClient?.close() } catch (_: Exception) {}
        try { adzanPlayer?.release() } catch (_: Exception) {}
        releaseAzanSession()
        super.onDestroy()
    }

    // ─── MQTT ────────────────────────────────────────────────────────────────

    private val mqttCallback = object : MqttCallback {
        override fun connectionLost(c: Throwable?) {
            Log.w(TAG, "MQTT lost, retry in 10s")
            Thread.sleep(10_000)
            connectMqtt()
        }
        override fun messageArrived(t: String?, m: MqttMessage?) {
            onStatus(m?.toString() ?: return)
        }
        override fun deliveryComplete(t: IMqttDeliveryToken?) {}
    }

    private fun connectMqtt() {
        Thread {
            try {
                val id = "SanyoSvc_" + (100000..999999).random()
                val opts = MqttConnectOptions().apply {
                    isCleanSession = true; connectionTimeout = 10; keepAliveInterval = 30
                }
                mqttClient = MqttClient(BROKER, id, MemoryPersistence()).also {
                    it.setCallback(mqttCallback)
                    it.connect(opts)
                    it.subscribe(TOPIC_STATUS, 0)
                    Log.d(TAG, "MQTT connected")
                }
            } catch (e: Exception) {
                Log.e(TAG, "MQTT connect error: ${e.message}")
            }
        }.start()
    }

    // ESP adalah sumber bersama: status MQTT membawa "prayerTimes" (jadwal solat tersimpan)
    // dan "notifLog" (event air kritis/penuh/solat terakhir) — semua device (App & Web)
    // baca dari sini agar otomatis sinkron, tanpa server sendiri.
    private fun onStatus(payload: String) {
        try {
            val json = org.json.JSONObject(payload)
            json.optJSONObject("prayerTimes")?.let { pt ->
                val prefs = getSharedPreferences(PREF_PRAYER, Context.MODE_PRIVATE).edit()
                pt.keys().forEach { key -> prefs.putString(key, pt.getString(key)) }
                prefs.apply()
                AzanScheduler.scheduleAll(this) // jadwal solat berubah → pasang ulang alarm exact
            }
            json.optJSONArray("notifLog")?.let { mergeNotifLog(it) }
        } catch (_: Exception) {}
    }

    private fun mergeNotifLog(arr: org.json.JSONArray) {
        for (i in 0 until arr.length()) {
            val e = arr.optJSONObject(i) ?: continue
            val epoch = e.optLong("t", 0L)
            if (epoch <= 0L) continue // ESP belum sync NTP saat event ini terjadi — lewati
            val type = e.optString("type")
            val key = seenKey(type, epoch)
            if (notifSeen.contains(key)) continue
            markSeen(key)
            val text = e.optString("text")
            val title = when (type) {
                "water_low"  -> "⚠️ Air Hampir Habis!"
                "water_high" -> "💧 Tangki Hampir Penuh"
                "prayer"     -> "🕌 Waktu Solat"
                else -> "Notifikasi"
            }
            val id = if (type == "prayer") NOTIF_PRAYER else NOTIF_WATER
            notify(id, title, text, type)
        }
    }

    private fun publish(payload: String) = Thread {
        try {
            mqttClient?.publish(TOPIC_CONTROL, MqttMessage(payload.toByteArray()).apply { qos = 0 })
        } catch (_: Exception) {}
    }.start()

    // ─── Prayer Time ─────────────────────────────────────────────────────────

    // Cek per-menit selagi service hidup (cadangan bila alarm exact tak terpasang/terlewat).
    private fun checkPrayer() {
        val prefs = getSharedPreferences(PREF_PRAYER, Context.MODE_PRIVATE)
        val cal = java.util.Calendar.getInstance()
        val now = "%02d:%02d".format(
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE)
        )
        prayerNames.forEach { name ->
            val t = prefs.getString(name, "") ?: return@forEach
            if (t == now) firePrayer(name)
        }
    }

    // Satu pintu bunyi azan — dipakai checkPrayer() (handler) & alarm exact (onStartCommand).
    // Guard lastPrayerFired per (nama, menit) cegah dobel walau kedua jalur menembak barengan.
    private fun firePrayer(name: String) {
        val cal = java.util.Calendar.getInstance()
        val now = "%02d:%02d".format(
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE)
        )
        if (lastPrayerFired == "${name}_$now") return
        lastPrayerFired = "${name}_$now"
        notify(NOTIF_PRAYER, "🕌 Waktu $name", "Waktu $name telah tiba — $now WIB", "prayer")
        markSeen(seenKey("prayer", System.currentTimeMillis() / 1000)) // cegah dobel saat notifLog ESP tiba
        publish("BUZZER_5")
        playAdzan()
        Log.d(TAG, "Prayer: $name at $now — buzzer + azan")
    }

    /** Putar suara azan dari res/raw/adzan.mp3 via stream MEDIA (musik).
     *  v3.4.0: USAGE_MEDIA (bukan ALARM) supaya volume azan bisa diatur tombol volume HP.
     *  ponytail: konsekuensi — azan tidak lagi menembus mode senyap; itu trade-off yang
     *  diminta user (kontrol volume > tembus senyap). Balikkan ke USAGE_ALARM bila mau sebaliknya.
     *  User menaruh file di app/src/main/res/raw/adzan.mp3 — jika belum ada, dilewati
     *  (getIdentifier → 0), buzzer ESP tetap jalan. */
    private fun playAdzan() {
        // Kamis 02/07/2026 15:11 - v3.7.0: hormati toggle on/off suara azan (buzzer ESP tetap jalan)
        if (!getSharedPreferences(PREF_PRAYER, Context.MODE_PRIVATE).getBoolean(KEY_AZAN_ENABLED, true)) {
            Log.d(TAG, "Suara azan dimatikan user — lewati audio"); return
        }
        val resId = resources.getIdentifier("adzan", "raw", packageName)
        if (resId == 0) { Log.w(TAG, "res/raw/adzan.mp3 belum ada — lewati audio azan"); return }
        try {
            adzanPlayer?.release()
            val afd = resources.openRawResourceFd(resId) ?: return
            adzanPlayer = MediaPlayer().apply {
                setAudioAttributes(
                    AudioAttributes.Builder()
                        .setUsage(AudioAttributes.USAGE_MEDIA)
                        .setContentType(AudioAttributes.CONTENT_TYPE_MUSIC)
                        .build()
                )
                setDataSource(afd.fileDescriptor, afd.startOffset, afd.length)
                afd.close()
                setOnCompletionListener { it.release(); adzanPlayer = null; releaseAzanSession() }
                prepare()
                start()
            }
            setupAzanVolumeCatcher() // v3.8.0: tekan tombol volume apa pun → stop azan (walau app di background)
        } catch (e: Exception) { Log.e(TAG, "azan play error: ${e.message}") }
    }

    /** v3.8.0 (Kamis 02/07/2026 15:40): MediaSession dgn remote VolumeProvider — saat azan main,
     *  tekan tombol volume (naik/turun) langsung STOP azan, bukan ubah volume. Jalan di background.
     *  ponytail: bila app media lain sedang prioritas, tombol volume bisa tak dirutekan ke sini —
     *  itu batasan Android; tombol "Matikan Azan" di notifikasi tetap jalur andal. */
    private fun setupAzanVolumeCatcher() {
        try {
            releaseAzanSession()
            val vp = object : android.media.VolumeProvider(
                android.media.VolumeProvider.VOLUME_CONTROL_RELATIVE, 100, 50
            ) {
                override fun onAdjustVolume(direction: Int) { handler.post { stopAzan() } }
            }
            azanSession = android.media.session.MediaSession(this, "azan").apply {
                setPlaybackToRemote(vp)
                isActive = true
            }
        } catch (e: Exception) { Log.e(TAG, "azan volume catcher: ${e.message}") }
    }

    private fun releaseAzanSession() {
        try { azanSession?.isActive = false; azanSession?.release() } catch (_: Exception) {}
        azanSession = null
    }

    /** Stop azan yang sedang berputar + bersihkan notifikasinya. Dipakai tombol notif & tombol volume. */
    private fun stopAzan() {
        try { adzanPlayer?.release() } catch (_: Exception) {}
        adzanPlayer = null
        releaseAzanSession()
        try { getSystemService(NotificationManager::class.java).cancel(NOTIF_PRAYER) } catch (_: Exception) {}
        Log.d(TAG, "Azan dihentikan (tombol notif/volume)")
    }

    // ─── Notifications ───────────────────────────────────────────────────────

    private fun createChannels() {
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) {
            val nm = getSystemService(NotificationManager::class.java)
            nm.createNotificationChannel(NotificationChannel(
                CHANNEL_ONGOING, "Sanyo Aktif", NotificationManager.IMPORTANCE_LOW
            ))
            nm.createNotificationChannel(NotificationChannel(
                CHANNEL_ALERT, "Notifikasi Sanyo", NotificationManager.IMPORTANCE_HIGH
            ).apply { enableVibration(true) })
        }
    }

    private fun buildOngoing(): Notification {
        val pi = PendingIntent.getActivity(
            this, 0, Intent(this, MainActivity::class.java),
            PendingIntent.FLAG_IMMUTABLE
        )
        return NotificationCompat.Builder(this, CHANNEL_ONGOING)
            .setContentTitle("Smart Sanyo Control")
            .setContentText("Monitoring air & jadwal salat aktif")
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setOngoing(true).setContentIntent(pi).build()
    }

    private fun notify(id: Int, title: String, text: String, type: String = "") {
        saveNotifHistory(title, text, type) // riwayat tetap disimpan agar Pusat Notifikasi in-app lengkap
        // v3.8.0: toggle on/off notifikasi — kalau off, jangan tampilkan notif sistem (riwayat tetap)
        if (!getSharedPreferences(PREF_PRAYER, Context.MODE_PRIVATE).getBoolean(KEY_NOTIF_ENABLED, true)) return
        val i = Intent(this, MainActivity::class.java).apply {
            flags = Intent.FLAG_ACTIVITY_SINGLE_TOP
            if (type.isNotEmpty()) putExtra("notif_type", type)
        }
        val pi = PendingIntent.getActivity(
            this, id, i,
            PendingIntent.FLAG_IMMUTABLE or PendingIntent.FLAG_UPDATE_CURRENT
        )
        val b = NotificationCompat.Builder(this, CHANNEL_ALERT)
            .setContentTitle(title).setContentText(text)
            .setStyle(NotificationCompat.BigTextStyle().bigText(text))
            .setSmallIcon(R.drawable.ic_launcher_foreground)
            .setAutoCancel(true).setContentIntent(pi)
        // v3.6.0: tombol "Batal" hanya utk notif auto air — override relay tanpa buka app.
        if (type == "water_low" || type == "water_high") {
            val label = if (type == "water_low") "Batal (pompa OFF)" else "Batal (pompa ON)"
            val reqCode = if (type == "water_low") 5100 else 5101
            val ci = Intent(this, RelayCancelReceiver::class.java).apply {
                action = ACTION_RELAY_CANCEL
                putExtra(EXTRA_CANCEL_TYPE, type)
            }
            var f = PendingIntent.FLAG_UPDATE_CURRENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) f = f or PendingIntent.FLAG_IMMUTABLE
            val cpi = PendingIntent.getBroadcast(this, reqCode, ci, f)
            b.addAction(android.R.drawable.ic_menu_close_clear_cancel, label, cpi)
        }
        // v3.8.0: tombol "Matikan Azan" di notif solat — stop azan sekali itu tanpa buka app
        if (type == "prayer") {
            val si = Intent(this, AzanStopReceiver::class.java).apply { action = ACTION_STOP_AZAN }
            var f = PendingIntent.FLAG_UPDATE_CURRENT
            if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.M) f = f or PendingIntent.FLAG_IMMUTABLE
            val spi = PendingIntent.getBroadcast(this, 5200, si, f)
            b.addAction(android.R.drawable.ic_lock_silent_mode, "Matikan Azan", spi)
        }
        getSystemService(NotificationManager::class.java).notify(id, b.build())
    }

    private fun saveNotifHistory(title: String, text: String, type: String) {
        try {
            val prefs = getSharedPreferences(PREF_NOTIF_HISTORY, Context.MODE_PRIVATE)
            val arr = try { org.json.JSONArray(prefs.getString(NOTIF_HISTORY_KEY, "[]")) } catch (_: Exception) { org.json.JSONArray() }
            arr.put(org.json.JSONObject().apply {
                put("title", title); put("text", text)
                put("type", type); put("time", System.currentTimeMillis())
            })
            val trimmed = if (arr.length() > 30) {
                org.json.JSONArray().also { t -> for (i in arr.length() - 30 until arr.length()) t.put(arr.get(i)) }
            } else arr
            prefs.edit().putString(NOTIF_HISTORY_KEY, trimmed.toString()).apply()
        } catch (_: Exception) {}
    }
}
