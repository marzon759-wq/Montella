class_name Hud extends CanvasLayer
## All 2D: loading, menu, garage, event list, map, settings, driving HUD and multi-touch controls. Everything is built in code.
const PINK := Color(1.0, 0.05, 0.42); const ORANGE := Color(1.0, 0.55, 0.05); const DARK := Color(0.055, 0.03, 0.10, 0.82); const YEL := Color(1.0, 0.83, 0.16); const CYAN := Color(0.15, 0.85, 1.0)
var main; var root := Control.new(); var draw_ := Control.new(); var page := Control.new(); var mini_: ColorRect; var fxr: ColorRect; var black := ColorRect.new(); var white := ColorRect.new(); var credit_lbl: Label
var fonts := {}; var screen := "load"; var load_p := 0.0; var touches := {}; var btns := {}; var steer_v := 0.0; var wheel_id := -1; var wheel_x := 0.0; var dragging := false
var big_txt := ""; var big_t := 0.0; var toast_txt := ""; var toast_t := 0.0; var bank_txt := ""; var bank_t := 0.0; var stunt_ := []; var stunt_t := 0.0; var xp_t := 0.0; var xp_gain := 0; var lvl_t := 0.0; var rw := false; var rw_t := 0.0
var map_zoom := 0.24; var map_c := Vector2.ZERO; var map_sel := -1; var prev_screen := "menu"; var icons := {}; var pinch := 0.0; var press_glow := {}; var tick_ := 0.0; var shown_spd := 0.0; var swipe := 0.0; var chain_pop := 0.0; var last_n := 0; var ev_scroll := 0
var safe := Vector4.ZERO; var ui_time := 0.0

func f(w := 800, italic := true) -> Font:
	var k := w * 2 + int(italic)
	if not fonts.has(k): var v := FontVariation.new(); v.base_font = load("res://assets/fonts/Exo2-Italic.ttf" if italic else "res://assets/fonts/Exo2.ttf"); v.variation_opentype = {TextServerManager.get_primary_interface().name_to_tag("wght"): w}; fonts[k] = v
	return fonts[k]
func t(k: String) -> String: return Game.t(k)
func _ready() -> void:
	process_mode = Node.PROCESS_MODE_ALWAYS; layer = 5; root.set_anchors_preset(Control.PRESET_FULL_RECT); root.mouse_filter = Control.MOUSE_FILTER_IGNORE; add_child(root)
	fxr = ColorRect.new(); fxr.set_anchors_preset(Control.PRESET_FULL_RECT); fxr.mouse_filter = Control.MOUSE_FILTER_IGNORE; var s := Shader.new()
	s.code = "shader_type canvas_item;\nuniform float speed = 0.0; uniform float rewind = 0.0; uniform float vig = 0.35;\nfloat h(float n){ return fract(sin(n*91.7)*4375.5); }\nvoid fragment(){ vec2 p = UV - vec2(0.5,0.46); float r = length(p*vec2(1.25,1.0)); float a = atan(p.y,p.x)*26.0; float id = floor(a); float l = h(id+floor(TIME*14.0)); float ln = step(0.80,l)*smoothstep(0.5,0.0,abs(fract(a)-0.5))*smoothstep(0.42,0.75,r)*speed; float v = smoothstep(0.45,0.95,r)*vig; vec3 c = vec3(1.0)*ln*0.55; float al = max(ln*0.30, v); vec3 rc = mix(vec3(0.35,0.10,0.55), vec3(1.0,0.2,0.5), UV.y); float sc = (0.5+0.5*sin(UV.y*420.0+TIME*30.0))*0.10+0.10+r*0.30; COLOR = mix(vec4(c/max(al,0.001)*ln, al), vec4(rc, sc), rewind); }"
	var m := ShaderMaterial.new(); m.shader = s; fxr.material = m; root.add_child(fxr)
	draw_.set_anchors_preset(Control.PRESET_FULL_RECT); draw_.mouse_filter = Control.MOUSE_FILTER_IGNORE; draw_.draw.connect(_draw_hud)
	mini_ = ColorRect.new(); mini_.mouse_filter = Control.MOUSE_FILTER_IGNORE; var ms := Shader.new()
	ms.code = "shader_type canvas_item;\nuniform sampler2D map : filter_linear_mipmap, source_color; uniform vec2 pos = vec2(0.5); uniform float ang = 0.0; uniform float zoom = 0.09;\nvoid fragment(){ vec2 p = UV*2.0-1.0; float r = length(p); vec2 q = vec2(p.x*cos(ang)-p.y*sin(ang), p.x*sin(ang)+p.y*cos(ang)); vec3 c = texture(map, pos + q*zoom).rgb; c = mix(vec3(dot(c,vec3(0.33))), c, 1.1)*0.92; float edge = smoothstep(1.0,0.975,r); float ring = smoothstep(0.93,0.95,r); vec3 rc = mix(vec3(1.0,0.55,0.05), vec3(1.0,0.05,0.42), UV.y); COLOR = vec4(mix(c, rc, ring), edge*0.94); }"
	var mm := ShaderMaterial.new(); mm.shader = ms; mm.set_shader_parameter("map", load("res://assets/ui/map.png")); mini_.material = mm; mini_.visible = false; root.add_child(mini_); root.add_child(draw_)
	page.set_anchors_preset(Control.PRESET_FULL_RECT); page.mouse_filter = Control.MOUSE_FILTER_IGNORE; root.add_child(page)
	for q in [[white, Color(1, 1, 1, 0)], [black, Color(0.02, 0.01, 0.04, 0)]]: q[0].color = q[1]; q[0].set_anchors_preset(Control.PRESET_FULL_RECT); q[0].mouse_filter = Control.MOUSE_FILTER_IGNORE; root.add_child(q[0])
	icons = {"arrow": load("res://assets/ui/arrow.png"), "logo": load("res://assets/ui/logo.png")}
	Game.xp_changed.connect(func(g, _w): xp_gain = xp_gain + g if xp_t > 0 else g; xp_t = 2.6); Game.leveled.connect(func(_l): lvl_t = 3.5; if main.sound: main.sound.one("level")); root.resized.connect(_layout); _layout()

func _layout() -> void:
	var W := root.size.x if root.size.x > 10 else 1280.0; var Hh := root.size.y if root.size.y > 10 else 720.0; var win := Vector2(DisplayServer.window_get_size()); var sa := DisplayServer.get_display_safe_area(); safe = Vector4.ZERO
	if OS.has_feature("mobile") and win.x > 0: var k := W / win.x; safe = Vector4(clampf(sa.position.x * k, 0, 90), 0, clampf((win.x - sa.end.x) * k, 0, 90), 0)
	var L := safe.x + 24; var R := W - safe.z - 24
	btns = {"left": [Vector2(L + 78, Hh - 104), 74.0], "right": [Vector2(L + 246, Hh - 104), 74.0], "gas": [Vector2(R - 78, Hh - 128), 80.0], "brake": [Vector2(R - 244, Hh - 92), 68.0], "hand": [Vector2(R - 214, Hh - 236), 50.0], "rewind": [Vector2(R - 60, Hh - 272), 44.0],
		"pause": [Vector2(W * 0.5 + 118, 42), 30.0], "cam": [Vector2(W * 0.5 - 118, 42), 30.0], "map": [Vector2(L + 80, 84), 78.0], "photo": [Vector2(W * 0.5 - 188, 42), 30.0], "reset": [Vector2(W * 0.5 + 188, 42), 30.0], "event": [Vector2(W * 0.5, Hh - 100), 0.0]}
	mini_.position = Vector2(L, 8); mini_.size = Vector2(156, 156)

