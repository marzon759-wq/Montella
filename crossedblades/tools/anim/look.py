"""Small software renderer: contact sheets of a clip without any effect."""
import json, math, sys, numpy as np
from PIL import Image, ImageDraw
from rig import *
def val(v, t):
    if not isinstance(v, dict): return np.array(v, float)
    q = sorted((float(k), x) for k, x in v.items()); T = [a for a, _ in q]; get = lambda x: np.array(x.get('post', x.get('vector')) if isinstance(x, dict) else x, float)
    if t <= T[0]: return get(q[0][1])
    if t >= T[-1]: return get(q[-1][1])
    i = int(np.searchsorted(T, t, 'right'))-1; k = (t-T[i])/(T[i+1]-T[i]); return get(q[i][1])*(1-k)+get(q[i+1][1])*k
class Mesh:
    def __init__(s, geo, tex):
        g = json.load(open(geo))['minecraft:geometry'][0]; s.b = g['bones']; im = Image.open(tex).convert('RGBA'); W = g['description']['texture_width']; k = im.width/W; A = np.asarray(im)
        s.q = []; s.par = {b['name']: b.get('parent') for b in s.b}; s.piv = {b['name']: np.array([-b['pivot'][0], b['pivot'][1], b['pivot'][2]]) for b in s.b}
        for b in s.b:
            for c in b.get('cubes', []):
                o, z = c['origin'], c['size']; inf = c.get('inflate', 0); lo = np.array([-(o[0]+z[0]), o[1], o[2]])-inf; hi = lo+np.array(z)+2*inf
                P = lambda x, y, w: np.array([(lo, hi)[x][0], (lo, hi)[y][1], (lo, hi)[w][2]])
                F = {'north': (P(0,0,0),P(0,1,0),P(1,1,0),P(1,0,0)), 'south': (P(0,0,1),P(1,0,1),P(1,1,1),P(0,1,1)), 'west': (P(1,0,0),P(1,1,0),P(1,1,1),P(1,0,1)),
                     'east': (P(0,0,0),P(0,0,1),P(0,1,1),P(0,1,0)), 'up': (P(0,1,0),P(0,1,1),P(1,1,1),P(1,1,0)), 'down': (P(0,0,0),P(1,0,0),P(1,0,1),P(0,0,1))}
                R = None
                if 'rotation' in c:
                    r = c['rotation']; pv = c.get('pivot', [0,0,0]); pv = np.array([-pv[0], pv[1], pv[2]]); R = rz(r[2]*D) @ ry(-r[1]*D) @ rx(-r[0]*D)
                uv = c.get('uv')
                for f, pts in F.items():
                    col = (150,150,150)
                    if isinstance(uv, dict):
                        if f not in uv: continue
                        u, v = uv[f]['uv']; w, h = uv[f].get('uv_size', [1,1]); u0, u1 = sorted((u, u+w)); v0, v1 = sorted((v, v+h)); a = A[int(v0*k):max(int(v0*k)+1, int(v1*k)), int(u0*k):max(int(u0*k)+1, int(u1*k))].reshape(-1, 4)
                        a = a[a[:,3] > 60]
                        if len(a) == 0: continue
                        col = tuple(a[:,:3].mean(0))
                    pts = np.array(pts)
                    if R is not None: pts = (pts-pv) @ R.T + pv
                    s.q.append((b['name'], pts, col))
        s.B = [q[0] for q in s.q]; s.P = np.array([q[1] for q in s.q]); s.C = np.array([q[2] for q in s.q], float)
    def pose(s, clip, t):
        G = {}
        for b in s.b:
            n = b['name']; k = clip['bones'].get(n, {}); r = val(k['rotation'], t) if 'rotation' in k else np.zeros(3); p = val(k['position'], t) if 'position' in k else np.zeros(3); c = val(k['scale'], t) if 'scale' in k else np.ones(3)
            M = rz(r[2]*D) @ ry(-r[1]*D) @ rx(-r[0]*D) @ np.diag(c); pv = s.piv[n]; d = pv+np.array([-p[0], p[1], p[2]])-M @ pv
            A, B = G[s.par[n]] if s.par[n] in G else (np.eye(3), np.zeros(3)); G[n] = (A @ M, A @ d+B)
        return G
    def draw(s, clip, t, yaw=60, w=230, h=250, scale=4.2, root=(0,0,0), dummy=None, cam=(0,16), G=None):
        G = G or s.pose(clip, t); names = {n: i for i, n in enumerate(G)}; idx = np.array([names[b] for b in s.B]); Rm = np.array([G[n][0] for n in G]); Tm = np.array([G[n][1] for n in G])
        P = np.einsum('nij,nkj->nki', Rm[idx], s.P)+Tm[idx][:, None, :]+np.array(root)
        C = s.C
        if dummy is not None: 
            q, c = box(dummy); P = np.concatenate([P, q]); C = np.concatenate([C, c])
        V = rx(12*D) @ ry(yaw*D); P2 = P @ V.T; n = np.cross(P2[:,2]-P2[:,0], P2[:,3]-P2[:,1]); ln = np.linalg.norm(n, axis=1)+1e-9
        light = .62+.38*np.abs((n/ln[:,None]) @ unit(np.array([.35,.8,.5]))); z = P2[:,:,2].mean(1); o = np.argsort(z)
        im = Image.new('RGB', (w, h), (232,234,238)); d = ImageDraw.Draw(im)
        gr = np.array([[-40,0,-60],[-40,0,40],[40,0,40],[40,0,-60]]) @ V.T; m = lambda q: [(w/2+(a[0]-cam[0])*scale, h*.56-(a[1]-cam[1])*scale) for a in q]
        d.polygon(m(gr), fill=(205,208,200))
        for x in range(-40, 41, 16): d.line(m(np.array([[x,0,-60],[x,0,40]]) @ V.T), fill=(180,184,176))
        for x in range(-48, 41, 16): d.line(m(np.array([[-40,0,x],[40,0,x]]) @ V.T), fill=(180,184,176))
        col = np.clip(C*light[:,None], 0, 255).astype(int)
        for i in o: d.polygon(m(P2[i]), fill=tuple(col[i]))
        return im
