plugins {
  alias(libs.plugins.android.application)
  alias(libs.plugins.kotlin.android)
  alias(libs.plugins.kotlin.compose)
}

android {
  namespace = "com.example"
  compileSdk = 36

  defaultConfig {
    applicationId = "com.aistudio.smartsanyocontrol.jhfxqa"
    minSdk = 24
    targetSdk = 36
    // Update: Sel 01/07/2026 22:30 - v3.0.0 | Rab 01/07/2026 - v3.3.0
    // v3.1.0: hapus auto mode, notif center, deep link, icon air
    // v3.1.1: kembalikan fitur auto mode batas hidup/mati + slider ketinggian air
    // v3.1.2: tombol share APK di settings — FileProvider + Android native share chooser
    // v3.2.0: suara azan (MediaPlayer) saat waktu solat + versi website standalone (folder web/)
    // v3.2.1: kirim jadwal solat ke ESP (PRAYER_) untuk tampilan LCD multi-layar (firmware v2.6.0)
    // v3.3.0: sinkron jadwal solat + riwayat notifikasi lintas device via ESP (firmware v2.7.0)
    // v3.4.0: azan tahan app ditutup (AlarmManager exact + boot) + volume azan via tombol; firmware v2.8.0 tombol LCD
    // v3.5.0: popup Auto Mode dirapikan (2 kartu batas, master toggle dihapus), modal Info & Panduan, hapus notif via ceklis
    // v3.6.0: tombol "Batal" di notif air kritis/penuh — override relay + matikan batas otomatis arah itu
    // v3.8.0: toggle on/off notifikasi, tombol "Matikan Azan" (notif+tombol volume), header notif dirapikan
    // v3.9.0: checkbox "Pilih Semua" di popup notif, tombol geser semua jadwal solat sekaligus ±menit
    // v3.10.0: offset geser jadwal solat tersimpan persisten
    // v3.11.0: on/off buzzer + tombol tes; auto Lokasi & offset jadwal solat jalan sendiri tiap app dibuka
    // v3.12.0: air realtime (sensor lepas -> "Sensor Tidak Terpasang", bukan angka karangan),
    //   saklar/Auto Mode terkunci saat alat offline, fix akar azan dobel (guard harian), kolom
    //   offset jadwal solat tampil nilai tersimpan, Info & Panduan dipindah ke atas Pengaturan
    // v3.13.0: Update Firmware ESP via OTA — tombol di Pengaturan kirim MQTT OTA_UPDATE|<url>,
    //   ESP unduh firmware.bin dari repo Smart-Sanyo-Control (publik) & pasang sendiri; popup
    //   progres pakai watchdog online/offline (MQTT diam total saat ESP unduh+flash, jadi tak
    //   ada progres byte asli — lihat ota-publish.ps1 di root repo utk publish firmware baru)
    // v3.14.0: tampilan ketinggian air saat offline/sensor-lepas dirapikan (ikon+label pendek,
    //   wave air berhenti digambar sama sekali, bukan cuma ditutup teks); tombol OTA ikut
    //   terkunci otomatis kalau alat offline (percuma dikirim, tak pernah sampai)
    // v3.15.0: fix akar tombol volume belum matikan azan saat app dibuka (foreground) —
    //   MainActivity.dispatchKeyEvent() cegat tombol volume duluan sebelum Android geser
    //   volume STREAM_MUSIC secara default; MediaSession remote provider tetap jalan utk kasus app di background
    // v3.16.0: AzanKeyAccessibilityService — tombol volume matikan azan walau app di
    //   background/layar terkunci (opsional, user aktifkan manual di Pengaturan >
    //   Aksesibilitas; tak bisa auto-grant). Status & tombol buka pengaturan ada di app.
    versionCode = 38
    versionName = "3.24.0" // 02/01/2027 - popup notifikasi per kelompok, semua popup ikut tema

    testInstrumentationRunner = "androidx.test.runner.AndroidJUnitRunner"

    buildConfigField("String", "BUILD_TIMESTAMP", "\"${System.currentTimeMillis()}\"")
  }

  signingConfigs {
    create("release") {
      // Kamis 02/07/2026 16:00 - v3.8.0: sandi release TIDAK di-hardcode (repo publik).
      // Build release WAJIB set env: KEYSTORE_PATH, STORE_PASSWORD, KEY_PASSWORD. Debug tak terpengaruh.
      val keystorePath = System.getenv("KEYSTORE_PATH") ?: "${rootDir}/my-upload-key.jks"
      storeFile = file(keystorePath)
      storePassword = System.getenv("STORE_PASSWORD") ?: ""
      keyAlias = "upload"
      keyPassword = System.getenv("KEY_PASSWORD") ?: ""
    }
    create("debugConfig") {
      storeFile = file("${rootDir}/debug.keystore")
      storePassword = "android"
      keyAlias = "androiddebugkey"
      keyPassword = "android"
    }
  }

  buildTypes {
    release {
      isCrunchPngs = false
      isMinifyEnabled = false
      proguardFiles(getDefaultProguardFile("proguard-android-optimize.txt"), "proguard-rules.pro")
      signingConfig = signingConfigs.getByName("release")
    }
    debug {
      signingConfig = signingConfigs.getByName("debugConfig")
    }
  }
  compileOptions {
    sourceCompatibility = JavaVersion.VERSION_11
    targetCompatibility = JavaVersion.VERSION_11
  }
  kotlinOptions {
    jvmTarget = "11"
  }
  buildFeatures {
    compose = true
    buildConfig = true
  }
  lint {
    abortOnError = false
    checkReleaseBuilds = false
  }
  testOptions { unitTests { isIncludeAndroidResources = true } }
}

