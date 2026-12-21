extends Node3D
## Boot, camera, free roam, traffic, skill chain, PR stunts, rewind, dynamic resolution.
const HISTORY := 110                          # 11 s at 10 Hz
var world: World; var fx: Fx; var sound: Sound; var race: Race; var hud: Hud; var cam := Camera3D.new()
var car: Car; var state := "boot"             # boot menu garage drive photo
var preview := ""                             # garage preview id
var cam_mode := 0; var cam_dir := Vector3.FORWARD; var cam_h := 0.0; var shake := 0.0; var orbit := Vector2(0.6, 0.16); var orbit_d := 6.0; var t_menu := 0.0; var look_back := false; var cam_snap := true
var hist: Array = []; var hist_t := 0.0; var rewinding := false; var rw_pos := 0.0; var rw_goal := 0.0
var traffic: Array = []; var adj := {}; var traffic_t := 0.0
var chain := {"pts": 0.0, "mult": 1.0, "t": 0.0, "name": "", "n": 0, "val": 0.0}; var skill_cd := {}; var air_from := Vector3.ZERO; var in_air := false; var air_ramp := -1; var ramp_t := 0.0
var radar_in := -1; var radar_v := 0.0; var zone_in := -1; var zone_score := 0.0; var zone_boxes: Array = []
var beacons: Array = []; var near_event := -1
var route := PackedVector3Array(); var route_to := Vector3.INF; var route_t := 0.0; var route_i := 0
var stuck_t := 0.0; var spawn := Vector3.ZERO; var spawn_dir := Vector3.FORWARD
var ft := 0.016; var res := 1.0; var res_t := 0.0
var auto := false                             # autopilot for tests
var finish_t := -1.0; var result := {}; var smash_t := 0.0; var draft_t := 0.0; var km := 0.0; var speed_t := 0.0; var clean_t := 0.0

func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS; Engine.max_fps = 60; DisplayServer.screen_set_keep_on(true); get_tree().quit_on_go_back = false
	hud = Hud.new(); hud.main = self; add_child(hud); hud.loading(0.0)
	cam.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF; cam.near = 0.12; cam.far = 4200.0; add_child(cam); cam.position = Vector3(0, 300, 0)
	await get_tree().process_frame; await get_tree().process_frame
	for id in Game.ORDER: Car._scenes[id] = load("res://assets/cars/%s.glb" % id); hud.loading(0.03)
	Car.shared(); sound = Sound.new(); add_child(sound); await get_tree().process_frame; world = World.new(); world.process_mode = Node.PROCESS_MODE_PAUSABLE; add_child(world); world.progress.connect(hud.loading); get_viewport().disable_3d = true; await world.build()
	fx = Fx.new(); add_child(fx); fx.setup(world)
	race = Race.new(); race.process_mode = Node.PROCESS_MODE_PAUSABLE; race.main = self; race.world = world; add_child(race)
	for e in world.ev.edges:
		for q in [[int(e[0]), int(e[1])], [int(e[1]), int(e[0])]]:
			if not adj.has(q[0]): adj[q[0]] = []
			adj[q[0]].append(q[1])
	var ci := world.astar.get_closest_point(Vector3(70, 40, 330)); spawn = world.astar.get_point_position(ci); spawn_dir = world.astar.get_point_position(adj[ci][0]) - spawn; spawn.y = world.h(spawn.x, spawn.z)
	for z in world.ev.zones:
		var bb := AABB(Vector3(z.pts[0][0], z.pts[0][1], z.pts[0][2]), Vector3.ZERO)
		for p in z.pts: bb = bb.expand(Vector3(p[0], p[1], p[2]))
		zone_boxes.append(bb.grow(12.0))
	for i in Game.boards: _hide_board(i)
	_beacons(); apply_quality(); Game.settings_changed.connect(func(): apply_quality(); sound.apply())
	spawn_car(Game.current, spawn, spawn_dir); world.set_time(17.35); world.tod_speed = 0.012
	get_viewport().disable_3d = false; hud.loading(1.0); await get_tree().process_frame; await get_tree().process_frame; to_menu(); hud.loaded()
	Test.start(self)

func apply_quality() -> void:
	var q: int = Game.set_.quality; world.apply_quality(); var vp := get_viewport(); vp.msaa_3d = [Viewport.MSAA_DISABLED, Viewport.MSAA_2X, Viewport.MSAA_2X, Viewport.MSAA_4X][q]; res = [0.62, 0.78, 0.92, 1.0][q]; vp.scaling_3d_scale = res; vp.mesh_lod_threshold = [3.0, 2.0, 1.4, 1.0][q]
	cam.far = [2600.0, 3600.0, 4200.0, 4600.0][q]

