// The five boss characters. Each: { group, body(b, time, dt) } with the origin on the floor, facing +z (outward).
import * as THREE from 'three';
import { ORBIT_R, TAU, clamp, damp, lerp, wrapAngle } from './config.js';
import { toyMaterial, paint, merge, lump, ball, lathe, taperTube, noise } from './kit.js';

const at = (g, x = 0, y = 0, z = 0, rx = 0, ry = 0, rz = 0) => {
  if (rz) g.rotateZ(rz); if (rx) g.rotateX(rx); if (ry) g.rotateY(ry);
  return g.translate(x, y, z);
};
const sat = (v) => clamp(v, 0, 1);
const smooth = (a, b, v) => { const t = sat((v - a) / (b - a)); return t * t * (3 - 2 * t); };
const c1 = new THREE.Color(), c2 = new THREE.Color();
// Free vertex painting: fn(x, y, z, u, v, color)
function tint(g, fn) {
  const p = g.attributes.position, uv = g.attributes.uv, out = new Float32Array(p.count * 3);
  for (let i = 0; i < p.count; i++) { fn(p.getX(i), p.getY(i), p.getZ(i), uv ? uv.getX(i) : 0, uv ? uv.getY(i) : 0, c1); c1.toArray(out, i * 3); }
  g.setAttribute('color', new THREE.BufferAttribute(out, 3));
  return g;
}
const C = (h) => new THREE.Color(h);
const both = (f) => [f(-1), f(1)];

// ---- materials shared by all bosses ----
export function bossMaterials() {
  const skin = toyMaterial({ rim: 0.5, roughness: 0.62 });
  const gloss = toyMaterial({ rim: 0.55, roughness: 0.22 });
  const gold = toyMaterial({ rim: 0.7, rimColor: '#fff0b0', roughness: 0.28, metalness: 0.35, emissive: '#5a3200', emissiveIntensity: 0.5 });
  const eye = toyMaterial({ rim: 0.2, roughness: 0.12 });
  const wing = new THREE.MeshStandardMaterial({ vertexColors: true, transparent: true, opacity: 0.62, roughness: 0.15, side: THREE.DoubleSide, depthWrite: false, emissive: '#9fd8ff', emissiveIntensity: 0.18 });
  const glow = new THREE.MeshBasicMaterial({ vertexColors: true });
  return { skin, gloss, gold, eye, wing, glow };
}

function mesh(geo, mat, parent, cast = true) {
  const m = new THREE.Mesh(geo, mat);
  m.castShadow = cast; m.receiveShadow = cast;
  parent.add(m);
  return m;
}

// ---- face: two glossy eyes that look around, lids with brows, spirals while dazed ----
let spiralTex = null;
function spiral() {
  if (spiralTex) return spiralTex;
  const c = document.createElement('canvas'); c.width = c.height = 128;
  const g = c.getContext('2d'); g.fillStyle = '#fffdf2'; g.fillRect(0, 0, 128, 128);
  g.translate(64, 64); g.lineWidth = 9; g.lineCap = 'round'; g.strokeStyle = '#4a3270'; g.beginPath();
  for (let i = 0; i < 120; i++) { const a = i * 0.145, r = 3 + i * 0.44; g.lineTo(Math.cos(a) * r, Math.sin(a) * r); }
  g.stroke();
  spiralTex = new THREE.CanvasTexture(c); spiralTex.colorSpace = THREE.SRGBColorSpace;
  return spiralTex;
}
function eyeGeo(r, iris, glowing) {
  const white = tint(ball(r, 1, 1, 1, 22), (x, y, z, u, v, c) => { c.set('#fffaf0'); c.multiplyScalar(0.72 + 0.28 * smooth(-0.9, 0.5, z / r - Math.max(0, y / r) * 0.5)); });
  const a = C(iris), d = C(iris).multiplyScalar(0.35);
  const ir = tint(ball(r * 0.66, 1, 1, 0.42, 20), (x, y, z, u, v, c) => { const q = Math.hypot(x, y) / (r * 0.66); c.copy(d).lerp(a, smooth(0.35, 0.8, q)).lerp(d, smooth(0.86, 1, q)); if (y < 0) c.lerp(c2.set('#ffffff'), 0.22 * -y / r); if (glowing) c.multiplyScalar(1.25); });
  const pu = paint(ball(r * 0.36, 1, 1, 0.3, 14), '#1a1024');
  const s1 = paint(ball(r * 0.15, 1, 1, 0.4, 8), '#ffffff'), s2 = paint(ball(r * 0.08, 1, 1, 0.4, 6), '#ffffff');
  return merge([white, at(ir, 0, 0, r * 0.72), at(pu, 0, 0, r * 0.93), at(s1, r * 0.22, r * 0.26, r * 1.03), at(s2, -r * 0.18, -r * 0.2, r * 1.04)]);
}
function face(M, parent, { r, gap, y, z, iris, lid, brow, tilt = 0.3, glowing = false }) {
  const g = new THREE.Group(); g.position.set(0, y, z); parent.add(g);
  const geo = eyeGeo(r, iris, glowing), eyes = both((s) => { const m = mesh(geo, M.eye, g, false); m.position.x = s * gap; return m; });
  const lids = mesh(merge(both((s) => at(paint(new THREE.SphereGeometry(r * 1.09, 20, 9, 0, TAU, 0, Math.PI / 2), lid, lid), s * gap, 0, 0, 0, 0, s * tilt))), M.lid || M.skin, g, false);
  lids.material = lidMaterial(M);
  const brows = mesh(merge(both((s) => paint(taperTube([[s * (gap - r * 0.95), r * 0.92, r * 0.92], [s * gap, r * 1.28, r * 0.95], [s * (gap + r * 1.05), r * 1.42, r * 0.5]], (t) => r * 0.23 * (0.55 + Math.sin(Math.PI * t) * 0.6), 12, 8), brow, brow))), M.skin, g, false);
  const swirl = new THREE.CircleGeometry(r * 0.86, 24), sm = new THREE.MeshBasicMaterial({ map: spiral() });
  const swirls = both((s) => { const m = mesh(swirl, sm, g, false); m.position.set(s * gap, 0, r * 1.06); return m; });
  let open = 1, lx = 0, ly = 0, blink = 2, drop = 0;
  return {
    group: g,
    update(b, dt, lookX, lookY = 0) {
      const dazed = b.state === 'weak', mad = b.state === 'tele' || b.state === 'act';
      blink -= dt; if (blink < -0.12) blink = 1.5 + Math.random() * 3;
      const want = b.state === 'hurt' || b.state === 'down' ? 0 : dazed ? 0.95 : blink < 0 ? 0 : mad ? 0.62 : 0.85;
      open = damp(open, want, 18, dt); lids.rotation.x = lerp(0.95, -0.85, open);
      drop = damp(drop, mad ? 1 : 0, 9, dt); brows.position.y = -r * 0.38 * drop + (dazed ? r * 0.25 : 0);
      lx = damp(lx, clamp(lookX, -0.55, 0.55), 9, dt); ly = damp(ly, clamp(lookY, -0.4, 0.4), 9, dt);
      for (const e of eyes) { e.rotation.y = lx; e.rotation.x = -ly; e.visible = true; }
      for (let i = 0; i < 2; i++) { swirls[i].visible = dazed; swirls[i].rotation.z += dt * (i ? 7 : -7); }
    },
  };
}
const lidMats = new WeakMap();
function lidMaterial(M) { let m = lidMats.get(M); if (!m) { m = toyMaterial({ rim: 0.3, side: THREE.DoubleSide }); lidMats.set(M, m); } return m; }

