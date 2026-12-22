#!/usr/bin/env python3
"""contact sheet of poses:  python3 poses.py out.png [--yaw d] [--cols n] case case ..."""
import sys, os, glob, subprocess, numpy as np, tempfile
from multiprocessing import get_context
from PIL import Image, ImageDraw
H = os.path.dirname(os.path.abspath(__file__)); A = H + "/../src/main/resources/assets/palethorn"
def one(a):
    import render
    V, N, F, uv, gl, tex, name, yaw, w, h, dist, ty = a
    T = np.asarray(Image.open(tex).convert("RGB"), float) / 255; s = len(T)
    def color(P, n, ao, ti, bb):
        p = np.clip(((uv[F[ti]] * bb[..., None]).sum(1) * s).astype(int), 0, s - 1); return T[p[:, 1], p[:, 0]] * 1.25, (gl[F[ti]] * bb).sum(1)
    im = render.render(V, F, color, vn=N, nao=0, yaw=yaw, pitch=8, dist=dist, ty=ty, w=w, h=h, ground=-9 if name.startswith("climb") else 0)
    ImageDraw.Draw(im).text((8, 8), name, fill=(255, 255, 255)); return im
def main():
    a = sys.argv[1:]; out = a.pop(0); yaw, cols = -50, 6
    while a[0].startswith("--"):
        k, v = a.pop(0), a.pop(0)
        if k == "--yaw": yaw = float(v)
        if k == "--cols": cols = int(v)
    joml = [j for j in glob.glob(os.path.expanduser("~/.gradle/caches/**/joml-1.10.5.jar"), recursive=True)][0]
    d = tempfile.mkdtemp(); src = glob.glob(H + "/../src/main/java/com/krolasyon/palethorn/rig/*.java")
    subprocess.run(["javac", "-nowarn", "-cp", joml, "-d", d, *src, H + "/harness/Dump.java"], check=True, stderr=subprocess.DEVNULL if 0 else None)
    subprocess.run(["java", "-cp", d + ":" + joml, "Dump", A + "/models/mesh/palethorn.mesh.gz", d + "/o.bin", *a], check=True)
    b = np.fromfile(d + "/o.bin", ">i4"); nc, nv, nq = b[:3]; f = b.view(">f4").astype(np.float32); o = 3
    uv = f[o:o + nv * 2].reshape(-1, 2); o += nv * 2; gl = f[o:o + nv]; o += nv; Q = b[o:o + nq * 4].reshape(-1, 4).astype(int); o += nq * 4
    F = np.vstack([Q[:, [0, 1, 2]], Q[:, [2, 3, 0]]]); F = F[(F[:, 0] != F[:, 1]) & (F[:, 1] != F[:, 2]) & (F[:, 0] != F[:, 2])]
    jobs = []
    for c in range(nc):
        V = f[o:o + nv * 3].reshape(-1, 3).astype(float); o += nv * 3; N = f[o:o + nv * 3].reshape(-1, 3).astype(float); o += nv * 3
        jobs.append((V, N, F, uv, gl, A + "/textures/entity/palethorn.png", a[c], yaw, 330, 400, 12, 1.9))
    with get_context("spawn").Pool(4) as p: ims = p.map(one, jobs, chunksize=1)
    rows = [ims[i:i + cols] for i in range(0, len(ims), cols)]
    S = Image.new("RGB", (330 * cols, 400 * len(rows)))
    for r, R in enumerate(rows):
        for c, im in enumerate(R): S.paste(im, (c * 330, r * 400))
    S.save(out)
if __name__ == "__main__": main()
