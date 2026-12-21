class_name Fx extends Node3D
## Skid marks (ring-buffer MultiMesh), tyre smoke / dust / spray, sparks, breakable debris, driving line.
var world: World; var marks: MultiMesh; var mi_ := 0; var last := {}
var puffs := {}; var sparks: GPUParticles3D; var debris: Array = []; var line: MultiMesh; var line_mi: MultiMeshInstance3D; var rmarks := 700
var bmesh_: BoxMesh

func setup(w: World) -> void:
	world = w; process_mode = Node.PROCESS_MODE_PAUSABLE
	var q := PlaneMesh.new(); q.size = Vector2(1, 1); var s := Shader.new()
	s.code = "shader_type spatial;\nrender_mode blend_mix, depth_draw_never, shadows_disabled, specular_disabled;\nvarying float a; varying float k;\nvoid vertex(){ a = INSTANCE_CUSTOM.x; k = INSTANCE_CUSTOM.y; }\nvoid fragment(){ float e = smoothstep(0.0,0.25,UV.x)*smoothstep(1.0,0.75,UV.x); float rib = 0.75+0.25*sin(UV.x*25.0); ALBEDO = mix(vec3(0.012), vec3(0.10,0.07,0.05), k); ALPHA = a*e*rib; ROUGHNESS = 0.7; }"
	var m := ShaderMaterial.new(); m.shader = s; m.render_priority = 1; q.material = m
	marks = MultiMesh.new(); marks.transform_format = MultiMesh.TRANSFORM_3D; marks.use_custom_data = true; marks.mesh = q; marks.instance_count = rmarks
	for i in rmarks: marks.set_instance_transform(i, Transform3D(Basis().scaled(Vector3.ONE * 0.001), Vector3(0, -90, 0))); marks.set_instance_custom_data(i, Color(0, 0, 0))
	var mi := MultiMeshInstance3D.new(); mi.multimesh = marks; mi.custom_aabb = AABB(Vector3(-3000, -200, -3000), Vector3(6000, 900, 6000)); mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF; mi.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF; add_child(mi)
	sparks = _emitter(40, 0.45, 0.03, Color(1.0, 0.7, 0.25), 7.0, 2.0, true); sparks.one_shot = true; sparks.explosiveness = 0.95; sparks.emitting = false
	bmesh_ = BoxMesh.new(); bmesh_.size = Vector3(0.5, 0.12, 0.12)
	# driving line chevrons
	var lq := PlaneMesh.new(); lq.size = Vector2(1.9, 2.4); var ls := Shader.new(); ls.code = "shader_type spatial;\nrender_mode unshaded, blend_mix, depth_draw_never, shadows_disabled, fog_disabled;\nuniform sampler2D tex : source_color, filter_linear_mipmap;\nvarying vec3 c; varying float a;\nvoid vertex(){ c = INSTANCE_CUSTOM.rgb; a = INSTANCE_CUSTOM.a; }\nvoid fragment(){ ALBEDO = c * 1.6; ALPHA = texture(tex, UV).a * a; }"
	var lm := ShaderMaterial.new(); lm.shader = ls; lm.set_shader_parameter("tex", load("res://assets/ui/chev.png")); lm.render_priority = 2; lq.material = lm; line = MultiMesh.new(); line.transform_format = MultiMesh.TRANSFORM_3D; line.use_custom_data = true; line.mesh = lq; line.instance_count = 34
	line_mi = MultiMeshInstance3D.new(); line_mi.multimesh = line; line_mi.custom_aabb = AABB(Vector3(-3000, -200, -3000), Vector3(6000, 900, 6000)); line_mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF; line_mi.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF; line_mi.visible = false; add_child(line_mi)

