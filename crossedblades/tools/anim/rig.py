"""Pose DSL -> GeckoLib key frames.

Everything is authored in one canonical space, in model units (16 = one block):
  r = towards the side of the "right" limbs, u = up, f = forward (towards the target).
Angles are degrees. yaw + brings the right side forward, pitch + bends forward, roll + tilts right.
Feet are solved with IK so a planted foot stays exactly where it was put while the body moves over it.
"""
import json, math, numpy as np

D = math.pi / 180

def rx(a): c, s = math.cos(a), math.sin(a); return np.array([[1,0,0],[0,c,-s],[0,s,c]])
def ry(a): c, s = math.cos(a), math.sin(a); return np.array([[c,0,s],[0,1,0],[-s,0,c]])
def rz(a): c, s = math.cos(a), math.sin(a); return np.array([[c,-s,0],[s,c,0],[0,0,1]])
def rfu(v): return np.array([v[0], v[1], -v[2]], float)
def unit(v):
    n = np.linalg.norm(v); return v / n if n > 1e-9 else np.array([0, -1.0, 0])
def turn(ypr): return ry(ypr[0]*D) @ rx(-ypr[1]*D) @ rz(-ypr[2]*D)
def aim(out, el, side): return np.array([side*math.sin(out*D)*math.cos(el*D), math.sin(el*D), -math.cos(out*D)*math.cos(el*D)])
def about(ax, a):
    ax = unit(np.asarray(ax, float)); K = np.array([[0,-ax[2],ax[1]],[ax[2],0,-ax[0]],[-ax[1],ax[0],0]])
    return np.eye(3) + math.sin(a)*K + (1-math.cos(a))*K@K
def slerp(a, b, k):
    w = math.acos(max(-1, min(1, float(a@b))))
    if w < 1e-4: return a
    if w > math.pi-1e-3: b = unit(b + np.array([.02,.03,.01])); w = math.acos(max(-1,min(1,float(a@b))))
    return (math.sin((1-k)*w)*a + math.sin(k*w)*b)/math.sin(w)

def pchip(ts, vs, t):
    """monotone cubic: speed carries through a key instead of stopping on it"""
    vs = np.asarray(vs, float); n = len(ts)
    if n == 1 or t <= ts[0]: return vs[0]
    if t >= ts[-1]: return vs[-1]
    h = np.diff(ts); d = np.diff(vs, axis=0) / h.reshape(-1, *([1]*(vs.ndim-1)))
    i = int(np.searchsorted(ts, t, 'right')) - 1
    def m(j):
        if j == 0 or j == n-1: return np.zeros_like(vs[0])
        a, b = d[j-1], d[j]; w1, w2 = 2*h[j]+h[j-1], h[j]+2*h[j-1]
        with np.errstate(divide='ignore', invalid='ignore'):
            r = (w1+w2)/(w1/a + w2/b)
        return np.where(a*b > 0, np.nan_to_num(r), 0)
    k = (t-ts[i])/h[i]; a, b = m(i)*h[i], m(i+1)*h[i]
    return (2*k**3-3*k**2+1)*vs[i] + (k**3-2*k**2+k)*a + (-2*k**3+3*k**2)*vs[i+1] + (k**3-k**2)*b

class Rig:
    def __init__(s, geo):
        g = json.load(open(geo))['minecraft:geometry'][0]
        s.bones = {b['name']: b for b in g['bones']}; s.order = [b['name'] for b in g['bones']]
        s.piv = {n: np.array([-b['pivot'][0], b['pivot'][1], b['pivot'][2]], float) for n, b in s.bones.items()}
        s.flip = 1 if s.piv['rightArm'][0] > 0 else -1        # Luffy's rig is mirrored
        s.F = np.diag([s.flip, 1, 1.0])
        s.c = {n: s.F @ p for n, p in s.piv.items()}
        s.luffy = 'rightUpperSkin' in s.bones
        s.hand = 'rightHand'
        c = s.c
        s.leg = (c['rightLeg'][1]-c['rightShin'][1], c['rightShin'][1]-c['rightFoot'][1])
        s.arm = (c['rightArm'][1]-c['rightForearm'][1], c['rightForearm'][1]-(c['rightHand'][1] if s.luffy else c['sword'][1]))
        s.ankle = c['rightFoot'][1]

