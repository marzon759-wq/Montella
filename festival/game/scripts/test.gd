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
	elif arg("fx") != "": await fxs(m)
	elif arg("chaos") != "": await chaos(m)
	elif arg("free") != "": await flow(m)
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
		m.start_race(int(r)); await m.get_tree().create_timer(1.0).timeout; var T := 0.0; var off := 0.0; var mx := 0.0; var k := 0; var rs := 0; var tot := 1; var wide := 0; var wh := {}
		while m.race.state != "done" and T < 420.0:
			await m.get_tree().physics_frame; T += 1.0 / 60.0; mx = maxf(mx, m.car.speed)
			if m.race.state == "run":
				for c in m.race.prog:
					if c.rail: continue
					var pi: int = m.race.prog[c][0]; var e: Vector3 = m.race.pts[pi] - c.global_position; e.y = 0; tot += 1
					if arg("tr") != "" and pi / 6 * 6 == int(arg("tr")) and int(T * 60) % 12 == 0: print("TR ", c.id, " i=", pi, " e=%.1f v=%.0f lim=%.0f surf=%d thr=%.1f br=%.1f slip=%.2f air=%.1f p=" % [e.length(), c.speed, m.race.vlim[pi], c.surf, c.throttle, c.brake, c.slip_angle, c.air_time], Vector3i(c.global_position))
					if e.length() > 8.5: wide += 1; wh[pi / 6 * 6] = wh.get(pi / 6 * 6, 0) + 1
			if m.race.state == "run" and int(T * 60) % int(arg("every", "600")) == 0:
				print("  t=%.0f i=%d/%d v=%.0f pos=%d y=%.1f surf=%d rail=%d" % [T, m.race.prog[m.car][0], m.race.pts.size(), m.car.speed * 3.6, m.race.place_, m.car.global_position.y - m.world.h(m.car.global_position.x, m.car.global_position.z), m.car.surf, m.race.rivals.filter(func(c): return c.rail).size()])
				if shot: await save(m, "race%s_%d" % [r, k]); k += 1
				if arg("dbg") != "": var q: Vector3 = m.fx.line.get_instance_transform(8).origin; print("LINE ", m.fx.line_mi.visible, " ", q, " h=", m.world.h(q.x, q.z), " ", m.fx.line.get_instance_custom_data(8), " car ", m.car.global_position)
				if k > int(arg("max", "9999")): break
		print("RACE ", m.race.def.id, " state=", m.race.state, " place=", m.race.place_, " time=%.1f" % m.race.time, " vmax=%.0f" % (mx * 3.6), " rivals=", m.race.rivals.map(func(c): return "%d%%" % int(100 * m.race.prog[c][2] / (m.race.total * m.race.laps)))); var ks := wh.keys(); ks.sort_custom(func(a, b): return wh[a] > wh[b]); print("   WIDE %.1f%% at " % (100.0 * wide / tot), ks.slice(0, 6).map(func(q): return "%d:%d" % [q, wh[q]])); m.finish_t = -1.0; m.race.end(); await frames(m, 3)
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

## full throttle cross-country from random points: how often does the car end up on its roof / nose / under the ground?
static func chaos(m) -> void:
	m.drive(); Engine.max_fps = 0; Engine.max_physics_steps_per_frame = 60; var ids := ["tuono", "falco", "duna", "bisonte"]; var rng := RandomNumberGenerator.new(); rng.seed = int(arg("chaos")); var tot := 0; var bad := 0; var stuck := 0; var under := 0
	for run in 24:
		var i := rng.randi_range(0, m.world.astar.get_point_count() - 1); var p: Vector3 = m.world.astar.get_point_position(m.world.astar.get_point_ids()[i]); var a := rng.randf() * TAU
		if m.car.id != ids[run % 4]: m.spawn_car(ids[run % 4], p, Vector3(sin(a), 0, cos(a)))
		m.state = "test"; m.car.place(p, Vector3(sin(a), 0, cos(a)), 30.0); var b := 0; var sl := 0.0
		for k in 420:
			m.car.throttle = 1.0; m.car.brake = 0.0; m.car.steer = sin(k * 0.02) * 0.5; await m.get_tree().physics_frame; tot += 1
			if m.car.global_basis.y.dot(m.world.normal(m.car.global_position.x, m.car.global_position.z)) < 0.5: b += 1
			if m.car.global_position.y < m.world.h(m.car.global_position.x, m.car.global_position.z) - 1.0: under += 1
			if m.car.speed < 1.0: sl += 1
		bad += b; if sl > 200: stuck += 1
		if b > 40: print("  tumble ", m.car.id, " at ", p, " heading ", rad_to_deg(a), " frames ", b)
	print("CHAOS tumble=%.1f%% stuck=%d/24 underground=%d" % [100.0 * bad / tot, stuck, under])

static func ok(n: String, v: bool) -> void: print(("  ok   " if v else "  FAIL ") + n)
static func tch(m, n: String, on: bool, id := 0) -> void:
	var e := InputEventScreenTouch.new(); e.index = id; e.pressed = on; e.position = m.hud.btns[n][0]; m.hud._input(e)
