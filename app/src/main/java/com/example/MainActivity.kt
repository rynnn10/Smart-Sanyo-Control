package com.example

import android.annotation.SuppressLint
import android.content.Intent
import android.os.Build
import android.os.Bundle
import android.os.Handler
import android.os.Looper
import android.view.KeyEvent
import android.view.ViewGroup
import android.webkit.GeolocationPermissions
import android.webkit.JavascriptInterface
import android.webkit.WebChromeClient
import android.webkit.WebSettings
import android.webkit.WebView
import android.webkit.WebViewClient
import androidx.activity.ComponentActivity
import androidx.activity.compose.BackHandler
import androidx.activity.compose.setContent
import androidx.activity.enableEdgeToEdge
import androidx.compose.foundation.layout.fillMaxSize
import androidx.compose.foundation.layout.fillMaxWidth
import androidx.compose.foundation.layout.imePadding
import androidx.compose.foundation.layout.padding
import androidx.compose.foundation.layout.size
import androidx.compose.material3.AlertDialog
import androidx.compose.material3.Scaffold
import androidx.compose.material3.Text
import androidx.compose.material3.TextButton
import androidx.compose.runtime.getValue
import androidx.compose.runtime.mutableStateOf
import androidx.compose.runtime.remember
import androidx.compose.runtime.setValue
import androidx.compose.ui.Modifier
import androidx.compose.ui.unit.dp
import androidx.compose.ui.viewinterop.AndroidView
import com.example.ui.theme.MyApplicationTheme
import android.util.Log
import androidx.core.app.ActivityCompat
import android.content.pm.PackageManager
import android.Manifest

// Update: Sel 01/07/2026 22:00 - v3.0.0 | Sel 01/07/2026 [UPDATE] - v3.1.0
// v3.1.0: hapus auto mode UI, notif center in-app, deep link dari status bar → panel notif
class MainActivity : ComponentActivity() {

    private var mqttBridge: MqttBridge? = null
    private var webViewRef: WebView? = null
    private val mainHandler = Handler(Looper.getMainLooper())
    private var pendingNotifType: String? = null

    @SuppressLint("SetJavaScriptEnabled")
    override fun onCreate(savedInstanceState: Bundle?) {
        super.onCreate(savedInstanceState)
        enableEdgeToEdge()

        // Izin notifikasi Android 13+
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.TIRAMISU) {
            if (checkSelfPermission(Manifest.permission.POST_NOTIFICATIONS) != PackageManager.PERMISSION_GRANTED) {
                ActivityCompat.requestPermissions(this, arrayOf(Manifest.permission.POST_NOTIFICATIONS), 1001)
            }
        }
        // Izin lokasi (untuk jadwal salat GPS)
        if (checkSelfPermission(Manifest.permission.ACCESS_FINE_LOCATION) != PackageManager.PERMISSION_GRANTED) {
            ActivityCompat.requestPermissions(this, arrayOf(
                Manifest.permission.ACCESS_FINE_LOCATION,
                Manifest.permission.ACCESS_COARSE_LOCATION
            ), 1002)
        }
        pendingNotifType = intent.getStringExtra("notif_type")

        // v3.4.0: minta pembebasan optimasi baterai sekali — biar service & alarm azan tak
        // dibunuh OEM saat app ditutup. Diam-diam gagal kalau ditolak (azan tetap coba jalan).
        requestBatteryOptExemption()

        // Mulai SanyoService (background MQTT + notifikasi)
        val svcIntent = Intent(this, SanyoService::class.java)
        if (Build.VERSION.SDK_INT >= Build.VERSION_CODES.O) startForegroundService(svcIntent)
        else startService(svcIntent)