func spawn_car(id: String, p: Vector3, dir: Vector3, v := 0.0) -> void:
	if car: fx.detach(car); car.queue_free()
	car = Car.new(); car.process_mode = Node.PROCESS_MODE_PAUSABLE; add_child(car); car.setup(world, id, true, Game.colors(id)); car.place(p, dir, v); car.assist = Game.set_.assist; car.hit.connect(_on_hit); fx.attach(car); hist.clear(); cam_snap = true; cam_dir = dir.normalized()

# ------------------------------------------------------------------ states
func to_menu() -> void:
	if race.state != "idle": race.end()
	state = "menu"; get_tree().paused = false; t_menu = 0.0; _clear_traffic(); if car.id != Game.current or preview != "": spawn_car(Game.current, spawn, spawn_dir); preview = ""
	car.place(spawn, spawn_dir); car.locked = true; car.throttle = 0; car.steer = 0; car.brake = 0; car.handbrake = false; hud.show_menu(); sound.play_track(1); sound.muffle(false); cam_snap = true
func to_garage() -> void: state = "garage"; preview = Game.current; hud.show_garage(); orbit = Vector2(2.45, 0.14); orbit_d = 6.2
func garage_show(id: String) -> void:
	if preview != id: preview = id; spawn_car(id, spawn, spawn_dir); car.locked = true
func drive() -> void:
	if car.id != Game.current: spawn_car(Game.current, spawn, spawn_dir)
	preview = ""; state = "drive"; get_tree().paused = false; car.locked = false; car.assist = Game.set_.assist; hud.show_drive(); cam_snap = true; hist.clear(); sound.play_track(2)
func pause(on: bool) -> void:
	get_tree().paused = on; sound.muffle(on)
	if on: hud.show_pause()
	else: hud.show_drive()
func photo(on: bool) -> void:
	state = "photo" if on else "drive"; get_tree().paused = on
	if on: orbit = Vector2(0.6, 0.12); orbit_d = 6.0; hud.show_photo()
	else: hud.show_drive()
func start_race(i: int) -> void:
	hud.fade(func():
		if race.state != "idle": race.end()
		if car.id != Game.current: spawn_car(Game.current, spawn, spawn_dir)
		preview = ""; var d: Dictionary = world.ev.races[i]; get_tree().paused = false; _clear_traffic(); route = PackedVector3Array(); route_to = Vector3.INF; near_event = -1; state = "drive"; finish_t = -1.0; result = {}; _chain_reset()
		world.set_time({"day": 11.0, "sunset": 17.1, "morning": 7.4, "night": 21.5}[d.time]); world.tod_speed = 0.004; world.set_weather(0.0 if d.id != "jungle" else 1.0, true); world.weather_t = 600.0; world.sky_timer = 0.0
		car.assist = Game.set_.assist; race.begin(d, car); world.update_lod(car.global_position); hist.clear(); cam_snap = true; cam_dir = -car.global_basis.z; hud.show_drive(); sound.muffle(false); sound.play_track(3 if d.cls == "road" else 1); Game.stats.races += 1)
func quit_race() -> void:
	hud.fade(func(): var p: Array = race.respawn_point(); race.end(); world.tod_speed = 0.012; get_tree().paused = false; sound.muffle(false); finish_t = -1.0; p[0].y = world.h(p[0].x, p[0].z); car.place(p[0], p[1]); drive())
func race_finished(pos: int, time: float) -> void:
	var d: Dictionary = race.def; var st: int = [3, 2, 1, 0][mini(pos - 1, 3)]; var cr := int(d.reward * [1.0, 0.6, 0.4, 0.15][mini(pos - 1, 3)] * [0.85, 1.0, 1.3][Game.set_.diff]); var rec: bool = not Game.best.has(d.id) or time < Game.best[d.id]
	if rec: Game.best[d.id] = time
	Game.stars[d.id] = maxi(int(Game.stars.get(d.id, 0)), st); if pos == 1: Game.stats.wins += 1
	result = {"pos": pos, "time": time, "credits": cr, "xp": int(cr * 1.1), "rec": rec, "stars": st, "name": d.name, "n": race.rivals.size() + 1}; finish_t = 0.0; hud.big(Game.t("finish")); sound.one("win" if pos <= 3 else "bank"); Game.add_xp(result.xp, "race"); Game.add_credits(cr); _bank()

