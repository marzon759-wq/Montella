"""What happens between Wang Ling's keys. A key is still a pose (tools/jin_engine.py); from there on
- the feet belong to the ground: a sole that is down stays where it is, a foot that has to go elsewhere takes a step in an arc,
  and the legs are bent to it (two bones and a target), so the hips are free to load, drive and settle over them;
- a blow runs through the body: hips, then chest, then shoulder, and the fist or the shin is last. Nothing stops at the same moment;
- a curve may run a little past its key and come back, as a body that weighs something does.
Channel 'shift' (right, up, forward) moves the hips over planted feet: that is where the weight is."""
import math
import numpy as np
import jin_engine as J
V = J.E.v; PIV = J.PIV; T1 = 6.8; T2 = 6.5; FULL = 13.27
LEAD = dict(hipP=.9, hipR=.85, shift=.9, body=.45, head=.7, ra=.12, la=.12, rf=0, lf=0, sw=0, rl=.18, ll=.18, rs=0, ls=0)
LIMB = dict(r=('rl', 'rs'), l=('ll', 'ls'))


def curve(ts, ys, t, loose=.38):
    """between a monotone cubic and a free one: soft, with a breath of overshoot"""
    n = len(ts)
    if n == 1 or t <= ts[0]: return ys[0]
    if t >= ts[-1]: return ys[-1]
    d = [(ys[i + 1] - ys[i]) / (ts[i + 1] - ts[i]) for i in range(n - 1)]
    i = max(k for k in range(n - 1) if ts[k] <= t)
    def m(k):
        if k == 0 or k == n - 1: return 0. if n > 2 else d[0]
        a, b = d[k - 1], d[k]; mono = 0 if a * b <= 0 else 2 * a * b / (a + b); h0, h1 = ts[k] - ts[k - 1], ts[k + 1] - ts[k]
        free = (a * h1 + b * h0) / (h0 + h1); lim = 2.2 * min(abs(a), abs(b)); free = max(-lim - abs(mono), min(lim + abs(mono), free))
        return mono + (free - mono) * loose
    h = ts[i + 1] - ts[i]; s = (t - ts[i]) / h
    return (2*s**3-3*s**2+1)*ys[i] + (s**3-2*s**2+s)*h*m(i) + (-2*s**3+3*s**2)*ys[i+1] + (s**3-s**2)*h*m(i+1)


def ankle(p, H, hp, s):
    l, k = LIMB[s]; f = 'rfoot' if s == 'r' else 'lfoot'
    L = H @ J.rot(p[l]); lp = hp + H @ (PIV[l] - PIV['hips']); S = L @ J.rot(p[k]); sp = lp + L @ (PIV[k] - PIV[l]); return sp + S @ (PIV[f] - PIV[k])


def leg(H, hp, s, at, yaw, x0):
    """thigh and shin that bring the ankle to a place, the knee over the toes"""
    l, _ = LIMB[s]; lp = hp + H @ (PIV[l] - PIV['hips']); d = H.T @ (at - lp); D = min(FULL, max(4.5, float(np.linalg.norm(d))))
    inner = math.acos(max(-1, min(1, (T1 * T1 + T2 * T2 - D * D) / (2 * T1 * T2)))); shin = 180 - math.degrees(inner)
    q = np.array(x0, float); c = PIV['rs' if s == 'r' else 'ls'] - PIV[l]; e = PIV['rfoot' if s == 'r' else 'lfoot'] - PIV['rs' if s == 'r' else 'ls']; S = c + J.rot((shin, 0, 0)) @ e
    goal = d / (np.linalg.norm(d) + 1e-9) * D
    f = lambda q: J.rot((q[0], yaw, q[1])) @ S - goal
    for _ in range(7):
        r = f(q); G = np.array([(f(q + v) - r) / .4 for v in np.eye(2) * .4]).T; st = np.linalg.lstsq(G, -r, rcond=None)[0]; q = q + np.clip(st, -30, 30)
        if np.abs(st).max() < .05: break
    return (float(q[0]), yaw, float(q[1])), (shin, 0, 0)


