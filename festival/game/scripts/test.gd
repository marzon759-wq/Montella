class_name Test extends RefCounted
## Command-line automation (godot ... -- --shot=... / --race=... ); does nothing in a normal run.
static var ap_path := PackedVector3Array(); static var ap_i := 0
static func arg(k: String, d := "") -> String:
	for a in OS.get_cmdline_user_args(): if a.begins_with("--" + k + "="): return a.split("=", true, 1)[1]
	return d
static func start(m) -> void:
	var a := OS.get_cmdline_user_args()
	if a.is_empty(): return
	Game.headless_test = true
	if arg("shots") != "": await shots(m)
	elif arg("race") != "": await races(m)
	elif arg("ui") != "": await ui(m)
	elif arg("phys") != "": await phys(m)
	m.get_tree().quit()
static func frames(m, n: int) -> void: for i in n: await m.get_tree().process_frame
static func save(m, n: String) -> void: await RenderingServer.frame_post_draw; m.get_viewport().get_texture().get_image().save_png("/tmp/x/s_%s.png" % n); print("shot ", n, " draws=", RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_DRAW_CALLS_IN_FRAME), " tris=", RenderingServer.get_rendering_info(RenderingServer.RENDERING_INFO_TOTAL_PRIMITIVES_IN_FRAME))
## --shots=name:x,z,heading,hour,rain,car,speed;...
static func shots(m) -> void:
	Game.set_.quality = int(arg("q", "2")); m.apply_quality(); m.drive(); m.hud.visible = arg("hud", "0") == "1"
	for s in arg("shots").split(";"):
		var nm := s.get_slice(":", 0); var v := s.get_slice(":", 1).split(","); var x := float(v[0]); var z := float(v[1]); var hd := deg_to_rad(float(v[2])); var id: String = v[5] if v.size() > 5 else m.car.id; var sp := float(v[6]) if v.size() > 6 else 0.0
		var i: int = m.world.astar.get_closest_point(Vector3(x, m.world.h(x, z), z)); var p: Vector3 = m.world.astar.get_point_position(i) if nm[0] != "_" else Vector3(x, 0, z); var d := Vector3(sin(hd), 0, -cos(hd))
		if nm[0] != "_": var e: Vector3 = m.world.astar.get_point_position(m.adj[i][0]) - p; d = e if e.dot(d) > 0 else -e
		p.y = m.world.h(p.x, p.z); if id != m.car.id: m.spawn_car(id, p, d)
		m.car.place(p, d, sp); m.world.set_time(float(v[3])); m.world.set_weather(float(v[4]), true); m.world.update_lod(p); m.cam_snap = true; m.world.sky_timer = 0.0
		if v.size() > 7: m.cam_mode = int(v[7])
		if v.size() > 8: m.state = "photo"; m.orbit = Vector2(float(v[8]), float(v[9])); m.orbit_d = float(v[10])
		else: m.state = "drive"
		print("t ", Time.get_ticks_msec()); await frames(m, int(arg("n", "10"))); await save(m, nm)
static func races(m) -> void:
	m.auto = true; Game.current = arg("car", "tuono"); Game.set_.diff = int(arg("diff", "1")); var shot := arg("shot") != ""; Engine.time_scale = float(arg("ts", "1")); Engine.max_physics_steps_per_frame = 60; Engine.max_fps = 0; Engine.physics_ticks_per_second = int(60 * Engine.time_scale)
	if not shot: m.get_viewport().disable_3d = true
	for r in arg("race").split(","):
		m.start_race(int(r)); await m.get_tree().create_timer(1.0).timeout; var T := 0.0; var off := 0.0; var mx := 0.0; var k := 0; var rs := 0
		while m.race.state != "done" and T < 420.0:
			await m.get_tree().physics_frame; T += 1.0 / 60.0; mx = maxf(mx, m.car.speed)
			if m.race.state == "run" and int(T * 60) % int(arg("every", "600")) == 0:
				print("  t=%.0f i=%d/%d v=%.0f pos=%d y=%.1f surf=%d rail=%d" % [T, m.race.prog[m.car][0], m.race.pts.size(), m.car.speed * 3.6, m.race.place_, m.car.global_position.y - m.world.h(m.car.global_position.x, m.car.global_position.z), m.car.surf, m.race.rivals.filter(func(c): return c.rail).size()])
				if shot: await save(m, "race%s_%d" % [r, k]); k += 1
		print("RACE ", m.race.def.id, " state=", m.race.state, " place=", m.race.place_, " time=%.1f" % m.race.time, " vmax=%.0f" % (mx * 3.6), " rivals=", m.race.rivals.map(func(c): return "%d%%" % int(100 * m.race.prog[c][2] / (m.race.total * m.race.laps)))); m.finish_t = -1.0; m.race.end(); await frames(m, 3)
