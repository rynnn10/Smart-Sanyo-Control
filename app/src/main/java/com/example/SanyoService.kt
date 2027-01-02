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
// v3.12.0 (Jumat 10/07/2026): fix akar azan dobel — guard firePrayer() diganti per (nama,MENIT)
//   jadi per (nama,HARI); guard lama jebol saat offset jadwal solat digeser ulang setelah azan tiba
// v3.15.0 (Jumat 10/07/2026): fix akar tombol volume belum bisa matikan azan saat app lagi
//   dibuka (foreground) — Activity window mencuri tombol volume duluan, MediaSession remote
//   VolumeProvider di service tak pernah terpanggil. azanPlaying flag + MainActivity.dispatchKeyEvent()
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
        const val KEY_BUZZER_ENABLED = "buzzer_enabled" // Minggu 05/07/2026 - v3.11.0: on/off buzzer ESP
        const val KEY_MAX_RUN        = "max_run_min" // v3.18.0: pemutus pompa (menit, 0 = mati)
        const val PREF_HISTORY       = "pump_history"
        const val PREF_NOTIF_HISTORY = "notif_history"
        const val NOTIF_HISTORY_KEY  = "notifs_json"
        const val ACTION_PLAY_AZAN   = "com.example.PLAY_AZAN"
        const val ACTION_STOP_AZAN   = "com.example.STOP_AZAN" // v3.8.0: matikan azan sekali (notif/volume)
        const val EXTRA_PRAYER_NAME  = "prayer_name"
        const val ACTION_RELAY_CANCEL = "com.example.RELAY_CANCEL" // tombol "Batal" di notif air
        const val EXTRA_CANCEL_TYPE   = "cancel_type"              // "water_low" | "water_high"
        const val ACTION_TOGGLE_PUMP  = "com.example.TOGGLE_PUMP"  // tombol di widget layar utama
        private const val OFFLINE_MS  = 600_000L
        // Jumat 10/07/2026 - v3.15.0: dibaca MainActivity.dispatchKeyEvent() — MediaSession
        // remote VolumeProvider di bawah cuma kena kalau TIDAK ada Activity foreground yang
        // mencuri tombol volume lebih dulu. Saat app sedang dibuka (kasus paling umum saat
        // azan bunyi), Activity window Android menangkap tombol volume duluan dan langsung
        // menyetel volume STREAM_MUSIC secara default (karena azan memang sedang main di situ)
        // — VolumeProvider di service tak pernah terpanggil. Flag ini kasih MainActivity cara
        // tahu "azan sedang main" tanpa perlu bind ke service, lalu ia yang stop duluan.
        @Volatile var azanPlaying = false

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
    private var pumpLog: PumpHistory.Log? = null
    private var lastHistorySave = 0L
    private var lastPumpOn = false
    private var lastCutAt = 0L
    private var volumeAzan: android.content.BroadcastReceiver? = null
    private var lastStatusAt = System.currentTimeMillis()
    private var offlineNotified = false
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
            checkOffline()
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
        } else if (intent?.action == ACTION_TOGGLE_PUMP) {
            togglePump()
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

    // Tombol widget: balik keadaan terakhir yang diketahui; status basi tidak ditebak.
    private fun togglePump() {
        val w = getSharedPreferences(SanyoWidget.PREF, Context.MODE_PRIVATE)
        if (System.currentTimeMillis() - w.getLong("at", 0L) > 90_000) {
            android.widget.Toast.makeText(this, "Alat belum terhubung, buka aplikasi dulu", android.widget.Toast.LENGTH_SHORT).show()
            return
        }
        publishOverride(if (w.getBoolean("pump", false)) "OFF" else "ON")
    }

    private fun checkOffline() {
        if (offlineNotified || mqttClient?.isConnected != true) return // HP sendiri tanpa internet: jangan salahkan alat
        if (System.currentTimeMillis() - lastStatusAt < OFFLINE_MS) return
        offlineNotified = true
        notify(NOTIF_WATER, "📡 Alat Offline", "Tidak ada kabar dari alat lebih dari 10 menit. Cek listrik dan WiFi.", "offline")
    }

    override fun onDestroy() {
        berhenti = true
        handler.removeCallbacks(prayerRunnable)
        try { mqttClient?.disconnect(); mqttClient?.close() } catch (_: Exception) {}
        try { adzanPlayer?.release() } catch (_: Exception) {}
        azanPlaying = false
        releaseAzanSession()
        super.onDestroy()
    }

    // ─── MQTT ────────────────────────────────────────────────────────────────

    private val mqttCallback = object : MqttCallback {
        override fun connectionLost(c: Throwable?) {
            Log.w(TAG, "MQTT lost, reconnecting")
            if (!berhenti) connectMqtt()
        }
        override fun messageArrived(t: String?, m: MqttMessage?) {
            onStatus(m?.toString() ?: return)
        }
        override fun deliveryComplete(t: IMqttDeliveryToken?) {}
    }

    @Volatile private var berhenti = false

    // Diulang sampai tersambung: tanpa ini satu kegagalan mematikan azan-sinkron dan notifikasi air
    private fun connectMqtt() {
        Thread {
            ulangSampaiBerhasil({ !berhenti }) {
                val id = "SanyoSvc_" + (100000..999999).random()
                val opts = MqttConnectOptions().apply {
                    isCleanSession = true; connectionTimeout = 10; keepAliveInterval = 30
                }
                val baru = MqttClient(BROKER, id, MemoryPersistence())
                try {
                    baru.setCallback(mqttCallback)
                    baru.connect(opts)
                    baru.subscribe(TOPIC_STATUS, 0)
                } catch (e: Exception) {
                    Log.e(TAG, "MQTT connect error: ${e.message}")
                    try { baru.close() } catch (_: Exception) {}
                    throw e
                }
                mqttClient = baru
                lastStatusAt = System.currentTimeMillis() // hitung 10 menit dari sambungan ini
                Log.d(TAG, "MQTT connected")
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
            if (json.has("pumpStatus")) {
                lastStatusAt = System.currentTimeMillis()
                offlineNotified = false
                recordPump(json)
                val level = if (json.optBoolean("sensorOk", true) && json.has("waterLevel")) json.optInt("waterLevel") else -1
                SanyoWidget.update(this, level, json.optBoolean("pumpStatus"))
            }
        } catch (_: Exception) {}
    }

    // v3.18.0: catat riwayat + pemutus lama menyala (juga jalan untuk firmware lama).
    private fun recordPump(json: org.json.JSONObject) {
        val prefs = getSharedPreferences(PREF_HISTORY, Context.MODE_PRIVATE)
        val log = pumpLog ?: PumpHistory.fromJson(prefs.getString("json", null)).also { pumpLog = it }
        val on = json.optBoolean("pumpStatus")
        val level = if (json.optBoolean("sensorOk", true) && json.has("waterLevel")) json.optInt("waterLevel") else null
        val now = System.currentTimeMillis()
        val onFor = PumpHistory.track(log, now, on, level)
        if (on != lastPumpOn || now - lastHistorySave > 30_000) {
            lastPumpOn = on; lastHistorySave = now
            prefs.edit().putString("json", PumpHistory.toJson(log)).apply()
        }
        val max = getSharedPreferences(PREF_PRAYER, Context.MODE_PRIVATE).getInt(KEY_MAX_RUN, 0)
        if (max > 0 && onFor >= max * 60_000L && now - lastCutAt > 60_000) {
            lastCutAt = now
            publishOverride("OFF", "OFFENABLED_") // auto ON dimatikan supaya tak langsung hidup lagi
            markSeen(seenKey("max_run", now / 1000))
            notify(NOTIF_WATER, "⏱️ Pompa Diputus", "Menyala lebih dari $max menit. Batas hidup otomatis dimatikan.", "max_run")
        }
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
                "timer"      -> "⏱️ Timer Selesai"
                "max_run"    -> "⏱️ Pompa Diputus"
                "dry_run"    -> "🚱 Air Tidak Naik"
                "sensor"     -> "⚠️ Sensor Bermasalah"
                "listrik"    -> "⚡ Listrik"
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
    // Jumat 10/07/2026 - v3.12.0: guard per (nama, HARI) bukan per menit — akar masalah azan
    // dobel: fetchPrayerTimes() jalan tiap app dibuka (v3.11.1) lalu reapply offset tersimpan
    // (v3.10.0) menggeser jadwal MAJU, prayerTimes baru itu disiarkan ulang ke ESP → app terima
    // via onStatus() → AzanScheduler.scheduleAll() pasang alarm exact BARU hari itu juga (karena
    // waktu barunya masih di masa depan relatif "sekarang"), padahal solat itu sudah azan duluan
    // di jam lamanya. Guard menit lama cuma cegah dobel di menit yang SAMA, tak menutup celah
    // ini. Guard harian menutup total: sekali azan utk satu nama solat per hari, titik.
    private fun firePrayer(name: String) {
        val cal = java.util.Calendar.getInstance()
        val today = "%04d%02d%02d".format(
            cal.get(java.util.Calendar.YEAR),
            cal.get(java.util.Calendar.MONTH),
            cal.get(java.util.Calendar.DAY_OF_MONTH)
        )
        if (lastPrayerFired == "${name}_$today") return
        lastPrayerFired = "${name}_$today"
        val now = "%02d:%02d".format(
            cal.get(java.util.Calendar.HOUR_OF_DAY),
            cal.get(java.util.Calendar.MINUTE)
        )
        notify(NOTIF_PRAYER, "🕌 Waktu $name", "Waktu $name telah tiba — $now WIB", "prayer")
        markSeen(seenKey("prayer", System.currentTimeMillis() / 1000)) // cegah dobel saat notifLog ESP tiba
        // Minggu 05/07/2026 - v3.11.0: hormati toggle on/off buzzer
        if (getSharedPreferences(PREF_PRAYER, Context.MODE_PRIVATE).getBoolean(KEY_BUZZER_ENABLED, true)) {
            publish("BUZZER_5")
        }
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
                setOnCompletionListener { it.release(); adzanPlayer = null; azanPlaying = false; releaseAzanSession() }
                prepare()
                start()
            }
            azanPlaying = true
            setupAzanVolumeCatcher() // v3.8.0: tekan tombol volume apa pun → stop azan (walau app di background)
        } catch (e: Exception) { Log.e(TAG, "azan play error: ${e.message}") }
    }

    // v3.22.0 (pola proyek dashboard IoT): tombol volume apa pun mematikan azan tanpa pengaturan apa pun.
    // Dua jalur: perubahan volume, dan sesi media ber-volume sendiri (menerima tombol saat layar mati atau
    // volume mentok). Sesi WAJIB berstatus "sedang memutar", tanpa itu Android tak mengirim tombol ke sini.
    private fun setupAzanVolumeCatcher() {
        try {
            releaseAzanSession()
            volumeAzan = object : android.content.BroadcastReceiver() {
                override fun onReceive(c: Context, i: Intent) { stopAzan() }
            }.also {
                androidx.core.content.ContextCompat.registerReceiver(this, it,
                    android.content.IntentFilter("android.media.VOLUME_CHANGED_ACTION"),
                    androidx.core.content.ContextCompat.RECEIVER_EXPORTED)
            }
            azanSession = android.media.session.MediaSession(this, "azan").apply {
                setCallback(object : android.media.session.MediaSession.Callback() {}, handler)
                setPlaybackToRemote(object : android.media.VolumeProvider(VOLUME_CONTROL_RELATIVE, 2, 1) {
                    override fun onAdjustVolume(direction: Int) { if (direction != 0) handler.post { stopAzan() } }
                })
                setPlaybackState(android.media.session.PlaybackState.Builder()
                    .setState(android.media.session.PlaybackState.STATE_PLAYING, 0, 1f).build())
                isActive = true
            }
        } catch (e: Exception) { Log.e(TAG, "azan volume catcher: ${e.message}") }
    }

    private fun releaseAzanSession() {
        volumeAzan?.let { try { unregisterReceiver(it) } catch (_: Exception) {} }
        volumeAzan = null
        try { azanSession?.isActive = false; azanSession?.release() } catch (_: Exception) {}
        azanSession = null
    }

    /** Stop azan yang sedang berputar + bersihkan notifikasinya. Dipakai tombol notif & tombol volume. */
    private fun stopAzan() {
        try { adzanPlayer?.release() } catch (_: Exception) {}
        adzanPlayer = null
        azanPlaying = false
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
            .setSmallIcon(R.drawable.ic_stat_sanyo)
            .setOngoing(true).setContentIntent(pi).build()
    }

    private fun notify(id: Int, title: String, text: String, type: String = "") {
        saveNotifHistory(title, text, type) // riwayat tetap disimpan agar Pusat Notifikasi in-app lengkap
        // v3.8.0: toggle on/off notifikasi — kalau off, jangan tampilkan notif sistem (riwayat tetap)
        if (!getSharedPreferences(PREF_PRAYER, Context.MODE_PRIVATE).getBoolean(KEY_NOTIF_ENABLED, true)) return
        // v3.22.0: saklar per jenis (water_low, prayer, offline, ...)
        if (!getSharedPreferences(PREF_PRAYER, Context.MODE_PRIVATE).getBoolean("notif_$type", true)) return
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
            .setSmallIcon(R.drawable.ic_stat_sanyo)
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
