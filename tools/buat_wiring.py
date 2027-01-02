"""Gambar wiring => app/src/main/assets/wiring.png (tampil di Info & Panduan).
Jalankan: blender -b -P tools/buat_wiring.py
Garis utuh = dari kode firmware / terlihat di foto. Garis putus = dugaan, belum dipastikan."""
import math
import pathlib

import bpy

W, H = 1200, 1700
AKAR = pathlib.Path(__file__).resolve().parent.parent

bpy.ops.wm.read_factory_settings(use_empty=True)
sc = bpy.context.scene
bahan = {}
huruf = {t: bpy.data.fonts.load(f"C:/Windows/Fonts/{f}") for t, f in ((False, "segoeui.ttf"), (True, "segoeuib.ttf"))}


def mat(hexa):
    if hexa not in bahan:
        m = bpy.data.materials.new(hexa)
        lin = [((int(hexa[i:i + 2], 16) / 255 + 0.055) / 1.055) ** 2.4 for i in (1, 3, 5)]
        m.diffuse_color = (*lin, 1)
        bahan[hexa] = m
    return bahan[hexa]


def pasang(data, x, y, z, warna):
    o = bpy.data.objects.new("o", data)
    o.location = (x / 100, -y / 100, z)
    data.materials.append(mat(warna))
    sc.collection.objects.link(o)


def bidang(titik, warna, z):
    me = bpy.data.meshes.new("m")
    me.from_pydata([(x / 100, -y / 100, 0) for x, y in titik], [], [range(len(titik))])
    pasang(me, 0, 0, z, warna)


def bulat(x, y, w, h, r, warna, z):
    t = []
    for cx, cy, a in ((x + w - r, y + r, -90), (x + w - r, y + h - r, 0), (x + r, y + h - r, 90), (x + r, y + r, 180)):
        t += [(cx + r * math.cos(math.radians(a + i * 15)), cy + r * math.sin(math.radians(a + i * 15))) for i in range(7)]
    bidang(t, warna, z)


def teks(x, y, isi, uk=17, warna="#e2e8f0", rata="LEFT", tebal=False):
    c = bpy.data.curves.new("t", "FONT")
    c.body, c.size, c.align_x, c.font = isi, uk / 100, rata, huruf[tebal]
    pasang(c, x, y, 5, warna)


def titik(x, y, warna, r=7, z=4):
    bidang([(x + r * math.cos(a / 16 * math.tau), y + r * math.sin(a / 16 * math.tau)) for a in range(16)], warna, z)


def garis(a, b, warna, lebar):
    (x1, y1), (x2, y2) = a, b
    p = math.hypot(x2 - x1, y2 - y1)
    nx, ny = (y1 - y2) / p * lebar / 2, (x2 - x1) / p * lebar / 2
    bidang([(x1 + nx, y1 + ny), (x2 + nx, y2 + ny), (x2 - nx, y2 - ny), (x1 - nx, y1 - ny)], warna, 3)


def kabel(jalur, warna, dugaan=False, lebar=5):
    for a, b in zip(jalur, jalur[1:]):
        if not dugaan:
            garis(a, b, warna, lebar)
            titik(*b, warna, lebar / 2, 3)
            continue
        p = math.dist(a, b)
        for s in range(0, int(p), 20):
            u, v = s / p, min(s + 11, p) / p
            garis(*(((a[0] + (b[0] - a[0]) * k), (a[1] + (b[1] - a[1]) * k)) for k in (u, v)), warna, lebar)
    titik(*jalur[0], warna)
    titik(*jalur[-1], warna)


def kotak(x, y, w, h, judul, sub="", isi="#111c33", tepi="#334155"):
    bulat(x - 2, y - 2, w + 4, h + 4, 16, tepi, 1)
    bulat(x, y, w, h, 14, isi, 2)
    teks(x + w / 2, y + 28, judul, 19, "#ffffff", "CENTER", True)
    if sub:
        teks(x + w / 2, y + 50, sub, 14, "#94a3b8", "CENTER")


def daya(x, y, nama):
    bulat(x, y - 13, 50, 24, 6, {"5V": "#ef4444", "GND": "#64748b"}[nama], 4)
    teks(x + 25, y + 5, nama, 14, "#ffffff", "CENTER", True)