# ------------------------------------------------------------------ helpers for building pages
func _sb(c: Color, r := 6, skew := 0.12, b := 0, bc := Color.WHITE) -> StyleBoxFlat:
	var s := StyleBoxFlat.new(); s.bg_color = c; s.set_corner_radius_all(r); s.skew = Vector2(skew, 0); s.content_margin_left = 26; s.content_margin_right = 26; s.content_margin_top = 6; s.content_margin_bottom = 6; s.anti_aliasing = true
	if b > 0: s.set_border_width_all(b); s.border_color = bc
	return s
func _btn(txt: String, pos: Vector2, sz: Vector2, cb: Callable, prim := false, fs := 26) -> Button:
	var b := Button.new(); b.text = txt; b.position = pos; b.size = sz; b.add_theme_font_override("font", f(850)); b.add_theme_font_size_override("font_size", fs); b.focus_mode = Control.FOCUS_NONE; b.clip_text = true
	b.add_theme_stylebox_override("normal", _sb(PINK if prim else Color(0.10, 0.06, 0.17, 0.88), 6, 0.12, 0 if prim else 2, Color(1, 1, 1, 0.14))); b.add_theme_stylebox_override("hover", _sb(PINK.lightened(0.12) if prim else Color(0.20, 0.11, 0.32, 0.92), 6, 0.12, 2, ORANGE)); b.add_theme_stylebox_override("pressed", _sb(ORANGE, 6)); b.add_theme_stylebox_override("disabled", _sb(Color(0.12, 0.10, 0.16, 0.7), 6)); b.add_theme_color_override("font_disabled_color", Color(1, 1, 1, 0.35))
	b.pressed.connect(func(): main.sound.one("ui_ok" if prim else "ui", -4.0); cb.call()); page.add_child(b); return b
func _lbl(txt: String, pos: Vector2, fs := 24, w := 700, c := Color.WHITE, al := 0, width := 0.0) -> Label:
	var l := Label.new(); l.text = txt; l.position = pos; l.add_theme_font_override("font", f(w)); l.add_theme_font_size_override("font_size", fs); l.add_theme_color_override("font_color", c); l.add_theme_color_override("font_shadow_color", Color(0, 0, 0, 0.55)); l.add_theme_constant_override("shadow_offset_y", 2); l.mouse_filter = Control.MOUSE_FILTER_IGNORE
	if width > 0: l.size.x = width; l.horizontal_alignment = al as HorizontalAlignment
	page.add_child(l); return l
func _panel(pos: Vector2, sz: Vector2, c := DARK, skew := 0.0, r := 10) -> Panel: var p := Panel.new(); p.position = pos; p.size = sz; p.add_theme_stylebox_override("panel", _sb(c, r, skew)); page.add_child(p); return p
func _bar(pos: Vector2, w: float, v: float, c := ORANGE) -> void: _panel(pos, Vector2(w, 9), Color(1, 1, 1, 0.14), 0.3, 3); if v > 0.02: _panel(pos, Vector2(w * clampf(v, 0.02, 1), 9), c, 0.3, 3)
func _open(n: String) -> void:
	for c in page.get_children(): c.queue_free()
	if n != screen: prev_screen = screen
	screen = n; mini_.visible = n == "drive"; credit_lbl = null; touches.clear(); wheel_id = -1; steer_v = 0.0; page.modulate.a = 0.0; page.position.x = 26; var tw := create_tween().set_parallel(); tw.tween_property(page, "modulate:a", 1.0, 0.18); tw.tween_property(page, "position:x", 0.0, 0.22).set_trans(Tween.TRANS_CUBIC).set_ease(Tween.EASE_OUT)
func _money(n: int) -> String:
	var s := str(n); var o := ""; var i := s.length()
	while i > 3: o = "." + s.substr(i - 3, 3) + o; i -= 3
	return s.substr(0, i) + o + " CR"
func _head(title: String) -> void:
	var W := root.size.x; var g := Panel.new(); g.position = Vector2(0, 0); g.size = Vector2(W, 74); g.add_theme_stylebox_override("panel", _sb(Color(0.04, 0.02, 0.08, 0.72), 0, 0)); g.mouse_filter = Control.MOUSE_FILTER_IGNORE; page.add_child(g); _lbl(title, Vector2(safe.x + 36, 14), 38, 900)
	credit_lbl = _lbl(_money(Game.credits), Vector2(W - safe.z - 336, 20), 28, 850, YEL, 2, 300)
	_lbl("%s %d" % [t("level"), Game.level], Vector2(W - safe.z - 560, 12), 22, 800, Color.WHITE, 2, 200); _bar(Vector2(W - safe.z - 520, 48), 160, float(Game.xp) / Game.level_need(Game.level), PINK)
func loading(p: float) -> void: load_p = maxf(load_p, p); draw_.queue_redraw()
func loaded() -> void: black.color.a = 1.0; create_tween().tween_property(black, "color:a", 0.0, 0.8)
func fade(cb: Callable, tm := 0.28) -> void:
	var tw := create_tween(); tw.tween_property(black, "color:a", 1.0, tm)
	if cb.is_valid(): tw.tween_callback(cb)
	tw.tween_interval(0.12); tw.tween_property(black, "color:a", 0.0, tm * 1.4)
func flash(a: float) -> void: white.color.a = a; create_tween().tween_property(white, "color:a", 0.0, 0.35)

# ------------------------------------------------------------------ pages
func show_menu() -> void:
	_open("menu"); var Hh := root.size.y; var x := safe.x + 56; var lg := TextureRect.new(); lg.texture = icons.logo; lg.expand_mode = TextureRect.EXPAND_IGNORE_SIZE; lg.stretch_mode = TextureRect.STRETCH_KEEP_ASPECT; lg.position = Vector2(x - 12, 34); lg.size = Vector2(430, 118); lg.mouse_filter = Control.MOUSE_FILTER_IGNORE; page.add_child(lg)
	var y := 186.0
	_btn(t("play"), Vector2(x, y), Vector2(330, 84), func(): main.drive(), true, 38)
	for q in [["events", func(): show_events()], ["garage", func(): main.to_garage()], ["map", func(): show_map()], ["settings", func(): show_settings()]]: y += 94 if q[0] == "events" else 74; _btn(t(q[0]), Vector2(x, y), Vector2(290, 62), q[1])
	var s := Game.spec(Game.current); var W := root.size.x; _lbl(s.maker.to_upper(), Vector2(W - safe.z - 460, Hh - 130), 22, 700, ORANGE, 2, 420); _lbl(s.name, Vector2(W - safe.z - 460, Hh - 108), 48, 900, Color.WHITE, 2, 420)
	_lbl(_money(Game.credits), Vector2(W - safe.z - 340, 26), 28, 850, YEL, 2, 300); _lbl("%s %d" % [t("level"), Game.level], Vector2(W - safe.z - 340, 62), 22, 800, Color.WHITE, 2, 300)