func reset_car() -> void:
	if rewinding: return
	var p: Vector3; var d: Vector3
	if race.state in ["run", "done"]: var a := race.respawn_point(); p = a[0]; d = a[1]
	else:
		var i := world.astar.get_closest_point(car.global_position); p = world.astar.get_point_position(i); d = world.astar.get_point_position(adj[i][0]) - p; if d.dot(-car.global_basis.z) < 0: d = -d
	p.y = world.h(p.x, p.z); car.place(p, d, 5.0); cam_snap = true; hud.fade(Callable(), 0.12); _chain_reset(); stuck_t = 0.0
func travel(p: Vector3) -> void:
	hud.fade(func(): get_tree().paused = false; sound.muffle(false); car.global_position = p; var i := world.astar.get_closest_point(p); var q := world.astar.get_point_position(i); q.y = world.h(q.x, q.z); car.place(q, world.astar.get_point_position(adj[i][0]) - q); world.update_lod(q); _clear_traffic(); drive())
func set_route(p: Vector3) -> void: route_to = p; route_t = 0.0

# ------------------------------------------------------------------ rewind
func _snap(c: Car) -> Array: return [c.global_transform, c.linear_velocity, c.angular_velocity, c.gear, c.rail, c.rail_i, c.rail_s, c.rail_speed, c.steer_angle, c.rail_pts, c.rail_loop, c.rail_off]
func _record(dt: float) -> void:
	hist_t -= dt
	if hist_t > 0.0: return
	hist_t = 0.1; var f := {"cars": {car: _snap(car)}, "race": null}
	if race.state == "run":
		var pr := {}
		for c in race.prog: pr[c] = race.prog[c].duplicate(); if c != car: f.cars[c] = _snap(c)
		f.race = [race.time, race.next_cp, pr, race.finish_order.duplicate(), race.lap_t]
	hist.append(f); if hist.size() > HISTORY: hist.pop_front()
func start_rewind() -> void:
	if rewinding or hist.size() < 8 or race.state in ["count", "done"]: return
	rewinding = true; rw_pos = hist.size() - 1; rw_goal = maxf(0.0, rw_pos - 28.0); hud.rewind(true); sound.one("whoosh", 0.0, 0.7); _chain_reset()
	for c in hist[-1].cars: c.set_physics_process(false); c.freeze_mode = RigidBody3D.FREEZE_MODE_KINEMATIC; c.freeze = true
func _rewind(dt: float) -> void:
	if hud.held("rewind"): rw_goal = maxf(0.0, minf(rw_goal, rw_pos - 2.0))
	rw_pos = maxf(rw_goal, rw_pos - dt * 26.0); var i := int(rw_pos); var a: Dictionary = hist[i]; var b: Dictionary = hist[mini(i + 1, hist.size() - 1)]; var k := rw_pos - i
	for c in a.cars:
		if is_instance_valid(c): c.global_transform = a.cars[c][0].interpolate_with(b.cars.get(c, a.cars[c])[0], k); c.reset_physics_interpolation()
	if rw_pos <= rw_goal + 0.001:
		rewinding = false; hud.rewind(false)
		for c in a.cars:
			if not is_instance_valid(c): continue
			var s: Array = a.cars[c]; c.set_physics_process(true); c.global_transform = s[0]; c.gear = s[3]; c.steer_angle = s[8]
			if s[4]: c.rail = true; c.rail_pts = s[9]; c.rail_loop = s[10]; c.rail_off = s[11]; c.rail_i = s[5]; c.rail_s = s[6]; c.rail_speed = s[7]
			else: c.rail = false; c.freeze = false; c.linear_velocity = s[1]; c.angular_velocity = s[2]; c._last_v = s[1]; for w in c.wheels: w.px = w.x
			c.reset_physics_interpolation()
		if a.race and race.state == "run": race.time = a.race[0]; race.next_cp = a.race[1]; race.finish_order = a.race[3]; race.lap_t = a.race[4]; for c in a.race[2]: race.prog[c] = a.race[2][c]
		if race.state == "run": race._arch()
		hist.resize(i + 1); cam_dir = -car.global_basis.z

# ------------------------------------------------------------------ traffic
func _clear_traffic() -> void:
	for c in traffic: c.queue_free()
	traffic.clear()