MERAH, HITAM, KUNING, HIJAU, ORANYE, BIRU, UNGU, PINK = (
    "#ef4444", "#94a3b8", "#facc15", "#22c55e", "#fb923c", "#38bdf8", "#a78bfa", "#f472b6")

bidang([(0, 0), (W, 0), (W, H), (0, H)], "#0a0f1c", 0)
teks(W / 2, 50, "Wiring Smart Sanyo + UPS 18650", 32, "#00f2fe", "CENTER", True)
teks(W / 2, 82, "Garis utuh: dari firmware atau terlihat di foto.   Garis putus: dugaan, mohon dikoreksi.", 17, "#fbbf24", "CENTER")

# ---------- daya ----------
teks(40, 140, "DAYA (UPS)", 21, "#00f2fe", tebal=True)
kotak(40, 170, 230, 100, "Adaptor 12V 3A", "JSY-1230")
kotak(350, 170, 230, 150, "Charger 2S 8,4V", "lampu merah: mengecas")
kotak(660, 170, 220, 190, "BMS 2S", "ZT-4820-2S")
kotak(970, 170, 200, 100, "Holder 1", "2 sel paralel")
kotak(970, 340, 200, 100, "Holder 2", "2 sel paralel")
for y, n in ((245, "P+"), (305, "P−")):
    teks(674, y + 6, n, 17, "#ffffff", tebal=True)
for y, n in ((245, "B+"), (295, "BM"), (340, "B−")):
    teks(866, y + 6, n, 17, "#ffffff", "RIGHT", True)
kabel([(270, 200), (350, 200)], MERAH)
kabel([(270, 245), (350, 245)], HITAM)
kabel([(580, 245), (660, 245)], MERAH)
kabel([(580, 305), (660, 305)], HITAM)
kabel([(880, 245), (970, 245)], MERAH)
kabel([(880, 295), (915, 295), (915, 305), (1070, 305)], KUNING)
kabel([(880, 340), (900, 340), (900, 390), (970, 390)], HITAM)
kabel([(1070, 270), (1070, 340)], KUNING, lebar=10)
teks(1085, 302, "jumper", 15, KUNING, tebal=True)
teks(1070, 465, "jumper antar holder (tadi kendor)", 15, KUNING, "CENTER")

kotak(350, 400, 230, 90, "Dioda", "gabung adaptor + baterai")
kotak(350, 540, 230, 80, "Saklar daya", "tombol hijau tengah")
kabel([(155, 270), (155, 430), (350, 430)], MERAH, True)
kabel([(660, 265), (625, 265), (625, 430), (580, 430)], MERAH, True)
kabel([(465, 490), (465, 540)], MERAH, True)
kotak(80, 700, 300, 100, "Step-down merah", "12V/8V ke USB 5V")
kotak(560, 700, 300, 100, "Step-down biru LM2596", "setel 5,0V")
kotak(940, 700, 220, 100, "Kipas 5V")
kabel([(465, 620), (465, 665), (230, 665), (230, 700)], MERAH, True)
kabel([(465, 665), (710, 665), (710, 700)], MERAH, True)
kabel([(860, 750), (940, 750)], MERAH)
teks(880, 835, "Keluaran biru = jalur 5V untuk semua label 5V di bawah", 16, MERAH, "CENTER")

# ---------- kontrol ----------
teks(40, 880, "KONTROL", 21, "#00f2fe", tebal=True)
kotak(450, 940, 300, 420, "WeMos D1 Mini", "", "#0f3b52", "#00f2fe")
kabel([(230, 800), (230, 905), (600, 905), (600, 940)], BIRU, True)
teks(245, 895, "kabel USB", 15, BIRU)
for y, n in ((1010, "D5"), (1050, "D6"), (1130, "D7"), (1220, "D8")):
    teks(462, y + 6, n, 19, "#ffffff", tebal=True)
for y, n in ((1010, "D1"), (1110, "D2"), (1160, "D3"), (1260, "D4")):
    teks(738, y + 6, n, 19, "#ffffff", "RIGHT", True)