func _cls(s: Dictionary) -> String: return "S" if s.pi >= 880 else ("A" if s.pi >= 700 else ("B" if s.pi >= 560 else "C"))
func show_garage() -> void:
	_open("garage"); var W := root.size.x; var Hh := root.size.y; var id: String = main.preview; var s := Game.spec(id); var own: bool = id in Game.owned; var x := safe.x + 36
	_head(t("garage")); _panel(Vector2(x - 8, 92), Vector2(384, 330)); _lbl(s.maker.to_upper(), Vector2(x + 14, 102), 20, 700, ORANGE); _lbl(s.name, Vector2(x + 14, 122), 40, 900); _panel(Vector2(x + 262, 108), Vector2(92, 34), PINK, 0.12, 5); _lbl("%s %d" % [_cls(s), s.pi], Vector2(x + 262, 109), 22, 900, Color.WHITE, 1, 92)
	var y := 182.0; var rows := [["%d HP" % int(s.hp), s.hp / 1150.0], ["%d kg" % int(s.kg), 1.0 - (s.kg - 900.0) / 1400.0], [spd_txt(s.top / 3.6), s.top / 400.0], [("Tutuş" if Game.set_.lang == 0 else "Grip"), (s.grip - 0.7) / 0.75], [("Arazi" if Game.set_.lang == 0 else "Offroad"), (s.off - 0.4) / 0.8], [["Arkadan itiş", "Rear-wheel drive"][Game.set_.lang] if s.drive < 0.05 else ["Dört çeker", "All-wheel drive"][Game.set_.lang], -1.0]]
	for r in rows: _lbl(r[0], Vector2(x + 14, y), 20, 650); if r[1] >= 0.0: _bar(Vector2(x + 178, y + 10), 176, r[1]); y += 38
	var i := Game.ORDER.find(id); var n := Game.ORDER.size(); _btn("‹", Vector2(W * 0.5 - 60, Hh - 92), Vector2(76, 68), func(): main.garage_show(Game.ORDER[posmod(i - 1, n)]); show_garage(), false, 44); _btn("›", Vector2(W * 0.5 + 200, Hh - 92), Vector2(76, 68), func(): main.garage_show(Game.ORDER[posmod(i + 1, n)]); show_garage(), false, 44); _lbl("%d / %d" % [i + 1, n], Vector2(W * 0.5 + 20, Hh - 76), 28, 800, Color.WHITE, 1, 176)
	_btn(t("back"), Vector2(x, Hh - 92), Vector2(170, 68), func(): go_back())
	if own: _btn(t("selected") if id == Game.current else t("select"), Vector2(W - safe.z - 316, Hh - 92), Vector2(280, 68), func(): Game.current = id; Game.save_game(); show_garage(), id != Game.current, 28).disabled = id == Game.current
	else: _btn("%s · %s" % [t("buy"), _money(s.price)], Vector2(W - safe.z - 396, Hh - 92), Vector2(360, 68), func(): _buy(id), true, 26)
	# paint swatches
	var px := W - safe.z - 330; _panel(Vector2(px - 14, 92), Vector2(308, 168)); _lbl(t("paint"), Vector2(px, 98), 20, 850, ORANGE)
	for k in Game.PAINTS.size():
		var b := Button.new(); b.focus_mode = Control.FOCUS_NONE; b.position = Vector2(px + (k % 6) * 46, 130 + (k / 6) * 58); b.size = Vector2(42, 50); var c: Color = Game.PAINTS[k][0].linear_to_srgb(); var sel: bool = Game.paint.get(id, -1) == k; for st in ["normal", "hover", "pressed"]: b.add_theme_stylebox_override(st, _sb(c, 6, 0.1, 3 if sel or st == "pressed" else 1, Color.WHITE if sel else Color(1, 1, 1, 0.3)))
		b.pressed.connect(func(): main.sound.one("ui"); main.car.set_paint(Game.PAINTS[k]); if own: Game.paint[id] = k; Game.save_game(); show_garage()); page.add_child(b)
	if own:
		_panel(Vector2(px - 14, 270), Vector2(308, 304)); _lbl(t("upgrade"), Vector2(px, 276), 20, 850, ORANGE); y = 308
		for k in Game.UPG:
			var lv := Game.upg_level(id, k); _lbl(Game.UPG[k][Game.set_.lang], Vector2(px, y), 21, 750); for q in 3: _panel(Vector2(px + q * 26, y + 32), Vector2(22, 8), ORANGE if q < lv else Color(1, 1, 1, 0.16), 0.3, 2)
			var b := _btn(t("maxed") if lv >= 3 else _money(Game.upg_cost(id, k)), Vector2(px + 132, y - 1), Vector2(148, 52), func(): _upg(id, k), false, 19); b.disabled = lv >= 3 or Game.credits < Game.upg_cost(id, k); y += 65
func _upg(id: String, k: String) -> void: if Game.buy_upgrade(id, k): main.sound.one("bank"); main.car.s = Game.spec(id); show_garage()
func _buy(id: String) -> void:
	if id in Game.owned: return
	if Game.credits < Game.CARS[id].price: main.sound.one("fail"); toast(t("nocash")); return
	Game.owned.append(id); Game.current = id; Game.add_credits(-Game.CARS[id].price); main.sound.one("level"); flash(0.4); show_garage()
func show_events() -> void:
	_open("events"); _head(t("events")); var W := root.size.x; var x0 := safe.x + 36; var cw := (W - safe.x - safe.z - 72 - 3 * 16) / 4.0; var i := 0
	for r in main.world.ev.races:
		var p := Vector2(x0 + (i % 4) * (cw + 16), 94 + (i / 4) * 254); var c := _panel(p, Vector2(cw, 240), DARK, 0.0, 12); var th := TrackThumb.new(); th.pts = r.pts; th.closed = r.closed; th.position = Vector2(8, 8); th.size = Vector2(cw - 16, 116); th.mouse_filter = Control.MOUSE_FILTER_IGNORE; c.add_child(th)
		_lbl(["Asfalt", "Road"][Game.set_.lang] if r.cls == "road" else ["Arazi", "Dirt"][Game.set_.lang], p + Vector2(14, 8), 17, 800, CYAN if r.cls == "road" else ORANGE); var st := int(Game.stars.get(r.id, 0)); for k in 3: _lbl("★", p + Vector2(cw - 84 + k * 24, 4), 24, 800, YEL if k < st else Color(1, 1, 1, 0.2))
		_lbl(ev_name(r), p + Vector2(14, 124), 22, 850); _lbl("%.1f km · %d %s" % [r.len * r.laps / 1000.0, int(r.laps), t("laps")] if r.closed else "%.1f km · Sprint" % (r.len / 1000.0), p + Vector2(14, 153), 17, 600, Color(1, 1, 1, 0.75)); if Game.best.has(r.id): _lbl(tm(Game.best[r.id]), p + Vector2(cw - 134, 153), 17, 750, CYAN, 2, 120)
		var k := i; _btn("%s  %s" % [t("start").get_slice(" ", 0) if false else _money(int(r.reward)), "▶"], p + Vector2(12, 182), Vector2(cw - 24, 48), func(): main.start_race(k), true, 22); i += 1
	_btn(t("back"), Vector2(x0, root.size.y - 92), Vector2(170, 68), func(): go_back())