func _walk(i: int, n: int) -> PackedVector3Array:
	var out := PackedVector3Array(); var prev := -1; var d := Vector3.ZERO
	for k in n:
		var p := world.astar.get_point_position(i); out.append(p); var L: Array = adj[i].filter(func(q): return q != prev); if L.is_empty(): break
		var bst := -1; var bd := -9.0
		for q in L: var e := (world.astar.get_point_position(q) - p).normalized(); var s := e.dot(d) + randf() * 0.5 if d != Vector3.ZERO else randf(); if s > bd: bd = s; bst = q
		d = (world.astar.get_point_position(bst) - p).normalized(); prev = i; i = bst
	return out
func _traffic(dt: float) -> void:
	traffic_t -= dt; var want: int = 0 if race.state != "idle" or state != "drive" else [3, 5, 7, 8][Game.set_.quality]
	if traffic_t < 0.0:
		traffic_t = 0.35
		if traffic.size() < want:
			var a := randf() * TAU; var q := car.global_position + Vector3(cos(a), 0, sin(a)) * randf_range(170, 300); var i := world.astar.get_closest_point(q); var p := world.astar.get_point_position(i); var d := p.distance_to(car.global_position)
			if d > 130 and d < 380 and not cam.is_position_in_frustum(p + Vector3.UP) or d > 230 and d < 380:
				var path := _walk(i, 130)
				if path.size() > 30:
					var c := Car.new(); c.process_mode = Node.PROCESS_MODE_PAUSABLE; add_child(c); c.setup(world, Game.ORDER[randi() % 5], false, Game.PAINTS[randi() % Game.PAINTS.size()], true); c.place(p, path[1] - path[0]); c.start_rail(path, 0, 15.0, false, 2.3); c.set_meta("v", randf_range(13, 21)); c.set_meta("dead", 0.0); traffic.append(c)
		for i in range(traffic.size() - 1, -1, -1):
			var c: Car = traffic[i]; var d := c.global_position.distance_to(car.global_position)
			if d > 420 or want == 0 or (c.rail_done and d > 60) or (c.get_meta("dead") > 7.0 and (d > 90 or not cam.is_position_in_frustum(c.global_position))): c.queue_free(); traffic.remove_at(i)
	for c in traffic:
		var rel: Vector3 = car.global_position - c.global_position; var d := rel.length()
		if c.rail:
			var fwd: Vector3 = -c.global_basis.z; var ahead := rel.dot(fwd); var lat := absf(rel.dot(c.global_basis.x)); c.rail_target = c.get_meta("v") if not c.rail_done else 0.0
			if ahead > 0 and ahead < 24 and lat < 2.6 and car.linear_velocity.dot(fwd) < c.rail_speed: c.rail_target = 0.0
			if d < 14.0:
				var rv: Vector3 = car.linear_velocity - c.linear_velocity; var tt := clampf(-rel.dot(rv) / maxf(rv.length_squared(), 0.1), 0.0, 0.35); if (rel + rv * tt).length() < 2.7: c.stop_rail()
		else:
			c.set_meta("dead", c.get_meta("dead") + dt); c.throttle = 0.0; c.brake = 0.6 if c.fwd_speed > 0.5 else 0.0; c.handbrake = c.speed < 2.0

# ------------------------------------------------------------------ skills & stunts
func _chain_reset() -> void: chain = {"pts": 0.0, "mult": 1.0, "t": 0.0, "name": "", "n": 0, "val": 0.0}
func _skill(k: String, pts: float, cont := false) -> void:
	if race.state in ["count", "done"]: return
	if not cont or chain.name != k: chain.n += 1; chain.mult = minf(5.0, 1.0 + chain.n * 0.2); chain.val = 0.0; if not cont: sound.one("skill", -8.0, 0.9 + chain.mult * 0.07)
	chain.name = k; chain.val += pts; chain.pts += pts; chain.t = 2.6
func _bank() -> void:
	if chain.pts > 60.0:
		var s := int(chain.pts * chain.mult); Game.stats.best_skill = maxi(int(Game.stats.best_skill), s); Game.add_xp(int(s * 0.12), "skill"); Game.credits += int(s * 0.05); Game.credits_changed.emit(); hud.banked(s); sound.one("bank", -7.0)
	_chain_reset()
