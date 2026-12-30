"""Canlı bedenleri: MakeHuman'ın CC0 insan ağından türetilir.
Kullanım: python3 bodies.py <ara3d-data/assets> <çıktı klasörü>   (npm: ara3d-data@1.4.0, CC0-1.0)"""
import base64, gzip, json, struct, sys, math, numpy as np
A, OUT = sys.argv[1], sys.argv[2]
DT = dict(Uint32Array='<u4', Uint8Array='u1', Uint16Array='<u2', Float32Array='<f4')
def load(p):
    b = gzip.open(f'{A}/{p}').read(); n = struct.unpack('<I', b[4:8])[0]; h = json.loads(b[8:8 + n]); s = 8 + n
    return h['meta'], {a['name']: np.frombuffer(b, DT[a['type']], a['length'], s + a['offset']) for a in h['arrays']}
M, B = load('base.pack'); TM, TA = load('targets.pack'); TM = TM['targets']
BASE = B['positions'].reshape(-1, 3).astype(float); NV = len(BASE); BN = [b['name'] for b in M['bones']]; BI = {n: i for i, n in enumerate(BN)}
W = np.zeros((NV, len(BN)))
for v in range(NV):
    for k in range(B['wOff'][v], B['wOff'][v + 1]): W[v, B['wBone'][k]] += B['wVal'][k]
W /= np.maximum(W.sum(1, keepdims=True), 1e-9)
def tgt(n):
    o, c, s = TM[n]; d = np.zeros((NV, 3)); g = lambda a, b: (TA[a][o:o + c].astype(np.uint16) | (TA[b][o:o + c].astype(np.uint16) << 8)).astype(np.int16).cumsum()  # dizin ve değerler farklarla kodlu
    d[TA['idx'][o:o + c].astype(int).cumsum()] = np.stack([g('xlo', 'xhi'), g('ylo', 'yhi'), g('zlo', 'zhi')], 1) * s; return d
def joint(P, n): return P[M['joints'][n]].mean(0)
def rot(x=0, y=0, z=0):
    x, y, z = map(math.radians, (x, y, z)); cx, sx, cy, sy, cz, sz = math.cos(x), math.sin(x), math.cos(y), math.sin(y), math.cos(z), math.sin(z)
    return np.array([[cz, -sz, 0], [sz, cz, 0], [0, 0, 1]]) @ np.array([[cy, 0, sy], [0, 1, 0], [-sy, 0, cy]]) @ np.array([[1, 0, 0], [0, cx, -sx], [0, sx, cx]])
def order():
    done, o = set(), []
    while len(o) < len(BN):
        for b in M['bones']:
            if b['name'] not in done and (b['parent'] is None or b['parent'] in done): done.add(b['name']); o.append(b)
    return o
ORD = order()
def expand(spec):  # 'x.*' iki yana da uygulanır, sağ taraf aynalanır
    o = {}
    for k, v in spec.items():
        for part in k.split(','):
            if part.endswith('*'):
                o[part[:-1] + 'L'] = v; r = v.get('r'); o[part[:-1] + 'R'] = {**v, **({'r': (r[0], -r[1], -r[2])} if r else {}), **({'w': [(a, -b, -c) for a, b, c in v['w']]} if 'w' in v else {})}
            else: o[part] = v
    return o
def pose(P, V, VW, spec):
    """w: gövdeye göre mutlak dönüş dizisi, r: dönüş, l: boy çarpanı, t: kalınlık çarpanı"""
    spec = expand(spec); Rw, H, Ui = {}, {}, {}; out = np.zeros_like(V); joints = {}
    for b in ORD:
        n, p = b['name'], b['parent']; h = joint(P, b['head']); t = joint(P, b['tail']); s = spec.get(n, {}); R = rot(*s.get('r', (0, 0, 0)))
        if p is None: Rw[n], H[n] = R, h.copy()
        else:
            Rw[n] = Rw[p] @ R
            if 'w' in s:
                Rw[n] = np.eye(3)
                for q in s['w']: Rw[n] = rot(*q) @ Rw[n]
            ph, A0 = joints[p]; H[n] = H[p] + Rw[p] @ (A0 @ (h - ph))
        a = t - h; L = np.linalg.norm(a); a = a / L if L > 1e-6 else np.array([0, 1, 0]); l, th = s.get('l', 1), s.get('t', 1); u = Ui[n] = s.get('u', Ui.get(p, 1))
        S = th * (np.eye(3) - np.outer(a, a)) + l * np.outer(a, a) if u == 1 else u * np.eye(3)
        joints[n] = (h, S); w = VW[:, BI[n]]; k = w > 1e-6
        if k.any(): out[k] += w[k, None] * (H[n] + (V[k] - h) @ (Rw[n] @ S).T)
    return out, H
