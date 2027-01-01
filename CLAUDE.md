
# Sambungan ke web portofolio (rynnn10.github.io) — dicatat 01-01-2027

Yang sudah diubah dari sesi web:
- Repo GitHub ini mendapat `.github/workflows/beritahu-portofolio.yml` (commit 7f95873). Folder lokal belum punya commit itu: `git pull` dulu sebelum push.
- Rilis v3.19.0 sudah terbit lewat `python rilis.py` (APK publik) dan terpasang di HP. Disetujui pemilik sebagai "3.18.0"; versi sudah naik ke 3.19.0 saat build.
- Web sudah menampilkan versi, catatan, dan ikon v3.19.0. Kartunya tetap hanya preview (tanpa tombol unduh). Video pratinjau direkam ulang dari aset lokal dalam Mode Uji Coba.
- Kode sumber di folder ini belum di-commit/push; tag v3.19.0 di GitHub menunjuk commit lama.

Untuk rilis berikutnya:
- Web menyinkron otomatis tiap jam dari GitHub Releases. Agar seketika, pasang secret `SITE_TOKEN` di repo ini.
- Catatan rilis diambil dari teks rilis (entri CHANGELOG). Jangan taruh token, alamat broker, atau data pribadi di sana.
- Video di web hanya berganti bila rilis menyertakan `preview.mp4` (tanpa suara, 1200x800, maks. 2 MB, Mode Uji Coba, tanpa data pribadi). Tanya pemilik dulu sebelum melampirkannya.

# Riwayat Pembaruan di aplikasi

Tiap naik versi (aplikasi atau firmware) tulis entri di `CHANGELOG.md` masing-masing, tiap baris diawali `Tambah:`, `Ubah:`, atau `Hapus:`, lalu `python tools/buat_riwayat.py` (dipanggil juga oleh `rilis.py` dan `ota-publish.ps1`). Jangan edit `app/src/main/assets/riwayat.js` dengan tangan.

# Alur tiap update (disuruh pemilik, 02-01-2027)

Setiap update yang mengubah perilaku atau tampilan, jalankan sampai selesai tanpa bertanya lagi:
1. Naikkan versi dan tulis `CHANGELOG.md`.
2. Tes dan build lewat antrean; gagal = berhenti, jangan rilis.
3. Pasang ke HP lewat wireless debugging (WiFi) atau IP Tailscale: `adb connect <ip>:5555`, lalu `adb -s <serial> install -r`, tanpa membuka aplikasi. Cek `adb mdns services` bila alamat lama gagal.
4. Commit, `git pull --rebase`, push ke `main`.
5. Rilis: `python rilis.py` (APK publik di GitHub Releases).
6. Bila firmware berubah: `ota-publish.ps1` (repo privat), perbarui alat saat pompa mati, dan commit di folder firmware.

Firmware (`config.h` berisi sandi WiFi dan token) dan berkas `.bin` tidak pernah masuk repo publik.
