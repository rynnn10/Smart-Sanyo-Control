"""Model 3D alat (tata letak dijiplak dari foto tampak atas) => PNG.
Jalankan: blender -b -P tools/buat_wiring3d.py -- <folder proyek>/app/src/main/assets/wiring3d.png
Koordinat x, y = piksel foto acuan; z = tinggi dalam cm."""
import math
import sys

import bpy
from mathutils import Vector

bpy.ops.wm.read_factory_settings(use_empty=True)
sc = bpy.context.scene
bahan = {}


def P(x, y, z=0.0):
    return Vector(((x - 600) / 44, (1200 - y) / 44, z))


def mat(hexa):
    if hexa not in bahan:
        m = bpy.data.materials.new(hexa)
        m.diffuse_color = (*[((int(hexa[i:i + 2], 16) / 255 + 0.055) / 1.055) ** 2.4 for i in (1, 3, 5)], 1)
        bahan[hexa] = m
    return bahan[hexa]


def jadi(o, warna, bevel=0.0):
    o.data.materials.append(mat(warna))
    if bevel:
        m = o.modifiers.new("b", "BEVEL")
        m.width, m.segments = bevel, 3
    return o


def balok(x1, y1, x2, y2, z1, z2, warna, bevel=0.06):
    a, b = P(x1, y1, z1), P(x2, y2, z2)
    bpy.ops.mesh.primitive_cube_add(size=1, location=(a + b) / 2)
    o = bpy.context.object
    o.scale = [abs(b[i] - a[i]) for i in range(3)]
    bpy.ops.object.transform_apply(location=False, rotation=False, scale=True)
    return jadi(o, warna, bevel)


def silinder(a, b, r, warna, bevel=0.05):
    bpy.ops.mesh.primitive_cylinder_add(vertices=40, radius=r, depth=(b - a).length, location=(a + b) / 2)
    o = bpy.context.object
    o.rotation_euler = (b - a).to_track_quat("Z", "Y").to_euler()
    return jadi(o, warna, bevel)


def tegak(x, y, z1, z2, r, warna):
    return silinder(P(x, y, z1), P(x, y, z2), r, warna)


def kabel(warna, titik, r=0.09, selongsong=()):
    c = bpy.data.curves.new("k", "CURVE")
    c.dimensions, c.bevel_depth, c.bevel_resolution, c.use_fill_caps = "3D", r, 4, True
    s = c.splines.new("BEZIER")
    s.bezier_points.add(len(titik) - 1)
    for bp, t in zip(s.bezier_points, titik):
        bp.co = P(*t)
        bp.handle_left_type = bp.handle_right_type = "AUTO"
    o = bpy.data.objects.new("k", c)
    sc.collection.objects.link(o)
    jadi(o, warna)
    for i in selongsong:  # selongsong bakar kuning di sambungan
        a, b = P(*titik[i]), P(*titik[i + 1])
        tengah, arah = a.lerp(b, 0.5), (b - a).normalized()
        silinder(tengah - arah * 0.5, tengah + arah * 0.5, r * 1.7, "#f2c40f", 0)


def label(x, y, z, isi):
    c = bpy.data.curves.new("t", "FONT")
    c.body, c.size, c.align_x, c.align_y = isi, 0.72, "CENTER", "CENTER"
    c.font = bpy.data.fonts.load("C:/Windows/Fonts/segoeuib.ttf", check_existing=True)
    t = bpy.data.objects.new("t", c)
    t.location, t.rotation_euler = P(x, y, z), (math.radians(KEMIRINGAN), 0, math.pi)
    sc.collection.objects.link(t)
    jadi(t, "#0b1220")
    lebar = len(isi) * 0.43 + 0.5
    p = [(-lebar / 2, -0.52, -0.05), (lebar / 2, -0.52, -0.05), (lebar / 2, 0.52, -0.05), (-lebar / 2, 0.52, -0.05)]
    me = bpy.data.meshes.new("l")
    me.from_pydata(p, [], [(0, 1, 2, 3)])
    b = bpy.data.objects.new("l", me)
    b.location, b.rotation_euler = t.location, t.rotation_euler
    sc.collection.objects.link(b)
    jadi(b, "#ffffff")