func _on_hit(str_: float, o: Object, _p: Vector3) -> void:
	if state != "drive" or str_ < 2.5: return
	var k := clampf(str_ / 14.0, 0.1, 1.0); shake = maxf(shake, k * 0.9); sound.one("crash%d" % (randi() % 3), linear_to_db(k) - 1.0, randf_range(0.9, 1.1)); fx.spark(car.global_position + car.linear_velocity.normalized() * 1.6 + Vector3(0, 0.5, 0)); clean_t = 0.0
	if str_ > 9.0: Input.vibrate_handheld(60)
	if str_ > 6.5 and chain.pts > 0.0: hud.toast(Game.t("lost")); sound.one("fail", -9.0); _chain_reset()
func _skills(dt: float) -> void:
	var p := car.global_position; var v := car.speed
	if chain.pts > 0.0: chain.t -= dt; if chain.t < 0.0: _bank()
	if absf(car.slip_angle) > 0.20 and v > 9.0 and car.grounded > 2 and car.fwd_speed > 4.0: _skill("drift", dt * v * absf(car.slip_angle) * 11.0, true); if zone_in >= 0: zone_score += dt * v * absf(car.slip_angle) * 26.0
	if car.grounded == 0 and car.air_time > 0.12:
		if not in_air: in_air = true; air_from = p; air_ramp = -1; for i in world.ev.ramps.size(): var r: Dictionary = world.ev.ramps[i]; if Vector2(p.x - r.x, p.z - r.z).length() < 16.0: air_ramp = i
	elif in_air and car.grounded > 1:
		in_air = false; var d := Vector2(p.x - air_from.x, p.z - air_from.z).length(); if d > 9.0: _skill("air", d * 7.0); shake = maxf(shake, 0.25); sound.one("boom", -10.0)
		if air_ramp >= 0 and d > 6.0: _stunt("danger", world.ev.ramps[air_ramp].name, d, "%.1f m" % d)
	speed_t = speed_t + dt if v > 58.0 else 0.0
	if speed_t > 3.0: speed_t = 0.0; _skill("speed", 130)
	# near miss and drafting
	draft_t = maxf(0.0, draft_t - dt * 0.5)
	for o in traffic + race.rivals:
		var rel: Vector3 = o.global_position - p; var dd := rel.length()
		if dd < 4.2 and (car.linear_velocity - o.linear_velocity).length() > 14.0 and skill_cd.get(o, 0.0) <= 0.0 and dd > 1.9: skill_cd[o] = 4.0; _skill("near", 160); sound.one("whoosh", -5.0)
		var f := -car.global_basis.z; var a := rel.dot(f)
		if a > 5 and a < 24 and absf(rel.dot(car.global_basis.x)) < 1.6 and v > 25: car.draft = 1.0; draft_t += dt; if draft_t > 2.0: draft_t = 0.0; _skill("draft", 90)
	for k in skill_cd.keys():
		if not is_instance_valid(k): skill_cd.erase(k)
		else: skill_cd[k] -= dt
	# breakables
	var br := world.smash(p - car.global_basis.z * 1.1, 1.35) + world.smash(p + car.global_basis.z * 1.1, 1.25) if v > 2.0 else []
	for b in br:
		fx.burst(b[0], b[1], car.linear_velocity); sound.one("smash", -6.0, randf_range(0.85, 1.2)); shake = maxf(shake, 0.12)
		if b[0] == "bonus":
			if not Game.boards.has(b[2]): Game.boards.append(b[2]); Game.add_xp(500, "board"); Game.add_credits(250); hud.stunt(Game.t("board"), "%d / %d" % [Game.boards.size(), world.ev.boards.size()], "+500 XP", false); sound.one("level", -4.0)
		else: _skill("smash", 45); car.linear_velocity *= 0.992
	if race.state != "idle": return
	var hit_r := -1
	for i in world.ev.radars.size(): var r: Dictionary = world.ev.radars[i]; if Vector2(p.x - r.x, p.z - r.z).length() < r.r: hit_r = i
	if hit_r >= 0: radar_v = maxf(radar_v, v) if radar_in == hit_r else v; radar_in = hit_r
	elif radar_in >= 0: _stunt("radar", world.ev.radars[radar_in].name, radar_v * 3.6, hud.spd_txt(radar_v)); radar_in = -1
	var z := -1
	for i in zone_boxes.size():
		if zone_boxes[i].has_point(p):
			for q in world.ev.zones[i].pts: if Vector2(q[0] - p.x, q[2] - p.z).length_squared() < 90.0: z = i; break
	if z >= 0 and zone_in < 0: zone_in = z; zone_score = 0.0; hud.toast(Game.t("dzone") + " · " + world.ev.zones[z].name)
	elif z < 0 and zone_in >= 0:
		if zone_score > 50: _stunt("dzone", world.ev.zones[zone_in].name, zone_score, "%d" % int(zone_score))
		zone_in = -1
