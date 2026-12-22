#!/usr/bin/env bash
# Gagal (kode 1) jika folder memuat API key atau kunci privat. Hanya nama berkas yang dicetak.
set -u
folder="${1:?Pemakaian: cek-rahasia.sh <folder>}"
[ -d "$folder" ] || { echo "Folder tidak ada: $folder"; exit 2; }
pola='AIza[0-9A-Za-z_-]{35}|AQ\.[0-9A-Za-z_-]{30,}|-----BEGIN [A-Z ]*PRIVATE KEY-----'
temuan="$(grep -rlaE --exclude-dir=.git -e "$pola" "$folder")"
kode=$?
case $kode in
  0) echo "Rahasia ditemukan di:"; echo "$temuan"; exit 1 ;;
  1) echo "Tidak ada rahasia di $folder"; exit 0 ;;
  *) echo "Pemeriksaan gagal dijalankan"; exit 2 ;;
esac