def compose(length, keys, air=False, rise=0.):
    """keys -> a pose for every half tick"""
    ks = []; H0 = None
    for t, k in keys:
        p = {c: V(x) for c, x in J.E.REST.items() if x is not None}; p.update(shift=(0, 0, 0), lift=(0, 0, 0)); p.update({c: V(x) for c, x in k.items()}); auto = 'hipR' not in k or V(k['hipR'])[1] == 0
        H, hp, _, _ = J.torso(p); feet = {}
        if not air:
            q = {**p, 'rfoot': (max(-52, min(48, -(p['hipR'][0] + p['rl'][0] + p['rs'][0]))), 0, 0), 'lfoot': (max(-52, min(48, -(p['hipR'][0] + p['ll'][0] + p['ls'][0]))), 0, 0)}
            low = min(J.foot(q, H, hp, 'r'), J.foot(q, H, hp, 'l')); up = p['lift'][0] + max(0, p['hipP'][1]); p['hipP'] = (p['hipP'][0], min(0, p['hipP'][1]) + up - low, p['hipP'][2]); H, hp, _, _ = J.torso(p)
            for s in 'rl':
                a = ankle(p, H, hp, s); feet[s] = (a, a[1] - up < 3.1 and up < .6)
        else:
            p['hipP'] = (p['hipP'][0], p['hipP'][1] + p['lift'][0] * rise, p['hipP'][2]); feet = {s: (ankle(p, *J.torso(p)[:2], s), False) for s in 'rl'}
        # the turn of the chest begins in the hips
        y = p['body'][1]
        if auto and abs(y) > 1:
            g = max(-34, min(34, y * .42)); O = H; p['hipR'] = (p['hipR'][0], p['hipR'][1] + g, p['hipR'][2]); p['body'] = (p['body'][0], y - g, p['body'][2]); H = J.rot(p['hipR'])
            for s in 'rl':
                if not feet[s][1]: l = LIMB[s][0]; p[l] = J.near(J.euler(H.T @ O @ J.rot(p[l])), p[l])
        ks.append((t, p, feet))
    ts = [t for t, _, _ in ks]; N = int(length * 2); out = []
    chans = [c for c in ks[0][1] if all(c in k for _, k, _ in ks) and c not in ('rfoot', 'lfoot', 'lift', 'grip', 'root', 'os')]
    col = {c: [[k[c][i] for _, k, _ in ks] for i in range(3)] for c in chans}; rt = [[V(k.get('root', 0))[i] for _, k, _ in ks] for i in range(3)]
    pos = {s: [f[s][0] for _, _, f in ks] for s in 'rl'}; down = {s: [f[s][1] for _, _, f in ks] for s in 'rl'}; last = dict(r=(0, 0), l=(0, 0))
    for j in range(N + 1):
        t = j / 2; p = {}
        for c in chans:
            q = LEAD.get(c, 0) * min(1, t / 1.5) * min(1, max(0, (length - t) / 2)); p[c] = [curve(ts, col[c][i], t + q, .5 if c in ('body', 'head', 'hipP', 'hipR', 'shift') else .34) for i in range(3)]
        for c in ('rs', 'ls'): p[c][0] = max(0, p[c][0])
        for c in ('rf', 'lf'): p[c][0] = min(-1, p[c][0])
        p['root'] = [J.E.pchip(ts, rt[i], t) for i in range(3)]
        sh = p.pop('shift'); p['hipP'] = [p['hipP'][0] + sh[0], p['hipP'][1] + sh[1], p['hipP'][2] - sh[2]]
        if not air:
            i = max([k for k in range(len(ts)) if ts[k] <= t + 1e-9]); n = min(i + 1, len(ts) - 1); w = (t - ts[i]) / (ts[n] - ts[i]) if n > i else 0; plan = {}
            for s in 'rl':
                a, b, da, db = pos[s][i], pos[s][n], down[s][i], down[s][n]
                if da and db:
                    q = min(1, w * 1.25); q = q * q * (3 - 2 * q); far = math.hypot(a[0] - b[0], a[2] - b[2]); at = a + (b - a) * q; at = at + np.array((0, min(2.6, far * .34) * math.sin(math.pi * min(1, w * 1.25)), 0)) if far > .8 else at; plan[s] = (at, 0.)
                elif da or db:
                    q = min(1, w / .55) if da else max(0, (w - .45) / .55); q = q * q * (3 - 2 * q); plan[s] = (a if da else b, q if da else 1 - q)
                else: plan[s] = (None, 1.)
            H = J.rot(p['hipR'])
            for s in 'rl':       # nobody is taller than his legs
                at, f = plan[s]
                if at is None or f > .5: continue
                for _ in range(3):
                    lp = J.PIV['hips'] + np.array(p['hipP']) + H @ (PIV[LIMB[s][0]] - PIV['hips']); d = at - lp; D = np.linalg.norm(d)
                    if D <= FULL: break
                    if at[1] < 3.6: at = at + np.array((0, min(3.6 - at[1], D - FULL + .1), 0))
                    else: p['hipP'][1] -= (D - FULL) * 1.05
                plan[s] = (at, f)
            H, hp = J.torso(p)[:2]
            for s in 'rl':
                at, f = plan[s]; l, k = LIMB[s]; heel = 0
                if at is not None and f < 1:
                    out_ = (6 if s == 'l' else -6); yaw = max(-46, min(46, out_ - p['hipR'][1] * .7)); a, b = leg(H, hp, s, at, yaw, last[s] if j else (p[l][0], p[l][2])); last[s] = (a[0], a[2])
                    p[l] = [x + (y - x) * f for x, y in zip(a, p[l])]; p[k] = [b[0] + (p[k][0] - b[0]) * f, 0, 0]; heel = max(0, at[1] - 1.7) * 11 * (1 - f)
                g = -(p['hipR'][0] + p[l][0] + p[k][0]); p[k[0] + 'foot'] = [max(-46, min(44, g + heel)) * (1 - f) + f * (min(44, max(-30, g * .35 + 14))), 0, 0]
        out.append((t, {c: tuple(float(z) for z in x) for c, x in p.items()}))
    return out
