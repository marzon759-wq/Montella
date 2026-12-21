class_name Sound extends Node
## Engine synth (4 rpm layers crossfaded), tyres, wind, ambience, music, one-shots.
var eng: Array = []; var loops := {}; var shots: Array = []; var music: AudioStreamPlayer; var track := 0; var cache := {}
var rival: Array = []; var last_gear := 1; var last_thr := 0.0; var muted := false; var engine_kind := ""
var eng_on := false

func _wav(n: String, loop := true) -> AudioStream:
	if cache.has(n): return cache[n]
	var s: AudioStream = load("res://assets/audio/%s.%s" % [n, "wav" if ResourceLoader.exists("res://assets/audio/%s.wav" % n) else "ogg"])
	if s is AudioStreamWAV and loop: s.loop_mode = AudioStreamWAV.LOOP_FORWARD; s.loop_begin = 0; s.loop_end = int(s.get_length() * s.mix_rate)
	cache[n] = s; return s
func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS
	for b in ["Music", "Sfx"]: AudioServer.add_bus(); AudioServer.set_bus_name(AudioServer.bus_count - 1, b); AudioServer.set_bus_send(AudioServer.bus_count - 1, "Master")
	var lim := AudioEffectHardLimiter.new(); AudioServer.add_bus_effect(0, lim)
	var lp := AudioEffectLowPassFilter.new(); lp.cutoff_hz = 20000; AudioServer.add_bus_effect(1, lp)
	for i in 4: var p := AudioStreamPlayer.new(); p.bus = "Sfx"; p.volume_db = -80; add_child(p); eng.append(p)
	for n in ["skid", "gravel", "wind", "road", "rain", "sea", "crowd"]: var p := AudioStreamPlayer.new(); p.bus = "Sfx"; p.stream = _wav(n); p.volume_db = -80; add_child(p); loops[n] = p
	for i in 8: var p := AudioStreamPlayer.new(); p.bus = "Sfx"; add_child(p); shots.append(p)
	for i in 3: var p := AudioStreamPlayer3D.new(); p.bus = "Sfx"; p.unit_size = 7.0; p.max_distance = 110.0; p.attenuation_filter_cutoff_hz = 9000; p.doppler_tracking = AudioStreamPlayer3D.DOPPLER_TRACKING_PHYSICS_STEP; add_child(p); rival.append(p)
	for n in ["bank", "boom", "check", "count", "crash0", "crash1", "crash2", "fail", "go", "level", "pop", "shift", "shutter", "skill", "smash", "ui", "ui_ok", "whoosh", "win"]: _wav(n, false)
	for k in ["i4", "i6", "v8", "v12"]: for i in 4: _wav("eng_%s_%d" % [k, i])
	music = AudioStreamPlayer.new(); music.bus = "Music"; add_child(music); music.finished.connect(next_track); apply()
func apply() -> void:
	AudioServer.set_bus_volume_db(1, linear_to_db(maxf(0.0001, Game.set_.music * 0.75))); AudioServer.set_bus_volume_db(2, linear_to_db(maxf(0.0001, Game.set_.sfx)))
	AudioServer.set_bus_mute(1, Game.set_.music < 0.01)
func next_track() -> void: track = track % 3 + 1; music.stream = _wav("music%d" % track, false); music.play()
func play_track(i: int) -> void:
	if track != i or not music.playing: track = i - 1; next_track()
func muffle(on: bool) -> void: (AudioServer.get_bus_effect(1, 0) as AudioEffectLowPassFilter).cutoff_hz = 900 if on else 20000
func one(n: String, db := 0.0, pitch := 1.0) -> void:
	for p in shots:
		if not p.playing: p.stream = _wav(n, false); p.volume_db = db; p.pitch_scale = pitch; p.play(); return
func set_engine(k: String) -> void:
	engine_kind = k
	for i in 4: eng[i].stream = _wav("eng_%s_%d" % [k, i]); eng[i].play()