KEMIRINGAN = 30
HITAM, HITAM2, PCB_HIJAU, PCB_BIRU, PERAK, PUTIH = "#1b1d22", "#2b2e35", "#1f7a3d", "#1450a0", "#c3c7cc", "#e9ecef"
MERAH, KUNING, BIRU, HIJAU, ORANYE, UNGU, COKLAT, ABU, KABEL_HITAM = (
    "#d8232a", "#f2c40f", "#1f5fd0", "#1c9a4a", "#ee7d1a", "#7b4fc0", "#7a4326", "#9aa0a6", "#101114")

# tampak depan tutup: blender -b -P tools/buat_wiring3d.py -- <keluaran.png> depan
if "depan" in sys.argv:
    balok(85, 780, 1115, 1580, -1.0, 0, HITAM2, 0.5)
    balok(130, 825, 1070, 1535, 0, 0.12, HITAM, 0.2)
    for x in (125, 1075):
        for y in (820, 1540):
            tegak(x, y, 0.1, 0.3, 0.6, PERAK)
            balok(x - 16, y - 3, x + 16, y + 3, 0.3, 0.32, HITAM, 0)
            balok(x - 3, y - 16, x + 3, y + 16, 0.3, 0.32, HITAM, 0)
    balok(355, 1290, 745, 1455, 0.12, 0.3, "#0a0a0c")  # LCD
    balok(385, 1325, 715, 1420, 0.3, 0.34, "#1b2a8f", 0)
    tegak(580, 1185, 0.12, 0.6, 1.0, "#15161a")  # saklar daya
    tegak(580, 1185, 0.6, 1.0, 0.65, "#22c55e")
    for x, w in ((825, "#22c55e"), (940, "#e4322b")):
        tegak(x, 1325, 0.12, 1.1, 0.95, w)
    for x, y, isi in ((600, 880, "IP65 220x170x75"), (580, 1090, "Saklar daya"), (550, 1510, "LCD 16x2"), (825, 1245, "ON"), (940, 1245, "OFF")):
        label(x, y, 1.4, isi)
    for o in sc.collection.objects:
        if o.type == "FONT" or o.name.startswith("l"):
            o.rotation_euler = (0, 0, 0)
    cam = bpy.data.cameras.new("c")
    cam.type, cam.ortho_scale = "ORTHO", 24
    kamera = bpy.data.objects.new("c", cam)
    kamera.location = P(600, 1180, 60)
    sc.collection.objects.link(kamera)
    sc.camera = kamera
    sc.render.engine = "BLENDER_WORKBENCH"
    d = sc.display
    d.shading.light, d.shading.color_type, d.shading.show_shadows, d.shading.show_cavity = "STUDIO", "MATERIAL", True, True
    d.shading.shadow_intensity, d.light_direction, d.render_aa = 0.2, (0.4, 0.3, 0.85), "16"
    sc.view_settings.view_transform = "Standard"
    sc.view_settings.exposure = 0.9
    sc.render.film_transparent = False
    sc.world = bpy.data.worlds.new("w")
    sc.render.resolution_x, sc.render.resolution_y = 1600, 1250
    sc.render.filepath = sys.argv[sys.argv.index("--") + 1]
    bpy.ops.render.render(write_still=True)
    sys.exit(0)

# meja
# meja
balok(-900, 0, 2100, 2500, -1.2, -0.5, "#4a4e55", 0)


def kotak_alat(x1, y1, x2, y2, tinggi):
    balok(x1, y1, x2, y2, -0.5, 0, HITAM)
    t = 18
    for a in ((x1, y1, x2, y1 + t), (x1, y2 - t, x2, y2), (x1, y1, x1 + t, y2), (x2 - t, y1, x2, y2)):
        balok(*a, 0, tinggi, HITAM2, 0.12)
    for x in (x1 + 35, x2 - 35):
        for y in (y1 + 35, y2 - 35):
            tegak(x, y, 0, tinggi * 0.9, 0.5, HITAM2)
            tegak(x, y, tinggi * 0.9, tinggi * 0.93, 0.2, PERAK)


