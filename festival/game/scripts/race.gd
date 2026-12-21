class_name Race extends Node3D
## Runs one event: grid, countdown, rivals with route-following AI, checkpoints, laps, results.
var main; var world: World; var player: Car
var def: Dictionary; var pts: PackedVector3Array; var cum := PackedFloat32Array(); var total := 0.0; var loop := false; var laps := 1; var vlim := PackedFloat32Array()
var rivals: Array = []; var prog := {}                        # car -> [index, lap, distance, finished, time]
var time := 0.0; var state := "idle"; var count := 3.99; var place_ := 1; var wrong := 0.0; var finish_order: Array = []; var next_cp := 0; var cps := PackedInt32Array(); var arch: Node3D; var lap_t := 0.0; var best_lap := 0.0
var line_t := 0.0
const NAMES := ["Rüzgâr", "Lucía V.", "K. Tanaka", "Demirhan", "M. Okafor", "Elif S.", "R. Moreau"]

## removes doubled-back points, rounds junction corners and resamples to an even 6 m (the AI's corner speeds rely on it)
static func _clean(src: PackedVector3Array, lp: bool) -> PackedVector3Array:
	var a: Array = Array(src); var again := true
	while again:
		again = false
		for i in range(1, a.size() - 1):
			var u: Vector3 = a[i] - a[i - 1]; var v: Vector3 = a[i + 1] - a[i]
			if Vector2(u.x, u.z).length() < 0.5 or absf(Vector2(u.x, u.z).angle_to(Vector2(v.x, v.z))) > 1.75: a.remove_at(i); again = true; break
	for k in 4:
		var b := a.duplicate(); var n := a.size()
		for i in range(0 if lp else 1, n if lp else n - 1):
			var p0: Vector3 = a[posmod(i - 1, n)]; var p2: Vector3 = a[(i + 1) % n]; var u: Vector3 = a[i] - p0; var v: Vector3 = p2 - a[i]
			if absf(Vector2(u.x, u.z).angle_to(Vector2(v.x, v.z))) > 0.10: b[i] = (p0 + a[i] * 2.0 + p2) * 0.25
		a = b
	var tot := 0.0; var m := a.size(); var segs := m if lp else m - 1
	for i in segs: tot += (a[(i + 1) % m] as Vector3).distance_to(a[i])
	var cnt := int(round(tot / 6.0)); var st := tot / cnt; var out := PackedVector3Array(); var acc := 0.0; var nxt := 0.0
	for i in segs:
		var p: Vector3 = a[i]; var q: Vector3 = a[(i + 1) % m]; var L := p.distance_to(q)
		while nxt <= acc + L and out.size() < cnt + (0 if lp else 1): out.append(p.lerp(q, (nxt - acc) / maxf(L, 0.001))); nxt += st
		acc += L
	return out

