// Dibuat oleh tools/buat_riwayat.py dari CHANGELOG.md. Jangan diedit tangan.
const RIWAYAT = {
 "app": [
  {
   "versi": "3.34.0",
   "tanggal": "2027-01-03",
   "catatan": [
    "Ubah: pin A0 untuk deteksi listrik => estimasi baterai dari tegangan step-down, bisa disamakan dengan multimeter",
    "Tambah: gambar wiring buzzer dan baca baterai di bagian atas Info & Panduan, berikut cara tes kerasnya buzzer",
    "Ubah: tombol Radar menimpa judul Ketinggian Air => sebaris di sampingnya",
    "Hapus: notifikasi dan panduan listrik padam"
   ]
  },
  {
   "versi": "3.33.0",
   "tanggal": "2027-01-03",
   "catatan": [
    "Tambah: ketuk \"Listrik\" di Beranda untuk melihat nilai pin A0 dan cara kerja deteksi listrik (butuh firmware alat 2.24.0)",
    "Ubah: kartu jadwal tetap bertulis Offline setelah alat tersambung => ikut diperbarui",
    "Ubah: layar kosong di jadwal salat, grafik pompa, dan notifikasi tampak janggal => ada keterangan, tombol yang tak perlu disembunyikan",
    "Ubah: judul kecil berhuruf komik sulit dibaca => huruf biasa; kotak geser jadwal tidak terpotong"
   ]
  },
  {
   "versi": "3.32.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Tambah: notifikasi sensor bermasalah dan listrik padam, bisa dimatikan di Atur Notifikasi (butuh firmware alat 2.23.0)",
    "Tambah: baris kesehatan alat di Beranda (WiFi, sensor, versi alat, listrik)",
    "Tambah: jejak 5 bacaan terakhir di radar sensor",
    "Tambah: panduan pemasangan deteksi listrik padam",
    "Ubah: Beranda panjang => dirapatkan supaya muat satu layar",
    "Ubah: air penuh berwarna sama dengan sedang => biru tua mulai 80%",
    "Hapus: pilihan animasi latar dan partikel 3D, diganti hiasan diam per tema"
   ]
  },
  {
   "versi": "3.31.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Ubah: simulasi sensor berupa gambar tangki => tampilan radar: kerucut area baca, cincin jarak, garis sapu, dan lebar area di jarak itu"
   ]
  },
  {
   "versi": "3.30.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Tambah: Simulasi sensor di Beranda: gambar tangki dan jarak dari bacaan alat yang sebenarnya (butuh firmware alat 2.22.0)"
   ]
  },
  {
   "versi": "3.29.2",
   "tanggal": "2027-01-02",
   "catatan": [
    "Ubah: internet HP sempat putus atau belum siap membuat aplikasi terus \"Terputus\" => menyambung ulang sendiri tiap 5 detik sampai berhasil (aplikasi dan layanan latar)"
   ]
  },
  {
   "versi": "3.29.1",
   "tanggal": "2027-01-02",
   "catatan": [
    "Ubah: sudut pandang model 3D => sama dengan foto alat dari atas (tutup di kanan, kipas di bawah)",
    "Ubah: papan sensor di model membujur => melintang, ditambah adaptor 12V",
    "Ubah: nama sensor JSN-SR04T => AJ-SR04M sesuai tulisan di papan"
   ]
  },
  {
   "versi": "3.29.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Tambah: panduan bongkar dan pasang ulang lengkap, dengan gambar pin D1 Mini, pad BMS, dan arah dioda",
    "Tambah: cubit dua jari untuk memperbesar gambar di titik mana pun, ketuk dua kali untuk perbesar cepat",
    "Ubah: gambar wiring dan 3D agak buram saat diperbesar => dua kali lebih tajam",
    "Ubah: tema awal Ocean => Shonen (dialihkan sekali, bisa diganti lagi di Pengaturan)"
   ]
  },
  {
   "versi": "3.28.1",
   "tanggal": "2027-01-02",
   "catatan": [
    "Tambah: gambar tampak depan box (saklar daya, LCD, tombol ON dan OFF)",
    "Ubah: model dan video 3D kurang mirip => disesuaikan dengan foto alat (posisi D1 Mini, papan sensor, step-down, colokan 12V, dioda, charger)"
   ]
  },
  {
   "versi": "3.28.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Tambah: video putar model 3D di Info & Panduan",
    "Ubah: ketuk gambar hanya memperbesar di dalam popup => layar penuh mendatar, ketuk lagi untuk memperbesar, tombol X atau Kembali untuk menutup"
   ]
  },
  {
   "versi": "3.27.1",
   "tanggal": "2027-01-02",
   "catatan": [
    "Ubah: gambar wiring terpotong, harus digeser => utuh selebar layar, ketuk untuk memperbesar"
   ]
  },
  {
   "versi": "3.27.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Tambah: model 3D alat di Info & Panduan, tata letak mengikuti alat asli"
   ]
  },
  {
   "versi": "3.26.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Ubah: gambar wiring hanya bagian kontrol dengan adaptor 5V => sesuai alat: adaptor 12V, charger 2S, BMS, baterai 2S2P, dua step-down, kontrol, dan 220V"
   ]
  },
  {
   "versi": "3.25.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Ubah: pompa dimatikan sempat tampil menyala lagi sebentar => tampilan tetap sesuai tombol sampai alat mengonfirmasi",
    "Tambah: gambar wiring di Info & Panduan (sementara, belum dicek di rangkaian asli)"
   ]
  },
  {
   "versi": "3.24.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Ubah: saklar notifikasi dan suara tercampur di Pengaturan => popup sendiri, dikelompokkan Azan, Air, Pompa & alat",
    "Ubah: popup selalu biru gelap => mengikuti warna, garis, dan huruf tema, termasuk dialog Keluar"
   ]
  },
  {
   "versi": "3.23.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Ubah: di tema kartun, info dari atas berupa kartu berikon => balon ucapan yang disampaikan ninja"
   ]
  },
  {
   "versi": "3.22.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Hapus: label \"Berikutnya\" di daftar jadwal salat",
    "Ubah: tombol volume mematikan azan harus diaktifkan di Aksesibilitas => otomatis, aplikasi dibuka atau di latar belakang",
    "Hapus: pengaturan Tombol Volume Matikan Azan dan izin Aksesibilitas",
    "Ubah: info dari atas berupa satu baris kecil => kartu berwarna dengan ikon, judul, dan garis waktu",
    "Ubah: tema terpilih tak kelihatan di tema terang => disorot penuh dengan centang",
    "Tambah: huruf mengikuti tema Ninja, Shonen, Retro Pop, dan Desa Hijau",
    "Tambah: perkiraan penuh dalam sekian menit saat pompa mengisi",
    "Tambah: notifikasi alat offline lebih dari 10 menit",
    "Tambah: grafik menit pompa per hari dan perkiraan biaya listrik bulanan",
    "Tambah: widget layar utama dengan level air dan tombol pompa",
    "Tambah: saklar on/off tiap jenis notifikasi di Pengaturan",
    "Tambah: rentang grafik 6 jam, 24 jam, 7 hari",
    "Tambah: maskot ninja tidur saat pompa mati dan bangun saat menyala"
   ]
  },
  {
   "versi": "3.21.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Ubah: salat berikutnya hanya label kecil, hilang sesudah Isya => kartu besar dengan hitung mundur dan garis kemajuan, lanjut ke Subuh besok",
    "Ubah: grafik riwayat kecil di tengah kartu => satu layar penuh dengan skala persen",
    "Tambah: tema Ninja, Shonen, Retro Pop, dan Desa Hijau"
   ]
  },
  {
   "versi": "3.20.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Tambah: Riwayat Pembaruan aplikasi dan firmware alat di Pengaturan"
   ]
  },
  {
   "versi": "3.19.0",
   "tanggal": "2027-01-01",
   "catatan": [
    "Ubah: Semua dalam satu halaman panjang => menu bawah: Beranda, Jadwal, Riwayat, Pengaturan",
    "Ubah: Pompa dan timer harus digulir dulu => beranda lebih ringkas",
    "Ubah: Ikon dan huruf diambil dari internet => tersimpan di dalam aplikasi",
    "Tambah: Hanya tema gelap => ada tema Terang",
    "Ubah: Update firmware tanpa cek versi dan tanpa persen => cek versi, persen unduhan, pesan gagal jelas (firmware 2.12.0, repo privat)",
    "Tambah: Sumur kering tak terdeteksi => pilihan deteksi sumur kering (firmware 2.12.0)"
   ]
  },
  {
   "versi": "3.18.0",
   "tanggal": "2026-12-30",
   "catatan": [
    "Ubah: Saklar Jadwal Pompa dimatikan tapi alat tetap menjalankan jadwal => alat ikut berhenti, posisi saklar diingat",
    "Ubah: Mematikan satu jadwal tidak dikirim ke alat => langsung dikirim (atau saat alat online lagi)",
    "Tambah: Tidak ada timer => nyalakan 5/15/30/60 menit (butuh firmware alat 2.11.0)",
    "Ubah: Pompa bisa menyala tanpa batas => pilihan batas lama pompa, diputus otomatis",
    "Tambah: Tidak ada riwayat => riwayat pemakaian pompa dan grafik air 24 jam",
    "Ubah: Hapus Semua notifikasi langsung terhapus => minta konfirmasi",
    "Tambah: Update harus lewat kabel/APK kiriman => cek update dan pasang dari dalam aplikasi",
    "Ubah: Ikon bawaan => ikon Smart Sanyo baru (layar utama, notifikasi, layar muat, header, dialog Keluar, web)"
   ]
  },
  {
   "versi": "3.17.0",
   "tanggal": "2026-12-30",
   "catatan": [
    "Ubah: Mode Demo hanya panel kecil, tombol tetap mengirim perintah ke alat asli => Mode Uji Coba dengan alat tiruan: semua fitur bisa dicoba, pompa asli tidak disentuh, perubahan tidak disimpan",
    "Ubah: Popup polos tanpa animasi => popup membulat, latar buram, muncul dengan animasi, ikon bulat di konfirmasi",
    "Ubah: Tombol beda-beda gaya => satu gaya tombol, ada efek saat ditekan",
    "Ubah: Pengaturan satu daftar panjang => dikelompokkan: suara & notifikasi, tampilan, alat & aplikasi",
    "Ubah: \"Saklar\", \"Shalat/solat\", \"ESP\", huruf kapital di pesan => \"Pompa\", \"Salat\", \"Alat\", huruf biasa",
    "Ubah: Alat offline tetap tertulis \"Pompa Air Mati\" => \"Status tidak diketahui\"",
    "Ubah: Popup Auto Mode selalu menampilkan 20% / 95% => ikut nilai yang tersimpan di alat",
    "Ubah: Daftar jadwal kosong tanpa keterangan => \"Belum ada jadwal\"",
    "Ubah: Dialog Keluar warna bawaan => warna senada aplikasi",
    "Tambah: Versi tidak tampil => tampil di bagian bawah aplikasi"
   ]
  },
  {
   "versi": "3.16.0",
   "tanggal": "2026-07-11",
   "catatan": [
    "Tambah: tombol volume mematikan azan saat aplikasi di latar atau layar terkunci (layanan Aksesibilitas)"
   ]
  },
  {
   "versi": "3.15.0",
   "tanggal": "2026-07-10",
   "catatan": [
    "Ubah: tombol volume belum mematikan azan saat aplikasi terbuka => mematikan azan"
   ]
  },
  {
   "versi": "3.14.0",
   "tanggal": "2026-07-10",
   "catatan": [
    "Ubah: alat offline atau sensor lepas tetap digambar air => cincin abu berdenyut dengan keterangan",
    "Ubah: tombol update firmware bisa ditekan saat alat offline => dikunci"
   ]
  },
  {
   "versi": "3.13.0",
   "tanggal": "2026-07-10",
   "catatan": [
    "Tambah: tombol update firmware alat lewat OTA di Pengaturan"
   ]
  },
  {
   "versi": "3.12.0",
   "tanggal": "2026-07-10",
   "catatan": [
    "Tambah: ketinggian air langsung, tulisan \"Sensor Tidak Terpasang\" bila sensor lepas",
    "Ubah: azan berbunyi dobel => sekali per hari per salat",
    "Ubah: status online tak pernah kembali offline => mengikuti keadaan alat",
    "Ubah: saklar bisa ditekan saat alat belum tersambung => dikunci"
   ]
  },
  {
   "versi": "3.11.1",
   "tanggal": "2026-07-05",
   "catatan": [
    "Ubah: lokasi dan geser jadwal salat diterapkan manual => otomatis tiap aplikasi dibuka"
   ]
  },
  {
   "versi": "3.11.0",
   "tanggal": "2026-07-05",
   "catatan": [
    "Tambah: saklar bunyi buzzer alat dan tombol tes"
   ]
  },
  {
   "versi": "3.10.0",
   "tanggal": "2026-07-02",
   "catatan": [
    "Ubah: geser jadwal salat hilang saat dibuka ulang => tersimpan"
   ]
  },
  {
   "versi": "3.9.0",
   "tanggal": "2026-07-02",
   "catatan": [
    "Tambah: pilih semua notifikasi",
    "Tambah: geser semua jadwal salat sekaligus"
   ]
  },
  {
   "versi": "3.8.0",
   "tanggal": "2026-07-02",
   "catatan": [
    "Tambah: saklar notifikasi",
    "Tambah: matikan azan dari notifikasi dan tombol volume",
    "Ubah: kepala daftar notifikasi dirapikan"
   ]
  },
  {
   "versi": "3.6.0",
   "tanggal": "2026-07-01",
   "catatan": [
    "Tambah: tombol Batal di notifikasi air kritis atau penuh"
   ]
  },
  {
   "versi": "3.5.0",
   "tanggal": "2026-07-01",
   "catatan": [
    "Ubah: popup Auto Mode jadi dua kartu batas",
    "Tambah: Info & Panduan aplikasi",
    "Tambah: hapus notifikasi pilihan lewat ceklis",
    "Hapus: saklar induk Auto Mode"
   ]
  },
  {
   "versi": "3.4.0",
   "tanggal": "2026-07-01",
   "catatan": [
    "Tambah: azan tetap berbunyi saat aplikasi ditutup",
    "Ubah: volume azan ikut tombol volume media HP"
   ]
  },
  {
   "versi": "3.3.0",
   "tanggal": "2026-07-01",
   "catatan": [
    "Tambah: jadwal salat dan riwayat notifikasi sama di semua perangkat"
   ]
  },
  {
   "versi": "3.2.1",
   "tanggal": "2026-07-01",
   "catatan": [
    "Tambah: jadwal salat dikirim ke alat untuk tampil di LCD"
   ]
  },
  {
   "versi": "3.2.0",
   "tanggal": "2026-07-01",
   "catatan": [
    "Tambah: suara azan otomatis",
    "Tambah: versi web"
   ]
  },
  {
   "versi": "3.0.0",
   "tanggal": "2026-07-01",
   "catatan": [
    "Tambah: efek air tumpah, 4 tema warna, jam dan tanggal, jadwal salat GPS, notifikasi di latar",
    "Ubah: Auto Mode pindah ke popup sendiri"
   ]
  },
  {
   "versi": "2.4.0",
   "tanggal": "2026-07-01",
   "catatan": [
    "Ubah: gambar air datar => gelombang 3D yang miring mengikuti HP"
   ]
  },
  {
   "versi": "2.0.0",
   "tanggal": "2026-06-30",
   "catatan": [
    "Ubah: lewat server cloud => langsung lewat MQTT"
   ]
  }
 ],
 "alat": [
  {
   "versi": "2.24.0",
   "tanggal": "2027-01-03",
   "catatan": [
    "Tambah: nilai mentah pin A0 ikut dikirim untuk cek rangkaian deteksi listrik"
   ]
  },
  {
   "versi": "2.23.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Tambah: notifikasi sensor jarak tidak terbaca lebih dari 1 menit",
    "Tambah: notifikasi listrik padam dan menyala lagi (butuh pembagi tegangan adaptor ke pin A0)"
   ]
  },
  {
   "versi": "2.22.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Ubah: tombol di layar jadwal solat hanya menampilkan Subuh => digeser satu per satu sampai Isya",
    "Ubah: animasi geser LCD terlalu cepat (0,2 dtk) => 0,56 dtk, arahnya mengikuti tombol ON atau OFF",
    "Ubah: tombol kadang meloncati layar saat dilepas => satu tekanan satu layar",
    "Tambah: status membawa jarak sensor dan jumlah gema"
   ]
  },
  {
   "versi": "2.21.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Tambah: perkiraan \"Penuh ~N mnt\" di LCD saat pompa mengisi"
   ]
  },
  {
   "versi": "2.20.0",
   "tanggal": "2027-01-02",
   "catatan": [
    "Ubah: OTA macet di 85% (memori tinggal 4-6 KB) => alat restart dulu lalu mengunduh, hemat daya WiFi dimatikan, coba 4 kali, sebab gagal dilaporkan"
   ]
  },
  {
   "versi": "2.19.0",
   "tanggal": "2027-01-01",
   "catatan": [
    "Tambah: Baru nyala: tak jelas WiFi tersambung atau tidak => layar \"Menyambung\", lalu \"WiFi Berhasil\" (nama WiFi) atau \"WiFi Gagal\" (cara buka hotspot)"
   ]
  },
  {
   "versi": "2.18.0",
   "tanggal": "2027-01-01",
   "catatan": [
    "Ubah: lcd-virtual.html hanya lewat kabel USB => juga lewat WiFi (MQTT), alat cukup diberi daya"
   ]
  },
  {
   "versi": "2.17.0",
   "tanggal": "2027-01-01",
   "catatan": [
    "Tambah: Bar air diam saat mengisi => ujung bar bergelombang",
    "Tambah: Waktu salat hanya teks => lonceng bergoyang",
    "Tambah: Sinyal WiFi hanya angka => ikon batang 1-4",
    "Ubah: Layar langsung berganti => bergeser masuk dari kanan",
    "Tambah: Tangki penuh hanya notifikasi HP => layar centang \"Tangki Penuh\""
   ]
  },
  {
   "versi": "2.16.0",
   "tanggal": "2027-01-01",
   "catatan": [
    "Tambah: Timer tak terlihat di LCD => hitung mundur \"Mati dlm mm:ss\"",
    "Ubah: Pemutusan pompa diam-diam => layar peringatan + lampu latar berkedip 20 detik",
    "Ubah: Nyala langsung ke data => sapaan diketik, lalu animasi menyambung WiFi",
    "Ubah: lcd-virtual.html => 6 tombol coba (tidak menyentuh relay)"
   ]
  },
  {
   "versi": "2.15.0",
   "tanggal": "2027-01-01",
   "catatan": [
    "Tambah: LCD air hanya angka => bar level bergerak",
    "Tambah: Pompa hidup hanya tulisan => tetesan air berjalan"
   ]
  },
  {
   "versi": "2.14.0",
   "tanggal": "2027-01-01",
   "catatan": [
    "Ubah: LCD tak terpasang/rusak => alat tertahan menit-an saat nyala => LCD dilewati",
    "Tambah: Isi LCD hanya terlihat di LCD fisik => juga dikirim lewat USB, tampil di lcd-virtual.html"
   ]
  },
  {
   "versi": "2.13.0",
   "tanggal": "2027-01-01",
   "catatan": [
    "Ubah: Hanya 2 WiFi tersimpan => 5 WiFi, sama dengan proyek ESP lain",
    "Tambah: Gagal semua => diam offline => menyalakan hotspot Sanyo-Setup (buka http://192.168.4.1 untuk pilih WiFi)",
    "Ubah: Nyala alat menunggu WiFi sampai 50 detik => tombol & sensor langsung jalan"
   ]
  },
  {
   "versi": "2.12.0",
   "tanggal": "2026-12-30",
   "catatan": [
    "Ubah: OTA unduh dari repo publik tanpa cek versi => repo privat, cek versi dulu, persen dilaporkan, coba 3 kali, ditolak saat pompa hidup",
    "Tambah: Sumur kering tak terdeteksi => DRYRUN_<menit>: diputus bila air tak naik 2%",
    "Ubah: Perintah MQTT tak dikenal mematikan pompa => diabaikan"
   ]
  },
  {
   "versi": "2.11.0",
   "tanggal": "2026-12-30",
   "catatan": [
    "Tambah: Tidak ada timer => perintah TIMER_<menit>: pompa hidup lalu mati sendiri",
    "Ubah: Pompa bisa menyala tanpa batas => MAXRUN_<menit>: diputus otomatis dan auto ON dimatikan",
    "Ubah: Status tanpa versi => status membawa fw, timerLeft, maxRun"
   ]
  },
  {
   "versi": "2.10.0",
   "tanggal": "2026-07-10",
   "catatan": [
    "Ubah: sensor lepas disamakan dengan tangki penuh => dibedakan, Auto Mode tidak menebak level",
    "Ubah: catatan waktu salat bisa dobel => sekali per hari"
   ]
  },
  {
   "versi": "2.9.3",
   "tanggal": "2026-07-06",
   "catatan": [
    "Ubah: tombol fisik => tap ganti layar LCD, tahan untuk pompa, sama saat online atau offline"
   ]
  },
  {
   "versi": "2.9.2",
   "tanggal": "2026-07-05",
   "catatan": [
    "Ubah: menyambung ulang WiFi menghentikan alat => berjalan di latar"
   ]
  },
  {
   "versi": "2.9.1",
   "tanggal": "2026-07-05",
   "catatan": [
    "Ubah: pompa selalu mati setiap alat baru menyala"
   ]
  },
  {
   "versi": "2.9.0",
   "tanggal": "2026-07-05",
   "catatan": [
    "Tambah: jadwal, jadwal salat, dan Auto Mode tersimpan, tidak hilang saat listrik mati"
   ]
  },
  {
   "versi": "2.8.1",
   "tanggal": "2026-07-01",
   "catatan": [
    "Ubah: maksimal 5 jadwal => 20 jadwal"
   ]
  },
  {
   "versi": "2.8.0",
   "tanggal": "2026-07-01",
   "catatan": [
    "Tambah: tombol fisik untuk pompa saat offline dan ganti layar LCD saat online"
   ]
  },
  {
   "versi": "2.7.1",
   "tanggal": "2026-07-01",
   "catatan": [
    "Ubah: lama tampil tiap layar LCD bisa diatur, jadwal salat bergiliran"
   ]
  },
  {
   "versi": "2.7.0",
   "tanggal": "2026-07-01",
   "catatan": [
    "Tambah: alat menyiarkan jadwal salat dan riwayat notifikasi ke semua perangkat"
   ]
  },
  {
   "versi": "2.6.0",
   "tanggal": "2026-07-01",
   "catatan": [
    "Tambah: LCD beberapa layar bergilir dan layar waktu salat",
    "Hapus: penanda auto dan nomor WiFi di layar utama (penyebab huruf sisa)"
   ]
  },
  {
   "versi": "2.5.1",
   "tanggal": "2026-07-01",
   "catatan": [
    "Ubah: tangki penuh bisa memicu pompa ON setelah restart => tidak lagi"
   ]
  },
  {
   "versi": "2.5.0",
   "tanggal": "2026-07-01",
   "catatan": [
    "Tambah: perintah buzzer dan nama perangkat sanyo-kontrol"
   ]
  },
  {
   "versi": "2.4.1",
   "tanggal": "2026-07-01",
   "catatan": [
    "Tambah: LCD menulis PENUH saat air terlalu dekat sensor"
   ]
  },
  {
   "versi": "2.3.1",
   "tanggal": "2026-07-01",
   "catatan": [
    "Ubah: bacaan sensor yang melonjak langsung dipakai => dikonfirmasi 3 kali"
   ]
  },
  {
   "versi": "2.3.0",
   "tanggal": "2026-07-01",
   "catatan": [
    "Tambah: jam dari internet (WIB) dan jadwal ON/OFF mingguan"
   ]
  },
  {
   "versi": "2.0.0",
   "tanggal": "2026-06-30",
   "catatan": [
    "Ubah: lewat server cloud => MQTT, dua WiFi cadangan, auto ON/OFF, tombol fisik, LCD, buzzer"
   ]
  }
 ]
};