kotak_alat(445, 755, 1100, 1770, 2.6)   # badan
kotak_alat(-100, 665, 440, 1420, 1.3)   # tutup

# ---------- tutup: baterai, BMS, charger, saklar, LCD, tombol ----------
for x1, y1, y2 in ((-55, 745, 1035), (30, 745, 1035), (-55, 1065, 1355), (30, 1065, 1355)):
    balok(x1, y1 - 16, x1 + 82, y2 + 16, 0, 0.35, "#0e0f12")
    xc = x1 + 41
    silinder(P(xc, y1, 1.2), P(xc, y2, 1.2), 0.9, "#14a6e8", 0.12)
    silinder(P(xc, y1 - 9, 1.2), P(xc, y1, 1.2), 0.3, PERAK)
    for y in (y1 - 16, y2 + 16):
        balok(xc - 20, y - 5, xc + 20, y + 5, 0, 1.5, PERAK)
balok(-55, 1043, 112, 1057, 0, 1.7, HITAM2)

balok(112, 905, 200, 1150, 1.5, 1.75, PCB_BIRU)  # BMS
for y in (985, 1055):
    for x in (128, 162):
        balok(x, y, x + 30, y + 50, 1.75, 2.0, HITAM)
for x, y in ((122, 915), (175, 915), (122, 1135), (175, 1135)):
    balok(x, y, x + 14, y + 14, 1.75, 1.85, PERAK)
balok(114, 1215, 150, 1350, 0.2, 2.1, PCB_HIJAU)  # charger, berdiri di ujung holder
tegak(150, 1285, 0.9, 0.95, 0.4, "#33363c")
silinder(P(150, 1300, 1.2), P(180, 1300, 1.2), 0.6, "#33363c")
balok(-82, 1035, -55, 1068, 0.3, 1.2, "#15161a")  # tombol kecil di sisi holder
silinder(P(-82, 1051, 0.75), P(-100, 1051, 0.75), 0.22, "#101114")
tegak(228, 965, 0, 1.6, 0.85, HITAM)  # saklar daya
tegak(228, 965, 1.6, 2.0, 0.45, "#1fa55b")

balok(250, 845, 420, 1200, 0.5, 0.75, PCB_HIJAU)  # LCD
balok(285, 920, 375, 1150, 0.75, 1.05, HITAM)
balok(305, 990, 355, 1040, 1.05, 1.55, "#1e63d6")
balok(305, 1060, 350, 1130, 1.05, 1.35, "#15161a")
for i in range(4):
    balok(292 + i * 20, 1150, 302 + i * 20, 1190, 1.05, 1.5, PERAK, 0)
for x in (262, 408):
    for y in (857, 1188):
        tegak(x, y, 0.75, 0.8, 0.22, PERAK)
for x in (170, 250):  # tombol (tampak belakang)
    balok(x, 1215, x + 70, 1285, 0, 0.9, "#222429")

# ---------- badan ----------
balok(525, 955, 1030, 1625, 0, 0.35, "#c9975f")  # papan kayu
balok(533, 1385, 838, 1600, 0.35, 0.6, PCB_HIJAU)  # relay
balok(615, 1410, 745, 1545, 0.6, 2.4, "#2a62c9", 0.15)
for y in (1425, 1485, 1545):
    balok(548, y - 25, 605, y + 25, 0.6, 1.6, "#17181c")
    tegak(576, y, 1.6, 1.75, 0.35, PERAK)
balok(780, 1440, 830, 1545, 0.6, 1.7, "#1f9d55")
for y in (1465, 1495, 1525):
    tegak(805, y, 1.7, 1.78, 0.2, PERAK)