function crown(r, h, jewel) {
  const list = [];
  const band = lathe([[r * 0.96, 0], [r * 1.06, h * 0.06], [r * 1.02, h * 0.16], [r, h * 0.36], [r * 0.93, h * 0.34], [r * 0.9, 0.0]], 40, 20);
  list.push(paint(band, '#d98a12', '#ffd84d'));
  for (let i = 0; i < 6; i++) {
    const a = (i / 6) * TAU, x = Math.sin(a), z = Math.cos(a);
    list.push(paint(taperTube([[x * r * 0.98, h * 0.2, z * r * 0.98], [x * r * 1.05, h * 0.6, z * r * 1.05], [x * r * 1.13, h, z * r * 1.13]], (t) => r * 0.26 * (1 - t * 0.78), 8, 8), '#f0a51c', '#ffe680'));
    list.push(at(paint(ball(r * 0.13, 1, 1, 1, 10), '#ffcf3a', '#fff3b0'), x * r * 1.14, h * 1.04, z * r * 1.14));
    const j = a + TAU / 12;
    list.push(at(paint(ball(r * 0.12, 1, 1.25, 0.7, 10), jewel, '#ffd0e0'), Math.sin(j) * r * 1.04, h * 0.2, Math.cos(j) * r * 1.04, 0, j));
  }
  return merge(list);
}
const cushion = (r, h, col) => paint(ball(r * 0.93, 1, h / r * 0.75, 1, 18), col, '#ff7f9e').translate(0, h * 0.25, 0);

// Many small tufts over a surface. place(i) -> [x, y, z, nx, ny, nz] ; they hang down.
function tufts(n, place, size, colA, colB, hang = 0.9) {
  const one = new THREE.ConeGeometry(0.5, 1, 6, 3); one.translate(0, 0.42, 0);
  { const p = one.attributes.position; for (let i = 0; i < p.count; i++) { const y = p.getY(i) + 0.08, k = 1 + 0.5 * Math.sin(Math.min(1, y) * Math.PI); p.setX(i, p.getX(i) * k); p.setZ(i, p.getZ(i) * k + y * y * 0.35); } one.computeVertexNormals(); }
  const vc = one.attributes.position.count, pos = new Float32Array(n * vc * 3), nor = new Float32Array(n * vc * 3), col = new Float32Array(n * vc * 3), idx = [];
  const m = new THREE.Matrix4(), q = new THREE.Quaternion(), up = new THREE.Vector3(0, 1, 0), d = new THREE.Vector3(), v = new THREE.Vector3(), N = new THREE.Vector3(), A = C(colA), B = C(colB);
  for (let i = 0; i < n; i++) {
    const [x, y, z, nx, ny, nz] = place(i, n), s = size * (0.75 + 0.5 * ((i * 0.618) % 1));
    N.set(nx, ny, nz).normalize(); d.copy(N).add(v.set(0, -hang, 0)).normalize(); q.setFromUnitVectors(up, d);
    m.compose(v.set(x - N.x * s * 0.12, y - N.y * s * 0.12, z - N.z * s * 0.12), q, new THREE.Vector3(s, s * 1.35, s * 0.8));
    const shade = 0.9 + 0.16 * ((i * 0.37) % 1);
    for (let k = 0; k < vc; k++) {
      const o = (i * vc + k) * 3, h = one.attributes.position.getY(k) + 0.08;
      v.fromBufferAttribute(one.attributes.position, k).applyMatrix4(m).toArray(pos, o);
      v.fromBufferAttribute(one.attributes.normal, k).transformDirection(m).addScaledVector(N, 1.5).normalize().toArray(nor, o);   // soft: mostly the body's normal
      c1.copy(A).lerp(B, sat(h)).multiplyScalar(shade).toArray(col, o);
    }
    for (let k = 0; k < one.index.count; k++) idx.push(one.index.getX(k) + i * vc);
  }
  const g = new THREE.BufferGeometry();
  g.setAttribute('position', new THREE.BufferAttribute(pos, 3)); g.setAttribute('normal', new THREE.BufferAttribute(nor, 3)); g.setAttribute('color', new THREE.BufferAttribute(col, 3)); g.setIndex(idx);
  return g;
}
// Points spread evenly over an ellipsoid
const onEllipsoid = (cx, cy, cz, rx, ry, rz, keep = () => true) => {
  const pts = [];
  return (i, n) => {
    if (!pts.length) for (let k = 0; pts.length < n && k < n * 8; k++) { const m = n * 1.6, y = 1 - (2 * ((k % m) + 0.5)) / m, r = Math.sqrt(1 - y * y), a = k * 2.39996; const x = Math.cos(a) * r, z = Math.sin(a) * r; if (keep(x, y, z)) pts.push([cx + x * rx, cy + y * ry, cz + z * rz, x / rx, y / ry, z / rz]); }
    return pts[i % pts.length];
  };
};

const spring = () => { let v = 0, x = 0; return { kick(a) { v += a; }, step(to, dt) { v += ((to - x) * 160 - v * 11) * dt; x += v * dt; return x; } }; };

