class_name Car extends RigidBody3D
## Ray-cast vehicle: 4 sprung wheels, slip-angle tyres with a friction ellipse, gearbox, aero, driving assists.
## Far away rivals and traffic switch to a cheap "rail" mode that follows a polyline.

signal hit(strength: float, other: Object, pos: Vector3)

const GEARS := [0.17, 0.30, 0.44, 0.60, 0.80, 1.04]
const SURF_GRIP := [1.0, 0.78, 0.60, 0.68, 0.94]          # asphalt, dirt, sand, grass, cobble
const SURF_ROLL := [0.012, 0.028, 0.075, 0.045, 0.016]
static var _mats := {}
static var _scenes := {}

var world: World
var id := "tuono"; var s: Dictionary
var is_player := false
# inputs
var steer := 0.0; var throttle := 0.0; var brake := 0.0; var handbrake := false
var assist := 1
# state
var speed := 0.0; var fwd_speed := 0.0; var gear := 1; var rpm := 0.1; var shift_t := 0.0; var steer_angle := 0.0; var slip_angle := 0.0
var grounded := 0; var air_time := 0.0; var skid := 0.0; var wheelspin := 0.0; var surf := 0; var dirt := 0.0; var damage_shake := 0.0
var wheels: Array = []                                      # dictionaries, FL FR RL RR
var paint_mat: ShaderMaterial; var gap_mat: ShaderMaterial; var tail_mat: StandardMaterial3D; var head_mat: StandardMaterial3D
var model: Node3D; var steer_wheel: Node3D; var body_vis: Node3D
var draft := 0.0; var boost := 1.0
var locked := false
# rail mode
var rail := false; var rail_pts: PackedVector3Array; var rail_i := 0; var rail_s := 0.0; var rail_speed := 20.0; var rail_off := 0.0; var rail_loop := false; var rail_target := 20.0; var rail_done := false; var rail_len := PackedFloat32Array()
var rail_head := 0.0
var smoke: Array = []
var K := 80000.0; var CD := 9000.0; var S0 := 0.04; var inertia_y := 2200.0
var body_roll := Vector2.ZERO

static func std(c: Color, metal: float, rough: float, em := Color.BLACK, e := 0.0) -> StandardMaterial3D:
	var m := StandardMaterial3D.new(); m.albedo_color = c; m.metallic = metal; m.roughness = rough; m.metallic_specular = 0.5
	if e > 0.0: m.emission_enabled = true; m.emission = em; m.emission_energy_multiplier = e
	return m
static func tri(name_: String, scale: float, c := Color.WHITE, metal := 0.0) -> StandardMaterial3D:
	var m := StandardMaterial3D.new(); m.albedo_texture = load("res://assets/tex/%s_a.png" % name_); m.albedo_color = c; m.uv1_scale = Vector3.ONE * scale; m.metallic = metal; m.roughness = 0.35; m.texture_filter = BaseMaterial3D.TEXTURE_FILTER_LINEAR_WITH_MIPMAPS; return m
static func shared() -> Dictionary:
	if _mats.is_empty():
		var gl := ShaderMaterial.new(); gl.shader = load("res://shaders/glass.gdshader"); gl.set_shader_parameter("noise_tex", load("res://assets/tex/noise.png"))
		var le := std(Color(0.8, 0.88, 0.95, 0.16), 0.0, 0.02); le.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA; le.metallic_specular = 0.9
		_mats = {"glass": gl, "lens": le, "gloss": std(Color(0.012, 0.012, 0.014), 0.0, 0.10), "plastic": std(Color(0.028, 0.028, 0.03), 0.0, 0.62), "gap": std(Color(0.004, 0.004, 0.004), 0.0, 1.0), "chrome": std(Color(0.80, 0.81, 0.83), 1.0, 0.10), "alu": std(Color(0.45, 0.46, 0.48), 1.0, 0.36),
			"grille": tri("mesh", 9.0, Color(1.6, 1.6, 1.6), 0.4), "indic": std(Color(0.8, 0.3, 0.02), 0, 0.2), "interior": std(Color(0.035, 0.033, 0.033), 0, 0.8), "seat": tri("leather", 3.0, Color(0.55, 0.16, 0.10)), "rubber": std(Color(0.018, 0.018, 0.019), 0, 0.88), "rim": std(Color(0.30, 0.31, 0.33), 0.92, 0.26), "disc": std(Color(0.42, 0.40, 0.38), 0.9, 0.4), "caliper": std(Color(0.75, 0.04, 0.02), 0.1, 0.3),
			"carbon": tri("carbon", 7.0, Color.WHITE, 0.2), "plate": std(Color(0.8, 0.8, 0.77), 0, 0.5), "suit": std(Color(0.06, 0.08, 0.14), 0, 0.7), "helmet": std(Color(0.85, 0.86, 0.88), 0, 0.15)}
	return _mats

