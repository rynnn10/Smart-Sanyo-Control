<#
.SYNOPSIS
  Build firmware Smart-Sanyo dan unggah ke repo PRIVAT rynnn10/smart-sanyo-firmware
  (smartsanyo.bin + smartsanyo.version). Alat mengambilnya lewat "Cek Update Firmware Alat".
  Naikkan FW_VERSION di main.cpp dulu; versi yang sama tidak akan dipasang alat.
.NOTES
  Firmware berisi kata sandi WiFi. Jangan pernah diunggah ke repo publik.
#>
$ErrorActionPreference = "Stop"
$Firmware = "E:\OneDrive\Documents\PlatformIO\Projects\Smart-Sanyo"
$Repo = "rynnn10/smart-sanyo-firmware"

$private = gh api "repos/$Repo" --jq .private
if ($private -ne "true") { throw "Repo $Repo tidak ada atau tidak privat. Batal." }

if (-not (Select-String -Path "$Firmware\include\config.h" -Pattern '#define\s+GH_OTA_TOKEN\s+"[^"]+"' -Quiet)) {
    throw "GH_OTA_TOKEN di include\config.h masih kosong: alat hasil update ini tidak akan bisa update lagi."
}
$version = (Select-String -Path "$Firmware\src\main.cpp" -Pattern '#define FW_VERSION "([\d.]+)"').Matches[0].Groups[1].Value

python (Join-Path $PSScriptRoot "tools/buat_riwayat.py")
if ($LASTEXITCODE -ne 0) { exit 1 }
$ErrorActionPreference = "Continue"   # peringatan compiler keluar lewat stderr; patokan gagal = exit code
python "C:/Users/ACER/.claude/antre.py" "$env:USERPROFILE\.platformio\penv\Scripts\pio.exe" run -d $Firmware -e d1_mini
if ($LASTEXITCODE -ne 0) { throw "Build gagal." }
$ErrorActionPreference = "Stop"

function Send-File($name, [byte[]]$bytes) {
    $body = @{ message = "firmware $version"; content = [Convert]::ToBase64String($bytes) }
    $ErrorActionPreference = "Continue"
    $sha = gh api "repos/$Repo/contents/$name" --jq .sha 2>$null
    if ($LASTEXITCODE -eq 0) { $body.sha = $sha }
    $tmp = [IO.Path]::GetTempFileName()
    [IO.File]::WriteAllText($tmp, ($body | ConvertTo-Json -Compress))
    gh api -X PUT "repos/$Repo/contents/$name" --input $tmp --silent
    $ok = $LASTEXITCODE -eq 0
    Remove-Item $tmp
    if (-not $ok) { throw "Unggah $name gagal." }
}

# .bin dulu: versi baru baru terlihat alat setelah berkasnya ada
Send-File "smartsanyo.bin" ([IO.File]::ReadAllBytes("$Firmware\.pio\build\d1_mini\firmware.bin"))
Send-File "smartsanyo.version" ([Text.Encoding]::ASCII.GetBytes($version))
Write-Host "Selesai: firmware $version di $Repo." -ForegroundColor Green