        setContent {
            MyApplicationTheme {
                var showExitDialog by remember { mutableStateOf(false) }

                // Kembali menutup layar penuh dulu; kalau tidak ada, baru tanya keluar
                BackHandler(enabled = !showExitDialog) {
                    webViewRef?.evaluateJavascript("!!(window.tutupLayarPenuh && tutupLayarPenuh())") {
                        if (it != "true") showExitDialog = true
                    } ?: run { showExitDialog = true }
                }

                if (showExitDialog) {
                    // Warna dialog mengikuti tema yang dipilih di aplikasi: latar, aksen, teks
                    val warna = when (getSharedPreferences(SanyoService.PREF_PRAYER, MODE_PRIVATE).getString("theme", "shonen")) {
                        "sunset" -> Triple(0xFF2A1A14, 0xFFF97316, 0xFFFFFFFF)
                        "forest" -> Triple(0xFF10261D, 0xFF10B981, 0xFFFFFFFF)
                        "purple" -> Triple(0xFF22163A, 0xFFA855F7, 0xFFFFFFFF)
                        "ninja" -> Triple(0xFF2A1D16, 0xFFFF8A1F, 0xFFFFFFFF)
                        "light" -> Triple(0xFFFFFFFF, 0xFF0369A1, 0xFF0F172A)
                        "shonen" -> Triple(0xFFFFF7E8, 0xFFB83700, 0xFF141414)
                        "retro" -> Triple(0xFFFFFBE6, 0xFF2563EB, 0xFF1A1A1A)
                        "desa" -> Triple(0xFFFCF9F2, 0xFF3E6B4F, 0xFF2E3028)
                        else -> Triple(0xFF111A2E, 0xFF00F2FE, 0xFFFFFFFF)
                    }
                    val latar = androidx.compose.ui.graphics.Color(warna.first)
                    val aksen = androidx.compose.ui.graphics.Color(warna.second)
                    val teks = androidx.compose.ui.graphics.Color(warna.third)
                    AlertDialog(
                        onDismissRequest = { showExitDialog = false },
                        icon = {
                            androidx.compose.foundation.Image(
                                painter = androidx.compose.ui.res.painterResource(R.drawable.ic_logo_sanyo),
                                contentDescription = "Smart Sanyo",
                                modifier = Modifier.size(72.dp)
                            )
                        },
                        title = {
                            Text("Keluar Aplikasi", fontWeight = androidx.compose.ui.text.font.FontWeight.Bold,
                                modifier = Modifier.fillMaxWidth(), textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        },
                        text = {
                            Text("Tutup Smart Sanyo Control? Azan dan notifikasi tetap berjalan.",
                                textAlign = androidx.compose.ui.text.style.TextAlign.Center)
                        },
                        confirmButton = {
                            androidx.compose.foundation.layout.Row(
                                modifier = Modifier.fillMaxWidth().padding(horizontal = 20.dp, vertical = 12.dp),
                                horizontalArrangement = androidx.compose.foundation.layout.Arrangement.Center
                            ) {
                                androidx.compose.material3.OutlinedButton(onClick = { showExitDialog = false }) { Text("Batal", color = teks) }
                                androidx.compose.foundation.layout.Spacer(Modifier.size(12.dp))
                                androidx.compose.material3.Button(onClick = { showExitDialog = false; this@MainActivity.finish() },
                                    colors = androidx.compose.material3.ButtonDefaults.buttonColors(containerColor = aksen, contentColor = latar)) { Text("Keluar") }
                            }
                        },
                        shape = androidx.compose.foundation.shape.RoundedCornerShape(24.dp),
                        containerColor = latar,
                        titleContentColor = teks,
                        textContentColor = teks.copy(alpha = 0.7f)
                    )
                }

                Scaffold(modifier = Modifier.fillMaxSize().imePadding()) { innerPadding ->
                    AndroidView(
                        modifier = Modifier.fillMaxSize().padding(innerPadding),
                        factory = {
                            WebView(it).apply {
                                layoutParams = ViewGroup.LayoutParams(ViewGroup.LayoutParams.MATCH_PARENT, ViewGroup.LayoutParams.MATCH_PARENT)
                                setBackgroundColor(android.graphics.Color.parseColor("#05070f"))

                                webChromeClient = object : WebChromeClient() {
                    override fun onGeolocationPermissionsShowPrompt(
                        origin: String?, callback: GeolocationPermissions.Callback?
                    ) { callback?.invoke(origin, true, false) }
                }
                webViewClient = object : WebViewClient() {
                                    override fun onPageFinished(view: WebView, url: String) {
                                        super.onPageFinished(view, url)
                                        val versionName = BuildConfig.VERSION_NAME
                                        val ts = BuildConfig.BUILD_TIMESTAMP
                                        val js = """
                                            javascript:(function(){
                                                var vn = document.getElementById('appVersion');
                                                if(vn) vn.innerHTML = '$versionName';
                                                var bt = document.getElementById('buildTimestamp');
                                                if(bt){
                                                    var d = new Date(parseInt('$ts'));
                                                    var days=['Minggu','Senin','Selasa','Rabu','Kamis','Jumat','Sabtu'];
                                                    var months=['Januari','Februari','Maret','April','Mei','Juni','Juli','Agustus','September','Oktober','November','Desember'];
                                                    bt.innerHTML = days[d.getDay()]+', '+d.getDate()+' '+months[d.getMonth()]+' '+d.getFullYear()+' | '+String(d.getHours()).padStart(2,'0')+':'+String(d.getMinutes()).padStart(2,'0')+':'+String(d.getSeconds()).padStart(2,'0');
                                                }
                                            })()
                                        """.trimIndent().replace("\n", " ")
                                        view.evaluateJavascript(js, null)
                                        pendingNotifType?.let { type ->
                                            val safe = type.replace("'", "\\'")
                                            view.evaluateJavascript("if(window.openNotifPanel)window.openNotifPanel('$safe')", null)
                                            pendingNotifType = null
                                        }
                                    }
                                }

                                settings.apply {
                                    javaScriptEnabled = true
                                    domStorageEnabled = true
                                    allowFileAccess = true
                                    mixedContentMode = WebSettings.MIXED_CONTENT_ALWAYS_ALLOW
                                    setGeolocationEnabled(true)
                                }

                                 webViewRef = this
                                 addJavascriptInterface(MQTTBridge(), "MqttAndroid")
                                loadUrl("file:///android_asset/index.html")
                            }
                        },
                        update = {}
                    )
                }
            }
        }
    }