func ev_name(r: Dictionary) -> String: return r.name if Game.set_.lang == 0 else {"fest": "Festival Loop", "coast": "Coast Sprint", "volcano": "Volcano Climb", "desert": "Desert Rally", "jungle": "Jungle Trail", "town": "Night Town", "foot": "Foothill Run", "goliath": "The Grand Montella"}[r.id]
func show_settings() -> void:
	_open("settings"); _head(t("settings")); var S: Dictionary = Game.set_; var W := root.size.x; var x0 := safe.x + 36; var cw := (W - safe.x - safe.z - 72 - 20) / 2.0; var i := 0
	var rows := [["steer", ["s_btn", "s_wheel", "s_tilt"], "steer"], ["quality", ["q0", "q1", "q2", "q3"], "quality"], ["assist", ["a0", "a1", "a2"], "assist"], ["dynres", ["off", "on"], "dynres"], ["autogas", ["off", "on"], "autogas"], ["music", [], "music"], ["difficulty", ["d0", "d1", "d2"], "diff"], ["sfx", [], "sfx"], ["units", ["km/h", "mph"], "mph"], ["lang", ["Türkçe", "English"], "lang"], ["time", [], "_time"], ["weather", ["w1", "w2"], "_wx"]]
	for r in rows:
		var p := Vector2(x0 + (i % 2) * (cw + 20), 92 + (i / 2) * 84); _panel(p, Vector2(cw, 72), DARK, 0.0, 10); _lbl(t(r[0]), p + Vector2(20, 19), 24, 750); var key: String = r[2]; var txt: String
		if key == "_time": txt = "%02d:%02d" % [int(main.world.tod), int(fmod(main.world.tod, 1.0) * 60)]
		elif key == "_wx": txt = t("w2" if main.world.rain_target > 0.5 else "w1")
		elif r[1].is_empty(): txt = "%d%%" % int(round(S[key] * 100))
		else: txt = t(r[1][S[key]])
		var ch := func(d: int): _setv(key, r[1].size(), d)
		_btn("‹", p + Vector2(cw - 330, 8), Vector2(62, 56), func(): ch.call(-1), false, 32); _btn("›", p + Vector2(cw - 76, 8), Vector2(62, 56), func(): ch.call(1), false, 32); _lbl(txt, p + Vector2(cw - 268, 20), 22, 800, YEL, 1, 192); i += 1
	_btn(t("back"), Vector2(x0, root.size.y - 92), Vector2(170, 68), func(): go_back())
func _setv(k: String, n: int, d: int) -> void:
	if k == "_time": main.world.set_time(fposmod(floorf(main.world.tod) + d * 1.0, 24.0)); main.world.update_lod(main.cam.global_position)
	elif k == "_wx": main.world.set_weather(0.0 if main.world.rain_target > 0.5 else 1.0, true); main.world.weather_t = 240.0
	elif n == 0: Game.set_[k] = clampf(snappedf(Game.set_[k] + d * 0.1, 0.05), 0, 1)
	else: Game.set_[k] = posmod(int(Game.set_[k]) + d, n)
	if k == "quality": Game.set_.autoq = 0
	if k in ["quality", "music", "sfx", "dynres"]: Game.settings_changed.emit()
	if main.car: main.car.assist = Game.set_.assist
	var ps := prev_screen; Game.save_game(); show_settings(); prev_screen = ps; page.modulate.a = 1.0; page.position.x = 0
func show_drive() -> void: _open("drive"); page.modulate.a = 1.0
func show_pause() -> void:
	_open("pause"); _dim(); var W := root.size.x; var x := W * 0.5 - 170; var y := 150.0; _lbl("II", Vector2(x, 66), 56, 900, PINK, 1, 340); var rc: bool = main.race.state != "idle"
	var L := [[t("resume"), func(): main.pause(false)]]
	if rc: L += [[t("restart"), func(): main.start_race(_race_idx())], [t("quit_race"), func(): main.quit_race()]]
	else: L += [[t("map"), func(): show_map()], [t("events"), func(): show_events()], [t("photo"), func(): main.photo(true)]]
	L += [[t("settings"), func(): show_settings()], [t("menu"), func(): fade(func(): main.to_menu())]]
	for q in L: _btn(q[0], Vector2(x, y), Vector2(340, 66), q[1], y < 160, 28); y += 78
func _race_idx() -> int:
	for i in main.world.ev.races.size(): if main.world.ev.races[i].id == main.race.def.id: return i
	return 0
func _dim(a := 0.62) -> void: var p := _panel(Vector2(-40, 0), root.size + Vector2(80, 0), Color(0.04, 0.02, 0.08, a), 0, 0); p.mouse_filter = Control.MOUSE_FILTER_STOP
func show_photo() -> void:
	_open("photo"); var Hh := root.size.y; _btn("✕", Vector2(safe.x + 30, 24), Vector2(76, 60), func(): main.photo(false), false, 28); _btn("●", Vector2(root.size.x - safe.z - 130, Hh * 0.5 - 50), Vector2(100, 100), func(): _shoot(), true, 50); _btn("–", Vector2(safe.x + 30, Hh - 90), Vector2(76, 60), func(): main.orbit_d = minf(16, main.orbit_d * 1.15), false, 34); _btn("+", Vector2(safe.x + 116, Hh - 90), Vector2(76, 60), func(): main.orbit_d = maxf(2.8, main.orbit_d / 1.15), false, 34); for q in [[-1, "☾"], [1, "☀"]]: _btn(["−1h", "+1h"][(q[0] + 1) / 2], Vector2(safe.x + 240 + (q[0] + 1) * 48, Hh - 90), Vector2(86, 60), func(): main.world.set_time(main.world.tod + q[0]), false, 24)
func _shoot() -> void:
	root.visible = false; await RenderingServer.frame_post_draw; var im := get_viewport().get_texture().get_image(); root.visible = true; main.sound.one("shutter"); flash(0.8); var n := "MontellaFest_%d.png" % int(Time.get_unix_time_from_system()); var d := OS.get_system_dir(OS.SYSTEM_DIR_PICTURES) if not Game.headless_test else ""; var e := im.save_png(d + "/" + n) if d != "" else FAILED; if e != OK: im.save_png("user://" + n)
	toast(["Kaydedildi: ", "Saved: "][Game.set_.lang] + n)
func show_result(r: Dictionary) -> void:
	_open("result"); _dim(0.5); var W := root.size.x; var Hh := root.size.y; var c := W * 0.5; _panel(Vector2(c - 330, 70), Vector2(660, Hh - 190), Color(0.055, 0.03, 0.10, 0.93), 0.0, 14); _panel(Vector2(c - 330, 70), Vector2(660, 8), PINK, 0, 4); _lbl(r.name.to_upper(), Vector2(c - 330, 92), 28, 800, Color(1, 1, 1, 0.8), 1, 660); _lbl("%d." % r.pos if Game.set_.lang == 0 else "#%d" % r.pos, Vector2(c - 330, 118), 118, 900, YEL if r.pos == 1 else Color.WHITE, 1, 660)
	for k in 3: var l := _lbl("★", Vector2(c - 114 + k * 80, 252), 68, 900, YEL if k < r.stars else Color(1, 1, 1, 0.14)); l.pivot_offset = Vector2(34, 48); l.scale = Vector2.ONE * 0.01; create_tween().tween_property(l, "scale", Vector2.ONE, 0.5).set_delay(0.25 + k * 0.22).set_trans(Tween.TRANS_BACK).set_ease(Tween.EASE_OUT)
	var y := 356.0
	for q in [[["Süre", "Time"][Game.set_.lang], tm(r.time) + ("   " + t("newrec") if r.rec else ""), CYAN], [t("reward"), "+" + _money(r.credits), YEL], ["XP", "+%d" % r.xp, PINK.lightened(0.3)]]: _lbl(q[0], Vector2(c - 250, y), 26, 650, Color(1, 1, 1, 0.75)); _lbl(q[1], Vector2(c - 150, y), 28, 850, q[2], 2, 400); y += 48
	_btn(t("restart"), Vector2(c - 330, Hh - 104), Vector2(320, 70), func(): main.start_race(_race_idx()), false, 24); _btn(t("continue"), Vector2(c + 10, Hh - 104), Vector2(320, 70), func(): main.quit_race(), true, 28)