func setup(w: World, car_id: String, player: bool, cols: Array, low := false) -> void:
	world = w; id = car_id; is_player = player; s = Game.spec(id) if player else Game.CARS[id].duplicate(); if not s.has("brake"): s["brake"] = 1.0
	if not _scenes.has(id): _scenes[id] = load("res://assets/cars/%s.glb" % id)
	model = (_scenes[id] as PackedScene).instantiate(); add_child(model)
	paint_mat = ShaderMaterial.new(); paint_mat.shader = load("res://shaders/paint.gdshader"); paint_mat.set_shader_parameter("noise_tex", load("res://assets/tex/noise.png")); set_paint(cols)
	tail_mat = std(Color(0.35, 0.006, 0.006), 0, 0.12, Color(1.0, 0.03, 0.02), 0.5); head_mat = std(Color(0.9, 0.93, 1.0), 0, 0.2, Color(1.0, 0.96, 0.88), 1.2)
	var sh := shared(); var p2 := paint_mat.duplicate(); p2.set_shader_parameter("color", Color(0.02, 0.02, 0.024)); p2.set_shader_parameter("color2", Color(0.05, 0.05, 0.06))
	var p3 := paint_mat.duplicate() as ShaderMaterial; p3.set_shader_parameter("gap", 1.0); gap_mat = p3
	var parts := {}
	for m in model.find_children("*", "MeshInstance3D", true, false):
		var mi: MeshInstance3D = m; parts[String(mi.name)] = mi; mi.visibility_range_end = 0.0; mi.lod_bias = 6.0 if player else 0.6
		for i in mi.mesh.get_surface_count():
			var src := mi.mesh.surface_get_material(i); var n: String = src.resource_name.get_slice(".", 0) if src else ""
			var mm: Material = paint_mat if n == "paint" else (p2 if n == "paint2" else p3 if n == "gap" and String(mi.name) == "body" else (tail_mat if n == "tail" else (head_mat if n in ["head", "drl"] else sh.get(n))))
			if mm: mi.set_surface_override_material(i, mm)
		if low and String(mi.name) in ["steer"]: mi.visible = false
		if String(mi.name) in ["glass", "steer", "driver"] or String(mi.name).begins_with("cal"): mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	if not low: _plate.call_deferred()
	steer_wheel = parts.get("steer"); body_vis = parts["body"]
	mass = s.kg; gravity_scale = 1.0; can_sleep = false; continuous_cd = player; collision_layer = 2; collision_mask = 3; contact_monitor = true; max_contacts_reported = 4 if player else 2
	center_of_mass_mode = RigidBody3D.CENTER_OF_MASS_MODE_CUSTOM; linear_damp_mode = RigidBody3D.DAMP_MODE_REPLACE; angular_damp_mode = RigidBody3D.DAMP_MODE_REPLACE; linear_damp = 0.0; angular_damp = 0.25
	var pm := PhysicsMaterial.new(); pm.friction = 0.18; pm.bounce = 0.10; physics_material_override = pm
	var ab: AABB = body_vis.mesh.get_aabb(); var hh: float = s.h; var off: bool = id == "duna"; var lowy := 0.52 if off else 0.26
	center_of_mass = Vector3(0, 0.62 if off else 0.40, 0.0)
	var L: float = 2.28 * 2.0 if off else ab.size.z * 0.96; var c1 := CollisionShape3D.new(); var b1 := ConvexPolygonShape3D.new(); var pts := PackedVector3Array(); var by := hh * 0.66
	for sx in [-1, 1]:
		for sz in [-1, 1]: pts.append(Vector3(sx * 0.80, lowy + 0.14, sz * L * 0.5)); pts.append(Vector3(sx * 0.80, by, sz * L * 0.48)); pts.append(Vector3(sx * 0.93, lowy + 0.10, sz * L * 0.36)); pts.append(Vector3(sx * 0.93, by * 0.92, sz * L * 0.36)); pts.append(Vector3(sx * 0.86, lowy, sz * L * 0.32))
	b1.points = pts; c1.shape = b1; add_child(c1)
	var c2 := CollisionShape3D.new(); var b2 := BoxShape3D.new(); b2.size = Vector3(1.25, hh * 0.40, L * 0.38); c2.shape = b2; c2.position = Vector3(0, hh * 0.80, L * 0.03); add_child(c2)
	inertia = Vector3(mass * 1.55, mass * 1.75, mass * 0.55); inertia_y = inertia.y
	var fr := 1.65 if off else 2.25; K = mass * 0.25 * pow(TAU * fr, 2); CD = 2.0 * 0.42 * sqrt(K * mass * 0.25); S0 = mass * 9.81 * 0.25 / K
	for n in ["FL", "FR", "RL", "RR"]:
		var wm: MeshInstance3D = parts["wheel_" + n]; var cal: MeshInstance3D = parts["cal_" + n]; var hub := wm.position; var piv := Node3D.new(); piv.position = hub; add_child(piv)
		wm.reparent(piv, false); wm.position = Vector3.ZERO; cal.reparent(piv, false); cal.position = Vector3.ZERO
		wheels.append({"hub": hub, "R": hub.y, "piv": piv, "mesh": wm, "front": n[0] == "F", "x": 0.0, "px": 0.0, "spin": 0.0, "slip": 0.0, "on": false, "pos": Vector3.ZERO, "n": Vector3.UP, "load": 0.0, "surf": 0, "lat": 0.0})
	p3.set_shader_parameter("hubs", Vector4(-wheels[0].hub.z, wheels[2].hub.z, wheels[0].R, wheels[0].R + 0.13))
	body_entered.connect(_on_body)