def euler(M, last=None):
    y = math.asin(max(-1, min(1, -M[2,0]))); x = math.atan2(M[2,1], M[2,2]); z = math.atan2(M[1,0], M[0,0])
    if last is None: return np.array([x,y,z])
    best = None
    for q in ((x,y,z), (x+math.pi, math.pi-y, z+math.pi)):
        q = np.array(q); q = q + 2*math.pi*np.round((last-q)/(2*math.pi)); e = np.abs(q-last).sum()
        if best is None or e < best[0]: best = (e, q)
    return best[1]

DEF = dict(p=(0,-1.2,0), h=(14,2,0), b=(-4,3,0), hd=(0,0,0), look=1.0, R=('w',2.0,0,-3.2,28), L=('w',-1.8,0,2.6,-6),
           A=('t',18,-28,.62), B=('t',12,-8,.66), S=('t',60,20), tw=0, sc=(1,1,0), g2=0, st=(0,0,0,0), hs=(1,1,1,1), hk=(0,0),
           sq=(1,1,1), hand=(0,0,0), handL=(0,0,0), belly=1, bend=(0,0))

class Clip:
    """keys = [(tick, dict(channel=value))]; each channel keeps its own key times, that is where overlap comes from"""
    def __init__(s, rig, keys, length, hits=(), lead=.55, start=None, twist='side', hold=.9, solid=True):
        s.g, s.n, s.hits, s.lead, s.twist, s.solid = rig, length, hits, lead, twist, solid
        base = dict(DEF); base.update(start or {})
        if not rig.luffy and start is None: pass
        ch = {k: [(0, v)] for k, v in base.items()}
        for t, d in keys:
            for k, v in d.items():
                if k not in ch: raise KeyError(k)
                if t == 0: ch[k] = [(0, v)]
                else: ch[k].append((t, v))
        for k in ch:
            q = sorted(ch[k], key=lambda x: x[0]); out = []
            for i, (t, v) in enumerate(q):
                out.append((t, v))
                # contact: the limb stays in the target for a moment
                if any(abs(t-h) < .01 for h in hits) and hold > 0 and k in 'RLABS' and (i+1 == len(q) or q[i+1][0] > t+hold+.3): out.append((t+hold, v))
            ch[k] = out
        s.ch = ch; s._vec = {}
    def num(s, k, t): q = s.ch[k]; return pchip([x[0] for x in q], [x[1] for x in q], t)
    def pelvis(s, t):
        q = s.num('p', t); return s.g.c['hips'] + rfu(q), turn(s.num('h', min(s.n, t+s.lead*math.sin(math.pi*min(1, t/s.n)))))
    def torso(s, t): P, H = s.pelvis(t); return P, H, H @ turn(s.num('b', t))
    # --- limbs: vector joint->end in the parent's frame
    def leg_key(s, k, i):
        t, v = s.ch[k][i]; side = 1 if k == 'R' else -1; n = 'rightLeg' if k == 'R' else 'leftLeg'
        P, H = s.pelvis(t); j = P + H @ (s.g.c[n]-s.g.c['hips']); L = sum(s.g.leg)
        if v[0] in 'wp': return H.T @ (np.array([v[1], v[2]+s.g.ankle, -v[3]]) - j)
        d = aim(v[1], v[2], side) * v[3] * L
        return d if v[0] == 'k' else H.T @ d
    def arm_key(s, k, i):
        t, v = s.ch[k][i]; side = 1 if k == 'A' else -1; P, H, T = s.torso(t)
        d = aim(v[1], v[2], side) * v[3] * sum(s.g.arm)
        return d if v[0] == 't' else T.T @ d
    def vec(s, k, t):
        if k not in s._vec:
            f = s.leg_key if k in 'RL' else (s.arm_key if k in 'AB' else s.staff_key); q = s.ch[k]; ts, vs = [], []
            for i in range(len(q)):
                v = f(k, i); 
                if ts:
                    a, b = unit(vs[-1]), unit(v); w = math.acos(max(-1,min(1,float(a@b)))); m = int(w/(50*D)); t0 = ts[-1]; l0, l1 = np.linalg.norm(vs[-1]), np.linalg.norm(v)
                    for j in range(1, m+1):
                        e = j/(m+1); ts.append(t0+(q[i][0]-t0)*e); vs.append(slerp(a, b, e)*(l0+(l1-l0)*e))
                ts.append(q[i][0]); vs.append(v)
            s._vec[k] = (ts, np.array([unit(v) for v in vs]), np.array([np.linalg.norm(v) for v in vs]))
        ts, d, l = s._vec[k]
        return unit(pchip(ts, d, t)) * float(pchip(ts, l, t))
    def staff_key(s, k, i):
        t, v = s.ch['S'][i]; P, H, T = s.torso(t); d = aim(v[1], v[2], 1)
        return d if v[0] == 'a' else T @ d
    def seg(s, k, t):
        q = s.ch[k]; i = 0
        while i+1 < len(q) and q[i+1][0] <= t: i += 1
        if i+1 == len(q): return q[i][1], q[i][1], 0.0
        return q[i][1], q[i+1][1], (t-q[i][0])/(q[i+1][0]-q[i][0])
    def leg(s, k, t, P, H):
        g = s.g; side = 1 if k == 'R' else -1; n = 'rightLeg' if k == 'R' else 'leftLeg'
        j = P + H @ (g.c[n]-g.c['hips']); a, b, e = s.seg(k, t); ease = e*e*(3-2*e)
        gy = lambda v: v[4] if len(v) > 4 else 0
        if a[0] == 'w' and b[0] == 'w':
            x = np.array(a[1:4], float); y = np.array(b[1:4], float); w = x+(y-x)*ease; far = math.hypot(*(y-x)[[0,2]])
            w[1] += min(3.0, far*.32)*math.sin(math.pi*ease)
            end = np.array([w[0], w[1]+g.ankle, -w[2]]); v = H.T @ (end-j); yaw = gy(a)+(gy(b)-gy(a))*ease; plant = 1.0
        else:
            v = s.vec(k, t); plant = 0.0; yaw = gy(a) if a[0] == 'w' else gy(b)
            if a[0] == 'w' and b[0] != 'w': plant = max(0, 1-e*3)
            if b[0] == 'w' and a[0] != 'w': plant = max(0, e*3-2)
            end = j + H @ v
            if end[1] < g.ankle and s.solid: end[1] = g.ankle; v = H.T @ (end-j)
        q = a if e < .5 else b; pt = lambda v: (v[4] if len(v) > 4 else 25) if v[0] in 'kap' else 0
        toe = pt(a)+(pt(b)-pt(a))*ease
        out = 22*side
        pole = unit(H @ np.array([side*.35, .12, -1]) * (1-.55*plant) + .55*plant*np.array([-math.sin(yaw*D)*-side*1.0, 0, -math.cos(yaw*D)]))
        return j, end, H.T @ pole, plant, yaw, toe, v
    def at(s, t):
        g = s.g; P, H, T = s.torso(t); W = {}; loc = {}; pos = {}; scl = {}
        loc['hips'] = H; pos['hips'] = P-g.c['hips']; loc['body'] = H.T @ T
        st, hs = s.num('st', t), s.num('hs', t)
        def limb(v, pole, l1, l2, sign):
            d = np.linalg.norm(v); m = l1+l2; d2 = min(max(d, abs(l1-l2)+.4), m*.9985); u = unit(v)
            pp = pole-(pole@u)*u; pp = unit(pp) if np.linalg.norm(pp) > 1e-4 else unit(np.cross(u, [1,0,0]))
            a = math.acos(max(-1,min(1,(l1*l1+d2*d2-l2*l2)/(2*l1*d2)))); up = math.cos(a)*u + math.sin(a)*pp
            Y = -up; Z = pp-(pp@up)*up; Z = unit(Z)*(-sign); X = np.cross(Y, Z); R = np.array([X, Y, Z]).T
            low = unit(u*d2-up*l1); b = math.acos(max(-1,min(1,float(up@low))))
            return R, rx(-sign*b)     # sign +1: joint points forward (knee), -1: backward (elbow)
        for k, side, n in (('R',1,'right'), ('L',-1,'left')):
            j, end, pole, plant, yaw, toe, v = s.leg(k, t, P, H)
            R1, R2 = limb(v, pole, *g.leg, 1); loc[n+'Leg'] = R1; loc[n+'Shin'] = R2
            lift = max(0., end[1]-g.ankle); tip = math.asin(min(.86, lift/3.3))
            want = ry(-yaw*side*D) @ rx(-tip); Wsh = H @ R1 @ R2; f1 = Wsh.T @ want
            f2 = rx(-toe*D); 
            loc[n+'Foot'] = f2 if plant <= 0 else (f1 if plant >= 1 else mix(f2, f1, plant*plant*(3-2*plant)))
            W[n+'Foot'] = end
            i = 2 if k == 'R' else 3
            if st[i] > .01 or abs(hs[i]-1) > .01: stretch(g, pos, scl, n, 'leg', st[i], hs[i])
        body = T
        sh = P + H @ (g.c['body']-g.c['hips'])
        for k, side, n in (('A',1,'right'), ('B',-1,'left')):
            v = s.vec(k, t); pole = np.array([side*.62, -.55, .62])
            a, b, e = s.seg(k, t); sw = lambda q: q[4] if len(q) > 4 else 0
            r = sw(a)+(sw(b)-sw(a))*e
            if r: pole = about(v, r*side*D) @ pole
            if k == 'B':
                w = float(s.num('g2', t))
                if abs(w) > .01 and 'sword' in g.c:
                    J = sh + T @ (g.c['leftArm']-g.c['body']); at = s.hand_at + s.sdir*float(s.g2off(t)); v2 = T.T @ (at-J)
                    v = v+(v2-v)*min(1, abs(w)); 
            R1, R2 = limb(v, pole, *g.arm, -1); loc[n+'Arm'] = R1; loc[n+'Forearm'] = R2
            J = sh + T @ (g.c[n+'Arm']-g.c['body'])
            el = J + T @ R1 @ np.array([0,-g.arm[0],0]); W[n+'Hand'] = el + T @ R1 @ R2 @ np.array([0,-g.arm[1],0])
            if k == 'A':
                s.hand_at = W['rightHand']; d = unit(s.vec('S', t)); tw = float(s.num('tw', t))*D
                ax = {'side': np.array([1.,0,0]), 'front': np.array([0,0,1.]), 'up': np.array([0,1.,0])}.get(s.twist, s.twist)
                if isinstance(ax, str): ax = np.array([1.,0,0])
                if tw: d = about(ax, tw) @ d
                s.sdir = d
                if not g.luffy:
                    Zc = -d; X = np.cross([0,1.,0], Zc); X = unit(X) if np.linalg.norm(X) > .15 else unit(np.cross(T @ np.array([0,0,1.]), Zc)); Y = np.cross(Zc, X)
                    Wf = T @ R1 @ R2; loc['sword'] = Wf.T @ np.array([X, Y, Zc]).T
            hn = s.num('hand' if k == 'A' else 'handL', t)
            if abs(hn).sum() > .1: loc[n+'Hand'] = turn(hn)
            i = 0 if k == 'A' else 1
            if g.luffy: stretch(g, pos, scl, n, 'arm', st[i], hs[i])
        # the head keeps looking at the target while the torso turns
        w = float(s.num('look', t)); f = T.T @ np.array([0,-.02,-1.]); y = math.atan2(-f[0], -f[2]); x = math.asin(max(-1,min(1,f[1])))
        y = max(-62*D, min(62*D, y))*w; x = max(-38*D, min(34*D, x))*w
        if f[2] > .35: y *= max(0, 1-(f[2]-.35)*1.6)
        loc['head'] = ry(y) @ rx(x) @ turn(s.num('hd', t))
        if not g.luffy:
            z = s.num('sc', t); scl['yeoui'] = np.array([z[1], z[1], z[0]]); pos['yeoui'] = np.array([0, 0, -z[2]])
        else:
            hk = s.num('hk', t)
            for q, n in enumerate(('right', 'left')):
                e = max(0., min(1., hk[q])); scl[n+'HakiFist'] = np.ones(3)*(1 if e > .35 else 0); scl[n+'Haki'] = np.ones(3)*(1 if e > .75 else 0)
        sq = s.num('sq', t)
        if np.abs(np.array(sq)-1).max() > .002: scl['hips'] = np.array(sq, float)
        return loc, pos, scl, W
    def g2off(s, t): return float(s.num('g2', t))*6 if abs(s.num('g2', t)) <= 1 else float(s.num('g2', t))
    def bake(s, hz=2, extra=None):
        """-> geckolib json for the clip; hz = samples per tick"""
        g = s.g; out = {}; last = {}; N = int(round(s.n*hz)); T = [i/hz for i in range(N+1)]
        for h in s.hits:
            for q in (h, h-.25):
                if q > 0 and not any(abs(x-q) < 1e-6 for x in T): T.append(q)
        T.sort()
        S = [s.at(t) for t in T]; names = {}
        for l, p, c, _ in S:
            for q, m in (('rotation', l), ('position', p), ('scale', c)):
                for b in m: names.setdefault(b, set()).add(q)
        for b in names:
            if b not in g.bones: continue
            e = {}
            for q in names[b]:
                V = []; prev = None
                for l, p, c, _ in S:
                    if q == 'rotation':
                        M = l.get(b, np.eye(3)); r = euler(M, prev); prev = r; r = r/D; V.append([-r[0], -r[1]*g.flip, r[2]*g.flip])
                    elif q == 'position': v = p.get(b, np.zeros(3)); V.append([-v[0]*g.flip, v[1], v[2]])
                    else: V.append(list(c.get(b, np.ones(3))))
                e[q] = keys(T, np.array(V), {'rotation': .22, 'position': .03, 'scale': .006}[q])
            out[b] = e
        return {'loop': False, 'animation_length': round(s.n/20, 4), 'bones': out}