func begin(d: Dictionary, car: Car) -> void:
	def = d; player = car; loop = d.closed; laps = int(d.laps); pts = PackedVector3Array()
	for p in d.pts: pts.append(Vector3(p[0], p[1], p[2]))
	pts = _clean(pts, loop); cum = PackedFloat32Array([0.0]); var n := pts.size()
	for i in range(1, n): cum.append(cum[i - 1] + pts[i].distance_to(pts[i - 1]))
	total = cum[n - 1] + (pts[0].distance_to(pts[n - 1]) if loop else 0.0)
	# corner speed profile: curvature limit, then a backward braking pass
	vlim.resize(n)
	for i in n:
		var a := pts[posmod(i - 2, n)] if loop else pts[maxi(i - 2, 0)]; var b := pts[i]; var c := pts[posmod(i + 2, n)] if loop else pts[mini(i + 2, n - 1)]
		var ang := absf(Vector2(b.x - a.x, b.z - a.z).angle_to(Vector2(c.x - b.x, c.z - b.z))); var R := 12.0 / maxf(ang, 0.002); vlim[i] = minf(sqrt(8.4 * maxf(R, 6.5)), 95.0)
		var L1 := maxf(Vector2(b.x - a.x, b.z - a.z).length(), 1.0); var L2 := maxf(Vector2(c.x - b.x, c.z - b.z).length(), 1.0); var kv := ((b.y - a.y) / L1 - (c.y - b.y) / L2) / ((L1 + L2) * 0.5); if kv > 0.0008: vlim[i] = minf(vlim[i], maxf(14.0, sqrt(12.0 / kv)))
	for pass_ in 2:
		for i in range(n - 1, -1, -1):
			var nx := posmod(i + 1, n) if loop else mini(i + 1, n - 1); vlim[i] = minf(vlim[i], sqrt(vlim[nx] * vlim[nx] + 2.0 * 5.8 * 6.0))
	# grid: player starts at the back
	player.set_meta("skill", 1.0); player.set_meta("off", 0.0); player.set_meta("stuck", 0.0); player.set_meta("name", "Sen"); var cnt := 7 if Game.set_.quality > 0 else 5; var s0 := 9; var pool: Array = Game.ORDER.duplicate(); var pi_: int = Game.spec(player.id).pi
	pool.sort_custom(func(a, b): return absi(Game.spec(a).pi - pi_) < absi(Game.spec(b).pi - pi_)); if d.cls == "dirt": pool = ["duna", "tuono", "tuono", "duna", "bisonte"]
	for k in cnt + 1:
		var idx := s0 + k; idx = clampi(idx, 1, n - 3); var dir := pts[idx + 1] - pts[idx]; var side := Vector3(-dir.z, 0, dir.x).normalized() * (2.1 if k % 2 else -2.1); var p := pts[idx] + side; p.y = world.h(p.x, p.z)
		if k == 0: player.place(p, dir); player.locked = true; prog[player] = [idx, 0, cum[idx], false, 0.0]
		else:
			var c := Car.new(); add_child(c); var cid: String = pool[(k + randi() % 2) % mini(pool.size(), 4)]; c.setup(world, cid, false, Game.PAINTS[(k * 5 + randi() % 3) % Game.PAINTS.size()], true)
			# rivals are tuned to the player's performance and the chosen difficulty
			var ps: Dictionary = Game.spec(player.id); var df: float = [0.80, 0.91, 1.01][Game.set_.diff] * (1.0 + (k - 4) * 0.012); c.s.hp = ps.hp / ps.kg * c.s.kg * df; c.s.grip = ps.grip * lerpf(0.95, 1.02, Game.set_.diff * 0.5); c.s.top = ps.top * lerpf(0.97, 1.04, Game.set_.diff * 0.5); c.s.off = maxf(c.s.off, 0.9); c.s.drive = 0.4
			c.assist = 2; c.place(p, dir); c.locked = true; c.set_meta("skill", df); c.set_meta("name", NAMES[k - 1]); c.set_meta("off", randf_range(-1.6, 1.6)); c.set_meta("stuck", 0.0); rivals.append(c); prog[c] = [idx, 0, cum[idx], false, 0.0]
	cps = PackedInt32Array(); var step := maxi(24, n / maxi(5, int(total / 420.0))); var q := step
	while q < n - 8: cps.append(q); q += step
	next_cp = 0; _arch(); time = 0.0; lap_t = 0.0; best_lap = 0.0; count = 3.99; state = "count"; finish_order.clear(); place_ = cnt + 1

func _arch() -> void:
	if arch == null:
		arch = Node3D.new(); add_child(arch); arch.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF
		var sh := Shader.new(); sh.code = "shader_type spatial;\nrender_mode unshaded, blend_add, cull_disabled, depth_draw_never, shadows_disabled, fog_disabled;\nvoid fragment(){ float v = 1.0 - UV.y; float b = pow(1.0 - v, 2.0); float s = 0.6 + 0.4 * sin(UV.y * 30.0 + TIME * 6.0); ALBEDO = mix(vec3(1.0, 0.10, 0.45), vec3(1.0, 0.65, 0.1), v) * 1.6; ALPHA = (UV.y * 0.9) * s * 0.75; }"
		for sx in [-1, 1]:
			var c := MeshInstance3D.new(); var m := CylinderMesh.new(); m.top_radius = 0.55; m.bottom_radius = 0.55; m.height = 7.0; m.cap_top = false; m.cap_bottom = false; m.radial_segments = 12; var mt := ShaderMaterial.new(); mt.shader = sh; m.material = mt; c.mesh = m; c.position = Vector3(sx * 7.6, 3.4, 0); c.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF; arch.add_child(c)
	var last := next_cp >= cps.size(); var i := cps[next_cp] if not last else (0 if loop else pts.size() - 4); var a := pts[i]; var d := pts[posmod(i + 1, pts.size())] - a; arch.global_position = Vector3(a.x, world.h(a.x, a.z), a.z); arch.rotation.y = atan2(-d.x, -d.z); arch.visible = true