dependencies {
  implementation(platform(libs.androidx.compose.bom))
  implementation(libs.androidx.activity.compose)
  implementation(libs.androidx.compose.material.icons.core)
  implementation(libs.androidx.compose.material3)
  implementation(libs.androidx.compose.ui)
  implementation(libs.androidx.compose.ui.graphics)
  implementation(libs.androidx.compose.ui.tooling.preview)
  implementation(libs.androidx.core.ktx)
  implementation(libs.androidx.lifecycle.runtime.compose)
  implementation(libs.androidx.lifecycle.runtime.ktx)
  implementation(libs.androidx.lifecycle.viewmodel.compose)
  implementation(libs.kotlinx.coroutines.android)
  implementation(libs.kotlinx.coroutines.core)
  testImplementation(libs.androidx.compose.ui.test.junit4)
  testImplementation(libs.androidx.core)
  testImplementation(libs.androidx.junit)
  testImplementation(libs.junit)
  testImplementation(libs.kotlinx.coroutines.test)
  androidTestImplementation(platform(libs.androidx.compose.bom))
  androidTestImplementation(libs.androidx.compose.ui.test.junit4)
  androidTestImplementation(libs.androidx.espresso.core)
  androidTestImplementation(libs.androidx.junit)
  androidTestImplementation(libs.androidx.runner)
  debugImplementation(libs.androidx.compose.ui.test.manifest)
  debugImplementation(libs.androidx.compose.ui.tooling)
  implementation(libs.paho.client)
}

// Custom task: uninstall any previous app (release or debug) and reinstall the freshly assembled debug APK.
// Usage: `./gradlew :app:reinstallDebug` (device must be reachable via `adb`)
val baseAppId = "com.aistudio.smartsanyocontrol.jhfxqa"
val debugAppId = "$baseAppId.debug"

// Optional deviceId property: pass -PdeviceId=192.168.1.7:5555 to target a specific device
val deviceId: String? = if (project.hasProperty("deviceId")) project.property("deviceId").toString() else null

fun adbCommand(vararg args: String): List<String> {
  return if (deviceId.isNullOrBlank()) listOf("adb", *args) else listOf("adb", "-s", deviceId, *args)
}

val uninstallBase = tasks.register<Exec>("adbUninstallBase") {
  isIgnoreExitValue = true
  commandLine = adbCommand("uninstall", baseAppId)
}

val uninstallDebug = tasks.register<Exec>("adbUninstallDebug") {
  isIgnoreExitValue = true
  commandLine = adbCommand("uninstall", debugAppId)
}

val installApk = tasks.register<Exec>("adbInstallDebugApk") {
  dependsOn("assembleDebug")
  val apkPath = "${layout.buildDirectory.get().asFile}/outputs/apk/debug/app-debug.apk"
  doFirst {
    val apk = file(apkPath)
    if (!apk.exists()) throw GradleException("Debug APK not found: ${apk.absolutePath}")
  }
  commandLine = adbCommand("install", "-r", "${layout.buildDirectory.get().asFile}/outputs/apk/debug/app-debug.apk")
}

tasks.register("reinstallDebug") {
  dependsOn(uninstallBase, uninstallDebug, installApk)
}