def mix(a, b, k):
    M = a.T @ b; w = math.acos(max(-1,min(1,(np.trace(M)-1)/2)))
    if w < 1e-4: return a
    ax = np.array([M[2,1]-M[1,2], M[0,2]-M[2,0], M[1,0]-M[0,1]])
    return a @ about(ax, w*k) if np.linalg.norm(ax) > 1e-6 else b

def keys(T, V, tol):
    keep = {0, len(T)-1}; stack = [(0, len(T)-1)]
    while stack:
        a, b = stack.pop()
        if b-a < 2: continue
        k = ((np.array(T[a+1:b])-T[a])/(T[b]-T[a]))[:, None]; e = np.abs(V[a+1:b]-(V[a]+(V[b]-V[a])*k)).max(1); i = int(e.argmax())
        if e[i] > tol: m = a+1+i; keep.add(m); stack += [(a, m), (m, b)]
    idx = sorted(keep)
    if len(idx) == 2 and np.abs(V[0]-V[-1]).max() < tol: return [round(float(x), 3) for x in V[0]]
    return {('%.4f' % (T[i]/20)).rstrip('0').rstrip('.') or '0': [round(float(x), 3) for x in V[i]] for i in idx}

def stretch(g, pos, scl, n, kind, d, big):
    """rubber: the skin gets thinner while it gets longer, the volume stays about the same"""
    d = float(d); a, b = d*.45, d*.55
    if kind == 'arm': up, lo, u, l, h, base = n+'UpperSkin', n+'LowerSkin', n+'Forearm', n+'Hand', n+'Hand', 5.0
    else: up, lo, u, l, h, base = n+'ThighSkin', n+'ShinSkin', n+'Shin', n+'Foot', n+'Foot', 6.7
    if up not in g.bones: return
    pos[u] = np.array([0, -a, 0]); pos[l] = np.array([0, -b, 0])
    thick = lambda k: max(.5, min(1.4, (1/k)**.42))*(1+(big-1)*.34)
    ka, kb = (base+a)/base, (base+b)/base
    scl[up] = np.array([thick(ka), max(.35, ka), thick(ka)]); scl[lo] = np.array([thick(kb)*(1+(big-1)*.16), max(.35, kb), thick(kb)*(1+(big-1)*.16)])
    scl[h] = np.ones(3)*big