func show_map() -> void:
	_open("map"); get_tree().paused = main.state == "drive"; map_sel = -1; map_c = Vector2(main.car.global_position.x, main.car.global_position.z); var m := MapView.new(); m.hud = self; m.set_anchors_preset(Control.PRESET_FULL_RECT); page.add_child(m); _btn(t("back"), Vector2(safe.x + 36, root.size.y - 92), Vector2(170, 68), func(): go_back())
func map_pick(i: int) -> void:
	var m := page.get_child(0); for c in page.get_children(): if c != m: c.queue_free()
	_btn(t("back"), Vector2(safe.x + 36, root.size.y - 92), Vector2(170, 68), func(): go_back()); map_sel = i
	if i < 0: return
	var r: Dictionary = main.world.ev.races[i]; var W := root.size.x; var x := W - safe.z - 380; _panel(Vector2(x, 90), Vector2(350, 390)); _lbl(ev_name(r), Vector2(x + 20, 104), 28, 900); _lbl("%.1f km · %s" % [r.len * r.laps / 1000.0, _money(int(r.reward))], Vector2(x + 20, 142), 20, 700, YEL); var th := TrackThumb.new(); th.pts = r.pts; th.closed = r.closed; th.position = Vector2(x + 20, 172); th.size = Vector2(310, 74); page.add_child(th); var p := Vector3(r.pts[8][0], r.pts[8][1], r.pts[8][2])
	_btn(t("start"), Vector2(x + 18, 256), Vector2(314, 62), func(): main.start_race(i), true, 25); _btn(t("route"), Vector2(x + 18, 328), Vector2(314, 60), func(): main.set_route(p); main.drive(), false, 23); _btn(t("travel"), Vector2(x + 18, 400), Vector2(314, 60), func(): main.travel(p), false, 23)
func go_back() -> void:
	match screen:
		"drive": if main.state == "drive" and main.race.state != "done": main.pause(true)
		"pause": main.pause(false)
		"photo": main.photo(false)
		"garage": main.to_menu()
		"result": main.quit_race()
		"events", "settings", "map":
			if main.state == "drive": main.pause(true)
			else: main.to_menu() if main.state != "menu" else show_menu()
		"menu": Game.save_game(); if OS.has_feature("mobile"): get_tree().quit()

# ------------------------------------------------------------------ messages
func big(s: String) -> void: big_txt = s; big_t = 1.0 if s != "" else 0.0
func toast(s: String) -> void: toast_txt = s; toast_t = 2.4
func banked(s: int) -> void: bank_txt = "+%d" % s; bank_t = 1.6
func stunt(a: String, b: String, c: String, rec: bool) -> void: stunt_ = [a, b, c, rec]; stunt_t = 3.6
func rewind(on: bool) -> void: rw = on
func tm(s: float) -> String: return "%d:%05.2f" % [int(s / 60), fmod(s, 60.0)]
func spd_txt(v: float) -> String: return "%d mph" % int(v * 2.23694) if Game.set_.mph else "%d km/h" % int(v * 3.6)

# ------------------------------------------------------------------ touch
func held(n: String) -> bool:
	for k in touches: if touches[k] == n: return true
	return false
func steer_input() -> float: 
	if Game.set_.steer == 2:
		var a := Input.get_accelerometer(); return clampf(a.x / 4.2, -1, 1) if absf(a.x) > 0.25 else 0.0
	if Game.set_.steer == 1: return wheel_x
	return (1.0 if held("right") else 0.0) - (1.0 if held("left") else 0.0)
func _pick(p: Vector2) -> String:
	var bst := ""; var bd := 1.32
	for n in btns:
		if n in ["left", "right"] and Game.set_.steer != 0 or n == "photo" and main.race.state != "idle": continue
		if n == "event":
			if main.near_event >= 0 and main.race.state == "idle" and Rect2(btns.event[0] - Vector2(190, 44), Vector2(380, 88)).has_point(p): return n
		else: var d: float = p.distance_to(btns[n][0]) / btns[n][1]; if d < bd: bd = d; bst = n
	return bst
func _input(e: InputEvent) -> void:
	if screen == "drive":
		if e is InputEventScreenTouch:
			if e.pressed:
				var n := _pick(e.position); touches[e.index] = n
				if n == "" and Game.set_.steer == 1 and e.position.x < root.size.x * 0.45: wheel_id = e.index; swipe = e.position.x; wheel_x = 0.0
				match n:
					"pause": go_back()
					"cam": main.cam_mode = (main.cam_mode + 1) % 3; main.sound.one("ui")
					"rewind": main.start_rewind()
					"reset": main.reset_car()
					"map": if main.race.state == "idle": show_map()
					"photo": if main.race.state in ["idle", "run"]: main.photo(true)
					"event": main.start_race(main.near_event)
			else: touches.erase(e.index); if e.index == wheel_id: wheel_id = -1; wheel_x = 0.0
			get_viewport().set_input_as_handled()
		elif e is InputEventScreenDrag:
			if e.index == wheel_id: wheel_x = clampf((e.position.x - swipe) / 120.0, -1, 1)
			elif touches.has(e.index) and touches[e.index] in ["left", "right", "gas", "brake", "hand"]: var n := _pick(e.position); if n in ["left", "right", "gas", "brake", "hand"]: touches[e.index] = n
	elif screen in ["photo", "garage"]:
		if e is InputEventScreenTouch: dragging = e.pressed and e.position.y > 90 and e.position.y < root.size.y - 110 and (screen == "photo" or e.position.x > 420 and e.position.x < root.size.x - 350)
		elif e is InputEventScreenDrag and dragging: main.orbit.x -= e.relative.x * 0.006; main.orbit.y = clampf(main.orbit.y + e.relative.y * 0.004, -0.02, 1.2)

# ------------------------------------------------------------------ drawing
func _process(dt: float) -> void:
	ui_time += dt
	for k in ["big_t", "toast_t", "bank_t", "stunt_t", "xp_t", "lvl_t", "chain_pop"]: set(k, maxf(0.0, get(k) - dt * (1.0 if k != "big_t" else 0.9)))
	if credit_lbl and is_instance_valid(credit_lbl): credit_lbl.text = _money(Game.credits)
	rw_t = move_toward(rw_t, 1.0 if rw else 0.0, dt * 6.0); var sp := 0.0
	if main.car and screen == "drive": sp = clampf((main.car.speed - 38.0) / 45.0, 0, 1); shown_spd = lerpf(shown_spd, main.car.speed, 1.0 - exp(-dt * 14.0))
	fxr.visible = screen != "load"; var m: ShaderMaterial = fxr.material; m.set_shader_parameter("speed", sp); m.set_shader_parameter("rewind", rw_t); m.set_shader_parameter("vig", 0.42 if screen != "drive" else 0.28)
	if mini_.visible and main.car: var mm: ShaderMaterial = mini_.material; var p: Vector3 = main.car.global_position; mm.set_shader_parameter("pos", Vector2(p.x, p.z) / 3072.0 + Vector2(0.5, 0.5)); mm.set_shader_parameter("ang", _heading()); mm.set_shader_parameter("zoom", 0.052 + clampf(main.car.speed / 80.0, 0, 1) * 0.03)
	for n in btns: press_glow[n] = move_toward(press_glow.get(n, 0.0), 1.0 if held(n) else 0.0, dt * 9.0)
	draw_.queue_redraw()