func _stunt(kind: String, nm: String, val: float, txt: String) -> void:
	if race.state != "idle": return
	var key := kind + ":" + nm; var rec: bool = val > float(Game.best.get(key, 0.0)); if rec: Game.best[key] = val; Game.add_xp(250, kind); Game.add_credits(150)
	hud.stunt(Game.t(kind) + " · " + nm, txt, Game.t("newrec") if rec else "%s: %s" % [Game.t("best"), ("%d" % int(Game.best[key])) if kind != "radar" else hud.spd_txt(Game.best[key] / 3.6)], rec); sound.one("shutter" if kind == "radar" else "bank", -4.0); if kind == "radar": hud.flash(0.5)
func _hide_board(i: int) -> void:
	if i < world.ev.boards.size(): var b: Dictionary = world.ev.boards[i]; world.smash(Vector3(b.x, b.y, b.z), 0.5)
func _beacons() -> void:
	var sh := Shader.new(); sh.code = "shader_type spatial;\nrender_mode unshaded, blend_add, cull_disabled, depth_draw_never, shadows_disabled, fog_disabled;\nvoid fragment(){ float a = pow(UV.y, 2.2); float s = 0.75 + 0.25 * sin(UV.x * 50.0) ; ALBEDO = mix(vec3(1.0,0.55,0.05), vec3(1.0,0.05,0.42), UV.y) * 1.3; ALPHA = a * s * 0.6; }"
	var m := CylinderMesh.new(); m.top_radius = 4.6; m.bottom_radius = 4.6; m.height = 9.0; m.cap_top = false; m.cap_bottom = false; m.radial_segments = 28; m.rings = 1; var mt := ShaderMaterial.new(); mt.shader = sh; m.material = mt
	for r in world.ev.races:
		var p: Array = r.pts[8]; var mi := MeshInstance3D.new(); mi.mesh = m; mi.position = Vector3(p[0], world.h(p[0], p[2]) + 4.3, p[2]); mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF; mi.visibility_range_end = 700; mi.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF; add_child(mi); beacons.append(mi)

# ------------------------------------------------------------------ input
func _controls() -> void:
	var st := 0.0; var g := 0.0; var b := 0.0; var hb := false
	st = clampf(Input.get_axis("ui_left", "ui_right") + (1.0 if Input.is_physical_key_pressed(KEY_D) else 0.0) - (1.0 if Input.is_physical_key_pressed(KEY_A) else 0.0), -1, 1)
	if Input.is_action_pressed("ui_up") or Input.is_physical_key_pressed(KEY_W): g = 1.0
	if Input.is_action_pressed("ui_down") or Input.is_physical_key_pressed(KEY_S): b = 1.0
	hb = Input.is_physical_key_pressed(KEY_SPACE)
	if Input.get_connected_joypads().size() > 0:
		var x := Input.get_joy_axis(0, JOY_AXIS_LEFT_X); if absf(x) > 0.12: st = signf(x) * pow(absf(x), 1.4)
		g = maxf(g, Input.get_joy_axis(0, JOY_AXIS_TRIGGER_RIGHT)); b = maxf(b, Input.get_joy_axis(0, JOY_AXIS_TRIGGER_LEFT)); hb = hb or Input.is_joy_button_pressed(0, JOY_BUTTON_A)
	var ts: float = hud.steer_input(); if ts != 0.0: st = ts
	if hud.held("gas"): g = 1.0
	if hud.held("brake"): b = 1.0
	if hud.held("hand"): hb = true
	if Game.set_.autogas and b < 0.1 and race.state != "count": g = 1.0
	var k := 1.0 - exp(-get_physics_process_delta_time() * (9.0 if absf(st) > absf(car.steer) else 13.0)); car.steer = lerpf(car.steer, st, k); car.throttle = move_toward(car.throttle, g, 0.12); car.brake = move_toward(car.brake, b, 0.14); car.handbrake = hb