func set_paint(c: Array) -> void:
	paint_mat.set_shader_parameter("color", c[0]); paint_mat.set_shader_parameter("color2", c[1])
	if gap_mat: gap_mat.set_shader_parameter("color", c[0]); gap_mat.set_shader_parameter("color2", c[1])

func place(p: Vector3, dir: Vector3, v := 0.0) -> void:
	dir.y = 0; dir = dir.normalized(); var n := world.normal(p.x, p.z); var f := (dir - n * dir.dot(n)).normalized(); var b := Basis(f.cross(n).normalized() , n, -f).orthonormalized()
	global_transform = Transform3D(b, p + n * 0.06); linear_velocity = f * v; angular_velocity = Vector3.ZERO; gear = 1
	for w in wheels: w.px = 0.0; w.x = 0.0
	reset_physics_interpolation()

func _on_body(o: Node) -> void:
	hit.emit(damage_shake, o, global_position)

var _last_v := Vector3.ZERO
func _physics_process(dt: float) -> void:
	if world == null: return
	if rail: _rail_step(dt); return
	if freeze: return
	var tr := global_transform; var B := tr.basis; var up := B.y; var fw := -B.z; var right := B.x; var v := linear_velocity
	var dv := (v - _last_v).length(); _last_v = v; damage_shake = dv if dv > 2.2 else 0.0
	speed = v.length(); fwd_speed = v.dot(fw); var vlat := v.dot(right); var av := absf(fwd_speed)
	slip_angle = atan2(vlat, maxf(av, 2.0)) if speed > 3.0 else 0.0
	# --- gearbox
	var top: float = s.top / 3.6; var P: float = s.hp * 745.7 * boost * 1.22; var rev := brake > 0.1 and throttle < 0.1 and fwd_speed < 1.2 and not locked
	shift_t = maxf(0.0, shift_t - dt); var gv: float = GEARS[gear - 1] * top; var rf := clampf(av / gv, 0.0, 1.15)
	if shift_t <= 0.0 and grounded > 0:
		if gear < 6 and ((rf > 0.965 and throttle > 0.1) or rf > 1.0): gear += 1; shift_t = 0.16
		elif gear > 1 and av < GEARS[gear - 2] * top * 0.74: gear -= 1; shift_t = 0.10
	gv = GEARS[gear - 1] * top; rf = clampf(av / gv, 0.0, 1.12)
	var rpm_t := clampf(maxf(rf, 0.13 + throttle * (0.25 + 0.55 * wheelspin if gear == 1 else 0.10) + wheelspin * 0.22), 0.12, 1.03)
	if locked: rpm_t = 0.14 + throttle * 0.72
	rpm = lerpf(rpm, rpm_t, 1.0 - exp(-dt * 14.0))
	var tc := (0.72 + 0.62 * rf - 0.50 * rf * rf); var Fe := 0.0
	if not locked and shift_t <= 0.0 and rf < 1.10: Fe = throttle * P * tc / maxf(gv * 0.88, 5.0)
	if rev: Fe = -brake * mass * 5.5 * clampf(1.0 - absf(fwd_speed) / 14.0, 0.0, 1.0)
	var br := 0.0 if rev else brake
	if locked: br = 1.0
	# --- steering with speed-sensitive lock and counter-steer help
	var mu0: float = s.grip * 1.32; var g_eff: float = (SURF_GRIP[surf] if surf == 0 or surf == 4 else SURF_GRIP[surf] * s.off / 0.80) * (1.0 - 0.17 * world.wet if surf in [0, 4] else 1.0)
	var maxs := clampf(atan(2.65 * mu0 * g_eff * 9.81 * 1.30 / maxf(av * av, 1.0)) + 0.13, 0.0, 0.60)
	var tgt := -steer * maxs; var help: float = [0.25, 0.62, 0.85][assist]
	if fwd_speed > 5.0: tgt -= clampf(slip_angle - clampf(slip_angle, -0.13, 0.13), -0.6, 0.6) * help * 1.15
	tgt = clampf(tgt, -0.65, 0.65); steer_angle = lerpf(steer_angle, tgt, 1.0 - exp(-dt * 11.0))
	# --- wheels
	var space := get_world_3d().direct_space_state; var com := tr * center_of_mass; grounded = 0; skid = 0.0; var spin_sum := 0.0; var m4 := mass * 0.25; var surf_sum := -1; var rh: float = 0.32
	var travel := 0.16 if id == "duna" else 0.09; var droop := 0.20 if id == "duna" else 0.12
	for w in wheels:
		var hub: Vector3 = w.hub; var R: float = w.R; var from := tr * Vector3(hub.x, hub.y + rh, hub.z); var L := rh + R + droop
		var q := PhysicsRayQueryParameters3D.create(from, from - up * L, 1); var r := space.intersect_ray(q); w.on = not r.is_empty()
		if not w.on: w.x = lerpf(w.x, -droop, 0.2); w.slip = 0.0; w.load = 0.0; w.px = w.x; w.spin += (fwd_speed / R + throttle * 12.0 * (0.0 if w.front else 1.0)) * dt; w.lat = 0.0; continue
		var hp: Vector3 = r.position; var hn: Vector3 = r.normal; var d := (from - hp).length(); var x: float = rh + R - d            # >0 compressed
		if hn.dot(up) < 0.35: w.on = false; continue
		grounded += 1; w.pos = hp; w.n = hn; w.x = clampf(x, -droop, travel); var xv: float = (x - w.px) / dt; w.px = x; xv = clampf(xv, -3.0, 3.0)
		var N := K * (x + S0) + CD * xv * (1.0 if xv > 0.0 else 1.25)
		if x > travel: N += (x - travel) * K * 6.0
		N = clampf(N, 0.0, mass * 9.81 * 2.6); w.load = N; apply_force(up * N, hp - tr.origin)
		var sf: int = world.surface(hp.x, hp.z); w.surf = sf; surf_sum = maxi(surf_sum, sf) if surf_sum < 0 or not w.front else surf_sum
		var ang: float = steer_angle if w.front else 0.0; var wf := fw.rotated(up, ang); wf = (wf - hn * wf.dot(hn)).normalized(); var wr := wf.cross(hn)
		var pv := v + angular_velocity.cross(hp - com); var vf := pv.dot(wf); var vr := pv.dot(wr)
		var grip: float = SURF_GRIP[sf]; if sf in [1, 2, 3]: grip *= s.off / 0.80
		if sf == 0 or sf == 4: grip *= 1.0 - 0.17 * world.wet
		var Nl: float = minf(N, m4 * 9.81 * 1.7) + 0.045 * speed * speed * mass / 1400.0 * s.grip
		var mu: float = mu0 * grip * (1.0 if w.front else 1.05); var cap: float = mu * Nl; var capx := cap * 1.30
		# longitudinal
		var share: float = (s.drive if w.front else 1.0 - s.drive) * 0.5; var Fx := Fe * share; var spin := 0.0; var lock := false
		if br > 0.0 and av > 0.3: Fx -= signf(vf) * minf(br * mass * 9.81 * 1.55 * s.brake * (0.31 if w.front else 0.19), capx * (0.96 if assist > 0 else 1.05) )
		if handbrake and not w.front and not locked: Fx = -signf(vf) * cap * 0.52 if absf(vf) > 0.5 else 0.0; lock = true
		Fx -= vf * N * SURF_ROLL[sf] * (0.10 if sf < 1 else 0.055)
		if absf(vf) < 0.6 and throttle < 0.05 and not rev: Fx = clampf(-vf * m4 / dt * 0.4, -cap, cap)
		var tcs: float = [1.6, 1.12, 0.94][assist]
		if absf(Fx) > capx * tcs and not lock: spin = clampf(absf(Fx) / maxf(capx, 1.0) - tcs, 0.0, 1.0); Fx = signf(Fx) * capx * lerpf(minf(tcs, 1.0), 0.86, minf(spin * 2.0, 1.0))
		# lateral
		var pk := 0.125 if sf in [0, 4] else 0.20; var al := atan2(vr, absf(vf) + 1.4); var xa := absf(al) / pk; var cv := xa * (2.0 - xa) if xa < 1.0 else maxf(0.80, 1.0 - 0.055 * (xa - 1.0))
		var fyc: float = cap * cv * sqrt(maxf(0.12, 1.0 - 0.80 * pow(clampf(Fx / maxf(capx, 1.0), -1, 1), 2)))
		if lock: fyc *= 0.50
		var need := -vr * m4 / dt * 0.42; var Fy := clampf(need, -fyc, fyc)
		apply_force(wf * Fx + wr * Fy, hp + up * (0.24 if absf(slip_angle) < 0.5 else 0.12) - tr.origin)
		w.lat = Fy / maxf(cap, 1.0); var sl := clampf((xa - 1.25) * 0.55, 0.0, 1.0) * clampf(absf(vr) / 3.0, 0.0, 1.0); sl = maxf(sl, spin * (1.0 if speed < 45 else 0.3)); if lock and av > 3.0: sl = maxf(sl, 0.8)
		if br > 0.85 and av > 12.0 and not locked: sl = maxf(sl, 0.30)
		w.slip = lerpf(w.slip, sl, 0.35); skid = maxf(skid, w.slip); spin_sum = maxf(spin_sum, spin)
		w.spin += (0.0 if lock else (vf / R) * (1.0 + spin * 1.2 if absf(vf) > 2.0 else 1.0) + (spin * 38.0 * signf(Fe) if absf(vf) < 12.0 else 0.0)) * dt
	wheelspin = lerpf(wheelspin, spin_sum, 0.2)
	if surf_sum >= 0: surf = surf_sum
	# --- body forces
	var cd := P * 0.80 / pow(top, 3); apply_central_force(-v * speed * cd * (1.0 - 0.35 * draft)); draft = maxf(0.0, draft - dt * 2.0)
	if grounded >= 2:
		air_time = 0.0; var yaw := angular_velocity.dot(up); var hold: float = [0.25, 0.6, 1.2][assist]; var over := maxf(0.0, absf(slip_angle) - 0.62)
		apply_torque(-up * yaw * inertia_y * (hold + (1.2 if handbrake else 0.0) * 0.0 + over * 3.0))
		# drift assist: throttle keeps the slide at a playful angle instead of spinning out
		if absf(slip_angle) > 0.12 and speed > 8.0 and assist > 0: apply_central_force(v.normalized() * throttle * mass * 2.6 * clampf(absf(slip_angle) * 1.8, 0, 1)); apply_torque(up * inertia_y * (-slip_angle) * (0.0 if absf(slip_angle) < 0.75 else 3.2))
		if handbrake and absf(steer) > 0.2 and speed > 7.0: apply_torque(up * inertia_y * -steer * 1.5)
	else:
		air_time += dt; var tilt := up.cross(Vector3.UP); apply_torque(tilt * mass * 4.2 - angular_velocity * mass * 1.3)
	# anti-tumble: a nose dive into a bank must not stand the car on its bumper
	var gn: Vector3 = world.normal(tr.origin.x, tr.origin.z); var lean := acos(clampf(up.dot(gn), -1.0, 1.0))
	if lean > 0.55 and tr.origin.y - world.h(tr.origin.x, tr.origin.z) < 4.0:
		var ax := up.cross(gn); ax = ax.normalized() if ax.length() > 0.05 else fw; apply_torque(ax * mass * 11.0 * (lean - 0.40) - (angular_velocity - up * angular_velocity.dot(up)) * mass * 2.6)
	# dirt builds up off road, rain washes it off
	if surf in [1, 2, 3] and grounded > 0: dirt = minf(1.0, dirt + dt * speed * 0.0009)
	if world.raining > 0.3: dirt = maxf(0.0, dirt - dt * 0.02)
	_visuals(dt, br)