func _heading() -> float: var fw: Vector3 = -main.car.global_basis.z; return atan2(fw.x, -fw.z)
func txt(s: String, p: Vector2, fs: int, w := 800, c := Color.WHITE, al := 0, sh := true) -> void:       # al 0 left, 1 centre, 2 right; p.y = baseline
	var ft_ := f(w); if al > 0: p.x -= ft_.get_string_size(s, 0, -1, fs).x * (0.5 if al == 1 else 1.0)
	if sh: draw_.draw_string(ft_, p + Vector2(1.5, 2.5), s, 0, -1, fs, Color(0, 0, 0, 0.5 * c.a))
	draw_.draw_string(ft_, p, s, 0, -1, fs, c)
func para(p: Vector2, sz: Vector2, c: Color, sk := 0.18) -> void: var o := sz.y * sk; draw_.draw_colored_polygon(PackedVector2Array([p + Vector2(o, 0), p + Vector2(sz.x + o, 0), p + sz, p + Vector2(0, sz.y)]), c)
func _draw_hud() -> void:
	var W := root.size.x; var Hh := root.size.y; var D := draw_
	if screen == "load":
		D.draw_rect(Rect2(0, 0, W, Hh), Color(0.055, 0.03, 0.10)); for i in 9: var x := W * (i / 8.0) - 120.0; para(Vector2(x, 0), Vector2(36 + i * 9, Hh), Color(PINK.lerp(ORANGE, i / 8.0), 0.05 + 0.02 * sin(ui_time * 2.0 + i)), 0.35)
		var lg: Texture2D = icons.logo; D.draw_texture_rect(lg, Rect2(W * 0.5 - 330, Hh * 0.5 - 160, 660, 180), false); para(Vector2(W * 0.5 - 240, Hh * 0.72), Vector2(480, 12), Color(1, 1, 1, 0.12), 0.6); para(Vector2(W * 0.5 - 240, Hh * 0.72), Vector2(maxf(4, 480 * load_p), 12), PINK, 0.6); txt("%s  %d%%" % [t("loading"), int(load_p * 100)], Vector2(W * 0.5, Hh * 0.72 + 48), 22, 700, Color(1, 1, 1, 0.8), 1); return
	if toast_t > 0.0: var a := clampf(toast_t * 2.0, 0, 1); var w := f(800).get_string_size(toast_txt, 0, -1, 24).x + 56; para(Vector2(W * 0.5 - w * 0.5, 176), Vector2(w, 44), Color(0.05, 0.03, 0.1, 0.8 * a)); txt(toast_txt, Vector2(W * 0.5 + 4, 207), 24, 800, Color(1, 1, 1, a), 1)
	if lvl_t > 0.0 and screen in ["drive", "result"]: var a := clampf(lvl_t, 0, 1); txt("%s %d!" % [t("level"), Game.level], Vector2(W * 0.5, 262), 54, 900, Color(YEL, a), 1)
	if screen != "drive" or main.car == null: return
	var c: Car = main.car; var rc: bool = main.race.state != "idle"
	# --- minimap icons
	var mc: Vector2 = mini_.position + mini_.size * 0.5; var zoom: float = (mini_.material as ShaderMaterial).get_shader_parameter("zoom"); var ang := _heading(); var k := 78.0 / (zoom * 3072.0)
	var toM := func(q: Vector3, cl: bool) -> Vector2: var d := Vector2(q.x - c.global_position.x, q.z - c.global_position.z).rotated(-ang) * k; return mc + (d.limit_length(70.0) if cl else d)
	var line: PackedVector3Array = main.race.pts if rc else main.route; var i0: int = (main.race.prog[c][0] if main.race.prog.has(c) else 0) if rc else main.route_i
	if line.size() > 3:
		var pl := PackedVector2Array(); for j in range(0, 60, 2): var idx := i0 + j - (6 if rc else 0); if (rc and main.race.loop) or (idx >= 0 and idx < line.size()): var q: Vector2 = toM.call(line[posmod(idx, line.size())], false); if q.distance_to(mc) < 71.0: pl.append(q)
		if pl.size() > 1: D.draw_polyline(pl, Color(0, 0, 0, 0.5), 7.0, true); D.draw_polyline(pl, CYAN, 4.0, true)
	if rc:
		for o in main.race.rivals: var q: Vector2 = toM.call(o.global_position, false); if q.distance_to(mc) < 71: D.draw_circle(q, 5.5, Color(0, 0, 0, 0.6)); D.draw_circle(q, 4.0, PINK.lightened(0.25))
	else:
		for b in main.beacons: var q: Vector2 = toM.call(b.global_position, true); D.draw_circle(q, 7.0, Color(0, 0, 0, 0.6)); D.draw_circle(q, 5.0, YEL)
		for o in main.traffic: var q: Vector2 = toM.call(o.global_position, false); if q.distance_to(mc) < 71: D.draw_circle(q, 3.0, Color(1, 1, 1, 0.85))
	D.draw_set_transform(mc, 0, Vector2.ONE * 0.27); D.draw_texture(icons.arrow, Vector2(-48, -48), Color.WHITE); D.draw_set_transform(Vector2.ZERO); var nd := Vector2(0, -78).rotated(-ang); D.draw_circle(mc + nd, 10, Color(0.05, 0.03, 0.1)); txt("N", mc + nd + Vector2(0, 6), 15, 900, Color.WHITE, 1, false)
	# --- speedometer top right
	var sc := Vector2(W - safe.z - 112, 104); var r := 82.0; D.draw_circle(sc, r + 12, Color(0.05, 0.03, 0.10, 0.62)); var a0 := deg_to_rad(140); var a1 := deg_to_rad(400); D.draw_arc(sc, r, a0, a1, 48, Color(1, 1, 1, 0.14), 12, true); var rp := clampf(c.rpm, 0, 1.02); var red := rp > 0.93; if rp > 0.02: D.draw_arc(sc, r, a0, lerpf(a0, a1, rp), 40, Color(1, 0.12, 0.12) if red else PINK.lerp(ORANGE, rp), 12, true)
	D.draw_arc(sc, r + 8, lerpf(a0, a1, 0.93), a1, 8, Color(1, 0.12, 0.12), 3, true); for i in 9: var an := lerpf(a0, a1, i / 8.0); D.draw_line(sc + Vector2.from_angle(an) * (r - 13), sc + Vector2.from_angle(an) * (r - 6), Color(1, 1, 1, 0.7), 2, true)
	txt("%d" % int(shown_spd * (2.23694 if Game.set_.mph else 3.6)), sc + Vector2(-2, 14), 52, 900, Color.WHITE, 1); txt("MPH" if Game.set_.mph else "KM/H", sc + Vector2(0, 36), 16, 700, Color(1, 1, 1, 0.7), 1); var gr := "R" if c.fwd_speed < -0.8 else ("N" if c.locked else str(c.gear)); txt(gr, sc + Vector2(0, 74), 30, 900, YEL if not red else Color(1, 0.2, 0.2), 1)
	# --- race panel
	var px := mini_.position.x + 178
	if rc:
		var n: int = main.race.rivals.size() + 1; para(Vector2(px, 14), Vector2(116, 74), DARK); txt("%d" % main.race.place_, Vector2(px + 62, 74), 58, 900, YEL if main.race.place_ == 1 else Color.WHITE, 1); para(Vector2(px + 118, 14), Vector2(122, 34), DARK, 0.18); txt("/ %d" % n, Vector2(px + 184, 40), 24, 800, Color.WHITE, 1)
		var P: Array = main.race.prog.get(c, [0, 0, 0, 0, 0]); var tl: String = "%s %d/%d" % [t("lap"), mini(P[1] + 1, main.race.laps), main.race.laps] if main.race.loop and main.race.laps > 1 else "%d%%" % int(clampf(100.0 * P[2] / maxf(main.race.total * main.race.laps, 1), 0, 100)); para(Vector2(px + 114, 52), Vector2(122, 34), DARK, 0.18); txt(tl, Vector2(px + 178, 77), 21, 800, Color.WHITE, 1); txt(tm(main.race.time), Vector2(px + 8, 120), 28, 800)
		if Game.best.has(main.race.def.id): txt("%s %s" % [t("best"), tm(Game.best[main.race.def.id])], Vector2(px + 8, 144), 18, 650, Color(1, 1, 1, 0.65))
		if main.race.wrong > 1.2 and fmod(ui_time, 0.7) < 0.45: txt(t("wrong"), Vector2(W * 0.5, 250), 52, 900, Color(1, 0.15, 0.15), 1)
	else:
		txt("%02d:%02d" % [int(main.world.tod), int(fmod(main.world.tod, 1.0) * 60)], Vector2(px, 38), 24, 800); txt(_money(Game.credits), Vector2(px, 68), 22, 800, YEL); D.draw_rect(Rect2(px, 80, 130, 6), Color(1, 1, 1, 0.18)); D.draw_rect(Rect2(px, 80, 130.0 * Game.xp / Game.level_need(Game.level), 6), PINK); txt("%d" % Game.level, Vector2(px + 140, 89), 20, 900)
		if main.near_event >= 0: var e: Dictionary = main.world.ev.races[main.near_event]; var ep: Vector2 = btns.event[0]; var pu := 0.5 + 0.5 * sin(ui_time * 5.0); para(ep - Vector2(190, 44), Vector2(380, 88), Color(PINK, 0.92)); para(ep - Vector2(190, 44), Vector2(380, 5), Color(YEL, 0.5 + pu * 0.5), 0.0); txt(ev_name(e), ep + Vector2(0, -4), 28, 900, Color.WHITE, 1); txt(t("tap_event") + "  ▶", ep + Vector2(0, 28), 20, 700, Color(1, 1, 1, 0.9), 1)
	if xp_t > 0.0: txt("+%d XP" % xp_gain, Vector2(px, 176), 24, 850, Color(1.0, 0.45, 0.7, clampf(xp_t, 0, 1)))
	# --- skill chain
	var ch: Dictionary = main.chain
	if ch.pts > 0.0:
		if ch.n != last_n: last_n = ch.n; chain_pop = 0.25
		var s := 1.0 + chain_pop * 1.2; txt("%d" % int(ch.pts), Vector2(W * 0.5 - 6, 128), int(46 * s), 900, Color.WHITE, 1); txt("x%.1f" % ch.mult, Vector2(W * 0.5 + 28 + f(900).get_string_size("%d" % int(ch.pts), 0, -1, 46).x * 0.5, 116), 24, 900, YEL); txt("%s  +%d" % [t(ch.name), int(ch.val)], Vector2(W * 0.5, 160), 23, 800, ORANGE.lightened(0.25), 1); D.draw_rect(Rect2(W * 0.5 - 70, 170, 140, 4), Color(1, 1, 1, 0.2)); D.draw_rect(Rect2(W * 0.5 - 70, 170, 140 * clampf(ch.t / 2.6, 0, 1), 4), PINK)
	elif bank_t > 0.0: last_n = 0; txt(bank_txt, Vector2(W * 0.5, 130 - (1.6 - bank_t) * 14), 50, 900, Color(YEL, clampf(bank_t * 1.5, 0, 1)), 1)
	if stunt_t > 0.0: var a := clampf(minf(stunt_t, (3.6 - stunt_t) * 5.0), 0, 1); var o := (1.0 - a) * 60.0; para(Vector2(W * 0.5 - 250 + o, 226), Vector2(500, 112), Color(0.05, 0.03, 0.10, 0.85 * a)); para(Vector2(W * 0.5 - 250 + o, 226), Vector2(500, 5), Color(PINK, a), 0); txt(stunt_[0], Vector2(W * 0.5 + o, 256), 20, 800, Color(ORANGE, a), 1); txt(stunt_[1], Vector2(W * 0.5 + o, 302), 46, 900, Color(1, 1, 1, a), 1); txt(stunt_[2], Vector2(W * 0.5 + o, 328), 19, 800, Color(YEL if stunt_[3] else Color(0.8, 0.8, 0.85), a), 1)
	if big_t > 0.0 and big_txt != "": var q := 1.0 - big_t; txt(big_txt, Vector2(W * 0.5, Hh * 0.5 + 20), int(lerpf(170, 118, minf(q * 5.0, 1.0))), 900, Color(YEL if big_txt.length() < 2 else Color.WHITE, clampf(big_t * 3.0, 0, 1)), 1)
	if rw_t > 0.0: txt("◀◀", Vector2(W * 0.5, Hh * 0.5), 90, 900, Color(1, 1, 1, rw_t * (0.6 + 0.4 * sin(ui_time * 12.0))), 1)
	if main.race.state != "done": _draw_controls(D)