func _unhandled_key_input(e: InputEvent) -> void:
	if not e.pressed or e.echo: return
	match e.physical_keycode:
		KEY_C: cam_mode = (cam_mode + 1) % 3
		KEY_R: if state == "drive" and not get_tree().paused: start_rewind()
		KEY_T: if state == "drive" and not get_tree().paused: reset_car()
		KEY_ESCAPE: hud.go_back()
		KEY_M: if state == "drive" and race.state == "idle": hud.show_map()
		KEY_ENTER, KEY_E: if near_event >= 0 and state == "drive": start_race(near_event)

func _notification(what: int) -> void:
	if what == NOTIFICATION_WM_GO_BACK_REQUEST and hud: hud.go_back()
	if (what == NOTIFICATION_APPLICATION_PAUSED or what == NOTIFICATION_APPLICATION_FOCUS_OUT and OS.has_feature("mobile")) and state == "drive" and not get_tree().paused and race and race.state != "done": pause(true)

# ------------------------------------------------------------------ loops
func _physics_process(dt: float) -> void:
	if state == "boot" or get_tree().paused: return
	if state == "drive":
		if rewinding: return
		if race.state == "done":
			race.tick(dt); race._ai(car, dt); finish_t += dt
		else:
			if auto and race.state == "run": race._ai(car, dt)
			elif auto: Test.autopilot(self, dt)
			else: _controls()
			if race.state != "idle": race.tick(dt)
		if race.state != "count": _record(dt); _skills(dt)
		_traffic(dt); km += car.speed * dt / 1000.0; if km > 1.0: Game.stats.km += km; km = 0.0; world.restore_broken(car.global_position)
		# upside down, sunk or fallen through the world
		var p := car.global_position; if (car.global_basis.y.y < 0.35 and car.speed < 3.0) or p.y < -0.75: stuck_t += dt
		else: stuck_t = 0.0
		if stuck_t > 1.8 or p.y < world.h(p.x, p.z) - 4.0 or absf(p.x) > 1500 or absf(p.z) > 1500: reset_car()
	if car: fx.tick(car); for r in race.rivals: if r.global_position.distance_squared_to(cam.global_position) < 3600: fx.tick(r)

func _process(dt: float) -> void:
	if world == null or car == null: return
	if state == "boot": return
	if rewinding: _rewind(dt)
	_camera(dt); var paused := get_tree().paused
	world.car_dir = -car.get_global_transform_interpolated().basis.z
	if not paused: world.tick(dt, cam.global_position, car.global_position, car.linear_velocity if state == "drive" else Vector3.ZERO)
	else: RenderingServer.global_shader_parameter_set("cam_pos", cam.global_position)
	sound.tick(dt, car, world, cam.global_position, race.rivals + traffic, state == "drive" and not paused and not rewinding)
	if state == "drive" and not paused:
		if race.state == "idle": _free_roam(dt)
		if finish_t > 3.2 and not result.is_empty(): var r := result; result = {}; hud.show_result(r)
	_dynres(dt)

func _free_roam(dt: float) -> void:
	near_event = -1
	for i in beacons.size(): if beacons[i].global_position.distance_to(car.global_position) < 13.0: near_event = i
	if route_to != Vector3.INF:
		route_t -= dt; var p := car.global_position
		if Vector2(route_to.x - p.x, route_to.z - p.z).length() < 16.0: route_to = Vector3.INF; route = PackedVector3Array(); fx.line_mi.visible = false; sound.one("check"); return
		if route_t < 0.0: route_t = 2.0; route = world.gps(p, route_to)
		if Engine.get_process_frames() % 8 == 0 and route.size() > 3:
			var bi := 0; var bd := INF
			for i in mini(route.size(), 60): var d := route[i].distance_squared_to(p); if d < bd: bd = d; bi = i
			route_i = bi; fx.show_line(route, bi, false, 0.0, 1.0)

var slow_n := 0
func _dynres(dt: float) -> void:
	ft = lerpf(ft, minf(dt, 0.1), 0.05); res_t -= dt
	if not Game.set_.dynres or Game.headless_test or res_t > 0.0: return
	res_t = 1.2; var mx: float = [0.62, 0.78, 0.92, 1.0][Game.set_.quality]; var mn: float = [0.45, 0.52, 0.6, 0.7][Game.set_.quality]
	if ft > 1.0 / 50.0: res = maxf(mn, res - 0.06)
	elif ft < 1.0 / 58.0: res = minf(mx, res + 0.03)
	if absf(get_viewport().scaling_3d_scale - res) > 0.01: get_viewport().scaling_3d_scale = res
	# phone still struggling at the lowest resolution: step the whole preset down (until the player picks one by hand)
	slow_n = slow_n + 1 if ft > 1.0 / 34.0 and res <= mn + 0.01 and state == "drive" else 0
	if slow_n >= 5 and Game.set_.autoq and Game.set_.quality > 0: slow_n = 0; Game.set_.quality -= 1; apply_quality(); Game.save_game(); hud.toast(Game.t("qdown"))