// ================= 1. Salyangoz Kral =================
function snail(M) {
  const group = new THREE.Group(), body = new THREE.Group(), shell = new THREE.Group(), head = new THREE.Group(), crownG = new THREE.Group();
  group.add(body, shell, crownG); body.add(head);
  // body: a long foot with a frilled edge, rising into a neck
  const foot = taperTube([[0, 0.2, -1.45], [0, 0.27, -0.8], [0, 0.32, 0], [0, 0.4, 0.6], [0, 0.8, 1.0], [0, 1.3, 1.12]], (t) => 0.1 + 0.46 * Math.sin(Math.min(1, t * 1.35 + 0.1) * Math.PI * 0.5) * (t > 0.62 ? 1 - (t - 0.62) * 0.95 : 1), 40, 18);
  { const p = foot.attributes.position; for (let i = 0; i < p.count; i++) { const y = p.getY(i), z = p.getZ(i); if (y < 0.18 && z < 0.95) { p.setX(i, p.getX(i) * (1.2 + 0.1 * Math.sin(z * 13))); p.setY(i, Math.max(0.02, y * 0.5 + 0.02)); } } foot.computeVertexNormals(); }
  const g1 = C('#f3dcae'), g2 = C('#8fc46a'), g3 = C('#c78a5a');
  tint(foot, (x, y, z, u, v, c) => { c.copy(g1).lerp(g2, smooth(0.12, 0.65, y + Math.max(0, z - 0.7) * -0.9 + Math.abs(x) * 0.15)).lerp(g3, 0.22 * smooth(0.25, 0.75, noise(x * 7, y * 7, z * 7))); c.multiplyScalar(0.72 + 0.28 * smooth(0, 0.35, y)); });
  const spots = []; for (let i = 0; i < 12; i++) { const s = i % 2 ? 1 : -1, z = -1.1 + (i >> 1) * 0.28; spots.push(at(paint(ball(0.07 + (i % 3) * 0.02, 1, 0.8, 1, 8), '#6aa552', '#7fb95f'), s * (0.3 + 0.13 * Math.sin((z + 1.4) * 1.4)), 0.4 + (i % 3) * 0.05, z)); }
  // royal collar: ermine ring and a red cape falling over the back of the neck
  const ermine = paint(new THREE.TorusGeometry(0.44, 0.15, 12, 30), '#e8dfd2', '#ffffff'); lump(ermine, 0.05, 9); ermine.rotateX(Math.PI / 2 - 0.5);
  const dots = []; for (let i = 0; i < 9; i++) { const a = (i / 9) * TAU; dots.push(at(paint(ball(0.035, 1, 1.5, 1, 6), '#2b2030'), Math.sin(a) * 0.52, Math.cos(a) * -0.24 + 0.08, Math.cos(a) * 0.46 + 0.0)); }
  mesh(merge([foot, ...spots, at(ermine, 0, 0.98, 1.06), ...dots.map((d) => d.translate(0, 0.9, 1.06))]), M.gloss, body);

  // head with cheeks, moustache, mouth, eye stalks
  head.position.set(0, 1.3, 1.14);
  const skull = tint(lump(ball(0.5, 1.05, 0.92, 1, 26), 0.03, 3), (x, y, z, u, v, c) => { c.copy(g1).lerp(g2, smooth(-0.15, 0.4, y - z * 0.25)); c.multiplyScalar(0.8 + 0.2 * smooth(-0.45, 0.1, y)); });
  const parts = [skull];
  for (const s of [-1, 1]) {
    parts.push(at(paint(ball(0.14, 1, 0.75, 0.6, 12), '#ff9b86', '#ffb09a'), s * 0.32, -0.08, 0.36));
    parts.push(paint(taperTube([[s * 0.04, -0.06, 0.52], [s * 0.2, -0.14, 0.56], [s * 0.38, -0.08, 0.5], [s * 0.5, 0.08, 0.42]], (t) => 0.095 * (1 - t * 0.75), 14, 9), '#6b3f2a', '#8a5636'));
    parts.push(paint(taperTube([[s * 0.2, 0.3, 0.1], [s * 0.25, 0.55, 0.14], [s * 0.29, 0.78, 0.2]], (t) => 0.115 - t * 0.02, 12, 10), '#8fc46a', '#a9d684'));
  }
  parts.push(at(paint(ball(0.15, 1.2, 0.5, 0.4, 12), '#5a2230', '#8a3040'), 0, -0.24, 0.42), at(paint(ball(0.1, 1, 0.8, 0.9, 12), '#e08a6a', '#ffb492'), 0, 0.02, 0.52));
  mesh(merge(parts), M.gloss, head);
  const eyes = face(M, head, { r: 0.24, gap: 0.29, y: 0.92, z: 0.22, iris: '#4f8fd8', lid: '#86bb62', brow: '#6b3f2a' });

  // shell: a fat spiral tube, mirrored inner whorls, golden studs, stripes that follow the growth
  shell.position.set(0, 1.28, -0.28);
  const TURN = 2.6, whorl = (side, from, seg) => {
    const pts = []; for (let i = 0; i <= 40; i++) { const t = from + (i / 40) * (1 - from), a = -0.9 + t * TURN * TAU, R = 0.76 * (1 - t) ** 0.95; pts.push([side * 0.2 * smooth(0.1, 0.8, t), Math.sin(a) * -R, Math.cos(a) * R]); }
    const g = taperTube(pts, (u) => { const t = from + u * (1 - from); return 0.52 * (1 - t) ** 0.8 + 0.035; }, seg, 18);
    const p = g.attributes.position, k1 = C('#c4553a'), k2 = C('#ffb457'), k3 = C('#fff0c4'), k4 = C('#7a2c3c');
    if (!side) for (let i = 0; i < p.count; i++) p.setX(i, p.getX(i) * 1.12);
    return tint(g, (x, y, z, u, v, c) => { const t = from + u * (1 - from), R = Math.hypot(y, z), edge = 0.5 + 0.5 * Math.sin(t * 95 + Math.sin(v * TAU) * 0.8); c.copy(k1).lerp(k2, smooth(0.15, 0.85, edge)).lerp(k3, 0.75 * smooth(0.25, 0.42, Math.abs(x)) * (1 - t)); c.lerp(k4, 0.5 * smooth(0.55, 1, t)); c.multiplyScalar(0.78 + 0.22 * smooth(0.2, 1.1, R)); });
  };
  const sh = [whorl(0, 0, 92), whorl(-1, 0.36, 56), whorl(1, 0.36, 56), paint(ball(0.55, 0.9, 1, 1, 14), '#8a3a34')];
  mesh(merge(sh), M.gloss, shell);
  const studs = []; for (let i = 0; i < 11; i++) { const a = -0.3 + i * 0.5, t = (a + 0.9) / (TURN * TAU), R = 0.76 * (1 - t) ** 0.95 + 0.52 * (1 - t) ** 0.8 - 0.02; studs.push(at(paint(lathe([[0.001, 0.17], [0.05, 0.13], [0.09, 0.04], [0.12, 0.0], [0.1, -0.04]], 12, 10), '#e09a1c', '#ffe27a'), 0, Math.sin(a) * -R, Math.cos(a) * R, Math.PI / 2 + a)); }
  mesh(merge(studs), M.gold, shell);

  crownG.position.set(0, 2.4, -0.2);
  mesh(crown(0.4, 0.42, '#e8315f'), M.gold, crownG); mesh(cushion(0.4, 0.42, '#b3123c'), M.skin, crownG);

  let tuck = 0, roll = 0, cy = 0; const sq = spring();
  return {
    group,
    update(b, time, dt, look) {
      const rolling = b.kind === 'yuvarlan' && b.state === 'act', hop = b.kind === 'sok' && b.state === 'act', tele = b.state === 'tele', u = tele ? b.t / b.dur : 0;
      const wantTuck = rolling || hop ? 1 : tele ? smooth(0.05, 0.55, u) : b.state === 'intro' && b.y > 0.3 ? 1 : 0;
      tuck = damp(tuck, wantTuck, 14, dt);
      const k = 1 - tuck;
      body.scale.set(0.25 + 0.75 * k, 0.12 + 0.88 * k, 0.12 + 0.88 * k); body.visible = tuck < 0.96; body.position.z = -0.25 * tuck;
      shell.position.y = lerp(1.28, 1.2, tuck);
      if (rolling) roll += Math.abs(b.vt) * ORBIT_R / 1.2 * dt; else roll = damp(roll, Math.round(roll / TAU) * TAU, 8, dt);
      const shake = tele ? Math.sin(time * 55) * 0.05 * u : 0;
      shell.rotation.x = roll + (tele && b.kind === 'yuvarlan' ? -0.5 * u : 0) + Math.sin(time * 1.7) * 0.03;
      const s = sq.step(tele && b.kind === 'sok' ? -0.24 * u : hop && b.y > 0.2 ? 0.14 : 0, dt);
      if (hop && b.y === 0 && cy > 0.05) sq.kick(-6); cy = b.y;
      group.scale.set(1 - s * 0.5, 1 + s, 1 - s * 0.5); shell.position.x = shake;
      const daze = b.state === 'weak' ? 1 : 0;
      head.rotation.z = Math.sin(time * 5) * 0.28 * daze; head.rotation.x = daze ? 0.25 : Math.sin(time * 2.2) * 0.05 + (b.state === 'hurt' ? -0.4 : 0);
      head.position.y = 1.3 + Math.sin(time * 2.4) * 0.03 - daze * 0.14;
      body.rotation.z = Math.sin(time * 5 + 1) * 0.06 * daze; shell.rotation.z = Math.sin(time * 5) * 0.09 * daze;
      crownG.position.y = 2.48 + tuck * 0.02 + Math.abs(Math.sin(roll)) * 0.12 * (rolling ? 1 : 0); crownG.rotation.z = daze * 0.35 + Math.sin(time * (rolling ? 13 : 2)) * 0.07;
      eyes.update(b, dt, look);
      return rolling || hop || tuck > 0.5 ? 1.35 : 0.95;       // yaw toward the walking direction
    },
  };
}