def box(at):
    """stand-in for the victim: (r,u,f, tilt)"""
    out = []
    M = rx((at[3] if len(at) > 3 else 0)*D); o = np.array([at[0], at[1], -at[2]])
    for (x, y, z, w, h, q) in ((0,6,0,4,6,2.2),(0,18,0,4,6,2.2),(0,28,0,4,4,4)):
        lo, hi = np.array([x-w,y-h,z-q]), np.array([x+w,y+h,z+q]); P = lambda a, b, c: np.array([(lo,hi)[a][0],(lo,hi)[b][1],(lo,hi)[c][2]])
        for f in ((P(0,0,0),P(0,1,0),P(1,1,0),P(1,0,0)),(P(0,0,1),P(1,0,1),P(1,1,1),P(0,1,1)),(P(1,0,0),P(1,1,0),P(1,1,1),P(1,0,1)),(P(0,0,0),P(0,0,1),P(0,1,1),P(0,1,0)),(P(0,1,0),P(0,1,1),P(1,1,1),P(1,1,0))):
            out.append((np.array(f)-[0,16,0]) @ M.T+[0,16,0]+o)
    return np.array(out), np.tile([120.,150,120], (len(out), 1))
def sheet(rows, path, cols):
    w, h = rows[0][1][0].size; im = Image.new('RGB', (cols*w, len(rows)*(h+14)), 'white'); d = ImageDraw.Draw(im)
    for i, (name, fr, lab) in enumerate(rows):
        for j, f in enumerate(fr): im.paste(f, (j*w, i*(h+14)+14)); d.text((j*w+3, i*(h+14)+1), (name+' ' if j == 0 else '')+lab[j], fill='black')
    im.save(path)