func _advance(c: Car) -> void:
	var P: Array = prog[c]; var n := pts.size(); var i: int = P[0]; var p := c.global_position; var bi := i; var bd := INF
	var w := 9 if Vector2(pts[i].x - p.x, pts[i].z - p.z).length_squared() < 400.0 else 45
	for k in range(-3, w):
		var j := posmod(i + k, n) if loop else clampi(i + k, 0, n - 1); var q := pts[j]; var dd := Vector2(q.x - p.x, q.z - p.z).length_squared()
		if dd < bd: bd = dd; bi = i + k
	if bd > 90.0 * 90.0: return
	if loop:
		if bi >= n:
			if c == player and Game.headless_test: print("  wrap cp=%d/%d lap=%d" % [next_cp, cps.size(), P[1]])
			if c != player or next_cp >= cps.size(): P[1] += 1; if c == player: _lap()
			bi -= n
		elif bi < 0: bi = 0
	else: bi = clampi(bi, 0, n - 1)
	P[0] = bi; P[2] = P[1] * total + cum[bi]
	if not P[3]:
		var done: bool = P[1] >= laps if loop else bi >= n - 4
		if done: P[3] = true; P[4] = time; finish_order.append(c); if c == player: _finish()

func _lap() -> void:
	next_cp = 0; _arch(); best_lap = lap_t if best_lap == 0.0 else minf(best_lap, lap_t); lap_t = 0.0
	if prog[player][1] < laps: main.sound.one("check"); main.hud.toast("%s %d/%d" % [Game.t("lap"), prog[player][1] + 1, laps])

func tick(dt: float) -> void:
	if state == "idle": return
	if state == "count":
		var a := int(count); count -= dt; var b := int(count)
		if a != b and b >= 1: main.sound.one("count")
		if b != a or count > 3.9: main.hud.big(str(maxi(b, 1)) if count >= 1.0 else "")
		if count < 1.0:
			state = "run"; main.sound.one("go"); main.hud.big("GO!"); for c in prog: c.locked = false
			player.boost = 1.12 if player.throttle > 0.4 and player.throttle < 1.01 else 1.0
	if state == "run" or state == "done": time += dt if state == "run" else 0.0; lap_t += dt
	for c in prog: _advance(c)
	if state == "run":
		if time > 2.0: player.boost = 1.0
		if next_cp < cps.size():
			var q := pts[cps[next_cp]]; if Vector2(player.global_position.x - q.x, player.global_position.z - q.z).length() < 15.0 or prog[player][0] > cps[next_cp] + 1: next_cp += 1; _arch(); main.sound.one("check", -5.0)
		var i: int = prog[player][0]; var d := (pts[posmod(i + 1, pts.size())] - pts[i]).normalized(); wrong = wrong + dt if player.linear_velocity.dot(d) < -4.0 else 0.0
	place_ = 1
	for c in rivals: if prog[c][2] > prog[player][2] or (prog[c][3] and not prog[player][3]): place_ += 1
	if prog[player][3]: place_ = finish_order.find(player) + 1
	for c in rivals: _ai(c, dt)
	line_t -= dt
	if line_t < 0.0: line_t = 0.10; main.fx.show_line(pts, prog[player][0], loop, player.speed, player.s.grip if def.cls != "dirt" else 0.72)

