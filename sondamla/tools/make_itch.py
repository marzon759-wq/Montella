#!/usr/bin/env python3
"""Packs the game for itch.io: itch/son-damla-itch.zip, index.html at its root, only the files the game loads."""
import os, re, zipfile
R = os.path.normpath(os.path.join(os.path.dirname(os.path.abspath(__file__)), "..")); OUT = f"{R}/itch/son-damla-itch.zip"
files = ["style.css", "CREDITS.md"] + sorted(os.path.relpath(os.path.join(d, f), R) for top in ("js", "assets") for d, _, fs in os.walk(f"{R}/{top}") for f in fs)
with zipfile.ZipFile(OUT, "w", zipfile.ZIP_DEFLATED, compresslevel=9) as z:
    html = open(f"{R}/index.html", encoding="utf8").read()
    z.writestr("index.html", re.sub(r'<meta name="claude:search"[^>]*>\n', '<meta name="description" content="Son Damla / The Last Drop: a story-driven 2D adventure in Turkish and English.">\n', html))
    for f in files: z.write(f"{R}/{f}", f)
print(OUT, len(files) + 1, "files", round(os.path.getsize(OUT) / 1e6, 1), "MB")
