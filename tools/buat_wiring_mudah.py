"""Gambar wiring sederhana untuk Info & Panduan: buzzer dan baca baterai. Jalankan: python tools/buat_wiring_mudah.py"""
from pathlib import Path
A = Path(__file__).resolve().parent.parent / "app/src/main/assets"
COKLAT, HITAM, MERAH, ORANYE, EMAS = "#7b3f00", "#111", "#d62828", "#f77f00", "#c9a227"
RM, HJ, KN = "#d62828", "#222", "#e07a00"
o = []
def garis(p, w=HJ, t=7): o.append(f'<polyline points="{p}" fill="none" stroke="{w}" stroke-width="{t}" stroke-linejoin="round"/>')
def teks(x, y, s, u=30, w="#111", tebal=700, a="middle"): o.append(f'<text x="{x}" y="{y}" font-size="{u}" fill="{w}" font-weight="{tebal}" text-anchor="{a}">{s}</text>')
def titik(x, y): o.append(f'<circle cx="{x}" cy="{y}" r="10" fill="#111"/>')
def kotak(x, y, w, h, isi, s, u=28): o.append(f'<rect x="{x}" y="{y}" width="{w}" height="{h}" rx="12" fill="{isi}"/>'); teks(x + w / 2, y + h / 2 + 10, s, u, "#fff")
def resistor(x, y, gelang):
    o.append(f'<rect x="{x}" y="{y}" width="100" height="36" rx="14" fill="#e8cfa0" stroke="#8a6d3b" stroke-width="3"/>')
    for i, c in enumerate(gelang): o.append(f'<rect x="{x + 18 + i * 20 + (8 if i == 3 else 0)}" y="{y}" width="9" height="36" fill="{c}"/>')
def simpan(nama, w, h):
    (A / nama).write_text(f'<svg xmlns="http://www.w3.org/2000/svg" viewBox="0 0 {w} {h}" font-family="Arial,sans-serif"><rect width="{w}" height="{h}" fill="#fff"/>' + "".join(o) + "</svg>", encoding="utf-8")
    o.clear()

# ---- buzzer (transistor: tulisan menghadap kita, kaki E B C) ----
garis("560,110 560,205", RM); garis("560,320 560,560")
kotak(460, 40, 200, 70, RM, "Pin 5V")
o.append('<circle cx="560" cy="262" r="58" fill="#222"/><circle cx="560" cy="262" r="14" fill="#666"/>')
teks(488, 272, "Buzzer", a="end"); teks(585, 196, "+", 40, RM); teks(585, 358, "&#8722;", 40)
titik(560, 150); titik(560, 400)
garis("560,150 690,150 690,232", t=5); garis("690,292 690,400 560,400", t=5)
o.append('<rect x="672" y="232" width="36" height="60" rx="6" fill="#333"/><rect x="672" y="238" width="36" height="9" fill="#ddd"/>')
teks(720, 258, "1N4007", 26, a="start"); teks(720, 292, "garis ke 5V", 24, "#b91c1c", a="start")
o.append('<rect x="190" y="310" width="240" height="190" rx="14" fill="#111"/>')
for i, s in enumerate(("2N.", "2222", "A331")): teks(310, 360 + i * 48, s, 36, "#eee")
garis("230,500 230,640"); garis("310,500 310,760", KN); garis("390,500 390,560 560,560")
for x, s in ((230, "E"), (310, "B"), (390, "C")):
    o.append(f'<rect x="{x - 24}" y="512" width="48" height="44" rx="8" fill="#fde68a"/>'); teks(x, 545, s, 34)
kotak(40, 640, 230, 70, "#222", "Pin G (GND)")
garis("310,760 390,760", KN); resistor(390, 742, [COKLAT, HITAM, MERAH, EMAS]); garis("490,760 560,760", KN)
teks(440, 820, "1 k&#937;"); kotak(560, 725, 200, 70, "#0f766e", "Pin D8")
simpan("panduan-buzzer.svg", 880, 860)

# ---- baca baterai lewat A0 ----
kotak(20, 60, 250, 90, RM, "Step-down IN+", 27)
garis("270,105 330,105", RM); resistor(330, 87, [COKLAT, MERAH, ORANYE, EMAS]); garis("430,105 500,105", KN)
teks(380, 60, "12 k&#937;"); titik(500, 105); garis("500,105 500,230", KN); kotak(400, 230, 200, 70, "#0f766e", "Pin A0")
garis("500,105 580,105", KN); resistor(580, 87, [COKLAT, HITAM, MERAH, EMAS]); garis("680,105 740,105")
teks(630, 60, "1 k&#937;"); resistor(740, 87, [MERAH, MERAH, COKLAT, EMAS]); teks(790, 60, "220 &#937;")
garis("840,105 880,105 880,230"); kotak(700, 230, 200, 70, "#222", "Pin G (GND)", 26)
teks(460, 360, "Minus baterai = IN&#8722; step-down = GND, sudah satu jalur.", 27)
teks(460, 402, "Pasang 1 k&#937; + 220 &#937; lebih dulu, baru 12 k&#937;.", 27, "#b91c1c")
simpan("panduan-baterai.svg", 920, 430)
print("panduan-buzzer.svg, panduan-baterai.svg")