static func secs(m, s: float) -> void: for i in int(s * 60): await m.get_tree().physics_frame
## walks through the whole game with fake touches: free roam, traffic, rewind, travel, shop, race, retire, restart, save
static func flow(m) -> void:
	Engine.max_fps = 0; Engine.max_physics_steps_per_frame = 60; m.drive(); await secs(m, 0.5)
	tch(m, "gas", true); await secs(m, 4.0); ok("touch gas %.0f km/h" % (m.car.speed * 3.6), m.car.speed > 15); tch(m, "left", true, 1); await secs(m, 0.6); ok("touch steer", m.car.steer < -0.7); tch(m, "left", false, 1); tch(m, "gas", false); tch(m, "brake", true); await secs(m, 3.0); ok("touch brake", m.car.speed < 8); tch(m, "brake", false)
	m.auto = true; await secs(m, 25.0); ok("traffic %d" % m.traffic.size(), m.traffic.size() > 0); var p0: Vector3 = m.car.global_position
	var hs: int = m.hist.size(); m.start_rewind(); ok("rewind starts (%d)" % hs, m.rewinding); await secs(m, 3.0); ok("rewind ends, moved back %.0f m" % p0.distance_to(m.car.global_position), not m.rewinding and not m.car.freeze); await secs(m, 2.0); ok("drives after rewind", m.car.speed > 3)
	m.car.global_transform = Transform3D(Basis(Vector3.FORWARD, PI), m.car.global_position + Vector3.UP * 1.0); m.car.linear_velocity = Vector3.ZERO; await secs(m, 5.0); ok("rolled car recovers", m.car.global_basis.y.y > 0.6)
	m.hud.show_map(); await secs(m, 0.3); m.hud.map_pick(3); await secs(m, 0.5); m.travel(m.beacons[2].global_position); await secs(m, 1.5); ok("travel", m.car.global_position.distance_to(m.beacons[2].global_position) < 120 and m.state == "drive" and not m.get_tree().paused); m.start_rewind(); await secs(m, 2.5)
	m.set_route(m.beacons[5].global_position); await secs(m, 3.0); ok("gps %d" % m.route.size(), m.route.size() > 3)
	m.photo(true); await frames(m, 5); m.hud.go_back(); await secs(m, 0.5); ok("photo back", m.state == "drive")
	Game.credits = 5000000; m.pause(true); await frames(m, 5); m.to_menu(); await frames(m, 5); m.to_garage(); await frames(m, 3)
	for id in Game.ORDER: m.garage_show(id); await frames(m, 2); m.hud._buy(id); await frames(m, 2); for u in ["engine", "tyres", "weight", "brakes"]: for k in 4: m.hud._upg(id, u); await frames(m, 1)
	ok("all cars owned, upgrades maxed, credits %d" % Game.credits, Game.owned.size() == Game.ORDER.size() and Game.upg_level("falco", "engine") == 3 and Game.credits >= 0)
	m.hud.go_back(); await frames(m, 5); m.hud.show_events(); await frames(m, 5); m.start_race(4); await secs(m, 10.0); ok("race running " + m.race.state, m.race.state == "run"); m.start_rewind(); await secs(m, 3.0); ok("race rewind", not m.rewinding and m.race.state == "run")
	m.pause(true); await frames(m, 5); m.hud.go_back(); await secs(m, 0.5); ok("resume", not m.get_tree().paused); m.reset_car(); await secs(m, 1.0); m.quit_race(); await secs(m, 2.0); ok("quit race", m.race.state == "idle"); m.start_race(0); await secs(m, 6.0); m.start_race(1); await secs(m, 6.0); ok("restart " + m.race.state, m.race.state == "run" and m.race.rivals.size() == 7); m.quit_race(); await secs(m, 1.0)
	for q in 4: Game.set_.quality = q; m.apply_quality(); await secs(m, 0.3)
	for w in [1.0, 0.0]: m.world.set_weather(w); await secs(m, 3.0)
	for hr in 24: m.world.set_time(hr); await frames(m, 1)
	Game.headless_test = false; Game.save_game(); var c := Game.credits; Game.credits = 1; Game.owned = ["tuono"]; Game.load_game(); ok("save/load", Game.credits == c and Game.owned.size() == Game.ORDER.size()); DirAccess.remove_absolute("user://save.json"); Game.headless_test = true
	print("FREE done")

static func fxs(m) -> void:
	Game.set_.quality = 2; m.apply_quality(); m.drive(); m.auto = false; Engine.max_physics_steps_per_frame = 2
	var spots := [["fx_drift", "bisonte", Vector3(-960, 0, 60), 30.0, 13.0], ["fx_dirt", "duna", Vector3(-551, 0, 718), 26.0, 9.0], ["fx_desert", "tuono", Vector3(1050, 0, 880), 34.0, 16.0]]
	for q in spots:
		var i: int = m.world.astar.get_closest_point(q[2]); var p: Vector3 = m.world.astar.get_point_position(i); var d: Vector3 = m.world.astar.get_point_position(m.adj[i][0]) - p; m.spawn_car(q[1], p, d); m.state = "test"; m.car.place(p, d, q[3]); m.world.set_time(q[4]); m.world.update_lod(p); m.cam_snap = true
		for k in 44:
			m.car.throttle = 1.0; m.car.steer = 0.8 if k < 26 else -0.9; m.car.handbrake = k < 30; await m.get_tree().process_frame
		await save(m, q[0])
	# straight through a fence row
	var F := []
	for k in m.world.grid: for o in m.world.grid[k]: if F.size() < 1 and typeof(o) == TYPE_ARRAY and str(o).contains("cactus"): F.append(o)
	print("breakables sample ", F, " ", m.world.grid.size(), " ", (m.world.grid.values()[0] as Array)[0])