const PLATES := {"tuono": "MF 026 RS", "classica": "CM 1963", "duna": "DUNA 4X4", "bisonte": "V8 BISON", "kaze": "KZ 3000", "falco": "FALCO LM"}
func _plate() -> void:
	for mi: MeshInstance3D in model.find_children("*", "MeshInstance3D", true, false):
		for si in mi.mesh.get_surface_count():
			var src := mi.mesh.surface_get_material(si)
			if src == null or src.resource_name.get_slice(".", 0) != "plate": continue
			var vs: PackedVector3Array = mi.mesh.surface_get_arrays(si)[Mesh.ARRAY_VERTEX]; var b := AABB(vs[0], Vector3.ZERO)
			for v in vs: b = b.expand(v)
			var l := Label3D.new(); l.text = PLATES.get(id, "MF 026"); l.font = load("res://assets/fonts/Exo2.ttf"); l.font_size = 64; l.outline_size = 0; l.modulate = Color(0.03, 0.05, 0.16); l.pixel_size = 0.00125; l.shaded = true; l.double_sided = false; l.position = Vector3(0, b.get_center().y, b.end.z + 0.004); l.visibility_range_end = 25.0; mi.add_child(l)

var _lt := 0.0
func _visuals(dt: float, br: float) -> void:
	for w in wheels:
		var p: Node3D = w.piv; p.position = Vector3(w.hub.x, w.hub.y + w.x + 0.035, w.hub.z); p.rotation = Vector3(0, steer_angle if w.front else 0.0, 0)
		w.spin = fposmod(w.spin, TAU * 64.0); (w.mesh as Node3D).rotation = Vector3(-w.spin, 0, 0)
	if steer_wheel and is_player: steer_wheel.rotation.z = steer_angle * 5.0
	_lt -= dt
	if _lt < 0.0:
		_lt = 0.10; var n: float = world.night; tail_mat.emission_energy_multiplier = (3.6 if br > 0.05 and not locked else (0.25 + 1.3 * n)); head_mat.emission_energy_multiplier = 0.9 + 4.5 * maxf(n, world.raining * 0.4)
		paint_mat.set_shader_parameter("dirt", dirt); paint_mat.set_shader_parameter("wetness", world.wet)

