// Mode Uji Coba: alat ESP tiruan. Satu pintu `native` di index.html mengarah ke sini
// saat mode aktif, jadi tak ada satu pun perintah yang sampai ke alat asli.
// ponytail: simulasi kasar (air +3%/dtk saat pompa hidup, -1% tiap 2 dtk saat mati).
const DEMO = sessionStorage.getItem('demo') === '1';

// Perubahan di mode uji coba hanya disimpan di memori, hilang saat keluar.
const store = !DEMO ? localStorage : (() => {
    const m = new Map(Object.entries(localStorage));
    return { getItem: k => m.has(k) ? m.get(k) : null, setItem: (k, v) => m.set(k, String(v)) };
})();

const native = new Proxy({}, {
    get: (_, k) => (...args) => DEMO ? demoEsp[k](...args) : MqttAndroid[k](...args)
});

const demoEsp = (() => {
    const real = (fn, fallback) => { try { return MqttAndroid[fn](); } catch (e) { return fallback; } };
    const setting = { azan: true, notif: true, buzzer: true };
    const now = Date.now();
    let notifs = [
        { title: '💧 Tangki Hampir Penuh', text: 'Air 95% (contoh)', type: 'water_high', time: now - 7200000 },
        { title: '🕌 Waktu Salat', text: 'Waktu Dzuhur telah tiba (contoh)', type: 'prayer', time: now - 3600000 },
        { title: '⚠️ Air Hampir Habis!', text: 'Air 18% (contoh)', type: 'water_low', time: now - 60000 }
    ];
    let connected = true, level = 45, tick = 0, prevLevel = 45;
    let maxRun = 0, onTicks = 0;

    function addNotif(type, title, text) {
        notifs.push({ type, title, text, time: Date.now() });
        notifs = notifs.slice(-30);
        updateNotifBadge();
        if (setting.notif) showNotification(title, 'fa-bell');
    }

    function step() {
        if (!connected) return;
        tick++;
        level = currentWaterLevel; // slider panel uji coba boleh mengubah level
        if (pumpStatus) level = Math.min(100, level + 3);
        else if (tick % 2 === 0) level = Math.max(0, level - 1);
        if (sensorOk) {
            if (autoOnEnabled && level <= autoOnLevel && !pumpStatus) pumpStatus = true;
            if (autoOffEnabled && level >= autoOffLevel && pumpStatus) pumpStatus = false;
            if (level <= autoOnLevel && prevLevel > autoOnLevel) addNotif('water_low', '⚠️ Air Hampir Habis!', 'Air tinggal ' + level + '%');
            if (level >= autoOffLevel && prevLevel < autoOffLevel) addNotif('water_high', '💧 Tangki Hampir Penuh', 'Air sudah ' + level + '%');
        }
        onTicks = pumpStatus ? onTicks + 1 : 0;
        if (!pumpStatus) espTimerLeft = 0;
        else if (espTimerLeft > 0 && --espTimerLeft === 0) { pumpStatus = false; addNotif('timer', '⏱️ Timer Selesai', 'Pompa dimatikan'); }
        else if (maxRun > 0 && onTicks >= maxRun * 60) { pumpStatus = false; autoOnEnabled = false; addNotif('max_run', '⏱️ Pompa Diputus', 'Menyala terlalu lama'); }
        prevLevel = currentWaterLevel = level;
        markOnline();
        updateUI();
    }

    function beep(count) {
        try {
            const ctx = new AudioContext();
            for (let i = 0; i < count; i++) {
                const osc = ctx.createOscillator();
                osc.frequency.value = 2000;
                osc.connect(ctx.destination);
                osc.start(ctx.currentTime + i * 0.25);
                osc.stop(ctx.currentTime + i * 0.25 + 0.12);
            }
            setTimeout(() => ctx.close(), count * 250 + 500);
        } catch (e) { /* tanpa audio */ }
    }

    return {
        connect() {
            real('disconnect'); // putus dari alat asli supaya statusnya tak menimpa simulasi
            setting.azan = real('isAzanEnabled', true);
            setting.notif = real('isNotifEnabled', true);
            setting.buzzer = real('isBuzzerEnabled', true);
            currentWaterLevel = level;
            espSSIDValue = 'WiFi Uji Coba';
            espRssiValue = -55;
            espQualValue = 90;
            espHasSchedule = scheduleEnabled && schedules.some(s => s.enabled);
            maxRun = espMaxRun = real('getMaxRun', 0);
            espTimerLeft = 0;
            espFw = '2.12.0';
            espDryRun = 0;
            updateNotifBadge();
            step();
            setInterval(step, 1000);
        },
        disconnect() { connected = false; },
        isConnected: () => connected,
        setConnected(on) { connected = on; isOnline = on; if (on) markOnline(); updateUI(); },
        send(on) { pumpStatus = on; },
        sendSchedule(json) { espHasSchedule = JSON.parse(json).some(s => s.enabled); },
        sendTimer(menit) { pumpStatus = true; espTimerLeft = menit * 60; updateUI(); },
        sendMaxRun(menit) { maxRun = espMaxRun = menit; },
        getMaxRun: () => maxRun, setMaxRun(menit) { maxRun = espMaxRun = menit; },
        getVersion: () => real('getVersion', '0.0.0'),
        getHistory() {
            const t = Date.now(), samples = [], sessions = [];
            for (let i = 96; i >= 0; i--) samples.push({ t: t - i * 900000, level: Math.round(55 + 35 * Math.sin(i / 9)) });
            for (let i = 4; i >= 1; i--) sessions.push({ on: t - i * 3600000, off: t - i * 3600000 + 720000, open: false });
            const days = {};
            for (let i = 0; i < 7; i++) { const d = new Date(t - i * 86400000); days[d.getFullYear() + '-' + String(d.getMonth() + 1).padStart(2, '0') + '-' + String(d.getDate()).padStart(2, '0')] = (20 + i * 7) * 60000; }
            return JSON.stringify({ samples, sessions, days });
        },
        installUpdate() {},
        sendBuzzer: beep,
        sendAutoOff() {}, sendAutoOffLevel() {}, sendAutoOnLevel() {}, sendAutoOnEnabled() {},
        savePrayerTimes() {},
        sendOtaCheck() { setTimeout(() => onOtaStatus('tersedia', 0, '2.13.0'), 800); },
        sendOtaUpdate() {
            let pct = 0;
            const t = setInterval(() => {
                pct += 20;
                if (pct <= 100) return onOtaStatus('unduh', pct);
                clearInterval(t);
                onOtaStatus('sukses', 100);
                setTimeout(() => { espFw = '2.13.0'; updateUI(); }, 1500);
            }, 600);
        },
        sendDryRun(menit) { espDryRun = menit; },
        addNotif,
        getStoredNotifications: () => JSON.stringify(notifs),
        deleteNotifications(json) { const del = new Set(JSON.parse(json)); notifs = notifs.filter(n => !del.has(n.time)); },
        isAzanEnabled: () => setting.azan, setAzanEnabled(v) { setting.azan = v; },
        isNotifEnabled: () => setting.notif, setNotifEnabled(v) { setting.notif = v; },
        isNotifTypeOn: k => setting[k] !== false, setNotifType(k, v) { setting[k] = v; },
        setTheme() {},
        isBuzzerEnabled: () => setting.buzzer, setBuzzerEnabled(v) { setting.buzzer = v; },
        shareApp() { showNotification('Mode uji coba: APK tidak dibagikan', 'fa-flask'); }
    };
})();