func _ring(D: Control, n: String, glow := PINK) -> Vector2:
	var b: Array = btns[n]; var g: float = press_glow.get(n, 0.0); var rr: float = b[1] * (1.0 - 0.06 * g); D.draw_circle(b[0], rr, Color(0.05, 0.03, 0.10, 0.36).lerp(Color(glow, 0.62), g)); D.draw_arc(b[0], rr, 0, TAU, 48, Color(1, 1, 1, 0.45 + 0.5 * g), 2.5, true); return b[0]
func _draw_controls(D: Control) -> void:
	var W := Color(1, 1, 1, 0.9)
	if Game.set_.steer == 0:
		for s in [-1, 1]: var p := _ring(D, "left" if s < 0 else "right"); D.draw_colored_polygon(PackedVector2Array([p + Vector2(30 * s, 0), p + Vector2(-16 * s, -32), p + Vector2(-4 * s, 0), p + Vector2(-16 * s, 32)]), W)
	elif Game.set_.steer == 1: var p := Vector2(safe.x + 190, root.size.y - 90); D.draw_line(p - Vector2(130, 0), p + Vector2(130, 0), Color(1, 1, 1, 0.25), 8, true); D.draw_circle(p + Vector2(wheel_x * 120, 0), 34, Color(PINK, 0.75)); D.draw_arc(p + Vector2(wheel_x * 120, 0), 34, 0, TAU, 32, W, 2.5, true)
	var g := _ring(D, "gas", Color(0.1, 0.8, 0.35)); for i in 3: para(g + Vector2(-22 - i * 0, 24 - i * 24), Vector2(44, 13), Color(1, 1, 1, 0.55 + i * 0.2), 0.0)
	var b := _ring(D, "brake", Color(1, 0.15, 0.1)); for i in 3: D.draw_rect(Rect2(b + Vector2(-21 + i * 16, -24), Vector2(10, 48)), W)
	var h := _ring(D, "hand", ORANGE); txt("P", h + Vector2(0, 13), 36, 900, W, 1, false); D.draw_arc(h, 30, -0.9, 0.9, 12, W, 3, true); D.draw_arc(h, 30, PI - 0.9, PI + 0.9, 12, W, 3, true)
	var r := _ring(D, "rewind", CYAN); for i in 2: D.draw_colored_polygon(PackedVector2Array([r + Vector2(-20 + i * 19, 0), r + Vector2(-2 + i * 19, -14), r + Vector2(-2 + i * 19, 14)]), W)
	var p2 := _ring(D, "pause"); for i in 2: D.draw_rect(Rect2(p2 + Vector2(-9 + i * 12, -10), Vector2(6, 20)), W)
	var q := _ring(D, "cam"); D.draw_rect(Rect2(q - Vector2(14, 8), Vector2(19, 16)), W); D.draw_colored_polygon(PackedVector2Array([q + Vector2(6, 0), q + Vector2(15, -8), q + Vector2(15, 8)]), W)
	var rs := _ring(D, "reset"); D.draw_arc(rs, 11, -0.6, 4.2, 18, W, 3.5, true); D.draw_colored_polygon(PackedVector2Array([rs + Vector2(15, -12), rs + Vector2(14, 1), rs + Vector2(3, -6)]), W)
	if main.race.state != "idle": return
	var ph := _ring(D, "photo"); D.draw_rect(Rect2(ph - Vector2(14, 8), Vector2(28, 18)), W); D.draw_rect(Rect2(ph - Vector2(6, 12), Vector2(12, 5)), W); D.draw_circle(ph + Vector2(0, 1), 6, Color(0.15, 0.08, 0.2))

