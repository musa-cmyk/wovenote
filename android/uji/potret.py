#!/usr/bin/env python3
"""Memotret layar Wovenote yang benar-benar berjalan untuk README. Pakai: potret.py <apk> <apk-uji> <folder-hasil>
Isinya cerita karangan dan ilustrasi buatan sendiri (IsiContoh.kt, ilustrasi.py), bukan data siapa pun."""
import os, re, subprocess, sys, time

APK, UJI, OUT = sys.argv[1:4]
PKG = "com.musacmyk.wovenote"
os.makedirs(OUT, exist_ok=True)

def sh(*a, timeout=400): return subprocess.run(["adb", *a], capture_output=True, text=True, timeout=timeout, errors="replace").stdout
def shell(c): return sh("shell", c)
def shot(n):
    time.sleep(1.5); ui()
    with open(f"{OUT}/{n}.png", "wb") as f: subprocess.run(["adb", "exec-out", "screencap", "-p"], stdout=f)
    print("potret", n, flush=True)
def ui():
    """Emulator di CI kadang memunculkan "... isn't responding" milik launcher; jendela itu ditutup dulu."""
    for _ in range(5):
        shell("uiautomator dump /sdcard/u.xml"); x = sh("exec-out", "cat", "/sdcard/u.xml")
        m = "responding" in x and re.search(r'text="Wait"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', x)
        if not m: break
        shell(f"input tap {(int(m[1]) + int(m[3])) // 2} {(int(m[2]) + int(m[4])) // 2}"); time.sleep(3)
    return x
def find(t):
    m = re.search(r'(?:text|content-desc)="' + t + r'"[^>]*bounds="\[(\d+),(\d+)\]\[(\d+),(\d+)\]"', ui())
    return m and ((int(m[1]) + int(m[3])) // 2, (int(m[2]) + int(m[4])) // 2)
def wait(t, sec=60):
    end = time.time() + sec
    while time.time() < end:
        p = find(t)
        if p: return p
        time.sleep(1)
    shot("gagal"); print(re.findall(r'(?:text|content-desc)="([^"]+)"', ui())); sys.exit(f"tidak ditemukan: {t}")
def tap(t, sec=60): p = wait(t, sec); shell(f"input tap {p[0]} {p[1]}"); time.sleep(2)
def back(): tap("Kembali")
def buka(): shell(f"am start -n {PKG}/.MainActivity"); wait("Catat"); time.sleep(3)
def clean_bar():
    shell("settings put global sysui_demo_allowed 1")
    for c in ("enter", "clock -e hhmm 0900", "battery -e level 100 -e plugged false", "network -e wifi show -e level 4 -e fully true",
              "network -e mobile hide", "notifications -e visible false"): shell(f"am broadcast -a com.android.systemui.demo -e command {c}")

sh("root"); time.sleep(5); sh("wait-for-device")
shell("settings put global hide_error_dialogs 1"); time.sleep(20)
print(sh("install", APK), sh("install", UJI))
hasil = shell(f"am instrument -w -e class {PKG}.IsiContoh -e potret ya {PKG}.test/androidx.test.runner.AndroidJUnitRunner"); print(hasil)
if "OK (1 test)" not in hasil: sys.exit("data contoh gagal diisi")
sh("pull", "/sdcard/Download/wn-buku.pdf", f"{OUT}/buku.pdf"); clean_bar()

# 1. Foto dibagikan dari Galeri, ditambah beberapa kata.
uri = re.search(r"_id=(\d+)", shell("content query --uri content://media/external/downloads --projection _id --where \"_display_name='wn-pelangi.jpg'\""))[1]
shell(f"am start -n {PKG}/.MainActivity -a android.intent.action.SEND -t image/jpeg --eu android.intent.extra.STREAM content://media/external/downloads/{uri} --es android.intent.extra.TEXT 'Pulang dari pasar, ada pelangi di atas sawah. Kami berhenti dua kali, cuma untuk melihatnya.'")
wait("Tersimpan di HP"); shot("catat"); tap("Selesai"); time.sleep(3)

# 2. Menunggu dirapikan, lalu dipilih jenisnya.
buka(); shot("beranda-antre"); tap("Belum dirapikan[^\"]*"); wait("Lewati dulu"); tap("Keluarga"); shot("rapikan"); tap("Cerita"); time.sleep(6); back()

# 3 dan 4. Cerita dibaca, lalu dikirim sebagai kartu.
wait("Catat"); shot("beranda")
tap("Pulang dari pasar[^\"]*"); wait("Kirim sebagai kartu"); shot("cerita-baru")
tap("Kirim sebagai kartu"); wait("Pratinjau kartu"); time.sleep(2); shot("kartu-baru"); back(); back()
tap("Pagi di pinggir sawah"); wait("Kirim sebagai kartu"); shot("cerita")
tap("Kirim sebagai kartu"); wait("Pratinjau kartu"); time.sleep(2); shot("kartu"); back(); back()

tap("Rangkuman"); time.sleep(3); shot("rangkuman"); back()
tap("Catatan"); time.sleep(2); shot("catatan")
shell("cmd uimode night yes"); time.sleep(4); clean_bar(); shell(f"am force-stop {PKG}"); buka(); shot("gelap")
tap("Pagi di pinggir sawah"); wait("Kirim sebagai kartu"); shot("gelap-cerita")