// ================= 2. Kraliçe Arı =================
function bee(M) {
  const group = new THREE.Group(), all = new THREE.Group(), head = new THREE.Group(), abdomen = new THREE.Group();
  group.add(all); all.position.y = 1.25; all.add(head, abdomen);
  const Y = C('#ffc21f'), Y2 = C('#ffe27a'), K = C('#4a2a1e'), K2 = C('#2b1826');
  // abdomen: lathe hanging down and back, striped, each stripe slightly bulging
  const ab = lathe([[0.02, -1.15], [0.2, -0.98], [0.46, -0.66], [0.63, -0.25], [0.62, 0.15], [0.42, 0.48], [0.2, 0.6]], 34, 60);
  { const p = ab.attributes.position; for (let i = 0; i < p.count; i++) { const k = 1 + 0.035 * Math.cos(p.getY(i) * 17); p.setX(i, p.getX(i) * k); p.setZ(i, p.getZ(i) * k); } ab.computeVertexNormals(); }
  tint(ab, (x, y, z, u, v, c) => { const s = Math.sin(y * 8.5 + 1.2); c.copy(Y).lerp(Y2, smooth(0, 0.6, z)).lerp(K, smooth(-0.12, 0.12, s)); c.multiplyScalar(0.8 + 0.2 * smooth(-0.5, 0.3, z)); });
  mesh(ab, M.gloss, abdomen);
  mesh(paint(lathe([[0.001, -1.62], [0.035, -1.45], [0.075, -1.2], [0.11, -1.02], [0.02, -0.95]], 14, 16), '#ffe9a0', '#d08a18'), M.gold, abdomen);
  const fluffA = tufts(120, onEllipsoid(0, 0, 0, 0.5, 0.42, 0.46), 0.2, '#e89a1a', '#ffe7a0', 0.4);
  // thorax with a honeycomb-gold gown collar
  const th = tint(lump(ball(0.5, 1, 0.86, 0.94, 24), 0.05, 5), (x, y, z, u, v, c) => c.copy(Y).lerp(Y2, smooth(-0.1, 0.4, y)).multiplyScalar(0.85));
  const limbs = [th, fluffA];
  for (const s of [-1, 1]) {
    limbs.push(paint(taperTube([[s * 0.4, 0.02, 0.22], [s * 0.72, -0.08, 0.42], [s * 0.66, -0.34, 0.62]], (t) => 0.075 - t * 0.02, 14, 8), '#4a2a1e', '#6a4030'), at(paint(ball(0.1, 1, 1, 1, 12), '#ffffff', '#fff3dc'), s * 0.65, -0.38, 0.64));
    limbs.push(paint(taperTube([[s * 0.3, -0.28, 0.2], [s * 0.52, -0.62, 0.3], [s * 0.42, -0.95, 0.24]], (t) => 0.075 - t * 0.035, 14, 8), '#2b1826', '#5a3426'));
    limbs.push(paint(taperTube([[s * 0.3, -0.24, -0.1], [s * 0.62, -0.55, -0.1], [s * 0.6, -0.9, -0.2]], (t) => 0.07 - t * 0.035, 14, 8), '#2b1826', '#5a3426'));
  }
  mesh(merge(limbs), M.skin, all);
  // head
  head.position.set(0, 0.72, 0.18);
  const hd = [tint(lump(ball(0.56, 1.08, 0.95, 0.94, 28), 0.02, 3), (x, y, z, u, v, c) => { c.copy(Y).lerp(Y2, smooth(0.1, 0.5, z)).lerp(K, smooth(0.34, 0.5, y) * 0.85); c.multiplyScalar(0.8 + 0.2 * smooth(-0.5, 0, y)); })];
  for (const s of [-1, 1]) {
    hd.push(paint(taperTube([[s * 0.2, 0.42, 0.1], [s * 0.36, 0.78, 0.16], [s * 0.62, 0.92, 0.3], [s * 0.72, 0.8, 0.4]], () => 0.035, 18, 7), '#2b1826'), at(paint(ball(0.09, 1, 1, 1, 12), '#ff7f50', '#ffd35a'), s * 0.72, 0.78, 0.41));
    hd.push(at(paint(ball(0.11, 1.1, 0.7, 0.5, 12), '#ff7f8f', '#ff9ca6'), s * 0.4, -0.17, 0.38));
    for (let i = 0; i < 3; i++) hd.push(paint(taperTube([[s * (0.36 + i * 0.05), 0.18 - i * 0.05, 0.5 - i * 0.03], [s * (0.47 + i * 0.06), 0.25 - i * 0.04, 0.55 - i * 0.03], [s * (0.53 + i * 0.06), 0.35 - i * 0.05, 0.55 - i * 0.03]], (t) => 0.024 * (1.2 - t), 6, 5), '#2b1826'));
  }
  hd.push(at(paint(ball(0.12, 1.3, 0.62, 0.5, 14), '#a11a3a', '#e84a62'), 0, -0.27, 0.45), at(paint(ball(0.05, 1.3, 0.4, 0.5, 8), '#ffc0c8'), 0.02, -0.24, 0.51));
  mesh(merge(hd), M.skin, head);
  const eyes = face(M, head, { r: 0.215, gap: 0.235, y: 0.03, z: 0.37, iris: '#a044c8', lid: '#c86ab8', brow: '#2b1826' });
  const cr = new THREE.Group(); cr.position.set(0, 0.46, -0.02); cr.rotation.x = -0.12; head.add(cr);
  mesh(crown(0.3, 0.42, '#38b6ff'), M.gold, cr); mesh(cushion(0.3, 0.42, '#7a2ca0'), M.skin, cr, false);
  // royal ruff behind the head
  const ruff = []; for (let i = 0; i < 13; i++) { const a = -1.75 + (i / 12) * 3.5; ruff.push(at(paint(ball(0.17, 0.75, 1.4, 0.32, 12), '#ffd9ec', '#ffffff'), Math.sin(a) * 0.62, 0.42 + Math.cos(a) * 0.4, -0.14, -0.2, 0, -a)); }
  mesh(merge(ruff), M.skin, all);
  // wings: veined blades, front and back pair in one mesh a side
  const wings = both((s) => {
    const g = new THREE.Group(); g.position.set(s * 0.26, 0.2, -0.32); all.add(g);
    const blade = (len, wide, rot, col) => {
      const geo = new THREE.PlaneGeometry(1, 1, 16, 8), p = geo.attributes.position;
      for (let i = 0; i < p.count; i++) { const u = p.getX(i) + 0.5, v = p.getY(i); const w = Math.sin(Math.PI * Math.min(1, u ** 0.62 * 0.97 + 0.02)) * wide; p.setXYZ(i, s * u * len, v * w + u * u * 0.2, -0.12 * u * u + Math.abs(v) * -0.06); }
      geo.computeVertexNormals();
      return tint(geo, (x, y, z, u, v, c) => { const vein = Math.min(1, Math.abs(Math.sin((v - 0.5) * 11 + Math.sin(u * 9) * 0.7)) * 5) * Math.min(1, Math.abs(Math.sin(u * 13)) * 6 + 0.4); const edge = smooth(0.38, 0.5, Math.abs(v - 0.5)); c.set(col).lerp(c2.set('#e08a20'), 0.7 * (1 - vein) + edge * 0.6); }).rotateZ(s * rot);
    };
    mesh(merge([blade(1.6, 0.85, 0.42, '#eafaff'), blade(1.1, 0.62, -0.28, '#fff0c8')]), M.wing, g, false);
    return g;
  });
  let tip = 0, ab0 = 0; const sq = spring();
  return {
    group,
    update(b, time, dt, look) {
      const stuck = b.state === 'weak', diving = b.kind === 'dalis' && b.state === 'act', tele = b.state === 'tele', fast = diving && b.markT > 0.55 && b.y > 0.1;
      ab0 = damp(ab0, stuck || diving ? 0.05 : tele && b.kind === 'dalis' ? 0.2 : 0.75, 10, dt); abdomen.rotation.x = ab0; abdomen.position.set(0, -0.42 - (0.75 - ab0) * 0.12, -0.25 * ab0 - 0.05);
      tip = damp(tip, clamp(-b.vt * 0.25, -0.5, 0.5), 8, dt);
      all.rotation.z = tip + (stuck ? Math.sin(time * 17) * 0.09 * (Math.sin(time * 2.4) > 0 ? 1 : 0.2) : 0); all.rotation.x = b.state === 'hurt' ? -0.4 : fast ? -0.12 : Math.sin(time * 2) * 0.05;
      all.position.y = (stuck ? 1.42 : 1.5) + (stuck ? 0 : Math.sin(time * 3) * 0.07);
      head.rotation.z = stuck ? Math.sin(time * 4.5) * 0.24 : Math.sin(time * 1.6) * 0.06; head.rotation.x = tele ? 0.2 : 0;
      const s = sq.step(tele ? -0.13 * (b.t / b.dur) : fast ? 0.2 : 0, dt); group.scale.set(1 - s * 0.5, 1 + s, 1 - s * 0.5);
      const flap = stuck ? Math.sin(time * 9) * 0.25 - 0.5 : Math.sin(time * 58) * 0.55 + 0.1;
      wings[0].rotation.y = -flap * 0.8 + 0.2; wings[1].rotation.y = flap * 0.8 - 0.2; wings[0].rotation.z = -flap * 0.35; wings[1].rotation.z = flap * 0.35;
      cr.rotation.z = stuck ? 0.4 : 0;
      eyes.update(b, dt, look, -0.2);
      return 0.35;
    },
  };
}