# Oyunda kullanılan sade iskelet
def agiz_ici(W):
    """Ağız içi: dudak bölgesinde, önünde başka yüzey olan köşeler."""
    B = BASE[:len(W)] / 10; o = W[:, [i for i, n in enumerate(BN) if n.startswith('oris')]].sum(1) > .4; c = B[o].mean(0); r = np.zeros(len(B))
    k = np.where((abs(B[:, 0]) < .03) & (abs(B[:, 1] - c[1]) < .022) & (B[:, 2] > c[2] - .08))[0]
    for i in k: n = k[np.hypot(B[k, 0] - B[i, 0], B[k, 1] - B[i, 1]) < .006]; r[i] = B[n, 2].max() > B[i, 2] + .0075
    return r
RED = [('root', None, 'root', r'root|pelvis.*'), ('spine', 'root', 'spine04', r'spine0[45]'), ('chest', 'spine', 'spine02', r'spine0[123]|breast.*'), ('neck', 'chest', 'neck01', r'neck0[12]'), ('head', 'neck', 'head', r'.*'), ('jaw', 'head', 'jaw', r'jaw|special04|oris0[12]$|oris0[67]\..*|tongue.*')]
for s in 'LR': RED += [(f'eye{s}', 'head', f'eye.{s}', rf'eye\.{s}'), (f'lu{s}', 'head', f'orbicularis03.{s}', rf'orbicularis03\.{s}'), (f'ld{s}', 'head', f'orbicularis04.{s}', rf'orbicularis04\.{s}'),
    (f'cl{s}', 'chest', f'clavicle.{s}', rf'clavicle\.{s}|shoulder01\.{s}'), (f'sh{s}', f'cl{s}', f'upperarm01.{s}', rf'upperarm0[12]\.{s}'), (f'el{s}', f'sh{s}', f'lowerarm01.{s}', rf'lowerarm01\.{s}|lowerarm02\.{s}'), (f'ha{s}', f'el{s}', f'wrist.{s}', rf'wrist\.{s}|metacarpal\d\.{s}|finger1-1\.{s}'), (f'th{s}', f'ha{s}', f'finger1-2.{s}', rf'finger1-[23]\.{s}'), (f'fg{s}', f'ha{s}', f'finger3-1.{s}', rf'finger[2-5]-1\.{s}'), (f'fh{s}', f'fg{s}', f'finger3-2.{s}', rf'finger[2-5]-[23]\.{s}'),
    (f'hi{s}', 'root', f'upperleg01.{s}', rf'upperleg0[12]\.{s}'), (f'kn{s}', f'hi{s}', f'lowerleg01.{s}', rf'lowerleg0[12]\.{s}'), (f'an{s}', f'kn{s}', f'foot.{s}', rf'foot\.{s}'), (f'to{s}', f'an{s}', f'toe2-1.{s}', rf'toe.*\.{s}')]
import re
def rmap():
    m = {}
    for n in BN:
        for i, r in enumerate(RED):
            if r[0] != 'head' and re.fullmatch(r[3], n): m[n] = i; break
        else: m[n] = 4 if n != 'neck03' else 3
    return m
RM = rmap(); FQ = B['faceVerts'].reshape(-1, 4); FU = B['faceUVs'].reshape(-1, 4); UV = B['uvs'].reshape(-1, 2)
BODY = (FQ < 13380).all(1); FQ, FU = FQ[BODY], FU[BODY]
def proxy(name, P):
    m, a = load(f'proxies/{name}.pack'); r = a['refs'].reshape(-1, 3); w = a['weights'].reshape(-1, 3); s = np.array([abs(P[x[0]][i] - P[x[1]][i]) / x[2] for i, x in enumerate(m['scale'])]); V = (P[r] * w[..., None]).sum(1) + a['offsets'].reshape(-1, 3) * s; VW = (W[r] * np.abs(w)[..., None]).sum(1); VW /= VW.sum(1, keepdims=True); F, U, i = [], [], 0
    for n in map(int, a['faceSizes']):
        q, u = a['faceVerts'][i:i + n], a['faceUVs'][i:i + n]; i += n
        for k in range(1, n - 1): F.append([q[0], q[k], q[k + 1]]); U.append([u[0], u[k], u[k + 1]])
    return V, VW, np.array(F), np.array(U), a['uvs'].reshape(-1, 2)