func _ai(c: Car, dt: float) -> void:
	var P: Array = prog[c]; var n := pts.size(); var i: int = P[0]; var dist: float = c.global_position.distance_to(main.cam.global_position); var skill: float = c.get_meta("skill")
	var gap: float = P[2] - prog[player][2]; var rubber := clampf(1.0 - gap / [230.0, 340.0, 560.0][Game.set_.diff], 0.70, [1.0, 1.06, 1.10][Game.set_.diff]) if state == "run" else 0.8
	var v := c.speed; var g: float = (1.0 if def.cls != "dirt" else 0.80) * sqrt(c.s.grip) * (1.0 - 0.09 * world.wet); var look := i + clampi(int(v * 0.13), 1, 4); var lim := INF
	for q in range(i, look + 1): lim = minf(lim, vlim[posmod(q, n)] if loop else vlim[mini(q, n - 1)])
	var tv := lim * g * minf(skill, 1.02) * rubber * 0.94
	if c.rail:
		if state == "count": return
		c.rail_target = minf(tv * 0.92, c.s.top / 3.6 * 0.80)
		if dist < 105.0: c.stop_rail()
		return
	if state != "count" and dist > 145.0 and not P[3]: c.start_rail(pts, i, maxf(v, 8.0), loop, clampf(c.get_meta("off"), -1.5, 1.5)); return
	if P[3]: tv = minf(tv, 16.0) if loop else 0.0
	# pure pursuit with lane offset and simple avoidance
	var la := i + clampi(int(2 + v * 0.085), 2, 7); var t := pts[posmod(la, n)] if loop else pts[mini(la, n - 1)]; var u := pts[posmod(la + 1, n)] if loop else pts[mini(la + 1, n - 1)]; var dir := (u - t); var side := Vector3(-dir.z, 0, dir.x).normalized(); var off: float = c.get_meta("off")
	for o in prog:
		if o == c: continue
		var rel: Vector3 = c.global_transform.affine_inverse() * o.global_position
		if rel.z < 1.0 and rel.z > -13.0 and absf(rel.x) < 2.3: off += (-1.0 if rel.x > 0 else 1.0) * 2.0; if rel.z > -7.0 and o.speed < v - 1.0 and not (c == player and Test.arg("bold") != ""): tv = minf(tv, o.speed + 1.5)
	off = clampf(off, -3.0, 3.0); var tl := c.global_transform.affine_inverse() * (t + side * off); var ang := atan2(tl.x, -tl.z); var kap := 2.0 * absf(sin(ang)) / maxf(Vector2(tl.x, tl.z).length(), 4.0); tv = minf(tv, maxf(5.0, sqrt(9.0 * g / maxf(kap, 0.0008)))); var ms := maxf(0.10, minf(0.60, atan(2.65 * 1.3 * 12.7 / maxf(v * v, 1.0)) + 0.13))
	c.steer = clampf(ang * 1.35 / ms, -1, 1); var e := tv - v; c.throttle = clampf(e * 0.35 + 0.25, 0, 1) if e > 0 else 0.0; c.brake = clampf(-e * 0.32 - 0.10, 0, 1); if v < 1.5: c.brake = 0.0 if tv > 1.0 else c.brake
	if absf(c.slip_angle) > 0.45: c.throttle *= 0.4
	var st: float = c.get_meta("stuck"); var far := Vector2(pts[i].x - c.global_position.x, pts[i].z - c.global_position.z).length() > 16.0; st = st + dt if (v < 2.5 or far) and state == "run" and tv > 5.0 and time > 2.0 else 0.0
	if st > 2.2 or c.global_transform.basis.y.y < 0.2: var q := pts[i]; var dd := (pts[posmod(i + 1, n)] if loop else pts[mini(i + 1, n - 1)]) - q; q.y = world.h(q.x, q.z); c.place(q, dd if dd.length() > 0.1 else Vector3.FORWARD, 8.0); st = 0.0
	c.set_meta("stuck", st)

func _finish() -> void:
	state = "done"; place_ = finish_order.size(); arch.visible = false; main.fx.line_mi.visible = false; if best_lap == 0.0: best_lap = time
	main.race_finished(place_, time)
func respawn_point() -> Array: var i: int = prog[player][0]; var j := posmod(i + 1, pts.size()) if loop else mini(i + 1, pts.size() - 1); return [pts[i], (pts[j] - pts[i]) if i != j else Vector3.FORWARD]
func end() -> void:
	for c in rivals: main.fx.detach(c); c.queue_free()
	rivals.clear(); prog.clear(); state = "idle"; if arch: arch.visible = false
	main.fx.line_mi.visible = false; if is_instance_valid(player): player.locked = false; player.boost = 1.0