balok(600, 1190, 975, 1400, 0.35, 1.2, PUTIH, 0.12)  # breadboard
for i in range(33):
    for j in (0, 1, 2, 3, 4, 7, 8, 9, 10, 11):
        x, y = 615 + i * 10.8, 1215 + j * 14.5
        balok(x, y, x + 4, y + 4, 1.2, 1.22, "#6b7077", 0)
for y, w in ((1196, MERAH), (1390, BIRU)):
    balok(615, y, 960, y + 3, 1.2, 1.23, w, 0)
tegak(700, 1350, 1.2, 2.5, 0.72, HITAM)  # buzzer
tegak(700, 1350, 2.5, 2.54, 0.58, PUTIH)

for y in (1232, 1318):  # header hitam D1 Mini
    balok(835, y - 7, 955, y + 7, 1.2, 1.9, "#17181c", 0.02)
    for i in range(8):
        tegak(843 + i * 15, y, 1.9, 2.25, 0.05, "#d4af37")
balok(820, 1220, 965, 1330, 1.9, 2.1, PCB_BIRU)  # D1 Mini rebah
balok(830, 1245, 890, 1305, 2.1, 2.4, PERAK)  # modul ESP
balok(950, 1255, 985, 1295, 2.1, 2.4, PERAK)  # USB

balok(608, 1200, 780, 1250, 1.2, 2.9, HITAM, 0.02)  # kaki papan sensor
balok(600, 1190, 790, 1262, 2.9, 3.1, PCB_BIRU)  # papan sensor AJ-SR04M, melintang
balok(668, 1176, 706, 1212, 3.1, 3.6, PUTIH)  # soket kabel probe
for x in (615, 735):
    balok(x, 1215, x + 35, 1245, 3.1, 3.4, HITAM)

balok(500, 972, 770, 1055, 0.35, 0.6, "#c1272d")  # step-down merah, USB keluar dinding kiri
balok(448, 985, 520, 1045, 0.6, 1.9, PERAK)
for x in (565, 700):
    tegak(x, 1014, 0.6, 2.0, 0.42, PERAK)
balok(605, 985, 660, 1042, 0.6, 1.6, "#3a3d43", 0.2)
balok(732, 988, 766, 1040, 0.6, 1.5, "#1e63d6")
balok(945, 970, 1025, 1145, 0.35, 0.6, PCB_BIRU)  # step-down biru
tegak(985, 1000, 0.6, 1.7, 0.5, PERAK)
balok(955, 1030, 1015, 1085, 0.6, 1.6, "#3a3d43", 0.25)
tegak(985, 1115, 0.6, 1.7, 0.5, PERAK)
balok(950, 1032, 962, 1060, 0.6, 1.2, "#1e63d6")

silinder(P(440, 1125, 1.2), P(560, 1125, 1.2), 0.55, HITAM)  # colokan DC di dinding kiri
balok(560, 1105, 598, 1148, 0.5, 1.9, "#1f9d55")
silinder(P(655, 1120, 0.75), P(735, 1120, 0.75), 0.3, "#15161a")  # dioda
silinder(P(718, 1120, 0.75), P(728, 1120, 0.75), 0.31, PERAK, 0)

balok(780, 778, 940, 820, 0.2, 3.8, HITAM2, 0.15)  # kipas
silinder(P(860, 820, 2.0), P(860, 834, 2.0), 1.55, "#15161a")
silinder(P(860, 834, 2.0), P(860, 840, 2.0), 0.85, "#d7e3f4")
silinder(P(860, 840, 2.0), P(860, 843, 2.0), 0.35, BIRU)

tegak(1330, 860, -0.5, 1.6, 1.25, HITAM)  # probe sensor
tegak(1330, 860, 1.6, 2.0, 0.9, "#33363c")

# ---------- kabel ----------
kabel(KABEL_HITAM, [(1300, 870, 0.3), (1180, 840, -0.3), (1080, 700, -0.3), (960, 560, -0.3), (1070, 560, -0.2), (900, 700, -0.3), (700, 730, 0.5), (650, 800, 3.0), (660, 980, 3.6), (680, 1100, 3.8), (687, 1190, 3.5)], 0.14)
for i in range(4):  # lilitan kabel sensor
    d = i * 14
    kabel(KABEL_HITAM, [(960 + d, 640 - d, -0.3), (1060 + d, 560, -0.2 + i * 0.1), (1100, 600 + d, -0.3), (970, 720 - d, -0.3), (900 + d, 690, -0.3)], 0.13)