func _emitter(n: int, life: float, size: float, col: Color, vel: float, grav: float, add := false) -> GPUParticles3D:
	var p := GPUParticles3D.new(); p.amount = n; p.lifetime = life; p.local_coords = false; p.emitting = false; p.visibility_aabb = AABB(Vector3(-12, -4, -12), Vector3(24, 14, 24)); p.fixed_fps = 30; p.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF; p.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF
	var pm := ParticleProcessMaterial.new(); pm.direction = Vector3(0, 1, 0); pm.spread = 55; pm.initial_velocity_min = vel * 0.4; pm.initial_velocity_max = vel; pm.gravity = Vector3(0, -grav * 4.0 if add else grav * 0.12, 0); pm.damping_min = 0.6; pm.damping_max = 1.4; pm.angle_min = 0; pm.angle_max = 360; pm.angular_velocity_min = -50; pm.angular_velocity_max = 50
	if not add:
		var cv := Curve.new(); cv.max_value = 5.0; cv.add_point(Vector2(0, 0.7)); cv.add_point(Vector2(1, 4.2)); var ct := CurveTexture.new(); ct.curve = cv; pm.scale_curve = ct
		var g := Gradient.new(); g.set_color(0, Color(1, 1, 1, 0.0)); g.add_point(0.07, Color(1, 1, 1, 0.80)); g.add_point(0.45, Color(1, 1, 1, 0.42)); g.set_color(g.get_point_count() - 1, Color(1, 1, 1, 0)); var gt := GradientTexture1D.new(); gt.gradient = g; pm.color_ramp = gt
	pm.color = col; p.process_material = pm; var q := QuadMesh.new(); q.size = Vector2(size, size if not add else size * 5.0); var m := StandardMaterial3D.new(); m.billboard_mode = BaseMaterial3D.BILLBOARD_PARTICLES; m.billboard_keep_scale = true; m.transparency = BaseMaterial3D.TRANSPARENCY_ALPHA; m.vertex_color_use_as_albedo = true; m.vertex_color_is_srgb = true; m.shading_mode = BaseMaterial3D.SHADING_MODE_UNSHADED if add else BaseMaterial3D.SHADING_MODE_PER_VERTEX
	if add: m.blend_mode = BaseMaterial3D.BLEND_MODE_ADD
	else: m.albedo_texture = load("res://assets/ui/smoke.png"); m.disable_receive_shadows = true
	q.material = m; p.draw_pass_1 = q; add_child(p); return p

func attach(car: Car) -> void:
	var L := []
	for i in 2: L.append(_emitter([14, 26, 38, 46][Game.set_.quality], 1.7, 0.66, Color.WHITE, 1.4, 1.0))
	puffs[car] = L
func detach(car) -> void:
	if puffs.has(car):
		for p in puffs[car]: p.queue_free()
		puffs.erase(car)
	for i in 4: last.erase([car, i])

func tick(car: Car) -> void:
	for i in 4:
		var w: Dictionary = car.wheels[i]; var key := [car, i]; var hard: bool = w.surf == 0 or w.surf == 4; var soft: bool = w.on and not hard and car.speed > 3.0
		if w.on and (w.slip > 0.22 or soft):
			var p: Vector3 = w.pos + w.n * (0.062 if hard else 0.055)
			if last.has(key):
				var a: Vector3 = last[key]; var d := p - a; var L := d.length()
				if L > 0.55:
					if L < 4.0:
						var f := d / L; var sd := f.cross(w.n).normalized(); var wd := 0.27 if car.id != "duna" else 0.34
						marks.set_instance_transform(mi_, Transform3D(Basis(sd * wd, w.n, -f * (L + 0.05)), (a + p) * 0.5)); marks.set_instance_custom_data(mi_, Color(clampf(w.slip * 0.85, 0.15, 0.75) if hard else 0.30, 0.0 if hard else 1.0, 0, 0)); mi_ = (mi_ + 1) % rmarks
					last[key] = p
			else: last[key] = p
		else: last.erase(key)
	if puffs.has(car):
		for k in 2:
			var w: Dictionary = car.wheels[2 + k]; var e: GPUParticles3D = puffs[car][k]; var hard: bool = w.surf == 0 or w.surf == 4; var on := false; var c := Color(0.92, 0.92, 0.94, 0.65); var amt := 1.0
			if w.on:
				if hard and world.wet > 0.4: on = car.speed > 9.0; c = Color(0.72, 0.77, 0.82, 0.30); amt = clampf(car.speed / 40.0, 0.3, 1.0)
				elif hard: on = w.slip > 0.30; amt = clampf(w.slip * 1.1, 0.3, 1.0); c.a = 0.85 * clampf(w.slip + 0.3, 0, 1)
				else: on = car.speed > 5.0; amt = clampf(car.speed / 25.0 + w.slip, 0.25, 1.0); c = [Color(1, 1, 1), Color(0.93, 0.79, 0.64, 0.90), Color(0.98, 0.91, 0.78, 0.85), Color(0.84, 0.77, 0.62, 0.60), Color(1, 1, 1)][w.surf]
			c = c.darkened(world.night * 0.75); e.emitting = on; e.amount_ratio = amt; (e.process_material as ParticleProcessMaterial).color = c; (e.process_material as ParticleProcessMaterial).scale_min = 1.0 if hard else 1.3; (e.process_material as ParticleProcessMaterial).scale_max = 1.35 if hard else 2.1; e.global_position = w.pos + Vector3(0, 0.12, 0)
			(e.process_material as ParticleProcessMaterial).direction = (car.linear_velocity * -0.02 + Vector3(0, 1, 0)).normalized()

func spark(p: Vector3) -> void: sparks.global_position = p; sparks.restart(); sparks.emitting = true

