#!/usr/bin/env bash
# Uji scripts/cek-rahasia.sh. Contoh rahasia dirangkai saat berjalan supaya berkas ini sendiri tidak terdeteksi.
set -u
cek="$(cd "$(dirname "$0")" && pwd)/cek-rahasia.sh"
gagal=0
uji() { # nama, isi, kode keluar yang diharapkan
  local d; d="$(mktemp -d)"
  printf '%s\n' "$2" > "$d/contoh.txt"
  local keluaran kode
  keluaran="$(bash "$cek" "$d" 2>&1)"; kode=$?
  if [ "$kode" -ne "$3" ]; then echo "GAGAL: $1 (kode $kode, seharusnya $3)"; gagal=1
  elif [ "$3" -eq 1 ] && printf '%s' "$keluaran" | grep -qF -- "$2"; then echo "GAGAL: $1 (isi rahasia ikut tercetak)"; gagal=1
  else echo "LOLOS: $1"; fi
  rm -rf "$d"
}
a35="$(printf 'a%.0s' $(seq 35))"
uji "berkas bersih" "val nama = \"Wovenote\"" 0
uji "kunci Google" "AIza$a35" 1
uji "kunci privat" "-----BEGIN PRIVATE"" KEY-----" 1
exit $gagal