kabel(PUTIH, [(240, 945, 1.7), (250, 850, 3.5), (420, 860, 4.2), (600, 1000, 3.6), (760, 1120, 3.0), (850, 1232, 2.3)], selongsong=(3,))
kabel("#b0174f", [(228, 978, 1.7), (330, 930, 3.6), (470, 940, 4.0), (640, 1080, 3.4), (790, 1150, 2.6), (870, 1232, 2.3)])
kabel(KUNING, [(140, 960, 1.9), (260, 1010, 3.0), (440, 930, 4.4), (620, 890, 4.4), (780, 940, 3.4), (850, 1080, 2.4), (890, 1232, 2.3)], selongsong=(3,))
kabel(BIRU, [(150, 975, 1.9), (270, 1030, 2.8), (450, 950, 4.0), (640, 915, 4.0), (800, 990, 3.0), (870, 1100, 2.4), (905, 1232, 2.3)])
kabel(MERAH, [(180, 1135, 1.9), (330, 1040, 3.4), (480, 1045, 3.6), (590, 1150, 3.0), (620, 1240, 2.4), (620, 1330, 1.3)], selongsong=(2,))
kabel(KABEL_HITAM, [(130, 1135, 1.9), (220, 1190, 2.6), (400, 1200, 3.0), (500, 1160, 2.8), (575, 1125, 2.0)], selongsong=(2,))
kabel(ORANYE, [(130, 1240, 2.2), (150, 1120, 3.2), (300, 1180, 3.0), (470, 1100, 3.4), (540, 1060, 2.8), (650, 1090, 2.0), (700, 1115, 1.1)], selongsong=(4,))
kabel(HIJAU, [(140, 1300, 2.2), (220, 1350, 3.0), (420, 1360, 3.6), (560, 1240, 3.4), (650, 1160, 2.6), (780, 1150, 2.2), (950, 1150, 0.8)], selongsong=(3,))
for i, w in enumerate((KUNING, ORANYE, MERAH, COKLAT)):  # pita LCD
    d = i * 13
    kabel(w, [(292 + d, 1160, 1.5), (270 + d, 1290, 2.2), (230 + d, 1400 + d / 2, 2.0), (360 + d, 1425, 3.0), (520, 1250 + d, 3.6), (720, 1190 + d, 3.2), (860 + d, 1200 + d, 2.4), (850 + d * 2, 1232, 2.2)])