class TrackThumb extends Control:
	var pts: Array; var closed := false
	func _draw() -> void:
		var a := Vector2(INF, INF); var b := -a; for p in pts: a = a.min(Vector2(p[0], p[2])); b = b.max(Vector2(p[0], p[2]))
		var s := minf((size.x - 24) / maxf(b.x - a.x, 1), (size.y - 24) / maxf(b.y - a.y, 1)); var o := size * 0.5 - (a + b) * 0.5 * s; var L := PackedVector2Array(); var st := maxi(1, pts.size() / 160)
		for i in range(0, pts.size(), st): L.append(Vector2(pts[i][0], pts[i][2]) * s + o)
		if closed: L.append(L[0])
		draw_polyline(L, Color(0, 0, 0, 0.5), 8, true); draw_polyline(L, Hud.PINK, 4.5, true); draw_circle(L[0], 6, Hud.YEL)
class MapView extends Control:
	var hud: Hud; var tex: Texture2D = load("res://assets/ui/map.png"); var pts := {}; var moved := 0.0; var pd := 0.0
	func w2s(x: float, z: float) -> Vector2: return size * 0.5 + (Vector2(x, z) - hud.map_c) * hud.map_zoom
	func _ready() -> void: hud.map_zoom = 0.42
	func _process(_d: float) -> void: queue_redraw()
	func _draw() -> void:
		draw_rect(Rect2(Vector2.ZERO, size), Color(0.035, 0.09, 0.13)); var o := w2s(-1536, -1536); draw_texture_rect(tex, Rect2(o, Vector2.ONE * 3072 * hud.map_zoom), false); var W: World = hud.main.world; var m = hud.main
		if m.route.size() > 3: var L := PackedVector2Array(range(0, m.route.size(), 3).map(func(i): return w2s(m.route[i].x, m.route[i].z))); draw_polyline(L, Hud.CYAN, 5, true)
		if hud.map_sel >= 0: var R: Array = W.ev.races[hud.map_sel].pts; var L := PackedVector2Array(range(0, R.size(), 3).map(func(i): return w2s(R[i][0], R[i][2]))); draw_polyline(L, Color(0, 0, 0, 0.6), 9, true); draw_polyline(L, Hud.PINK, 5, true)
		for z in W.ev.zones: _ic(w2s(z.pts[0][0], z.pts[0][2]), "D", Color(0.45, 0.2, 0.9), 13, Game.best.has("dzone:" + z.name))
		for r in W.ev.radars: _ic(w2s(r.x, r.z), "R", Color(0.05, 0.5, 0.75), 13, Game.best.has("radar:" + r.name))
		for r in W.ev.ramps: _ic(w2s(r.x, r.z), "!", Color(0.85, 0.35, 0.02), 13, Game.best.has("danger:" + r.name))
		for i in W.ev.boards.size(): if not Game.boards.has(i): draw_circle(w2s(W.ev.boards[i].x, W.ev.boards[i].z), 4, Hud.PINK)
		for i in W.ev.races.size(): var p: Array = W.ev.races[i].pts[8]; _ic(w2s(p[0], p[2]), str(i + 1), Hud.PINK if i != hud.map_sel else Hud.ORANGE, 19, int(Game.stars.get(W.ev.races[i].id, 0)) > 0)
		var c: Vector3 = m.car.global_position; draw_set_transform(w2s(c.x, c.z), hud._heading(), Vector2.ONE * 0.42); draw_texture(hud.icons.arrow, Vector2(-48, -48), Color.WHITE); draw_set_transform(Vector2.ZERO)
		draw_string(hud.f(900), Vector2(hud.safe.x + 40, 56), "COSTA MONTELLA", 0, -1, 36, Color.WHITE)
	func _ic(p: Vector2, s: String, c: Color, r: float, done: bool) -> void: draw_circle(p, r + 2.5, Hud.YEL if done else Color.WHITE); draw_circle(p, r, c); var f := hud.f(900); var fs := int(r * 1.25); draw_string(f, p + Vector2(-f.get_string_size(s, 0, -1, fs).x * 0.5 - 1, fs * 0.36), s, 0, -1, fs, Color.WHITE)
	func _gui_input(e: InputEvent) -> void:
		if e is InputEventMouseButton and e.pressed and e.button_index in [4, 5]: hud.map_zoom = clampf(hud.map_zoom * (1.15 if e.button_index == 4 else 0.87), 0.2, 1.6)
	func _input(e: InputEvent) -> void:
		if e is InputEventScreenTouch:
			if e.pressed: pts[e.index] = e.position; moved = 0.0; pd = 0.0
			else:
				if pts.size() == 1 and moved < 14.0: _tap(e.position)
				pts.erase(e.index); pd = 0.0
		elif e is InputEventScreenDrag and pts.has(e.index):
			pts[e.index] = e.position; moved += e.relative.length()
			if pts.size() >= 2:
				var v := pts.values(); var d: float = v[0].distance_to(v[1]); if pd > 1.0: hud.map_zoom = clampf(hud.map_zoom * d / pd, 0.2, 1.6); pd = d
			else: hud.map_c = (hud.map_c - e.relative / hud.map_zoom).clamp(Vector2(-1536, -1536), Vector2(1536, 1536))
	func _tap(p: Vector2) -> void:
		if (hud.map_sel >= 0 and p.x > size.x - 400 and p.y > 84 and p.y < 486) or (p.y > size.y - 100 and p.x < 260): return
		var R: Array = hud.main.world.ev.races; var b := -1; var bd := 44.0
		for i in R.size(): var d := w2s(R[i].pts[8][0], R[i].pts[8][2]).distance_to(p); if d < bd: bd = d; b = i
		if b != hud.map_sel: hud.map_pick(b)