func _camera(dt: float) -> void:
	var tr := car.get_global_transform_interpolated() if not rewinding else car.global_transform; var p := tr.origin; var f := -tr.basis.z; var big := 1.0 if car.id != "duna" else 1.18
	if state in ["menu", "garage", "photo"]:
		t_menu += dt; var a := orbit.x; var e := orbit.y; var d := orbit_d * big; var look := p + Vector3(0, 0.55 * big, 0); var fov := 42.0; var sh := 0.0
		if state == "menu":
			var k := fmod(t_menu, 27.0); var s := int(k / 9.0); var q := fmod(k, 9.0) / 9.0; a = [lerpf(3.75, 3.35, q), lerpf(2.35, 2.75, q), lerpf(0.55, 0.15, q)][s]; e = [0.10, 0.05, 0.16][s]; d = [6.4, 5.6, 6.8][s] * big; sh = [-1.15, 1.1, -1.2][s]; fov = [40.0, 36.0, 42.0][s]
		elif state == "garage": sh = 0.12; d *= 1.12; orbit.x += dt * 0.12 if not hud.dragging else 0.0
		var o := Vector3(sin(a) * cos(e), sin(e), cos(a) * cos(e)); var bs := Basis(Vector3.UP, atan2(-f.x, -f.z)); var c := look + bs * o * d; c.y = maxf(c.y, world.h(c.x, c.z) + 0.28); cam.global_position = c; cam.look_at(look); cam.global_position += cam.global_basis.x * sh; cam.fov = fov; cam.near = 0.12; return
	var v := car.linear_velocity; var sp := car.speed; look_back = hud.held("look"); shake = maxf(0.0, shake - dt * 1.9)
	if cam_mode == 2:
		var hood: float = car.s.h; cam.global_transform = Transform3D(tr.basis, p + tr.basis * Vector3(0, hood * 0.86, -0.55)); cam.rotate_object_local(Vector3.RIGHT, -0.05); cam.fov = lerpf(68, 84, clampf(sp / 85.0, 0, 1))
	else:
		var want := f; if sp > 6.0 and v.dot(f) > 0.0: want = (f * 0.45 + v.normalized() * 0.55).normalized()
		want.y = clampf(want.y, -0.35, 0.35); if car.grounded == 0: want.y = clampf(v.normalized().y * 0.5, -0.3, 0.2)
		if cam_snap: cam_dir = want; cam_snap = false
		cam_dir = cam_dir.slerp(want.normalized(), 1.0 - exp(-dt * (6.5 if sp > 6 else 3.0))).normalized() if cam_dir.dot(want) > -0.98 else want; var acc := clampf((car.throttle * 0.35 - car.brake * 0.45) if not car.locked else 0.0, -1, 1); cam_h = lerpf(cam_h, acc, 1.0 - exp(-dt * 3.0))
		var d: float = [5.3, 7.2][cam_mode] * big + clampf(sp / 80.0, 0, 1) * 0.5 + cam_h * 0.55; var ht: float = [2.02, 2.65][cam_mode] * big; var dir := -cam_dir if look_back else cam_dir; var c := p - dir * d + Vector3(0, ht, 0)
		c.y = maxf(c.y, world.h(c.x, c.z) + 0.65); cam.global_position = c; cam.look_at(p + dir * 7.0 + Vector3(0, 0.86 * big, 0)); cam.fov = lerpf(58, 79, smoothstep(0.0, 1.0, clampf(sp / 85.0, 0, 1)))
	var n := shake * shake * 0.35 + clampf((sp - 45.0) / 60.0, 0, 1) * 0.010 + (0.012 * clampf(sp / 25.0, 0, 1) if car.surf in [1, 2, 3] and car.grounded > 0 else 0.0); var T := Time.get_ticks_msec() * 0.001
	cam.global_position += cam.global_basis * Vector3(sin(T * 47.0) + sin(T * 31.0), sin(T * 53.0) + cos(T * 37.0), 0) * n * 0.5; cam.near = 0.18
