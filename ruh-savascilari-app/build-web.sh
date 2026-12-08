#!/usr/bin/env bash
# Oyunu ../ruh-savascilari/index.html'den alıp çevrimdışı çalışacak şekilde www/ klasörüne kopyalar.
set -euo pipefail
cd "$(dirname "$0")"
rm -rf www && mkdir -p www/fonts
cp node_modules/@fontsource/fredoka/files/fredoka-latin-{400,500,600,700}-normal.woff2 node_modules/@fontsource/fredoka/files/fredoka-latin-ext-{400,500,600,700}-normal.woff2 www/fonts/
python3 - <<'PY'
src=open('../ruh-savascilari/index.html').read()
links=['<link rel="preconnect" href="https://fonts.googleapis.com">\n','<link rel="preconnect" href="https://fonts.gstatic.com" crossorigin>\n','<link href="https://fonts.googleapis.com/css2?family=Fredoka:wght@400;500;600;700&display=swap" rel="stylesheet">']
for l in links:
    assert l in src, l
    src=src.replace(l,'')
faces=''.join(f"@font-face{{font-family:Fredoka;font-style:normal;font-weight:{w};font-display:swap;src:url(fonts/fredoka-latin-ext-{w}-normal.woff2) format('woff2');unicode-range:U+0100-02BA,U+02BD-02C5,U+02C7-02CC,U+02CE-02D7,U+02DD-02FF,U+0304,U+0308,U+0329,U+1D00-1DBF,U+1E00-1E9F,U+1EF2-1EFF,U+2020,U+20A0-20AB,U+20AD-20C0,U+2113,U+2C60-2C7F,U+A720-A7FF}}@font-face{{font-family:Fredoka;font-style:normal;font-weight:{w};font-display:swap;src:url(fonts/fredoka-latin-{w}-normal.woff2) format('woff2');unicode-range:U+0000-00FF,U+0131,U+0152-0153,U+02BB-02BC,U+02C6,U+02DA,U+02DC,U+0304,U+0308,U+0329,U+2000-206F,U+20AC,U+2122,U+2191,U+2193,U+2212,U+2215,U+FEFF,U+FFFD}}" for w in (400,500,600,700))
src=src.replace('<style>','<style>'+faces,1)
open('www/index.html','w').write(src)
PY
echo "www/ hazır"