func _fade(p: AudioStreamPlayer, lin: float, dt: float, sp := 10.0) -> void:
	var c := db_to_linear(p.volume_db); c = lerpf(c, lin, 1.0 - exp(-dt * sp)); p.volume_db = linear_to_db(maxf(c, 0.0001))
	if c > 0.002 and not p.playing: p.play()
	elif c < 0.0012 and p.playing: p.stop()
const BASE := [1100.0, 2600.0, 4600.0, 7000.0]
func tick(dt: float, car: Car, w: World, cam: Vector3, rivals: Array, active: bool) -> void:
	var on := 1.0 if active else 0.0
	if car:
		if engine_kind != car.s.cyl: set_engine(car.s.cyl)
		var red: float = {"i4": 7400.0, "i6": 7600.0, "v8": 6900.0, "v12": 8900.0}[engine_kind]; var rpm := lerpf(850, red, clampf(car.rpm, 0, 1.03)); var load_ := 0.45 + 0.55 * car.throttle
		for i in 4:
			var c: float = BASE[i]; var g := 0.0
			if i == 0: g = clampf(inverse_lerp(2400, 1300, rpm), 0, 1)
			elif i == 3: g = clampf(inverse_lerp(4900, 6600, rpm), 0, 1)
			else: g = clampf(1.0 - absf(log(rpm / c) / log(1.75)), 0, 1)
			var p: AudioStreamPlayer = eng[i]; p.pitch_scale = clampf(rpm / c, 0.3, 3.0); _fade(p, sqrt(g) * load_ * 0.50 * on, dt, 18.0)
		if active:
			if car.gear > last_gear: one("shift", -9.0)
			if last_thr > 0.7 and car.throttle < 0.2 and car.rpm > 0.62: one("pop", -9.0, randf_range(0.9, 1.15))
		last_gear = car.gear; last_thr = car.throttle
		var hard := car.surf == 0 or car.surf == 4; var sp := clampf(car.speed / 60.0, 0, 1.3)
		_fade(loops.skid, clampf(car.skid - 0.12, 0, 1) * (0.55 if hard else 0.0) * on * (1.0 - 0.5 * w.wet), dt); loops.skid.pitch_scale = 0.86 + 0.25 * sp
		_fade(loops.gravel, (0.0 if hard else clampf(car.speed / 22.0, 0, 1) * 0.6) * on * (1.0 if car.grounded > 0 else 0.0), dt); loops.gravel.pitch_scale = 0.75 + 0.5 * sp
		_fade(loops.wind, clampf(sp * sp * 0.75, 0, 0.8) * on, dt, 4.0); loops.wind.pitch_scale = 0.8 + 0.5 * sp; _fade(loops.road, sp * 0.55 * on * (1.0 if car.grounded > 0 else 0.0), dt); loops.road.pitch_scale = 0.7 + 0.6 * sp
	_fade(loops.rain, w.raining * 0.5, dt, 2.0); _fade(loops.sea, clampf(1.0 - (cam.x + 1130.0) / 260.0, 0, 1) * 0.32, dt, 2.0); _fade(loops.crowd, clampf(1.0 - (Vector2(cam.x - 40, cam.z - 190).length() - 90.0) / 170.0, 0, 1) * 0.30, dt, 2.0)
	var near := rivals.filter(func(r): return is_instance_valid(r) and r.global_position.distance_to(cam) < 100.0); near.sort_custom(func(a, b): return a.global_position.distance_squared_to(cam) < b.global_position.distance_squared_to(cam))
	for i in 3:
		var p: AudioStreamPlayer3D = rival[i]
		if i < near.size() and active:
			var r: Car = near[i]; var st := _wav("eng_%s_2" % r.s.cyl)
			if p.stream != st: p.stream = st; p.play()
			if not p.playing: p.play()
			p.global_position = r.global_position; p.pitch_scale = clampf(0.45 + r.rpm * 1.05, 0.3, 2.0); p.volume_db = -5.0
		elif p.playing: p.stop()