FT = [None]
def noise3(p, s=0):
    def h(i): return np.modf(np.abs(np.sin(i @ np.array([127.1, 311.7, 74.7]) + s) * 43758.5453))[0]
    i = np.floor(p); f = p - i; f = f * f * (3 - 2 * f); o = 0
    for a in (0, 1):
        for b in (0, 1):
            for c in (0, 1): o = o + h(i + [a, b, c]) * (f[:, 0] if a else 1 - f[:, 0]) * (f[:, 1] if b else 1 - f[:, 1]) * (f[:, 2] if c else 1 - f[:, 2])
    return o
def fbm(p, o=4): return sum(noise3(p * 2 ** k, k * 7) / 2 ** (k + 1) for k in range(o))
def normals(V, F):
    n = np.zeros_like(V); f = np.cross(V[F[:, 1]] - V[F[:, 0]], V[F[:, 2]] - V[F[:, 0]]); [np.add.at(n, F[:, i], f) for i in range(3)]; return n / np.maximum(np.linalg.norm(n, axis=1, keepdims=True), 1e-9)
def smooth(V, F, w, it):  # Laplace yumuşatma, w ağırlığıyla
    e = np.unique(np.sort(np.concatenate([F[:, [0, 1]], F[:, [1, 2]], F[:, [2, 0]]]), 1), axis=0); d = np.bincount(e.ravel(), minlength=len(V))[:, None]
    for _ in range(it): s = np.zeros_like(V); np.add.at(s, e[:, 0], V[e[:, 1]]); np.add.at(s, e[:, 1], V[e[:, 0]]); V = V + w[:, None] * .7 * (s / np.maximum(d, 1) - V)
    return V
def reach(spec, keys, bone, y, P0):  # uzuv yere değene dek uzatılır
    lo, hi = .5, 5
    for _ in range(18):
        k = (lo + hi) / 2; s = {q: ({**v, 'l': v.get('l', 1) * k} if q in keys else v) for q, v in spec.items()}; H = pose(P0, P0[:1], W[:1], s)[1]; g = min(H['foot.L'][1], H['foot.R'][1])
        if H[bone][1] - g > y: lo = k
        else: hi = k
    return s