// ================= 3. Baykuş Kontu =================
function owl(M) {
  const group = new THREE.Group(), all = new THREE.Group(), head = new THREE.Group();
  group.add(all); all.add(head);
  const A = C('#7a4a78'), B = C('#4a2c5c'), cream = C('#ffe6bf');
  const feather = (w, l, a, b, curl = 0.12) => {           // one soft rounded feather hanging down from its root
    const g = ball(1, w, l * 0.5, 0.045, 12).translate(0, -l * 0.46, 0), p = g.attributes.position;
    for (let i = 0; i < p.count; i++) { const y = -p.getY(i) / l; p.setZ(i, p.getZ(i) + curl * y * y); }
    g.computeVertexNormals();
    const ca = C(a), cb = C(b);
    return tint(g, (x, y, z, u, v, c) => { const t = -y / l; c.copy(ca).lerp(cb, smooth(0.45, 1, t)); c.multiplyScalar(0.72 + 0.28 * smooth(0, 0.4, t)); c.lerp(c2.set('#fff0d8'), 0.35 * (1 - smooth(0, w * 0.16, Math.abs(x)))); });
  };
  const belly = tint(lathe([[0.05, 0.16], [0.45, 0.2], [0.82, 0.6], [0.88, 1.1], [0.7, 1.62], [0.5, 1.95], [0.02, 2.05]], 36, 36), (x, y, z, u, v, c) => { c.copy(B).lerp(A, smooth(0.2, 1.6, y)).lerp(cream, smooth(0.35, 0.65, z) * (1 - smooth(1.55, 1.8, y))); c.multiplyScalar(0.7 + 0.3 * smooth(0.1, 0.7, y)); });
  const bodyParts = [belly];
  for (let r = 0; r < 6; r++) { const y = 1.62 - r * 0.21, R = [0.62, 0.74, 0.83, 0.87, 0.85, 0.74][r], n = 7 + (r % 2); for (let i = 0; i < n; i++) { const a = (i - (n - 1) / 2) * 0.23; bodyParts.push(at(feather(0.12, 0.3, '#f0c48c', r % 2 ? '#fff2d8' : '#ffdca4', 0.03), Math.sin(a) * R, y, Math.cos(a) * R, 0.05, a)); } }
  for (const s of [-1, 1]) for (let k = 0; k < 3; k++) bodyParts.push(paint(taperTube([[s * 0.32, 0.26, 0.42], [s * 0.32 + (k - 1) * 0.13, 0.12, 0.66], [s * 0.32 + (k - 1) * 0.17, 0.03, 0.8]], (t) => 0.085 - t * 0.045, 8, 8), '#ffb52e', '#e07a18'));
  for (let i = -2; i <= 2; i++) bodyParts.push(at(feather(0.17, 0.8, '#4a2c5c', '#a06a9a'), i * 0.15, 0.62, -0.72, 0.5, 0, i * 0.16));
  // bow tie
  for (const s of [-1, 1]) bodyParts.push(at(paint(ball(0.17, 1.15, 0.8, 0.5, 14), '#c01838', '#ff4f6a'), s * 0.17, 1.62, 0.68, 0, 0, s * 0.35));
  bodyParts.push(at(paint(ball(0.08, 1, 1, 1, 10), '#ffcf3a', '#fff0a0'), 0, 1.62, 0.75));
  mesh(merge(bodyParts), M.skin, all);
  // cape: dark outside, red lining, high collar
  const capeGeo = (off, a, b) => { const g = new THREE.PlaneGeometry(1, 1, 30, 12), p = g.attributes.position; for (let i = 0; i < p.count; i++) { const u = p.getX(i) * 2, v = p.getY(i) + 0.5, ang = Math.PI + u * 1.95, R = (v > 0.8 ? 0.62 + (v - 0.8) * 2.1 : 0.62 + (0.8 - v) * 0.62) + off + Math.sin(u * 11) * 0.05 * (1 - v); p.setXYZ(i, Math.sin(ang) * R, 0.3 + v * 1.9 + (v > 0.8 ? Math.abs(u) * -0.12 : 0), Math.cos(ang) * R); } g.computeVertexNormals(); return paint(g, a, b); };
  const cape = mesh(capeGeo(0.03, '#241338', '#4a2a78'), lidMaterial(M), all); const lining = mesh(capeGeo(0, '#8a1030', '#e83a55'), lidMaterial(M), all, false);
  // head: heart-shaped face discs, ear tufts, beak, monocle, top hat
  head.position.set(0, 1.98, 0.08);
  const hp = [tint(lump(ball(0.68, 1.1, 0.88, 0.95, 28), 0.02, 4), (x, y, z, u, v, c) => { c.copy(B).lerp(A, smooth(-0.3, 0.4, y)); c.multiplyScalar(0.78 + 0.22 * smooth(-0.6, 0, y)); })];
  for (const s of [-1, 1]) {
    hp.push(at(tint(ball(0.41, 1, 1.05, 0.3, 24), (x, y, z, u, v, c) => { const q = Math.hypot(x, y) / 0.41, rays = 0.5 + 0.5 * Math.sin(Math.atan2(y, x) * 22); c.copy(cream).lerp(c2.set('#e8a860'), rays * 0.45 * smooth(0.4, 0.9, q)).lerp(c2.set('#8a4a3a'), smooth(0.86, 1, q)); }), s * 0.31, 0, 0.5, 0, s * 0.24));
    for (let k = 0; k < 3; k++) hp.push(at(feather(0.1 - k * 0.015, 0.62 - k * 0.12, '#4a2c5c', k ? '#c08ab8' : '#7a4a78', -0.05), s * (0.42 + k * 0.05), 0.42 - k * 0.05, 0.2 - k * 0.08, 0.15, 0, Math.PI - s * (0.55 + k * 0.25)));
  }
  hp.push(paint(taperTube([[0, -0.02, 0.62], [0, -0.1, 0.8], [0, -0.28, 0.79]], (t) => 0.13 * (1 - t * 0.8), 12, 12), '#ff9a1e', '#ffd05a'), at(paint(ball(0.09, 1, 0.6, 0.8, 10), '#c8641a', '#e88a28'), 0, -0.24, 0.66));
  mesh(merge(hp), M.skin, head);
  const eyes = face(M, head, { r: 0.26, gap: 0.31, y: 0.02, z: 0.5, iris: '#ffb400', lid: '#6a3f74', brow: '#2f1a3c', glowing: true });
  const mono = [paint(new THREE.TorusGeometry(0.3, 0.032, 10, 32), '#e09a1c', '#ffe27a').translate(0.31, 0.02, 0.74), paint(taperTube([[0.58, -0.05, 0.72], [0.72, -0.4, 0.55], [0.6, -0.72, 0.6]], () => 0.016, 14, 6), '#ffd23f')];
  mesh(merge(mono), M.gold, head, false);
  const hat = new THREE.Group(); hat.position.set(-0.1, 0.52, 0); hat.rotation.set(-0.1, 0, 0.14); head.add(hat);
  mesh(merge([paint(lathe([[0.001, 0.62], [0.3, 0.62], [0.34, 0.58], [0.31, 0.3], [0.3, 0.05], [0.36, 0.01], [0.55, 0.05], [0.57, 0.02], [0.36, -0.04], [0.001, -0.04]], 32, 54), '#241336', '#4a2f6a'), paint(new THREE.CylinderGeometry(0.312, 0.312, 0.11, 32, 1, true), '#c01838', '#ff4f6a').translate(0, 0.12, 0)]), M.skin, hat);
  // wings: three overlapping rows of feathers
  const wings = both((s) => {
    const g = new THREE.Group(); g.position.set(s * 0.62, 1.55, -0.02); all.add(g); const list = [];
    for (let i = 0; i < 9; i++) list.push(at(feather(0.15, 1.35 - Math.abs(i - 5) * 0.08, '#4a2c5c', i % 2 ? '#c88ab0' : '#e8b0b8'), s * (0.18 + i * 0.13), -0.05 - i * 0.012, -0.03 - i * 0.006, 0, 0, s * (0.05 + i * 0.105)));
    for (let i = 0; i < 8; i++) list.push(at(feather(0.13, 0.75, '#5f3a6c', '#ffcf9a'), s * (0.14 + i * 0.13), 0, 0.05, 0, 0, s * (0.05 + i * 0.1)));
    for (let i = 0; i < 7; i++) list.push(at(feather(0.12, 0.42, '#7a4a78', '#e0a0b0'), s * (0.1 + i * 0.14), 0.02, 0.1, 0, 0, s * (0.05 + i * 0.09)));
    list.push(paint(taperTube([[0, 0, 0.03], [s * 0.6, 0.06, 0.04], [s * 1.2, 0.0, 0.02]], (t) => 0.13 - t * 0.08, 14, 10), '#6a4070', '#8a5a88'));
    mesh(merge(list), M.skin, g); return g;
  });
  let spread = 0, lean = 0; const sq = spring();
  return {
    group,
    update(b, time, dt, look) {
      const tele = b.state === 'tele', u = tele ? b.t / b.dur : 0, swoop = b.state === 'act' && b.kind !== 'tuy', weak = b.state === 'weak', air = b.y > 0.6;
      const want = weak ? 0.1 : tele ? 1 : swoop ? 0.85 : air ? 0.5 + Math.sin(time * 6.5) * 0.42 : 0.15;
      spread = damp(spread, want, tele ? 6 : 13, dt);
      for (let i = 0; i < 2; i++) { const s = i ? 1 : -1; wings[i].rotation.z = s * lerp(-0.12, 1.15, spread); wings[i].rotation.y = s * lerp(0.55, -0.25, spread) * -1 * (weak ? 0.4 : 1); }
      lean = damp(lean, clamp(-b.vt * 0.16, -0.45, 0.45), 7, dt);
      all.rotation.z = lean + (weak ? Math.sin(time * 4) * 0.07 : 0); all.rotation.x = swoop ? 0.32 : b.state === 'hurt' ? -0.35 : 0;
      head.rotation.y = weak ? Math.sin(time * 3) * 0.5 : clamp(look, -0.6, 0.6); head.rotation.z = weak ? Math.sin(time * 4.4) * 0.22 : Math.sin(time * 1.3) * 0.1; head.position.y = 1.98 - (weak ? 0.12 : 0) + Math.sin(time * 2.2) * 0.02;
      hat.position.y = 0.52 + (b.state === 'hurt' ? 0.5 * Math.sin(Math.min(1, b.t) * Math.PI) : 0); hat.rotation.z = weak ? 0.45 : 0.14;
      cape.rotation.x = lining.rotation.x = Math.sin(time * 5) * 0.03 + (swoop ? -0.1 : 0);
      const s = sq.step(tele ? 0.1 * u : 0, dt); group.scale.set(1 - s * 0.4, 1 + s, 1 - s * 0.4);
      eyes.update(b, dt, look * 0.7, -0.15);
      return 0.45;
    },
  };
}

