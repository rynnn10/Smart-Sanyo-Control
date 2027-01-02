package com.example

import android.util.Log
import org.eclipse.paho.client.mqttv3.IMqttDeliveryToken
import org.eclipse.paho.client.mqttv3.MqttCallback
import org.eclipse.paho.client.mqttv3.MqttClient
import org.eclipse.paho.client.mqttv3.MqttConnectOptions
import org.eclipse.paho.client.mqttv3.MqttMessage
import org.eclipse.paho.client.mqttv3.persist.MemoryPersistence
import org.json.JSONObject

// Update: Sel 01/07/2026 22:00 - v3.0.0
// Tambah sendBuzzer(count) untuk trigger buzzer ESP via MQTT BUZZER_N
class MqttBridge(private val onMessageCallback: (String) -> Unit) {
    companion object {
        private const val TAG = "MqttBridge"
        private const val BROKER = "tcp://broker.emqx.io:1883"
        private const val TOPIC_STATUS = "smartsanyo/riyan123/status"
        private const val TOPIC_CONTROL = "smartsanyo/riyan123/control"
    }

    private var client: MqttClient? = null
    private val clientId = "AndroidApp_" + (100000..999999).random()

    @Volatile private var berhenti = false

    // Gagal sekali (internet HP belum siap) dulu membuat aplikasi "Terputus" selamanya: sekarang diulang
    fun connect() {
        berhenti = false
        Thread { ulangSampaiBerhasil({ !berhenti }) { sambung() } }.start()
    }

    private fun sambung() {
        val options = MqttConnectOptions().apply {
            isCleanSession = true
            connectionTimeout = 10
            keepAliveInterval = 20
        }
        val baru = MqttClient(BROKER, clientId, MemoryPersistence())
        try {
            baru.setCallback(object : MqttCallback {
                override fun connectionLost(cause: Throwable?) {
                    Log.w(TAG, "MQTT connection lost: ${cause?.message}")
                    if (!berhenti) connect()
                }

                override fun messageArrived(topic: String?, message: MqttMessage?) {
                    val payload = message?.toString() ?: return
                    onMessageCallback(payload)
                }

                override fun deliveryComplete(token: IMqttDeliveryToken?) {}
            })
            baru.connect(options)
            baru.subscribe(TOPIC_STATUS, 0)
        } catch (e: Exception) {
            Log.e(TAG, "MQTT connect error: ${e.message}")
            try { baru.close() } catch (_: Exception) {}
            throw e
        }
        client = baru
        if (berhenti) disconnect() // diputus saat masih menyambung
    }

    fun sendCommand(pumpOn: Boolean) {
        try {
            val payload = if (pumpOn) "ON" else "OFF"
            val msg = MqttMessage(payload.toByteArray()).apply {
                qos = 0
            }
            client?.publish(TOPIC_CONTROL, msg)
            Log.d(TAG, "MQTT sent: ${if (pumpOn) "ON" else "OFF"}")
        } catch (e: Exception) {
            Log.e(TAG, "MQTT send error: ${e.message}")
        }
    }

    fun sendAutoOffCommand(enabled: Boolean) {
        try {
            val payload = if (enabled) "AUTO_ON" else "AUTO_OFF"
            val msg = MqttMessage(payload.toByteArray()).apply {
                qos = 0
            }
            client?.publish(TOPIC_CONTROL, msg)
            Log.d(TAG, "MQTT sent autoOff: $payload")
        } catch (e: Exception) {
            Log.e(TAG, "MQTT autoOff send error: ${e.message}")
        }
    }

    fun sendAutoOffLevel(level: Int) {
        try {
            val payload = "OFFLEVEL_$level"
            val msg = MqttMessage(payload.toByteArray()).apply { qos = 0 }
            client?.publish(TOPIC_CONTROL, msg)
            Log.d(TAG, "MQTT sent autoOffLevel: $payload")
        } catch (e: Exception) {
            Log.e(TAG, "MQTT autoOffLevel send error: ${e.message}")
        }
    }

    fun sendAutoOnLevel(level: Int) {
        try {
            val payload = "ONLEVEL_$level"
            val msg = MqttMessage(payload.toByteArray()).apply { qos = 0 }
            client?.publish(TOPIC_CONTROL, msg)
            Log.d(TAG, "MQTT sent autoOnLevel: $payload")
        } catch (e: Exception) {
            Log.e(TAG, "MQTT autoOnLevel send error: ${e.message}")
        }
    }

    fun sendAutoOnEnabled(enabled: Boolean) {
        try {
            val payload = if (enabled) "ONENABLED_" else "OFFENABLED_"
            val msg = MqttMessage(payload.toByteArray()).apply { qos = 0 }
            client?.publish(TOPIC_CONTROL, msg)
            Log.d(TAG, "MQTT sent autoOnEnabled: $payload")
        } catch (e: Exception) {
            Log.e(TAG, "MQTT autoOnEnabled send error: ${e.message}")
        }
    }

    fun sendSchedule(json: String) {
        try {
            val payload = "SCHEDULE_$json"
            val msg = MqttMessage(payload.toByteArray()).apply { qos = 0 }
            client?.publish(TOPIC_CONTROL, msg)
            Log.d(TAG, "MQTT sent schedule")
        } catch (e: Exception) {
            Log.e(TAG, "MQTT schedule send error: ${e.message}")
        }
    }

    // Update: Rab 01/07/2026 12:51 - v3.2.1 — kirim jadwal solat ke ESP untuk tampil di LCD
    fun sendPrayerTimes(json: String) {
        try {
            val msg = MqttMessage("PRAYER_$json".toByteArray()).apply { qos = 0 }
            client?.publish(TOPIC_CONTROL, msg)
            Log.d(TAG, "MQTT sent prayer times")
        } catch (e: Exception) {
            Log.e(TAG, "MQTT prayer error: ${e.message}")
        }
    }

    // v3.18.0: TIMER_/MAXRUN_ hanya boleh dikirim ke firmware >= 2.11.0 (dijaga di index.html)
    fun publishControl(payload: String) {
        try {
            client?.publish(TOPIC_CONTROL, MqttMessage(payload.toByteArray()).apply { qos = 1 })
        } catch (e: Exception) {
            Log.e(TAG, "MQTT send error: ${e.message}")
        }
    }

    fun sendBuzzer(count: Int) {
        try {
            val msg = MqttMessage("BUZZER_$count".toByteArray()).apply { qos = 0 }
            client?.publish(TOPIC_CONTROL, msg)
            Log.d(TAG, "MQTT sent buzzer: BUZZER_$count")
        } catch (e: Exception) {
            Log.e(TAG, "MQTT buzzer error: ${e.message}")
        }
    }

    fun disconnect() {
        berhenti = true
        try {
            client?.disconnect()
            client?.close()
        } catch (e: Exception) {
            Log.e(TAG, "MQTT disconnect error: ${e.message}")
        }
    }
}