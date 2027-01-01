// Cek Mode Uji Coba di Chrome headless: tak ada perintah yang sampai ke alat asli.
// Jalankan: node tools/uji_mode_demo.mjs [folder-screenshot]   (Node 22+, Chrome terpasang)
import { spawn } from 'node:child_process';
import { mkdtempSync, mkdirSync, readFileSync, rmSync, writeFileSync } from 'node:fs';
import { tmpdir } from 'node:os';
import { join, resolve } from 'node:path';
import { pathToFileURL } from 'node:url';
import assert from 'node:assert';

const CHROME = process.env.CHROME || 'C:/Program Files/Google/Chrome/Application/chrome.exe';
const shots = process.argv[2];
if (shots) mkdirSync(shots, { recursive: true });
const profile = mkdtempSync(join(tmpdir(), 'uji-'));
const chrome = spawn(CHROME, ['--headless=new', '--remote-debugging-port=0', `--user-data-dir=${profile}`, 'about:blank']);
const sleep = ms => new Promise(r => setTimeout(r, ms));

let target;
for (let i = 0; i < 50 && !target; i++) {
    await sleep(200);
    try {
        const port = readFileSync(join(profile, 'DevToolsActivePort'), 'utf8').split('\n')[0]; // port acak milik Chrome ini
        target = (await (await fetch(`http://127.0.0.1:${port}/json`)).json()).find(t => t.type === 'page');
    } catch { }
}
const ws = new WebSocket(target.webSocketDebuggerUrl);
await new Promise(r => ws.onopen = r);
let id = 0; const pending = new Map(), errors = [], requests = [];
ws.onmessage = e => {
    const m = JSON.parse(e.data);
    if (m.method === 'Runtime.exceptionThrown') errors.push(m.params.exceptionDetails.exception?.description);
    if (m.method === 'Network.requestWillBeSent') requests.push(m.params.request.url);
    pending.get(m.id)?.(m.result);
};
const send = (method, params = {}) => new Promise(r => { pending.set(++id, r); ws.send(JSON.stringify({ id, method, params })); });
const js = async expression => (await send('Runtime.evaluate', { expression, returnByValue: true })).result.value;
const shot = async name => shots && writeFileSync(join(shots, name + '.png'), Buffer.from((await send('Page.captureScreenshot')).data, 'base64'));