// ================= 4. Buz Yetisi =================
function yeti(M) {
  const group = new THREE.Group(), all = new THREE.Group(), head = new THREE.Group(); group.add(all); all.add(head);
  const F1 = '#a9c8ec', F2 = '#ffffff', skin1 = '#4f7fc4', skin2 = '#8fc0f0';
  const torso = paint(lump(lathe([[0.02, 0.2], [0.6, 0.24], [0.98, 0.7], [1.0, 1.15], [0.82, 1.65], [0.55, 2.0], [0.02, 2.1]], 28, 26), 0.06, 2.4), '#86a9d8', '#e6f2ff');
  const fur = tufts(330, onEllipsoid(0, 1.12, 0, 0.98, 0.95, 0.94, (x, y, z) => !(z > 0.55 && y > -0.5 && y < 0.45 && Math.abs(x) < 0.55)), 0.36, F1, F2);
  const list = [torso, fur, at(tint(ball(0.66, 1, 1.05, 0.4, 24), (x, y, z, u, v, c) => { c.set(skin1).lerp(c2.set(skin2), smooth(-0.6, 0.5, y)); c.multiplyScalar(1 - 0.16 * smooth(0.05, 0, Math.abs(y + 0.12)) * smooth(0.5, 0.1, Math.abs(x))); }), 0, 1.0, 0.72)];
  for (const s of [-1, 1]) {
    list.push(at(paint(ball(0.36, 1, 0.55, 1.35, 18), '#5a84c0', '#a8cdf4'), s * 0.5, 0.18, 0.32)); for (let k = -1; k <= 1; k++) list.push(at(paint(ball(0.13, 1, 0.9, 1.1, 12), '#4f7fc4', '#a8d4ff'), s * 0.5 + k * 0.2, 0.14, 0.78));
    list.push(at(tufts(26, onEllipsoid(0, 0, 0, 0.36, 0.24, 0.4), 0.24, F1, F2), s * 0.5, 0.4, 0.2));
  }
  mesh(merge(list), M.skin, all);
  // knitted scarf
  const red = C('#e8364e'), wh = C('#fff3e0');
  const knit = (g, k) => tint(g, (x, y, z, u, v, c) => { c.copy(red).lerp(wh, smooth(-0.1, 0.1, Math.sin(u * k))); c.multiplyScalar(0.82 + 0.18 * Math.sin(v * TAU * 6 + u * 60)); });
  const loop = new THREE.TorusGeometry(0.62, 0.17, 14, 56); { const uv = loop.attributes.uv; for (let i = 0; i < uv.count; i++) { const x = uv.getX(i); uv.setX(i, x); } } loop.rotateX(Math.PI / 2 - 0.12);
  mesh(merge([knit(loop.translate(0, 1.83, 0.1), 44), knit(taperTube([[0.32, 1.75, 0.66], [0.42, 1.4, 0.96], [0.46, 0.95, 1.06], [0.5, 0.62, 1.02]], () => 0.15, 24, 12), 22), at(paint(ball(0.2, 1, 1, 0.8, 14), '#c81f3a', '#ff5a6e'), 0.3, 1.76, 0.68)]), M.skin, all);
  // head
  head.position.set(0, 2.12, 0.16);
  const hp = [paint(lump(ball(0.66, 1.05, 0.9, 0.92, 26), 0.05, 3), '#9fc0e8', '#f4faff'), tufts(150, onEllipsoid(0, 0.02, -0.02, 0.68, 0.6, 0.6, (x, y, z) => !(z > 0.38 && y < 0.52 && y > -0.62 && Math.abs(x) < 0.82)), 0.27, F1, F2, 0.5),
    at(tint(ball(0.5, 1.05, 0.88, 0.5, 24), (x, y, z, u, v, c) => { c.set(skin1).lerp(c2.set(skin2), smooth(-0.4, 0.35, y)); }), 0, 0.0, 0.4)];
  hp.push(at(paint(ball(0.13, 1.25, 0.85, 0.9, 14), '#26477e', '#3f6fb4'), 0, -0.05, 0.68));
  // mouth, tusks, icicle beard
  hp.push(at(tint(ball(0.26, 1.15, 0.6, 0.45, 18), (x, y, z, u, v, c) => c.set('#2a1838').lerp(c2.set('#d8506e'), smooth(-0.02, -0.14, y))), 0, -0.29, 0.57));
  for (const s of [-1, 1]) {
    hp.push(paint(taperTube([[s * 0.19, -0.36, 0.64], [s * 0.22, -0.24, 0.72], [s * 0.21, -0.1, 0.71]], (t) => 0.062 * (1 - t * 0.7), 8, 8), '#fff0cf', '#ffffff'));
    hp.push(tint(taperTube([[s * 0.46, 0.35, 0.05], [s * 0.85, 0.5, 0.05], [s * 1.0, 0.85, 0.12], [s * 0.88, 1.12, 0.2]], (t) => 0.17 * (1 - t * 0.86), 22, 12), (x, y, z, u, v, c) => { c.set('#6a5a88').lerp(c2.set('#f4e8d8'), u); c.multiplyScalar(0.78 + 0.22 * smooth(-0.3, 0.3, Math.sin(u * 60))); }));
    hp.push(at(paint(ball(0.16, 0.6, 1, 0.5, 12), '#5f8fd0', '#ffb0c0'), s * 0.68, 0.08, 0.1, 0, 0, -s * 0.4));
  }
  mesh(merge(hp), M.skin, head);
  const ice = []; for (let i = -3; i <= 3; i++) ice.push(at(paint(lathe([[0.001, -0.4 + Math.abs(i) * 0.06], [0.03, -0.24], [0.06, -0.06], [0.07, 0.03], [0.01, 0.06]], 9, 10), '#dff8ff', '#7fc8f4'), i * 0.12, -0.5 + Math.abs(i) * 0.05, 0.52 - Math.abs(i) * 0.05));
  mesh(merge(ice), M.gloss, head, false);
  const eyes = face(M, head, { r: 0.165, gap: 0.21, y: 0.14, z: 0.56, iris: '#30c8e8', lid: '#5a8fd0', brow: '#dcecff' });
  // arms: furry sleeves, big blue hands
  const arms = both((s) => {
    const g = new THREE.Group(); g.position.set(s * 0.86, 1.62, 0.05); all.add(g);
    const pts = [[0, 0, 0], [s * 0.38, -0.35, 0.1], [s * 0.42, -0.85, 0.28], [s * 0.34, -1.2, 0.42]];
    const l = [paint(taperTube(pts, (t) => 0.27 + 0.05 * Math.sin(t * 3), 20, 14), '#8fb2de', '#e6f2ff')];
    const curve = new THREE.CatmullRomCurve3(pts.map((q) => new THREE.Vector3(...q)));
    l.push(tufts(110, (i, n) => { const t = ((i + 0.5) / n) * 0.92, a = i * 2.4, q = curve.getPoint(t); const nx = Math.cos(a), nz = Math.sin(a); return [q.x + nx * 0.27, q.y, q.z + nz * 0.27, nx, 0.1, nz]; }, 0.29, F1, F2));
    const hx = s * 0.34, hy = -1.36, hz = 0.48; l.push(at(paint(lump(ball(0.31, 1, 0.92, 1, 20), 0.03, 4), '#4672b8', '#8fc0f0'), hx, hy, hz));
    for (let k = 0; k < 4; k++) { const a = k === 3 ? -s * 1.5 : (k - 1) * 0.55; l.push(paint(taperTube([[hx + Math.sin(a) * 0.2, hy - 0.05, hz + 0.16], [hx + Math.sin(a) * 0.32, hy - 0.14, hz + 0.3], [hx + Math.sin(a) * 0.3, hy - 0.27, hz + 0.32]], (t) => 0.105 - t * 0.02, 8, 9), '#3f6ab0', '#8fc4f8')); }
    mesh(merge(l), M.skin, g); return g;
  });
  let up = 0, sit = 0; const sq = spring(); let lastStep = 0, throwT = 9;
  return {
    group,
    update(b, time, dt, look) {
      const tele = b.state === 'tele', u = tele ? b.t / b.dur : 0, act = b.state === 'act', weak = b.state === 'weak';
      let want = 0;
      if (b.kind === 'yumruk') { if (tele) want = smooth(0.1, 0.6, u) * 2.7; else if (act) { const f = (b.t % 1.15) / 1.15; want = f < 0.16 ? -0.2 : smooth(0.2, 0.65, f) * 2.7 * (b.step < 3 ? 1 : 0); if (b.step !== lastStep) sq.kick(-5); } }
      else if (b.kind === 'sarkit' && (tele || act)) want = 1.9 + Math.sin(time * 26) * 0.14;
      else if (weak) want = 1.35;
      lastStep = act ? b.step : 0;
      up = damp(up, want, want < up && b.kind === 'yumruk' ? 32 : 11, dt); sit = damp(sit, weak ? 1 : 0, 9, dt);
      const walk = Math.abs(b.vt) > 0.08 && !tele && !act ? 1 : 0;
      let r0 = -up, r1 = -up;
      if (b.kind === 'kartopu' && (tele || act)) { throwT = act ? (b.t % 0.72) / 0.72 : 0.5 + u * 0.5; const th = throwT < 0.2 ? 0.4 : -2.8 * smooth(0.2, 0.8, throwT); if (b.dir > 0) r1 = th; else r0 = th; }
      arms[0].rotation.x = r0 + Math.sin(time * 6) * 0.5 * walk; arms[1].rotation.x = r1 - Math.sin(time * 6) * 0.5 * walk;
      arms[0].rotation.z = -0.12 - sit * 0.1 + Math.sin(time * 2) * 0.04; arms[1].rotation.z = 0.12 + sit * 0.1 - Math.sin(time * 2) * 0.04;
      all.position.y = -0.34 * sit + Math.abs(Math.sin(time * 6)) * 0.08 * walk; all.rotation.z = Math.sin(time * 6) * 0.05 * walk + Math.sin(time * 4) * 0.06 * sit;
      all.rotation.x = -0.12 * sat(up - 1) + (act && b.kind === 'yumruk' && up < 0.6 ? 0.25 : 0);
      head.rotation.y = weak ? 0 : clamp(look, -0.5, 0.5); head.rotation.z = weak ? Math.sin(time * 4.2) * 0.25 : 0; head.rotation.x = b.kind === 'sarkit' && (tele || act) ? -0.35 + Math.sin(time * 40) * 0.03 : weak ? 0.15 : Math.sin(time * 2) * 0.03;
      const s = sq.step(tele ? 0.06 * u : 0, dt); group.scale.set(1 - s * 0.5, 1 + s + Math.sin(time * 2.4) * 0.012, 1 - s * 0.5);
      eyes.update(b, dt, look);
      return 0.4;
    },
  };
}