def build(name, macros, targets, spec, height, parts=('eyes_low-poly', 'eyelashes_eyelashes01'), warp=None, cut=None, arm=None, sm=14):
    P = BASE.copy()
    for t, w in {**macros, **targets}.items():
        for q in ([t] if '|' not in t else [t.replace('|', 'l-', 1), t.replace('|', 'r-', 1)]): P += w * tgt(q)
    tri = np.concatenate([FQ[:, [0, 1, 2]], FQ[:, [0, 2, 3]]]); tu = np.concatenate([FU[:, [0, 1, 2]], FU[:, [0, 2, 3]]]); used = np.unique(tri); rm = np.full(NV, -1); rm[used] = np.arange(len(used))
    P0 = P / 10
    if arm is not None: spec = reach(spec, ('upperarm01.*', 'upperarm02.*', 'lowerarm01.*', 'lowerarm02.*'), 'wrist.L', arm, P0)
    groups = []; sets = [(P0[used], W[used], rm[tri], tu, UV)]
    for p in parts: sets.append(proxy(p, P0))
    raw = [pose(P0, s[0], s[1], spec) for s in sets]; H = raw[0][1]; Vs = [r[0] for r in raw]
    ground = min(Vs[0][:, 1].min(), 1e9); sc = height / (Vs[0][:, 1].max() - ground); off = np.array([0, -ground, 0]); Vs = [(v + off) * sc for v in Vs]; J = {k: (h + off) * sc for k, h in H.items()}
    pos, nor, uvs, si, sw, mask, idx = [[] for _ in range(7)]; base = 0; start = 0
    for gi, (s, V) in enumerate(zip(sets, Vs)):
        F, U = s[2], s[3]; rw = np.zeros((len(V), len(RED)))
        for i, n in enumerate(BN): rw[:, RM[n]] += s[1][:, i]
        if gi and parts[gi - 1].startswith('eyes'): rw[:] = 0; rw[np.arange(len(V)), np.where(V[:, 0] > J['head'][0], [r[0] for r in RED].index('eyeL'), [r[0] for r in RED].index('eyeR'))] = 1
        mk = np.zeros((len(V), 4))
        if gi == 0 and sm: tw = np.clip(rw[:, [1, 2]].sum(1), 0, 1) * (V[:, 1] < J['neck01'][1] if name != 'agir' else 1); V = smooth(V, F, tw, sm)
        FT[:] = [F]
        if gi == 0 and warp: V, mk = warp(V, normals(V, F), rw, J, [r[0] for r in RED])
        if gi == 0 and name in ('koz', 'kid', 'yutan'): mk[:, 3] = agiz_ici(s[1])
        N = normals(V, F)
        if gi == 0 and cut is not None: k = cut(V, J)[F].any(1); F, U = F[k], U[k]
        key = F.astype(np.int64) * 100000 + U; uq, inv = np.unique(key, return_inverse=True); vi, ui = uq // 100000, uq % 100000; inv = inv.reshape(-1, 3)
        top = np.argsort(-rw, 1)[:, :4]; tw = np.take_along_axis(rw, top, 1); tw /= tw.sum(1, keepdims=True)
        pos.append(V[vi]); nor.append(N[vi]); uvs.append(s[4][ui]); si.append(top[vi]); sw.append(tw[vi]); mask.append(mk[vi]); idx.append(inv + base); base += len(uq); groups.append([start * 3, len(F) * 3, (['body'] + list(parts))[gi]]); start += len(F)
    c = np.concatenate; pos, nor, uvs, si, sw, mask, idx = map(c, (pos, nor, uvs, si, sw, mask, idx)); bones = [[r[0], r[1], [round(float(x), 5) for x in J[r[2]]]] for r in RED]
    head = {'bones': bones, 'groups': groups, 'n': len(pos), 'i': int(idx.size), 'eyes': [[round(float(x), 5) for x in J[f'eye.{s}']] for s in 'LR']}; swq = np.round(sw * 255).astype(int); swq[:, 0] += 255 - swq.sum(1)
    h = json.dumps(head).encode(); h += b' ' * (-(len(h) + 4) % 4); body = b''.join([pos.astype('<f4').tobytes(), uvs.astype('<f4').tobytes(), np.pad(np.round(nor * 127).astype('i1'), ((0, 0), (0, 1))).tobytes(), si.astype('u1').tobytes(), swq.astype('u1').tobytes(), np.round(np.clip(mask, 0, 1) * 255).astype('u1').tobytes(), idx.astype('<u4').tobytes()])
    open(f'{OUT}/{name}.json', 'w').write(json.dumps({'b64': base64.b64encode(struct.pack('<I', len(h)) + h + body).decode()})); print(name, len(pos), 'köşe', {k: [round(float(x), 2) for x in J[v]] for k, v in dict(head='head', hand='wrist.L', foot='foot.L').items()})