kotak(60, 960, 270, 130, "LCD 16x2 I2C")
daya(76, 1010, "5V")
daya(132, 1010, "GND")
teks(316, 1016, "SCL", rata="RIGHT")
teks(316, 1056, "SDA", rata="RIGHT")
kabel([(330, 1010), (450, 1010)], KUNING)
kabel([(330, 1050), (450, 1050)], HIJAU)
kotak(60, 1100, 270, 80, "Tombol merah (OFF)")
daya(76, 1155, "GND")
kabel([(330, 1130), (450, 1130)], UNGU)
kotak(60, 1190, 270, 80, "Buzzer aktif")
daya(76, 1245, "GND")
kabel([(330, 1220), (450, 1220)], PINK)

kotak(870, 960, 260, 110, "Relay 30A", "jumper di H")
teks(884, 1016, "IN")
daya(920, 1052, "5V")
daya(976, 1052, "GND")
teks(1118, 1012, "NO", 15, MERAH, "RIGHT", True)
teks(1118, 1052, "COM", 15, KUNING, "RIGHT", True)
kabel([(750, 1010), (870, 1010)], ORANYE)
kotak(870, 1085, 260, 135, "Sensor AJ-SR04M")
teks(884, 1116, "TRIG")
teks(884, 1166, "ECHO")
daya(920, 1200, "5V")
daya(976, 1200, "GND")
kabel([(750, 1110), (870, 1110)], BIRU)
kabel([(750, 1160), (870, 1160)], HIJAU)
titik(810, 1160, MERAH, 15, 4)
teks(810, 1167, "!", 20, "#ffffff", "CENTER", True)
kotak(870, 1235, 260, 70, "Tombol hijau (ON)")
daya(884, 1285, "GND")
kabel([(750, 1260), (870, 1260)], UNGU)

# ---------- 220V (belum terpasang) ----------
teks(40, 1385, "220V (belum terpasang)", 21, MERAH, tebal=True)
kotak(300, 1400, 260, 100, "PLN 220V", "fasa lewat sekring / MCB", "#3b1010", MERAH)
kotak(870, 1400, 260, 100, "Pompa Sanyo", "", "#3b1010", MERAH)
kabel([(1130, 1005), (1180, 1005), (1180, 1450), (1130, 1450)], MERAH, True)
kabel([(1130, 1045), (1160, 1045), (1160, 1370), (430, 1370), (430, 1400)], KUNING, True)
kabel([(560, 1470), (870, 1470)], BIRU, True)
teks(715, 1460, "netral (N)", 15, BIRU, "CENTER")

for i, (isi, warna) in enumerate((
        ("Label 5V dan GND yang sama tersambung jadi satu; GND ikut ke P−.", "#e2e8f0"),
        ("(!) ECHO sensor 5V terlalu tinggi untuk D1 Mini, dan D3 pin penentu boot. Belum ditangani.", "#fca5a5"),
        ("Baterai 2S2P: penuh 8,4V. Tiap pasang (B− ke BM, BM ke B+) sekitar 4,1V.", "#e2e8f0"),
        ("Baterai hanya menghidupkan kontrol. Pompa tetap butuh PLN.", "#e2e8f0"),
        ("Tombol hitam kecil di sisi holder: on/off baterai.", "#e2e8f0"),
        ("BAHAYA 220V: kerjakan saat listrik mati, terminal tertutup, jauh dari air.", "#fca5a5"))):
    teks(40, 1550 + i * 32, "• " + isi, 18, warna)

cam = bpy.data.cameras.new("c")
cam.type, cam.ortho_scale = "ORTHO", max(W, H) / 100
kamera = bpy.data.objects.new("c", cam)
kamera.location = (W / 200, -H / 200, 50)
sc.collection.objects.link(kamera)
sc.camera = kamera
sc.render.engine = "BLENDER_WORKBENCH"
sc.display.shading.light, sc.display.shading.color_type = "FLAT", "MATERIAL"
sc.view_settings.view_transform = "Standard"
sc.render.resolution_x, sc.render.resolution_y = W, H
sc.render.resolution_percentage = 200
sc.render.image_settings.file_format = "PNG"
sc.render.filepath = str(AKAR / "app/src/main/assets/wiring.png")
bpy.ops.render.render(write_still=True)