// ================= 5. Ay Ejderi =================
const SEGS = 26;
function dragon(M) {
  const group = new THREE.Group(), head = new THREE.Group(), world = new THREE.Group(), jaw = new THREE.Group();
  group.add(head); group.userData.world = world;
  const D = C('#3a2a8c'), L = C('#7a5ae0'), T = C('#59e0f0'), P = C('#ffd0f4');
  head.position.set(0, 0.85, 0.05);
  // skull: long snout, cheeks, brow ridge
  const top = [tint(lump(ball(0.62, 1, 0.82, 1.05, 28), 0.03, 3), (x, y, z, u, v, c) => { c.copy(D).lerp(L, smooth(-0.3, 0.4, y)).lerp(T, 0.5 * smooth(0.3, 0.55, y)); }),
    tint(ball(0.42, 1.02, 0.62, 1.25, 26), (x, y, z, u, v, c) => { c.copy(L).lerp(T, smooth(0.0, 0.3, y)).lerp(P, smooth(0, -0.2, y)); }).translate(0, -0.08, 0.62)];
  for (const s of [-1, 1]) {
    top.push(at(paint(ball(0.13, 1, 0.9, 1, 14), '#59e0f0', '#b0fff4'), s * 0.19, 0.12, 1.03), at(paint(ball(0.05, 1, 0.8, 0.6, 8), '#1a1040'), s * 0.21, 0.12, 1.14));
    top.push(tint(taperTube([[s * 0.28, 0.4, -0.1], [s * 0.42, 0.85, -0.32], [s * 0.36, 1.25, -0.42], [s * 0.55, 1.6, -0.62]], (t) => 0.12 * (1 - t * 0.8), 24, 10), (x, y, z, u, v, c) => c.set('#f0b84a').lerp(c2.set('#fff6c8'), u)), paint(taperTube([[s * 0.41, 0.9, -0.33], [s * 0.7, 1.12, -0.3], [s * 0.82, 1.35, -0.36]], (t) => 0.075 * (1 - t * 0.75), 12, 8), '#f6cf74', '#fff6c8'));
    top.push(tint(taperTube([[s * 0.34, -0.04, 0.95], [s * 0.78, 0.05, 1.05], [s * 1.05, -0.25, 0.8], [s * 1.3, -0.1, 0.45]], (t) => 0.05 * (1 - t * 0.8), 26, 7), (x, y, z, u, v, c) => c.copy(P).lerp(T, u)));
    for (let k = 0; k < 6; k++) { const a = 0.35 + k * 0.42; top.push(at(tint(ball(1, 0.13, 0.42 - Math.abs(k - 2) * 0.04, 0.06, 12), (x, y, z, u, v, c) => c.copy(L).lerp(k % 2 ? T : P, smooth(-0.1, 0.35, y))), s * Math.sin(a) * 0.72, Math.cos(a) * 0.62 + 0.03, -0.34, -0.35, 0, -s * a)); }
    for (let k = 0; k < 3; k++) top.push(at(paint(lathe([[0.001, -0.15], [0.03, -0.08], [0.05, 0.02], [0.01, 0.05]], 8, 8), '#ffffff', '#fff3dc'), s * (0.33 - k * 0.09), -0.24, 0.72 + k * 0.17));
  }
  mesh(merge(top), M.gloss, head);
  jaw.position.set(0, -0.22, 0.2); head.add(jaw);
  const jawParts = [tint(ball(0.36, 1, 0.42, 1.35, 22), (x, y, z, u, v, c) => { c.copy(P).lerp(L, smooth(0, -0.15, y) * 0.6); if (y > 0.05) c.set('#7a1f50'); }).translate(0, -0.08, 0.38), at(paint(ball(0.18, 1, 0.3, 1.7, 14), '#ff6a9a', '#ff9ab8'), 0, 0.05, 0.42)];
  for (let i = 0; i < 5; i++) jawParts.push(at(tint(ball(1, 0.05, 0.22, 0.05, 8), (x, y, z, u, v, c) => c.copy(P).lerp(T, smooth(0.1, -0.2, y))), (i - 2) * 0.1, -0.33, 0.3 + (2 - Math.abs(i - 2)) * 0.06, 0.4));
  mesh(merge(jawParts), M.gloss, jaw);
  // moon jewel on the brow and a glow in the throat
  mesh(tint(at(new THREE.TorusGeometry(0.15, 0.05, 10, 24, 4.4), 0, 0.5, 0.36, -0.6, 0, 0.9), (x, y, z, u, v, c) => c.set('#fff2a8').multiplyScalar(1.7)), M.glow, head, false);
  const throat = mesh(tint(ball(0.2, 1, 0.6, 1, 14), (x, y, z, u, v, c) => c.set('#a8fbff').multiplyScalar(2)), M.glow, head, false); throat.position.set(0, -0.2, 0.62);
  const eyes = face(M, head, { r: 0.2, gap: 0.27, y: 0.25, z: 0.42, iris: '#ff5fd0', lid: '#5a42c0', brow: '#59e0f0', glowing: true });
  // body: overlapping segments; each has belly plates, a back fin and star freckles
  const seg = [tint(ball(0.5, 1, 1, 0.92, 20), (x, y, z, u, v, c) => { c.copy(D).lerp(L, smooth(-0.1, 0.45, y)).lerp(P, smooth(-0.12, -0.3, y)); if (noise(x * 13 + 5, y * 13, z * 13) > 0.52 && y > -0.1) c.set('#fff0a8').multiplyScalar(1.2); }),
    paint(taperTube([[0, 0.38, 0.26], [0, 0.72, -0.02], [0, 0.95, -0.42]], (t) => 0.13 * (1 - t * 0.82), 8, 7).scale(0.55, 1, 1.25), '#7a5ae0', '#7df9ff')];
  for (const s of [-1, 1]) seg.push(paint(taperTube([[s * 0.42, 0.08, 0.1], [s * 0.62, 0.14, -0.12], [s * 0.7, 0.12, -0.4]], (t) => 0.1 * (1 - t * 0.85), 6, 6).scale(1, 0.6, 1), '#5a42c0', '#ff9ae8'));
  const body = new THREE.InstancedMesh(merge(seg), M.gloss, SEGS); body.castShadow = body.receiveShadow = true; body.frustumCulled = false; world.add(body);
  const tail = []; for (let k = -2; k <= 2; k++) tail.push(at(tint(ball(1, 0.13, 0.5 - Math.abs(k) * 0.07, 0.05, 12).translate(0, 0.42, 0), (x, y, z, u, v, c) => c.copy(L).lerp(k % 2 ? P : T, smooth(0.1, 0.8, y))), 0, 0, 0, 0, 0, k * 0.42));
  const tailM = mesh(merge(tail).rotateX(-Math.PI / 2), M.gloss, world);
  const hist = new Float32Array((SEGS + 2) * 2); let ready = false;
  const m4 = new THREE.Matrix4(), pA = new THREE.Vector3(), pB = new THREE.Vector3(), X = new THREE.Vector3(), Y = new THREE.Vector3(), Z = new THREE.Vector3(), O = new THREE.Vector3(), q = new THREE.Quaternion(), one = new THREE.Vector3();
  let open = 0, coil = 1;
  const point = (i, base, out) => { const th = hist[i * 2], y = hist[i * 2 + 1], r = i === 0 ? ORBIT_R - 0.25 : lerp(ORBIT_R - 0.35, 3.62, smooth(0, 4, i)); return out.set(Math.sin(th) * r, base + y, Math.cos(th) * r); };
  return {
    group, world, resetBody() { ready = false; },
    update(b, time, dt, look) {
      const tele = b.state === 'tele', act = b.state === 'act', weak = b.state === 'weak', roar = b.kind !== 'hamle' && (tele || act), u = tele ? b.t / b.dur : 0;
      open = damp(open, b.kind === 'nefes' && (tele || act) ? 0.75 : tele ? 0.55 : act && b.kind === 'hamle' ? 0.6 : weak ? 0.35 : b.state === 'hurt' ? 0.6 : 0.08 + 0.05 * Math.sin(time * 2), 10, dt);
      jaw.rotation.x = open; throat.visible = b.kind === 'nefes' && (tele || act); throat.scale.setScalar(0.4 + (tele ? u : 1) * 1.1 + Math.sin(time * 30) * 0.12);
      head.rotation.z = weak ? Math.sin(time * 4) * 0.2 : Math.sin(time * 1.8) * 0.07; head.rotation.x = weak ? 0.12 : b.kind === 'nefes' && (tele || act) ? 0.5 : roar && b.kind === 'meteor' ? -0.45 : b.state === 'hurt' ? -0.5 : 0.1;
      head.position.y = 0.85 - (weak ? 0.2 : 0) + Math.sin(time * 2.4) * 0.05;
      eyes.update(b, dt, look, -0.1);
      // The body follows the head's path; it hugs the trunk and rises behind it in a coil.
      const y0 = b.y + 0.72; coil = damp(coil, b.state === 'down' ? 0.25 : 1, 2, dt);
      hist[0] = b.theta; hist[1] = y0;
      for (let i = 1; i <= SEGS; i++) {
        const o = i * 2, gap = i < 2 ? 0.075 : 0.135, wantT = -b.dir * gap;
        const d0 = ready ? wrapAngle(hist[o] - hist[o - 2]) : wantT, dir = d0 < 0 ? -1 : 1;
        const th = hist[o - 2] + (ready ? damp(d0, dir * gap, 9, dt) : wantT);
        hist[o] = th;
        const target = hist[o - 1] + (0.17 + Math.sin(time * 2.6 - i * 0.55) * 0.05) * coil * (i < 3 ? 0.35 : 1);
        hist[o + 1] = ready ? damp(hist[o + 1], target, 16, dt) : target;
      }
      ready = true;
      const base = b.arena ? b.arena.y : 0;
      for (let i = 1; i <= SEGS; i++) {
        point(i - 1, base, pA); point(i, base, pB);
        Z.subVectors(pA, pB).normalize(); X.set(pB.x, 0, pB.z).normalize(); Y.crossVectors(Z, X).normalize(); if (Y.y < 0) Y.negate(); X.crossVectors(Y, Z).normalize();
        const k = i / SEGS, s = (0.98 + 0.1 * Math.sin(k * 5)) * (1 - k ** 2.4 * 0.82);
        m4.makeBasis(X, Y, Z); q.setFromRotationMatrix(m4); m4.compose(pB, q, one.set(s, s, s * 1.12)); body.setMatrixAt(i - 1, m4);
        if (i === SEGS) { tailM.position.copy(pB); tailM.quaternion.copy(q); }
      }
      body.instanceMatrix.needsUpdate = true;
      return b.kind === 'nefes' && (tele || act) ? 0.75 : 0.62;
    },
  };
}