static func ui(m) -> void:
	Game.set_.quality = 1; m.apply_quality(); Game.set_.lang = int(arg("lang", "0")); await frames(m, 12); await save(m, "ui_menu"); m.to_garage(); await frames(m, 8); await save(m, "ui_garage"); m.hud.show_events(); await frames(m, 5); await save(m, "ui_events"); m.hud.show_settings(); await frames(m, 5); await save(m, "ui_settings"); m.drive(); await frames(m, 20); m._skill("drift", 900); m._skill("near", 160); await frames(m, 6); await save(m, "ui_drive"); m.hud.show_map(); await frames(m, 6); await save(m, "ui_map"); m.pause(true); await frames(m, 5); await save(m, "ui_pause"); m.pause(false); m.hud.show_result({"pos": 1, "time": 83.42, "credits": 900, "xp": 990, "rec": true, "stars": 3, "name": "Festival Turu", "n": 8}); await frames(m, 50); await save(m, "ui_result")
static func phys(m) -> void:
	m.auto = true; m.get_viewport().disable_3d = true
	for id in Game.ORDER:
		Game.current = id; m.state = "x"; m.spawn_car(id, Vector3(-960, m.world.h(-960, 0), 0), Vector3.FORWARD); var c: Car = m.car; var i: int = m.world.astar.get_closest_point(Vector3(1000, 40, 250)); c.world = m.world
		# flat test pad high above the map
		var pad := StaticBody3D.new(); var cs := CollisionShape3D.new(); var b := BoxShape3D.new(); b.size = Vector3(400, 2, 6000); cs.shape = b; pad.add_child(cs); m.add_child(pad); pad.position = Vector3(0, 999, 0); c.global_transform = Transform3D(Basis(), Vector3(0, 1000.1, 2900)); c.linear_velocity = Vector3.ZERO; c.reset_physics_interpolation(); for k in 60: await m.get_tree().physics_frame
		var rest := c.global_position.y - 1000.0; c.throttle = 1.0; var t := 0.0; var t100 := 0.0; var t200 := 0.0; var out := ""
		while t < 30.0 and c.global_position.z > -2500:
			await m.get_tree().physics_frame; t += 1.0 / 60
			if t100 == 0 and c.speed > 27.78: t100 = t
			if t200 == 0 and c.speed > 55.5: t200 = t
		out = "%s rest=%.3f 0-100=%.1f 0-200=%.1f v30=%.0f" % [id, rest, t100, t200, c.speed * 3.6]
		c.global_position = Vector3(0, 1000.05, 2000); c.global_basis = Basis(); c.linear_velocity = Vector3(0, 0, -27.8); c.angular_velocity = Vector3.ZERO; c.throttle = 0; c.brake = 1.0; var z0 := 2000.0; t = 0
		while c.speed > 0.5 and t < 9: await m.get_tree().physics_frame; t += 1.0 / 60
		out += " brk100=%.0fm" % (z0 - c.global_position.z); c.brake = 0
		for V in [15.0, 30.0, 50.0]:
			c.global_position = Vector3(0, 1000.05, 0); c.global_basis = Basis(); c.linear_velocity = Vector3(0, 0, -V); c.angular_velocity = Vector3.ZERO; c.steer = 1.0; c.throttle = 0.4; var ay := 0.0; var ms := 0.0; var v0 := Vector3.ZERO
			for k in 150:
				await m.get_tree().physics_frame; ms = maxf(ms, absf(c.slip_angle))
				if k == 60: v0 = c.linear_velocity
				if k == 149: ay = v0.angle_to(c.linear_velocity) * (v0.length() + c.speed) * 0.5 / 1.483
			out += " | %d m/s: %.2fg slip=%.0f up=%.2f" % [V, ay / 9.81, rad_to_deg(ms), c.global_basis.y.y]
		c.steer = 1.0; c.handbrake = true; c.global_position = Vector3(0, 1000.05, 0); c.global_basis = Basis(); c.linear_velocity = Vector3(0, 0, -28); c.angular_velocity = Vector3.ZERO; for k in 30: await m.get_tree().physics_frame
		c.handbrake = false; c.throttle = 1.0; c.steer = 0.3; var sl := []; for k in 120: await m.get_tree().physics_frame; if k % 20 == 0: sl.append(int(rad_to_deg(c.slip_angle)))
		out += " | hb drift " + str(sl) + " v=%.0f" % (c.speed * 3.6); print(out); pad.queue_free()
static func autopilot(m, _dt: float) -> void:
	var c: Car = m.car
	if ap_i >= ap_path.size() - 6 or ap_path.is_empty() or c.global_position.distance_to(ap_path[ap_i]) > 40.0: ap_path = m._walk(m.world.astar.get_closest_point(c.global_position), 200); ap_i = 0
	while ap_i < ap_path.size() - 5 and c.global_position.distance_to(ap_path[ap_i]) > c.global_position.distance_to(ap_path[ap_i + 1]): ap_i += 1
	var t := ap_path[mini(ap_i + 3, ap_path.size() - 1)]; var l := c.global_transform.affine_inverse() * t; c.steer = clampf(atan2(l.x, -l.z) * 3.0, -1, 1); c.throttle = 0.7 if c.speed < 22 else 0.0; c.brake = 0.3 if c.speed > 26 else 0.0
