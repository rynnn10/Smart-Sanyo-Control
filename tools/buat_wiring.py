"""Gambar wiring => app/src/main/assets/wiring.svg (tampil di Info & Panduan). Ubah di sini, lalu jalankan lagi."""
import pathlib

W, H = 900, 1180
o = []


def teks(x, y, t, uk=17, warna="#e2e8f0", rata="start", tebal=500):
    o.append(f'<text x="{x}" y="{y}" font-size="{uk}" fill="{warna}" text-anchor="{rata}" font-weight="{tebal}">{t}</text>')


def kotak(x, y, w, h, judul, isi="#111c33", garis="#334155"):
    o.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="14" fill="{isi}" stroke="{garis}" stroke-width="2"/>')
    teks(x + w / 2, y + 28, judul, 18, "#ffffff", "middle", 800)


def kabel(titik, warna):
    o.append(f'<polyline points="{" ".join(f"{x},{y}" for x, y in titik)}" fill="none" stroke="{warna}" stroke-width="4" stroke-linejoin="round"/>')
    for x, y in (titik[0], titik[-1]):
        o.append(f'<circle cx="{x}" cy="{y}" r="6" fill="{warna}"/>')


def daya(x, y, t):  # label daya: semua yang berlabel sama tersambung
    warna = {"5V": "#ef4444", "GND": "#64748b"}[t]
    o.append(f'<rect x="{x}" y="{y - 13}" width="52" height="24" rx="6" fill="{warna}"/>')
    teks(x + 26, y + 5, t, 14, "#fff", "middle", 800)


teks(W / 2, 40, "Wiring Smart Sanyo (WeMos D1 Mini)", 26, "#00f2fe", "middle", 800)
teks(W / 2, 66, "Sementara: disusun dari kode firmware, belum dicek di rangkaian asli", 15, "#fbbf24", "middle")

kotak(330, 90, 240, 90, "Adaptor 5V 2-3A")
daya(385, 150, "5V"); daya(465, 150, "GND")

kotak(340, 230, 220, 520, "WeMos D1 Mini", "#0f3b52", "#00f2fe")
daya(360, 290, "5V"); daya(488, 290, "GND")
kiri = {"D5": 360, "D6": 400, "D7": 530, "D8": 690}
kanan = {"D1": 360, "D2": 500, "D3": 550, "D4": 690}
for p, y in kiri.items():
    teks(352, y + 6, p, 18, "#fff", tebal=800)
for p, y in kanan.items():
    teks(548, y + 6, p, 18, "#fff", "end", 800)

# kiri
kotak(30, 230, 220, 220, "LCD 16x2 I2C")
daya(46, 290, "5V"); daya(110, 290, "GND")
teks(236, 366, "SCL", rata="end"); teks(236, 406, "SDA", rata="end")
kabel([(250, 360), (340, 360)], "#facc15"); kabel([(250, 400), (340, 400)], "#22c55e")

kotak(30, 490, 220, 100, "Tombol OFF")
daya(46, 555, "GND"); teks(236, 536, "kaki 1", rata="end")
kabel([(250, 530), (340, 530)], "#a78bfa")

kotak(30, 650, 220, 100, "Buzzer aktif 5V")
daya(46, 715, "GND"); teks(236, 696, "(+)", rata="end")
kabel([(250, 690), (340, 690)], "#f472b6")

# kanan
kotak(650, 230, 220, 190, "Modul Relay 5V")
teks(664, 366, "IN")
daya(664, 292, "5V"); daya(730, 292, "GND")
teks(856, 381, "NO", 15, "#ef4444", "end", 800); teks(856, 411, "COM", 15, "#fbbf24", "end", 800)
kabel([(560, 360), (650, 360)], "#fb923c")

kotak(650, 440, 220, 190, "Sensor JSN-SR04T")
teks(664, 506, "TRIG")
teks(664, 556, "ECHO")
daya(664, 606, "5V"); daya(730, 606, "GND")
kabel([(560, 500), (650, 500)], "#38bdf8")
# ECHO: digambar sesuai firmware sekarang (D3); lihat catatan merah
kabel([(560, 550), (650, 550)], "#34d399")
o.append('<circle cx="606" cy="550" r="14" fill="#ef4444"/>'); teks(606, 557, "!", 19, "#fff", "middle", 800)

kotak(650, 660, 220, 90, "Tombol ON")
daya(664, 724, "GND"); teks(664, 696, "kaki 1", 15)
kabel([(560, 690), (650, 690)], "#c084fc")

# sisi listrik PLN
kotak(330, 800, 240, 120, "Listrik PLN 220V", "#3b1010", "#ef4444")
teks(450, 860, "Fasa (L) lewat sekring", 15, rata="middle")
teks(450, 886, "Netral (N) langsung ke pompa", 15, rata="middle")
kotak(650, 800, 220, 120, "Pompa Sanyo", "#3b1010", "#ef4444")
kabel([(870, 376), (888, 376), (888, 860), (870, 860)], "#ef4444")
kabel([(870, 406), (879, 406), (879, 782), (450, 782), (450, 800)], "#fbbf24")
kabel([(570, 900), (650, 900)], "#60a5fa")
teks(610, 892, "N", 15, "#60a5fa", "middle", 800)
teks(700, 774, "fasa dari PLN ke COM", 14, "#fbbf24", "middle")

y = 960
teks(30, y, "Catatan", 19, "#00f2fe", tebal=800)
for t, warna in (("Label 5V dan GND yang sama semuanya disambung jadi satu.", "#e2e8f0"),
                 ("(!) ECHO sensor 5V terlalu tinggi untuk D1 Mini, dan D3 pin penentu boot.", "#fca5a5"),
                 ("      Jangan pasang pembagi resistor di D3: alat bisa tidak mau menyala.", "#fca5a5"),
                 ("      Saran: pindahkan ECHO ke D0 lewat 1k, lalu 2k ke GND (firmware perlu diubah).", "#fca5a5"),
                 ("D3 dan D4: jangan tertahan LOW saat alat dinyalakan.", "#e2e8f0"),
                 ("LCD di 5V. Panduan lama menulis 3,3V; ikuti rangkaian yang terbukti jalan.", "#e2e8f0"),
                 ("BAHAYA 220V: kerjakan saat listrik mati, tertutup rapat, jauh dari air.", "#e2e8f0")):
    y += 31
    teks(30, y, t if t.startswith(" ") or t.startswith("(!)") else "• " + t, 16, warna)

svg = (f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {W} {H}" width="{W}" height="{H}" font-family="Segoe UI, Roboto, sans-serif">'
       f'<rect width="{W}" height="{H}" fill="#0a0f1c"/>' + "".join(o) + "</svg>")
pathlib.Path(__file__).resolve().parent.parent.joinpath("app/src/main/assets/wiring.svg").write_text(svg, encoding="utf-8")
print("wiring.svg ditulis")
