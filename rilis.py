"""python rilis.py  ->  build APK versi di app/build.gradle.kts lalu terbitkan ke GitHub Releases.
Ditandatangani debug.keystore (sama dengan yang terpasang di HP; jangan diganti/hilang).
"""
import pathlib, re, shutil, subprocess, sys

os_root = pathlib.Path(__file__).parent
version = re.search(r'versionName = "([\d.]+)"', (os_root / "app/build.gradle.kts").read_text(encoding="utf-8")).group(1)
notes = re.search(rf"## {re.escape(version)} .*?\n(.*?)(?=\n## |\Z)", (os_root / "CHANGELOG.md").read_text(encoding="utf-8"), re.S)
if not notes:
    sys.exit(f"CHANGELOG.md belum punya entri {version}")
subprocess.run([sys.executable, str(os_root / "tools/buat_riwayat.py")], check=True)
antre = str(pathlib.Path.home() / ".claude/antre.py")
subprocess.run([sys.executable, antre, str(os_root / "gradlew.bat"), ":app:assembleDebug"], cwd=os_root, check=True)
apk = os_root / f"build/SmartSanyo-v{version}.apk"
apk.parent.mkdir(exist_ok=True)
shutil.copyfile(os_root / "app/build/outputs/apk/debug/app-debug.apk", apk)
subprocess.run(["gh", "release", "create", f"v{version}", str(apk), "--repo", "rynnn10/Smart-Sanyo-Control",
                "--title", f"Smart Sanyo Control {version}", "--notes", notes.group(1).strip()], check=True)