export const MODELS = { salyangoz: snail, kralice: bee, kont: owl, yeti, ejder: dragon };
// Small helper bee for the queen (one merged mesh, instanced by boss.js)
export function miniBee() {
  const list = [tint(ball(0.3, 0.92, 0.88, 1.15, 18), (x, y, z, u, v, c) => c.set('#ffc21f').lerp(c2.set('#4a2a1e'), smooth(-0.1, 0.1, Math.sin(z * 17 + 2)) * (z < 0.18 ? 1 : 0)))];
  for (const s of [-1, 1]) list.push(at(paint(ball(0.1, 1, 1.15, 0.6, 10), '#ffffff'), s * 0.12, 0.08, 0.28), at(paint(ball(0.055, 1, 1.2, 0.6, 8), '#2b1826'), s * 0.12, 0.08, 0.335), paint(taperTube([[s * 0.08, 0.22, 0.2], [s * 0.16, 0.4, 0.28]], () => 0.018, 5, 5), '#2b1826'), at(paint(ball(0.26, 1, 0.08, 0.55, 12), '#d8f4ff', '#ffffff'), s * 0.32, 0.26, -0.05, 0, 0, s * 0.45), paint(taperTube([[s * 0.04, 0.24, 0.33], [s * 0.2, 0.18, 0.36]], () => 0.022, 4, 5), '#2b1826'));
  list.push(at(paint(new THREE.ConeGeometry(0.06, 0.2, 8), '#4a2a1e'), 0, 0, -0.4, -Math.PI / 2));
  return merge(list);
}
export { tint, at, smooth, sat };