try {
    await send('Runtime.enable');
    await send('Network.enable');
    await send('Page.enable');
    await send('Emulation.setDeviceMetricsOverride', { width: 390, height: 844, deviceScaleFactor: 1, mobile: true });
    // Alat asli tiruan: catat semua panggilan.
    await send('Page.addScriptToEvaluateOnNewDocument', { source: `
        window.calls = [];
        window.MqttAndroid = new Proxy({}, { get: (_, k) => () => {
            calls.push(k);
            return { getStoredNotifications: '[]', getHistory: '{}', getVersion: '3.19.0', getMaxRun: 0 }[k] ?? true;
        } });` });
    await send('Page.navigate', { url: pathToFileURL(resolve(import.meta.dirname, '../app/src/main/assets/index.html')).href });
    await sleep(4000);
    await shot('1-asli');
    assert.deepEqual(requests.filter(u => /^https?:/.test(u) && !u.includes('api.github.com')), [], 'tanpa aset dari internet');
    assert.ok(await js(`document.fonts.check('700 16px "Plus Jakarta Sans"') && typeof THREE === 'object'`), 'aset lokal termuat');

    for (const tab of ['tab-jadwal', 'historyModal', 'settingsModal', 'tab-home']) {
        await js(`document.querySelector('[data-tab="${tab}"]').click()`); await sleep(500); await shot('tab-' + tab);
        assert.equal(await js(`[...document.querySelectorAll('.tab')].filter(t => t.offsetParent !== null).map(t => t.id).join()`), tab, 'hanya satu tab tampil');
    }
    await js(`themeLight.click()`); await sleep(500); await shot('terang-beranda');
    await js(`document.querySelector('[data-tab="settingsModal"]').click()`); await sleep(500); await shot('terang-pengaturan');
    await js(`document.querySelector('[data-tab="tab-jadwal"]').click()`); await sleep(500); await shot('terang-jadwal');
    await js(`document.querySelector('[data-theme="dark"]').click(); document.querySelector('[data-tab="tab-home"]').click()`);

    // OTA mode asli: firmware lama tak dikirimi apa pun; firmware baru: cek dulu, pasang setelah setuju.
    await js(`window.otaSent = []; window.real = window.MqttAndroid;
        window.MqttAndroid = new Proxy({}, { get: (_, k) => (...a) => { otaSent.push(k); return real[k](); } });
        isOnline = true; lastEspStatusAt = 0; espFw = null; otaUpdateBtn.click()`);
    assert.equal(await js(`otaSent.includes('sendOtaCheck')`), false, 'firmware lama tak dikirimi cek OTA');
    await js(`closeOtaBtn.click(); espFw = '2.12.0'; otaUpdateBtn.click(); onOtaStatus('tersedia', 0, '2.13.0')`);
    assert.equal(await js(`otaSent.includes('sendOtaCheck') && !otaSent.includes('sendOtaUpdate') && otaConfirmModal.classList.contains('show')`), true, 'tanya sebelum pasang');
    await js(`confirmOtaBtn.click(); onOtaStatus('unduh', 40)`);
    assert.match(await js(`otaStatusText.innerText`), /40%/, 'persen unduhan');
    await js(`onOtaStatus('gagal: token ditolak', 0); closeOtaBtn.click(); window.MqttAndroid = real; espFw = null`);

    // Mode asli: jadwal dimatikan => alat menerima daftar kosong; firmware lama tak boleh dikirimi TIMER_.
    await js(`window.sent = []; const old = window.MqttAndroid;
        window.MqttAndroid = new Proxy({}, { get: (_, k) => (...a) => { sent.push(k + ':' + a.join()); return old[k](); } });
        isOnline = true; lastEspStatusAt = 0; schedKnown = true; scheduleEnabled = true; updateUI();
        schedToggle.click(); document.querySelector('[data-timer="15"]').click();`);
    assert.ok((await js(`sent.join('|')`)).includes('sendSchedule:[]'), 'jadwal mati dikirim ke alat');
    assert.ok(!(await js(`sent.join('|')`)).includes('sendTimer'), 'firmware lama tak dikirimi timer');
    await js(`schedToggle.click(); sent.length = 0; document.querySelector('.schedule-toggle').click()`);
    assert.ok((await js(`sent.join('|')`)).includes('"enabled":false'), 'jadwal nonaktif dikirim ke alat');
    await js(`sent.length = 0; espTimerLeft = 0; updateUI(); document.querySelector('[data-timer="15"]').click()`);
    assert.ok((await js(`sent.join('|')`)).includes('sendTimer:15'), 'firmware baru menerima timer');
    await js(`window.MqttAndroid = old; store.setItem('schedPending', '0')`);
    const before = await js(`localStorage.getItem('schedules')`);

    await js(`document.getElementById('settingsBtn').click()`); await sleep(600); await shot('2-pengaturan');
    await js(`document.getElementById('demoModeToggle').click()`); await sleep(4000);
    assert.equal(await js(`DEMO`), true, 'mode uji coba aktif');
    assert.equal(await js(`document.getElementById('connLabel').innerText`), 'ONLINE');
    await shot('3-uji-coba');
    await js(`otaUpdateBtn.click()`); await sleep(1500);
    await js(`confirmOtaBtn.click()`); await sleep(6000); await shot('ota');
    assert.match(await js(`otaStatusText.innerText`), /Selesai.*2\.13\.0/, 'OTA tiruan sampai selesai');
    await js(`closeOtaBtn.click()`);

    await js(`calls.length = 0;
        document.getElementById('manualPumpBtn').click();
        document.getElementById('testBuzzerBtn').click();
        document.getElementById('demoPrayerBtn').click();
        schedToggle.click(); addScheduleBtn.click();
        const s = document.getElementById('autoOnLevelInput'); s.value = 30; s.dispatchEvent(new Event('input')); s.dispatchEvent(new Event('change'));
        document.getElementById('confirmOtaBtn').click();`);
    await sleep(1500);
    assert.equal(await js(`calls.join()`), '', 'tak ada panggilan ke alat asli');

    for (const [name, open] of [['4-automode', `openAutoModeBtn`], ['5-notifikasi', `notifBtn`]]) {
        await sleep(6000);
        await js(`document.querySelectorAll('.code-modal').forEach(m => m.classList.remove('show')); document.getElementById('${open}').click()`);
        await sleep(600); await shot(name);
    }
    await js(`document.querySelectorAll('.code-modal').forEach(m => m.classList.remove('show')); openEditSchedule(schedules[0].id)`); await sleep(600); await shot('6-edit-jadwal');
    await js(`editScheduleModal.classList.remove('show'); promptDeleteSchedule(schedules[0].id)`); await sleep(600); await shot('7-hapus');

    await js(`document.querySelectorAll('.code-modal').forEach(m => m.classList.remove('show')); calls.length = 0;
        currentWaterLevel = 40; document.querySelector('[data-timer="5"]').click()`); await sleep(2500);
    assert.match(await js(`document.getElementById('timerNote').innerText`), /4:5\d/, 'hitung mundur timer');
    await shot('8-timer');
    await js(`openHistoryBtn.click()`); await sleep(600); await shot('9-riwayat');
    assert.ok(await js(`!!document.querySelector('#historyBody polyline')`), 'grafik riwayat');
    await js(`historyModal.classList.remove('show'); checkUpdateBtn.click()`); await sleep(1000); await shot('10-update');
    assert.equal(await js(`updateModal.classList.contains('show')`), true, 'popup update');
    await js(`demoEsp.disconnect(); doUpdateBtn.click(); notifBtn.click(); clearNotifsBtn.click()`); await sleep(600); await shot('11-konfirmasi');
    assert.equal(await js(`JSON.parse(demoEsp.getStoredNotifications()).length > 0`), true, 'belum terhapus sebelum konfirmasi');
    await js(`confirmDeleteBtn.click()`);
    assert.equal(await js(`JSON.parse(demoEsp.getStoredNotifications()).length`), 0, 'terhapus sesudah konfirmasi');
    assert.equal(await js(`calls.filter(c => c !== 'getVersion').join()`), '', 'fitur baru tak menyentuh alat asli'); // baca versi boleh

    await js(`document.getElementById('exitDemoBtn').click()`); await sleep(4000);
    assert.equal(await js(`DEMO`), false, 'kembali ke mode asli');
    assert.equal(await js(`localStorage.getItem('schedules')`), before, 'data asli tidak berubah');
    assert.deepEqual(errors, [], 'tanpa error JavaScript');
    console.log('LULUS');
} finally {
    await Promise.race([send('Browser.close'), sleep(3000)]); // tutup Chrome beserta anak prosesnya
    ws.close();
    chrome.kill();
    await sleep(500);
    try { rmSync(profile, { recursive: true, force: true, maxRetries: 5, retryDelay: 300 }); } catch { /* Chrome masih mengunci: biarkan di Temp */ }
}