# ------------------------------------------------------------------ rail mode
func start_rail(pts: PackedVector3Array, i: int, spd: float, loop := false, lateral := 0.0) -> void:
	rail = true; rail_pts = pts; rail_i = i; rail_s = 0.0; rail_speed = spd; rail_target = spd; rail_loop = loop; rail_off = lateral; rail_done = false; freeze_mode = RigidBody3D.FREEZE_MODE_KINEMATIC; freeze = true; _rail_apply(0.016); reset_physics_interpolation()
func stop_rail() -> void:
	if not rail: return
	rail = false; freeze = false; linear_velocity = -global_basis.z * rail_speed; angular_velocity = Vector3.ZERO; _last_v = linear_velocity
	for w in wheels: w.px = 0.0
func _rp(i: int) -> Vector3: var n := rail_pts.size(); return rail_pts[posmod(i, n)] if rail_loop else rail_pts[clampi(i, 0, n - 1)]
func _rail_step(dt: float) -> void:
	rail_speed = move_toward(rail_speed, rail_target, dt * (7.0 if rail_target > rail_speed else 14.0)); rail_s += rail_speed * dt
	while true:
		var L := _rp(rail_i).distance_to(_rp(rail_i + 1))
		if rail_s < L: break
		if not rail_loop and rail_i >= rail_pts.size() - 2: rail_done = true; rail_s = L; break
		rail_s -= L; rail_i += 1
	_rail_apply(dt)