const DEB := {"wood": Color(0.30, 0.19, 0.11), "green": Color(0.16, 0.26, 0.09), "metal": Color(0.55, 0.57, 0.60), "pink": Color(0.8, 0.06, 0.34), "hay": Color(0.72, 0.55, 0.25), "orange": Color(0.9, 0.3, 0.03)}
func burst(type: String, p: Vector3, vel: Vector3) -> void:
	var k := "wood"
	if type.begins_with("cactus") or type in ["agave", "prickly"]: k = "green"
	elif type in ["chevron", "lamp", "flagpole"]: k = "metal"
	elif type in ["bonus", "umbrella", "stall"]: k = "pink"
	elif type == "hay": k = "hay"
	elif type in ["cone", "tyres"]: k = "orange"
	var n := 7 if type != "bonus" else 14
	for i in n:
		var b: MeshInstance3D
		if debris.size() > 46: b = debris[0][0]; debris.remove_at(0)
		else: b = MeshInstance3D.new(); b.mesh = bmesh_; b.material_override = StandardMaterial3D.new(); b.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF; add_child(b)
		(b.material_override as StandardMaterial3D).albedo_color = DEB[k].lightened(randf() * 0.25); b.scale = Vector3(randf_range(0.5, 1.7), randf_range(0.6, 2.0), randf_range(0.6, 2.0)); b.global_position = p + Vector3(randf_range(-0.6, 0.6), randf_range(0.3, 1.7), randf_range(-0.6, 0.6)); b.visible = true
		debris.append([b, vel * randf_range(0.5, 1.05) + Vector3(randf_range(-4, 4), randf_range(2, 7), randf_range(-4, 4)), Vector3(randf_range(-9, 9), randf_range(-9, 9), randf_range(-9, 9)), 3.2])

func _process(dt: float) -> void:
	for i in range(debris.size() - 1, -1, -1):
		var d: Array = debris[i]; var b: MeshInstance3D = d[0]; d[1].y -= 13.0 * dt; b.global_position += d[1] * dt; b.rotation += d[2] * dt; d[3] -= dt; var g := world.h(b.global_position.x, b.global_position.z) + 0.08
		if b.global_position.y < g: b.global_position.y = g; d[1] = Vector3(d[1].x * 0.6, absf(d[1].y) * 0.35, d[1].z * 0.6); d[2] *= 0.5
		if d[3] <= 0.0: b.visible = false; b.queue_free(); debris.remove_at(i)

func show_line(pts: PackedVector3Array, i0: int, loop: bool, spd: float, grip: float) -> void:
	line_mi.visible = pts.size() > 3
	if not line_mi.visible: return
	var n := pts.size(); var c := 0; var i := i0 + 1; var acc := 0.0
	while c < line.instance_count:
		if not loop and i >= n - 2: break
		var a := pts[posmod(i, n)]; var b := pts[posmod(i + 1, n)]; var d := b - a; var L := d.length(); if L < 0.1: i += 1; continue
		var y := world.h(a.x, a.z); var f := d / L; var up := world.normal(a.x, a.z); f = (f - up * f.dot(up)).normalized(); acc += L
		# colour: how much braking the next corner asks for
		var vmax := 99.0; var run := acc
		for k in range(0, 14, 2):
			var p0 := pts[posmod(i + k - 2, n)] if loop else pts[clampi(i + k - 2, 0, n - 1)]; var p1 := pts[posmod(i + k, n)] if loop else pts[clampi(i + k, 0, n - 1)]; var p2 := pts[posmod(i + k + 2, n)] if loop else pts[clampi(i + k + 2, 0, n - 1)]
			var ang := absf(Vector2(p1.x - p0.x, p1.z - p0.z).angle_to(Vector2(p2.x - p1.x, p2.z - p1.z))); var R := 12.0 / maxf(ang, 0.004); var vc := sqrt(grip * 12.5 * R); vmax = minf(vmax, sqrt(vc * vc + 2.0 * 9.5 * (run + k * 6.0) * 0.55))
		var t := clampf((spd - vmax) / 9.0, -1, 1); var col := Color(0.12, 0.72, 1.0).lerp(Color(1.0, 0.85, 0.1), clampf(t + 1.0, 0, 1)) if t < 0 else Color(1.0, 0.85, 0.1).lerp(Color(1.0, 0.08, 0.12), t)
		line.set_instance_transform(c, Transform3D(Basis(f.cross(up).normalized(), up, -f), Vector3(a.x, y + 0.13, a.z))); line.set_instance_custom_data(c, Color(col.r, col.g, col.b, 0.85 * smoothstep(0.0, 4.0, c) * smoothstep(34.0, 24.0, c))); c += 1; i += 1
	for k in range(c, line.instance_count): line.set_instance_custom_data(k, Color(0, 0, 0, 0))
