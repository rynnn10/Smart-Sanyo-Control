"""CHANGELOG.md aplikasi + firmware => app/src/main/assets/riwayat.js (Pengaturan > Riwayat Pembaruan).
Gagal bila versi yang sedang dipakai belum punya catatan."""
import json, pathlib, re, sys

root = pathlib.Path(__file__).resolve().parent.parent
FW = pathlib.Path("E:/OneDrive/Documents/PlatformIO/Projects/Smart-Sanyo")


def baca(path):
    hasil = []
    for bagian in re.split(r"^## ", path.read_text(encoding="utf-8"), flags=re.M)[1:]:
        kepala = re.match(r"([\d.]+) \(([\d-]+)\)", bagian)
        catatan = [l[2:].strip() for l in bagian.splitlines() if l.startswith("- ")]
        if kepala and catatan:
            hasil.append({"versi": kepala[1], "tanggal": kepala[2], "catatan": catatan})
    return sorted(hasil, key=lambda r: [int(x) for x in r["versi"].split(".")], reverse=True)


data = {"app": baca(root / "CHANGELOG.md"), "alat": baca(FW / "CHANGELOG.md")}
for jenis, sumber, pola in (("app", root / "app/build.gradle.kts", r'versionName = "([\d.]+)"'),
                            ("alat", FW / "src/main.cpp", r'#define FW_VERSION "([\d.]+)"')):
    versi = re.search(pola, sumber.read_text(encoding="utf-8"))[1]
    if versi not in [r["versi"] for r in data[jenis]]:
        sys.exit(f"CHANGELOG belum punya entri {versi} ({jenis})")
(root / "app/src/main/assets/riwayat.js").write_text(
    "// Dibuat oleh tools/buat_riwayat.py dari CHANGELOG.md. Jangan diedit tangan.\n"
    "const RIWAYAT = " + json.dumps(data, ensure_ascii=False, indent=1) + ";\n", encoding="utf-8")
print("riwayat.js:", len(data["app"]), "versi aplikasi,", len(data["alat"]), "versi firmware")