func _rail_apply(dt: float) -> void:
	var a := _rp(rail_i); var b := _rp(rail_i + 1); var L := maxf(a.distance_to(b), 0.01); var t := clampf(rail_s / L, 0, 1)
	var z := _rp(rail_i - 1); var c := _rp(rail_i + 2)
	var p := a.cubic_interpolate(b, z, c, t); var d := ((b - z).normalized().lerp((c - a).normalized(), t)); d.y = 0; d = d.normalized()
	var r := Vector3(-d.z, 0, d.x); p += r * rail_off; p.y = world.h(p.x, p.z); var n := world.normal(p.x, p.z); var f := (d - n * d.dot(n)).normalized(); var bs := Basis(f.cross(n), n, -f).orthonormalized()
	var np := p + n * 0.02; linear_velocity = (np - global_position) / maxf(dt, 0.001) if dt > 0.01 else f * rail_speed; global_transform = Transform3D(bs, np); speed = rail_speed; fwd_speed = speed; grounded = 4; rpm = 0.35 + 0.4 * fmod(speed / 14.0, 1.0); steer_angle = clampf(-d.signed_angle_to((c - b).normalized() * Vector3(1, 0, 1), Vector3.UP) * -1.0, -0.4, 0.4); surf = 0
	for w in wheels: w.x = 0.0; w.on = true; w.slip = 0.0; w.spin += rail_speed / w.R * dt; w.pos = np
	skid = 0.0; _visuals(dt, 1.0 if rail_target < rail_speed - 2.0 else 0.0)
