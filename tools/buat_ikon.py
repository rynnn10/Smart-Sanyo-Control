"""python tools/buat_ikon.py  ->  semua ukuran ikon dari assets/ikon-sumber.jpg (2000x2000)."""
import pathlib
from PIL import Image, ImageDraw, ImageFilter

ROOT = pathlib.Path(__file__).resolve().parent.parent
RES = ROOT / "app/src/main/res"
src = Image.open(ROOT / "assets/ikon-sumber.jpg").convert("RGB").resize((2000, 2000), Image.LANCZOS)


def save(img, path, size):
    path.parent.mkdir(parents=True, exist_ok=True)
    img.resize((size, size), Image.LANCZOS).save(path, optimize=True)


def rounded(img, radius):
    """Sudut transparan (topeng digambar 4x lalu diperkecil supaya halus)."""
    w = img.width
    mask = Image.new("L", (w * 4, w * 4), 0)
    ImageDraw.Draw(mask).rounded_rectangle((0, 0, w * 4 - 1, w * 4 - 1), radius * 4, fill=255)
    out = img.convert("RGBA")
    out.putalpha(mask.resize((w, w), Image.LANCZOS))
    return out


# ikon utuh: sudut putih sumber dibuang
marked = src.copy()
for xy in ((0, 0), (1999, 0), (0, 1999), (1999, 1999)):
    ImageDraw.floodfill(marked, xy, (255, 0, 255), thresh=90)
alpha = Image.new("L", src.size, 255)
alpha.putdata([0 if p == (255, 0, 255) else 255 for p in marked.getdata()])
full = src.convert("RGBA")
full.putalpha(alpha.filter(ImageFilter.MinFilter(5)).filter(ImageFilter.GaussianBlur(1)))

# adaptive icon: latar gradasi, gambar (tanpa bingkai) diperkecil ke zona aman, tepi dibaurkan
S = 1728
tl, br = src.getpixel((180, 330)), src.getpixel((1820, 1700))
grad = Image.linear_gradient("L").resize((S, S))
diag = Image.blend(grad, grad.rotate(90), 0.5)  # 0..255 miring
bg = Image.composite(Image.new("RGB", (S, S), br), Image.new("RGB", (S, S), tl), diag)

inner = src.crop((110, 110, 1890, 1890))
# isi terjauh (sudut tulisan) ~990px dari pusat isi harus masuk lingkaran radius 1/3 kanvas
scale = (S / 3) / 990
w = round(inner.width * scale)
inner = inner.resize((w, w), Image.LANCZOS)
feather = Image.new("L", (w, w), 0)
edge = round(w * 0.04)
ImageDraw.Draw(feather).rounded_rectangle((edge, edge, w - edge, w - edge), edge * 3, fill=255)
feather = feather.filter(ImageFilter.GaussianBlur(edge / 2))
# pusat isi sumber (1000,1035) diletakkan di tengah kanvas
pos = (round(S / 2 - (1000 - 110) * scale), round(S / 2 - (1035 - 110) * scale))
art = bg.copy()
art.paste(inner, pos, feather)

circle = rounded(art.crop((S // 6, S // 6, S - S // 6, S - S // 6)), (S - S // 3) // 2)

for name, k in (("mdpi", 1), ("hdpi", 1.5), ("xhdpi", 2), ("xxhdpi", 3), ("xxxhdpi", 4)):
    d = RES / f"mipmap-{name}"
    save(art, d / "ic_launcher_art.png", round(108 * k))
    save(full, d / "ic_launcher.png", round(48 * k))
    save(circle, d / "ic_launcher_round.png", round(48 * k))
    for old in d.glob("*.webp"):
        old.unlink()

save(full, RES / "drawable-nodpi/ic_logo_sanyo.png", 384)                      # dialog Keluar
save(full, ROOT / "app/src/main/assets/logo.png", 512)                          # layar muat
emblem = rounded(src.crop((390, 250, 1630, 1490)), 280)                         # header: tanpa tulisan
save(emblem, ROOT / "app/src/main/assets/logo-kecil.png", 192)
save(full, RES / "drawable/ic_icon_sanyo.png", 512)                             # favicon web (build-web.ps1)
save(full, ROOT / "web/favicon.png", 512)
save(full, ROOT / "assets/ikon-playstore-512.png", 512)
print("ok")