kabel(UNGU, [(805, 1465, 1.9), (900, 1500, 2.4), (1040, 1480, 2.4), (1070, 1330, 2.6), (1010, 1220, 3.0), (940, 1232, 2.3)])
kabel(BIRU, [(805, 1495, 1.9), (910, 1545, 2.0), (1055, 1530, 2.0), (1065, 1300, 2.2), (1000, 1190, 2.6), (925, 1196, 1.25)])
kabel(HIJAU, [(805, 1525, 1.9), (920, 1580, 1.7), (1068, 1555, 1.8), (1078, 1290, 1.9), (990, 1160, 2.4), (880, 1196, 1.25)])
kabel(UNGU, [(658, 1262, 2.2), (700, 1300, 3.2), (760, 1380, 3.0), (840, 1370, 3.0), (870, 1318, 2.3)])
kabel(ABU, [(700, 1325, 2.5), (660, 1330, 3.4), (700, 1420, 3.8), (800, 1420, 3.4), (900, 1360, 2.6), (905, 1318, 2.3)])
kabel(PUTIH, [(720, 1350, 2.5), (760, 1320, 3.2), (800, 1390, 3.4), (880, 1390, 2.6), (940, 1390, 1.25)])
kabel(KABEL_HITAM, [(840, 1318, 2.3), (790, 1290, 3.2), (760, 1240, 2.6), (740, 1196, 1.25)])
kabel(MERAH, [(920, 1318, 2.3), (880, 1290, 3.4), (800, 1250, 3.0), (780, 1196, 1.25)])
kabel(COKLAT, [(955, 1135, 0.65), (900, 1160, 2.6), (780, 1180, 2.8), (720, 1196, 1.25)])
kabel(COKLAT, [(958, 980, 0.65), (880, 1060, 2.4), (800, 1120, 2.2), (728, 1120, 0.9)])
kabel(MERAH, [(895, 815, 3.0), (950, 880, 2.4), (1030, 940, 1.6), (1018, 978, 0.7)])
kabel(KABEL_HITAM, [(915, 815, 2.6), (975, 890, 2.0), (1045, 965, 1.4), (1022, 990, 0.7)])
kabel(MERAH, [(598, 1115, 1.4), (640, 1070, 2.2), (720, 1065, 1.8), (755, 1035, 1.5)])
kabel(MERAH, [(598, 1130, 1.3), (620, 1125, 1.2), (655, 1120, 0.75)])
kabel(KABEL_HITAM, [(455, 1125, 1.2), (442, 960, 2.8), (400, 690, 1.6), (260, 560, 0.2), (90, 520, -0.1)], 0.17)
balok(-170, 440, 100, 600, -0.5, 0.9, "#15161a", 0.25)  # adaptor 12V 3A
kabel(KABEL_HITAM, [(-170, 520, -0.1), (-230, 500, -0.3), (-250, 420, -0.3), (-215, 360, -0.3)], 0.15)
balok(-245, 300, -185, 360, -0.5, 0.4, "#15161a", 0.2)  # steker
for x in (-230, -200):
    silinder(P(x, 265, -0.05), P(x, 305, -0.05), 0.1, PERAK, 0)

for x, y, z, t in ((-10, 690, 3.0, "Baterai 18650"), (120, 860, 4.6, "BMS 2S"), (100, 1440, 3.4, "Charger"), (370, 800, 3.4, "LCD 16x2"),
                   (300, 900, 4.0, "Saklar daya"), (270, 1350, 3.4, "Tombol ON/OFF"), (620, 930, 4.0, "Step-down USB"), (1020, 930, 3.6, "Step-down 5V"),
                   (860, 735, 5.2, "Kipas"), (500, 1200, 3.0, "Colokan 12V"), (760, 1070, 2.4, "Dioda"), (960, 1370, 4.0, "D1 Mini"),
                   (690, 1660, 3.6, "Relay 30A"), (1120, 1250, 3.0, "Breadboard"), (660, 1330, 5.0, "Sensor AJ-SR04M"), (1330, 960, 3.4, "Probe air"),
                   (-150, 1150, 3.0, "Tombol baterai"), (-35, 390, 2.0, "Adaptor 12V 3A")):
    label(x, y, z, t)

sudut = math.radians(KEMIRINGAN)
cam = bpy.data.cameras.new("c")
cam.type, cam.ortho_scale = "ORTHO", 40
kamera = bpy.data.objects.new("c", cam)
kamera.location = P(580, 1150) + Vector((0, math.sin(sudut), math.cos(sudut))) * 60
kamera.rotation_euler = (sudut, 0, math.pi)
sc.collection.objects.link(kamera)
sc.camera = kamera
sc.render.engine = "BLENDER_WORKBENCH"
d = sc.display
d.shading.light, d.shading.color_type, d.shading.show_shadows, d.shading.show_cavity = "STUDIO", "MATERIAL", True, True
d.shading.shadow_intensity, d.light_direction, d.render_aa = 0.2, (0.4, 0.3, 0.85), "16"
sc.view_settings.view_transform = "Standard"
sc.view_settings.exposure = 0.9
sc.render.resolution_x, sc.render.resolution_y = 1600, 1350
sc.render.resolution_percentage = 200
sc.render.filepath = sys.argv[sys.argv.index("--") + 1]
bpy.ops.render.render(write_still=True)
