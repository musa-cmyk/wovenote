#!/usr/bin/env python3
"""Merangkai gambar README dari hasil android/uji/potret.py. Pakai: susun.py <folder-hasil-potret>"""
import io, pathlib, sys, tempfile
from PIL import Image
from playwright.sync_api import sync_playwright
sini = pathlib.Path(__file__).parent
with tempfile.TemporaryDirectory() as t:
    t = pathlib.Path(t)
    for f in pathlib.Path(sys.argv[1]).glob("*.png"):
        im = Image.open(f).convert("RGB")
        if im.size == (1080, 2400): im = im.crop((0, 124, 1080, 2330))  # bilah status dan navigasi Android
        im.save(t / f.name)
    (t / "susun.html").write_text((sini / "susun.html").read_text().replace("IN/", ""))
    with sync_playwright() as p:
        b = p.chromium.launch(); g = b.new_page(viewport={"width": 1700, "height": 1000}); g.goto((t / "susun.html").as_uri()); g.wait_for_timeout(800)
        for n in ("banner", "cara-pakai", "cara-pakai-hp", "tampilan", "tampilan-hp", "buku", "tombol-android"):
            im = Image.open(io.BytesIO(g.locator(f"#{n}").screenshot(omit_background=True)))
            for q in (90, 84, 78, 70):
                im.save(sini / f"{n}.webp", quality=q, method=6)
                if (sini / f"{n}.webp").stat().st_size < 195_000: break
            print(n, im.size, q, (sini / f"{n}.webp").stat().st_size // 1024, "KB")
        b.close()