    // ============================================================
    // MQTT Bridge — native Java (Paho library), all comm via MQTT
    // Update: Sel 01/07/2026 14:00 - v2.3.0 | Rab 01/07/2026 - v3.3.0
    // v3.1.2: tambah shareApp() — salin APK ke cache & launch Android share chooser
    // v3.3.0: jadwal solat dari status ESP (prayerTimes) ikut update UI WebView yg terbuka
    // ============================================================
    inner class MQTTBridge {
        @JavascriptInterface
        fun connect() {
            mqttBridge?.disconnect()
            mqttBridge = MqttBridge { payload ->
                val escaped = payload.replace("'", "\\'").replace("\n", " ")
                mainHandler.post {
                    webViewRef?.evaluateJavascript(
                        "javascript:(function(){ try {" +
                        "var d=JSON.parse('$escaped');" +
                        "if(d.waterLevel!==undefined) currentWaterLevel=parseInt(d.waterLevel);" +
                        "if(d.pumpStatus!==undefined) pumpStatus=pompaDariAlat(d.pumpStatus);" +
                        "if(d.autoOffEnabled!==undefined) autoOffEnabled=d.autoOffEnabled;" +
                        // Jumat 10/07/2026 - v3.12.0: dulu cuma autoOffEnabled yg dipetakan, autoOnEnabled
                        // dari ESP tak pernah nyampe JS (bug lama) — toggle Batas Hidup jadi tak sinkron.
                        "if(d.autoOnEnabled!==undefined) autoOnEnabled=d.autoOnEnabled;" +
                        "if(d.autoOffLevel!==undefined) autoOffLevel=d.autoOffLevel;" +
                        "if(d.autoOnLevel!==undefined) autoOnLevel=d.autoOnLevel;" +
                        // v3.12.0: status sensor jarak realtime — 0/5 echo (kabel putus) beda dari blind zone
                        "if(d.sensorOk!==undefined) sensorOk=d.sensorOk;" +
                        "if(d.listrik!==undefined) espListrik=d.listrik;" +
                        "if(d.a0!==undefined) espA0=d.a0;" +
                        "if(d.jarak!==undefined){espJarak=d.jarak;espMentah=d.jarakMentah;espGema=d.gema;}" +
                        "if(d.ssid!==undefined) espSSIDValue=d.ssid;" +
                        "if(d.rssi!==undefined){espRssiValue=d.rssi;espQualValue=rssiToQuality(d.rssi);}" +
                        "if(d.hasSchedule!==undefined) espHasSchedule=d.hasSchedule;" +
                        "if(d.timerLeft!==undefined) espTimerLeft=d.timerLeft;" +
                        "if(d.maxRun!==undefined) espMaxRun=d.maxRun;" +
                        "if(d.fw!==undefined) espFw=d.fw;" +
                        "if(d.dryRun!==undefined) espDryRun=d.dryRun;" +
                        "if(d.ota!==undefined) onOtaStatus(d.ota,d.otaPct,d.fwLatest);" +
                        "if(d.prayerTimes!==undefined){prayerTimes=d.prayerTimes;try{localStorage.setItem('prayerTimes',JSON.stringify(d.prayerTimes));}catch(e){}if(typeof renderPrayerTimes==='function')renderPrayerTimes();}" +
                        "if(typeof markOnline==='function'){markOnline();}else{isOnline=true;}" +
                        "updateUI();" +
                        "}catch(e){console.error('MQTT:',e)} })()",
                        null
                    )
                }
            }
            mqttBridge?.connect()
        }

        @JavascriptInterface
        fun send(pumpOn: Boolean) { mqttBridge?.sendCommand(pumpOn) }

        // Gambar/video panduan layar penuh: mendatar dan tanpa bilah sistem, dikembalikan saat ditutup
        @JavascriptInterface
        fun setLayarPenuh(on: Boolean) {
            mainHandler.post {
                requestedOrientation = if (on) android.content.pm.ActivityInfo.SCREEN_ORIENTATION_SENSOR_LANDSCAPE
                    else android.content.pm.ActivityInfo.SCREEN_ORIENTATION_UNSPECIFIED
                val bilah = androidx.core.view.WindowCompat.getInsetsController(window, window.decorView)
                bilah.systemBarsBehavior = androidx.core.view.WindowInsetsControllerCompat.BEHAVIOR_SHOW_TRANSIENT_BARS_BY_SWIPE
                val jenis = androidx.core.view.WindowInsetsCompat.Type.systemBars()
                if (on) bilah.hide(jenis) else bilah.show(jenis)
            }
        }

        // Jumat 10/07/2026 - v3.13.0: tombol "Update Firmware OTA" di Pengaturan
        @JavascriptInterface
        fun sendOtaUpdate() { mqttBridge?.publishControl("OTA_UPDATE") }

        @JavascriptInterface
        fun sendOtaCheck() { mqttBridge?.publishControl("OTA_CHECK") }

        @JavascriptInterface
        fun sendDryRun(minutes: Int) { mqttBridge?.publishControl("DRYRUN_$minutes") }

        @JavascriptInterface
        fun sendAutoOff(enabled: Boolean) { mqttBridge?.sendAutoOffCommand(enabled) }

        @JavascriptInterface
        fun sendAutoOffLevel(level: Int) { mqttBridge?.sendAutoOffLevel(level) }

        @JavascriptInterface
        fun sendAutoOnLevel(level: Int) { mqttBridge?.sendAutoOnLevel(level) }

        @JavascriptInterface
        fun sendSchedule(json: String) { mqttBridge?.sendSchedule(json) }

        @JavascriptInterface
        fun sendAutoOnEnabled(enabled: Boolean) { mqttBridge?.sendAutoOnEnabled(enabled) }

        @JavascriptInterface
        fun sendBuzzer(count: Int) { mqttBridge?.sendBuzzer(count) }

        @JavascriptInterface
        fun shareApp() {
            // Salin APK ke cacheDir (background thread), lalu launch chooser di main thread
            Thread {
                try {
                    val src = java.io.File(packageCodePath)
                    val dst = java.io.File(cacheDir, "SmartSanyoControl_v${BuildConfig.VERSION_NAME}.apk")
                    src.copyTo(dst, overwrite = true)
                    val uri = androidx.core.content.FileProvider.getUriForFile(
                        this@MainActivity, "${packageName}.provider", dst
                    )
                    val intent = android.content.Intent(android.content.Intent.ACTION_SEND).apply {
                        type = "application/vnd.android.package-archive"
                        putExtra(android.content.Intent.EXTRA_STREAM, uri)
                        putExtra(android.content.Intent.EXTRA_SUBJECT, "Smart Sanyo Control v${BuildConfig.VERSION_NAME}")
                        putExtra(android.content.Intent.EXTRA_TEXT,
                            "Smart Sanyo Control v${BuildConfig.VERSION_NAME}\nAplikasi kontrol pompa air cerdas via MQTT & IoT")
                        addFlags(android.content.Intent.FLAG_GRANT_READ_URI_PERMISSION)
                    }
                    mainHandler.post {
                        startActivity(android.content.Intent.createChooser(intent, "Bagikan Aplikasi"))
                    }
                } catch (e: Exception) { Log.e("ShareApp", "Error: ${e.message}") }
            }.start()
        }

        @JavascriptInterface
        fun getStoredNotifications(): String = try {
            getSharedPreferences(SanyoService.PREF_NOTIF_HISTORY, MODE_PRIVATE)
                .getString(SanyoService.NOTIF_HISTORY_KEY, "[]") ?: "[]"
        } catch (_: Exception) { "[]" }

        // v3.4.0→v3.5.0: hapus notif terpilih (by field "time") dari SharedPrefs riwayat.
        @JavascriptInterface
        fun deleteNotifications(timesJson: String) {
            try {
                val del = HashSet<Long>()
                val t = org.json.JSONArray(timesJson)
                for (i in 0 until t.length()) del.add(t.getLong(i))
                val prefs = getSharedPreferences(SanyoService.PREF_NOTIF_HISTORY, MODE_PRIVATE)
                val cur = org.json.JSONArray(prefs.getString(SanyoService.NOTIF_HISTORY_KEY, "[]"))
                val kept = org.json.JSONArray()
                for (i in 0 until cur.length()) {
                    val o = cur.getJSONObject(i)
                    if (!del.contains(o.optLong("time"))) kept.put(o)
                }
                prefs.edit().putString(SanyoService.NOTIF_HISTORY_KEY, kept.toString()).apply()
            } catch (_: Exception) {}
        }

        @JavascriptInterface
        fun savePrayerTimes(json: String) {
            // Simpan ke SharedPreferences agar SanyoService bisa baca waktu salat saat background
            try {
                val prefs = getSharedPreferences(SanyoService.PREF_PRAYER, MODE_PRIVATE).edit()
                val obj = org.json.JSONObject(json)
                obj.keys().forEach { key -> prefs.putString(key, obj.getString(key)) }
                prefs.apply()
                mqttBridge?.sendPrayerTimes(json) // teruskan ke ESP untuk tampil di LCD
            } catch (_: Exception) {}
        }

        // Kamis 02/07/2026 15:11 - v3.7.0: toggle on/off suara azan (dibaca SanyoService.playAdzan)
        @JavascriptInterface
        fun setAzanEnabled(enabled: Boolean) {
            getSharedPreferences(SanyoService.PREF_PRAYER, MODE_PRIVATE)
                .edit().putBoolean(SanyoService.KEY_AZAN_ENABLED, enabled).apply()
        }

        @JavascriptInterface
        fun isAzanEnabled(): Boolean =
            getSharedPreferences(SanyoService.PREF_PRAYER, MODE_PRIVATE)
                .getBoolean(SanyoService.KEY_AZAN_ENABLED, true)

        // Minggu 05/07/2026 - v3.11.0: toggle on/off buzzer ESP (dibaca SanyoService.firePrayer)
        @JavascriptInterface
        fun setBuzzerEnabled(enabled: Boolean) {
            getSharedPreferences(SanyoService.PREF_PRAYER, MODE_PRIVATE)
                .edit().putBoolean(SanyoService.KEY_BUZZER_ENABLED, enabled).apply()
        }

        @JavascriptInterface
        fun isBuzzerEnabled(): Boolean =
            getSharedPreferences(SanyoService.PREF_PRAYER, MODE_PRIVATE)
                .getBoolean(SanyoService.KEY_BUZZER_ENABLED, true)

        // Kamis 02/07/2026 15:40 - v3.8.0: toggle on/off notifikasi (dibaca SanyoService.notify)
        @JavascriptInterface
        fun setTheme(theme: String) {
            getSharedPreferences(SanyoService.PREF_PRAYER, MODE_PRIVATE).edit().putString("theme", theme).apply()
        }

        @JavascriptInterface
        fun isNotifTypeOn(type: String): Boolean =
            getSharedPreferences(SanyoService.PREF_PRAYER, MODE_PRIVATE).getBoolean("notif_$type", true)

        @JavascriptInterface
        fun setNotifType(type: String, on: Boolean) {
            getSharedPreferences(SanyoService.PREF_PRAYER, MODE_PRIVATE).edit().putBoolean("notif_$type", on).apply()
        }

        @JavascriptInterface
        fun setNotifEnabled(enabled: Boolean) {
            getSharedPreferences(SanyoService.PREF_PRAYER, MODE_PRIVATE)
                .edit().putBoolean(SanyoService.KEY_NOTIF_ENABLED, enabled).apply()
        }

        @JavascriptInterface
        fun isNotifEnabled(): Boolean =
            getSharedPreferences(SanyoService.PREF_PRAYER, MODE_PRIVATE)
                .getBoolean(SanyoService.KEY_NOTIF_ENABLED, true)

        @JavascriptInterface
        fun sendTimer(minutes: Int) { mqttBridge?.publishControl("TIMER_$minutes") }

        @JavascriptInterface
        fun sendMaxRun(minutes: Int) { mqttBridge?.publishControl("MAXRUN_$minutes") }

        @JavascriptInterface
        fun getMaxRun(): Int = getSharedPreferences(SanyoService.PREF_PRAYER, MODE_PRIVATE).getInt(SanyoService.KEY_MAX_RUN, 0)

        @JavascriptInterface
        fun setMaxRun(minutes: Int) {
            getSharedPreferences(SanyoService.PREF_PRAYER, MODE_PRIVATE).edit().putInt(SanyoService.KEY_MAX_RUN, minutes).apply()
        }

        @JavascriptInterface
        fun getHistory(): String = getSharedPreferences(SanyoService.PREF_HISTORY, MODE_PRIVATE).getString("json", "{}") ?: "{}"

        @JavascriptInterface
        fun getVersion(): String = BuildConfig.VERSION_NAME

        // v3.18.0: update dalam aplikasi. Hanya dari rilis repo sendiri; Android menolak APK beda tanda tangan.
        @JavascriptInterface
        fun installUpdate(url: String) {
            if (!url.startsWith("https://github.com/rynnn10/Smart-Sanyo-Control/releases/download/")) return
            Thread {
                try {
                    val apk = java.io.File(cacheDir, "update.apk")
                    java.net.URL(url).openStream().use { input -> apk.outputStream().use { input.copyTo(it) } }
                    val uri = androidx.core.content.FileProvider.getUriForFile(this@MainActivity, "${packageName}.provider", apk)
                    mainHandler.post {
                        startActivity(Intent(Intent.ACTION_VIEW)
                            .setDataAndType(uri, "application/vnd.android.package-archive")
                            .addFlags(Intent.FLAG_GRANT_READ_URI_PERMISSION or Intent.FLAG_ACTIVITY_NEW_TASK))
                    }
                } catch (e: Exception) {
                    Log.e("Update", "Gagal: ${e.message}")
                    mainHandler.post { webViewRef?.evaluateJavascript("showNotification('Gagal mengunduh update','fa-triangle-exclamation')", null) }
                }
            }.start()
        }

        @JavascriptInterface
        fun disconnect() { mqttBridge?.disconnect() }

        @JavascriptInterface
        fun isConnected(): Boolean = mqttBridge != null
    }