m = 'macrodetails/'; ss = lambda a, b, x: (lambda t: t * t * (3 - 2 * t))(np.clip((x - a) / (b - a), 0, 1))
def mac(age, mus, wei, g='male', eth=(.34, .33, .33)): return {**{f'{m}{e}-{g}-{age}': w for e, w in zip(('caucasian', 'asian', 'african'), eth)}, f'{m}universal-{g}-{age}-{mus}muscle-{wei}weight': 1.0}
if __name__ == '__main__':
    def wkoz(V, N, rw, J, R):  # maske: r kürk boyu, g kor, b kir
        ix = R.index; S = np.linalg.norm(J['head'] - J['root']); fur = np.ones(len(V)); hd = J['head']; ey = (J['eye.L'] + J['eye.R']) / 2; f = np.linalg.norm((V - ey - [0, -.18 * S * .35, 0]) / [1, 1.35, 1.1], axis=1) / (S * .19); fur *= ss(.75, 1.25, f); fur *= 1 - np.clip(rw[:, [ix('fgL'), ix('fgR'), ix('fhL'), ix('fhR'), ix('thL'), ix('thR'), ix('toL'), ix('toR')]].sum(1) * 1.2 + rw[:, [ix('haL'), ix('haR')]].sum(1) * .75, 0, 1)
        st = (J['spine01'] + J['spine04']) / 2 + [0, .02, .2 * S]; d = np.linalg.norm((V - st) / [.8, 1.15, 1.3], axis=1) / S; gl = ss(.44, .16, d) * ss(-.1, .4, N[:, 2]); rib = .5 + .5 * np.sin((V[:, 1] - np.abs(V[:, 0]) * .45) / S * 62); gl2 = gl * (.25 + .75 * (1 - rib)); V = V + N * (gl * rib * .02 * S)[:, None]; fur *= 1 - ss(.12, .5, gl); return V, np.stack([fur * (.45 + .55 * ss(-.2, .8, -N[:, 2] + N[:, 1] * .4)), gl2, fbm(V * 9), rib * gl], 1)
    kz = {'spine05,spine04': dict(r=(9, 0, 0), t=1.25), 'spine03,spine02': dict(r=(11, 0, 0), t=1.45, l=1.0), 'spine01': dict(r=(9, 0, 0), t=1.42), 'neck01': dict(r=(4, 0, 0), t=1.5, l=.7), 'neck02,neck03': dict(r=(-9, 0, 0), t=1.45, l=.7), 'head': dict(r=(-24, 0, 0)), 'clavicle.*': dict(r=(0, 0, 4), t=1.5, l=1.12), 'upperarm01.*': dict(r=(-14, 0, -36), t=1.6, l=1.1), 'upperarm02.*': dict(t=1.55, l=1.1), 'lowerarm01.*': dict(r=(-16, 0, -4), t=1.75, l=1.18), 'lowerarm02.*': dict(t=1.6, l=1.18), 'wrist.*': dict(r=(-4, 0, 4), u=1.32), 'metacarpal1.*,metacarpal2.*,metacarpal3.*,metacarpal4.*,finger1-1.*,finger1-2.*,finger1-3.*,finger2-1.*,finger2-2.*,finger2-3.*,finger3-1.*,finger3-2.*,finger3-3.*,finger4-1.*,finger4-2.*,finger4-3.*,finger5-1.*,finger5-2.*,finger5-3.*': dict(u=1.32), 'finger2-2.*,finger3-2.*,finger4-2.*,finger5-2.*': dict(u=1.32, r=(0, 0, -14)), 'upperleg01.*,upperleg02.*': dict(t=1.3, l=.78), 'lowerleg01.*,lowerleg02.*': dict(t=1.32, l=.76), 'foot.*': dict(u=1.14)}
    fk = {'forehead/forehead-nubian-decr': .8, 'eyebrows/eyebrows-trans-forward': 1, 'eyebrows/eyebrows-angle-down': .5, 'nose/nose-scale-horiz-incr': .9, 'chin/chin-prominent-incr': .4, 'head/head-square': .4}
    build('koz', mac('old', 'max', 'average'), fk, kz, 1.95, warp=wkoz)
    build('kid', mac('child', 'average', 'average'), {'eyebrows/eyebrows-trans-forward': .5, 'nose/nose-scale-horiz-incr': .5}, {**kz, 'spine03,spine02': dict(r=(7, 0, 0), t=1.2), 'head': dict(r=(-18, 0, 0), u=1.0)}, 1.12, warp=wkoz)
    def wag(V, N, rw, J, R):
        n1 = fbm(V * 2.2); n2 = fbm(V * 7 + 5); up = ss(.15, .8, N[:, 1]); body = np.clip(rw[:, [R.index('chest'), R.index('spine'), R.index('root')]].sum(1), 0, 1); hd = np.clip(rw[:, 4:].sum(1) - rw[:, [i for i, r in enumerate(R) if r[:2] in ('cl', 'sh', 'el', 'ha', 'th', 'fg', 'fh', 'hi', 'kn', 'an', 'to')]].sum(1), 0, 1); c = (J['spine03'] + J['root']) / 2; hump = np.exp(-(((V[:, 0] - c[0]) / .75) ** 2 + ((V[:, 2] - c[2]) / 1.15) ** 2)) * up * body
        V = V + N * (((n1 - .45) * .28 + (n2 - .45) * .07) * (1 - hd * .93))[:, None]; V[:, 1] += hump * .5; jw = rw[:, 5] * ss(-.25, .35, N[:, 2]) * ss(J['jaw'][1] - .02, J['jaw'][1] - .22, V[:, 1]); cap = hd * ss(J['eye.L'][1] + .12, J['eye.L'][1] + .3, V[:, 1] - (V[:, 2] - J['eye.L'][2]) * .55 + (n2 - .5) * .3); jw = np.maximum(jw, cap * .5); return V, np.stack([np.maximum(np.clip(up * (1 - hd) * ss(.35, .55, n1 + hump * .4 + up * .1), 0, 1) * .42, jw), hump, n2, hd], 1)
    build('agir', mac('old', 'max', 'max'), {'head/head-age-incr': .9, 'head/head-rectangular': .5, 'chin/chin-height-incr': .8, 'eyebrows/eyebrows-trans-forward': 1, 'nose/nose-scale-horiz-incr': .6}, {'root': dict(r=(62, 0, 0), t=1.25), 'spine05,spine04,spine03': dict(r=(5, 0, 0), t=1.45, l=1.1), 'spine02,spine01': dict(r=(4, 0, 0), t=1.5, l=1.05), 'neck01,neck02,neck03': dict(r=(5, 0, 0), t=1.6, l=1.35), 'head': dict(w=[(12, 0, 0)], u=1.5), 'pelvis.*': dict(t=1.3), 'upperleg01.*': dict(r=(-66, 0, 6), t=1.6, l=.74), 'upperleg02.*': dict(t=1.7, l=.74), 'lowerleg01.*': dict(r=(8, 0, 0), t=1.85, l=.72), 'lowerleg02.*': dict(t=2.1, l=.72), 'foot.*': dict(w=[(0, 0, 0)], u=1.6), 'clavicle.*': dict(t=1.4), 'upperarm01.*': dict(w=[(0, 0, -34), (18, 0, 0)], t=2.0), 'upperarm02.*': dict(t=2.1), 'lowerarm01.*': dict(w=[(0, 0, -44), (3, 0, 0)], t=2.4), 'lowerarm02.*': dict(t=2.6), 'wrist.*': dict(w=[(0, 0, -44), (0, -80, 0), (-82, 0, 0)], u=1.8)}, 3.0, warp=wag, arm=.02, sm=6)
    def wfe(V, N, rw, J, R):
        y = V[:, 1]; w = J['root'][1]; hd = rw[:, 4]; st = J['spine01'] + [0, -.03, .06]; g = np.exp(-(np.linalg.norm(V - st, axis=1) / .13) ** 2); ends = rw[:, [R.index(k) for k in ('fgL', 'fhL', 'fgR', 'fhR')]].sum(1); cr = ss(J['eye.L'][1] + .03, J['eye.L'][1] + .16, y) * hd; return V, np.stack([ss(w - .10, w + .16, y), g, ends, cr], 1)
    build('fener', mac('young', 'min', 'min'), {'head/head-oval': 1, 'head/head-scale-vert-incr': .8, 'head/head-back-scale-depth-incr': 1.0, 'eyes/|eye-scale-incr': 1.0, 'mouth/mouth-scale-horiz-decr': .7, 'nose/nose-scale-horiz-decr': .7, 'nose/nose-scale-depth-decr': .5}, {'spine05,spine04,spine03,spine02,spine01': dict(t=.8, l=1.06), 'neck01,neck02,neck03': dict(t=.78, l=1.45), 'clavicle.*': dict(l=.8), 'upperarm01.*': dict(r=(0, 0, 14), t=.72, l=1.25), 'upperarm02.*': dict(t=.7, l=1.25), 'lowerarm01.*': dict(r=(0, 0, 10), t=.7, l=1.3), 'lowerarm02.*': dict(t=.7, l=1.3), 'finger2-1.*,finger2-2.*,finger2-3.*,finger3-1.*,finger3-2.*,finger3-3.*,finger4-1.*,finger4-2.*,finger4-3.*,finger5-1.*,finger5-2.*,finger5-3.*': dict(t=.72, l=1.9)}, 2.1, warp=wfe, cut=lambda V, J: V[:, 1] > J['root'][1] - .1)
    def way(V, N, rw, J, R):
        n = fbm(V * 6); hd = rw[:, 4]; tip = rw[:, [R.index(k) for k in ('elL', 'elR', 'knL', 'knR', 'haL', 'haR', 'anL', 'anR')]].sum(1); return V + N * ((n - .45) * .05 * (1 - hd))[:, None], np.stack([ss(.4, .7, n) * (1 - hd * .6), np.exp(-(np.linalg.norm(V - J['spine01'], axis=1) / .28) ** 2), n, tip], 1)
    F4 = 'finger2-1.*,finger2-2.*,finger2-3.*,finger3-1.*,finger3-2.*,finger3-3.*,finger4-1.*,finger4-2.*,finger4-3.*,finger5-1.*,finger5-2.*,finger5-3.*'
    build('ayaz', mac('old', 'min', 'min'), {'head/head-age-incr': 1, 'head/head-fat-decr': 1, 'cheek/|cheek-volume-decr': 1, 'head/head-scale-vert-incr': .9}, {'root': dict(r=(48, 0, 0), t=.85), 'spine05,spine04,spine03,spine02,spine01': dict(r=(5, 0, 0), t=.8, l=1.15), 'neck01,neck02,neck03': dict(r=(-14, 0, 0), t=.62, l=2.1), 'head': dict(w=[(16, 0, 0)], u=1.12), 'jaw': dict(r=(20, 0, 0), l=1.25), 'upperleg01.*': dict(r=(-108, 0, 34), t=.62, l=1.25), 'upperleg02.*': dict(t=.55, l=1.25), 'lowerleg01.*': dict(r=(72, 0, -30), t=.55, l=1.75), 'lowerleg02.*': dict(t=.45, l=1.75), 'foot.*': dict(r=(32, 0, 0), t=.5), 'upperarm01.*': dict(w=[(0, 0, 22), (-20, 0, 0)], t=.62, l=1.3), 'upperarm02.*': dict(t=.55, l=1.3), 'lowerarm01.*': dict(w=[(0, 0, -44), (-14, 0, 0)], t=.55, l=2.0), 'lowerarm02.*': dict(t=.42, l=2.0), 'wrist.*': dict(w=[(0, 0, -46), (-30, 0, 0)]), F4: dict(t=.6, l=1.8)}, 2.7, warp=way, arm=.22, sm=0)
    build('yutan', mac('middleage' if f'{m}caucasian-male-middleage' in TM else 'young', 'average', 'average'), {'head/head-age-incr': .7, 'head/head-fat-decr': .5, 'eyes/|eye-scale-incr': .6}, {'neck01,neck02,neck03': dict(t=1.3, l=1.1), 'clavicle.*': dict(l=.45, t=.8), 'upperarm01.*,upperarm02.*,lowerarm01.*,lowerarm02.*': dict(l=.45, t=.5)}, 1.8, cut=lambda V, J: V[:, 1] > J['neck01'][1] - .02)
    def win(V, N, rw, J, R):
        ch = rw[:, [1, 2]].sum(1) > .5; tr = ch & (V[:, 2] > J['spine02'][2] + .04) & (V[:, 1] > J['spine03'][1])
        for sd in (1, -1):  # giysi göğsü düz geçer
            k = tr & (V[:, 0] * sd > .04); c = V[k][np.argmax(V[k][:, 2])]; d = np.linalg.norm(V[:, :2] - c[:2], axis=1); ring = tr & (d > .07) & (d < .1) & (N[:, 2] > .2); a = np.c_[V[ring][:, :2], np.ones(ring.sum())]; q = np.linalg.lstsq(a, V[ring][:, 2], rcond=None)[0]; z = np.c_[V[:, :2], np.ones(len(V))] @ q + .006 * np.clip(1 - (d / .09) ** 2, 0, 1); w = tr * (1 - ss(.055, .095, d)); V[:, 2] += (z - V[:, 2]) * w
        N = normals(V, FT[0])
        suit = ss(J['neck01'][1] + .035, J['neck01'][1] + .015, V[:, 1]) * (1 - ss(.3, .6, rw[:, [R.index(k) for k in ('haL', 'haR', 'fgL', 'fgR', 'fhL', 'fhR', 'thL', 'thR')]].sum(1))); return V + N * (suit * .014)[:, None], np.stack([suit, 0 * suit, fbm(V * 14), 0 * suit], 1)
    build('insan', mac('young', 'average', 'average'), {'torso/torso-muscle-pectoral-decr': 1}, {'upperarm01.*': dict(r=(-6, 0, -40)), 'lowerarm01.*': dict(r=(-14, 0, -2))}, 1.76, parts=('eyes_low-poly', 'eyelashes_eyelashes01', 'eyebrows_eyebrow001', 'hair_short02'), warp=win, sm=220)