    override fun onNewIntent(intent: Intent) {
        super.onNewIntent(intent)
        val type = intent.getStringExtra("notif_type") ?: return
        val safe = type.replace("'", "\\'")
        mainHandler.post {
            webViewRef?.evaluateJavascript("if(window.openNotifPanel)window.openNotifPanel('$safe')", null)
        }
    }

    @SuppressLint("BatteryLife")
    private fun requestBatteryOptExemption() {
        if (Build.VERSION.SDK_INT < Build.VERSION_CODES.M) return
        try {
            val pm = getSystemService(android.content.Context.POWER_SERVICE) as android.os.PowerManager
            if (pm.isIgnoringBatteryOptimizations(packageName)) return
            startActivity(Intent(
                android.provider.Settings.ACTION_REQUEST_IGNORE_BATTERY_OPTIMIZATIONS,
                android.net.Uri.parse("package:$packageName")
            ))
        } catch (_: Exception) { /* OEM tanpa dialog ini — abaikan, azan tetap coba jalan */ }
    }

    override fun onDestroy() {
        mqttBridge?.disconnect()
        super.onDestroy()
    }

    // Jumat 10/07/2026 - v3.15.0: fix akar tombol volume belum matikan azan saat app dibuka.
    // MediaSession remote VolumeProvider (SanyoService) cuma kena kalau TIDAK ada Activity
    // foreground yang mencuri tombol volume duluan — begitu app ini di depan, Android
    // menyerahkan tombol volume ke sini dulu (default: geser volume STREAM_MUSIC, bukan stop).
    // Cegat di sini: kalau azan sedang main, tombol volume apa pun langsung stop azan.
    override fun dispatchKeyEvent(event: KeyEvent): Boolean {
        if ((event.keyCode == KeyEvent.KEYCODE_VOLUME_UP || event.keyCode == KeyEvent.KEYCODE_VOLUME_DOWN)
            && SanyoService.azanPlaying) {
            if (event.action == KeyEvent.ACTION_DOWN) {
                startService(Intent(this, SanyoService::class.java).apply { action = SanyoService.ACTION_STOP_AZAN })
            }
            return true
        }
        return super.dispatchKeyEvent(event)
    }
}