class_name World extends Node3D
## Builds Costa Montella: terrain chunks, roads, ~20 000 placed objects, sky, sea, weather.

const N := 1537
const HALF := 1536.0
const CHUNK := 128.0
var H: PackedFloat32Array
var ctrl_img: Image; var tn_img: Image
var ev: Dictionary
var mats := {}; var meshes := {}
var chunks: Array = []                     # [MeshInstance3D, centre Vector2, lod]
var lod_mesh: Array = []
var grid := {}                              # breakables: Vector2i -> [[type, mm, idx, pos, r], ...]
var broken: Array = []
var spinners: Array = []                    # animated nodes
var env := Environment.new(); var we := WorldEnvironment.new(); var sun := DirectionalLight3D.new(); var sky_mat := ShaderMaterial.new()
var grass: MultiMeshInstance3D; var rain: MultiMeshInstance3D
var tod := 10.5; var tod_speed := 0.012      # in-game hours per second
var wet := 0.0; var raining := 0.0; var rain_target := 0.0; var weather_t := 90.0
var night := 0.0
var sky_timer := 0.0; var cloud := 0.0; var windt := 0.0
var astar := AStar3D.new()
var veg_scale := 1.0; var car_dir := Vector3.FORWARD
var body_cells := {}
signal progress(p: float)

static var T := "res://assets/tex/"

# type -> [visible range, casts shadow, solid (0 none, r>0 cylinder radius, -1 boxes come from the collider list), break radius (0 = no), cell]
const TYPES := {
	"tree_a": [150, 1, 0.38, 0.0], "tree_b": [150, 1, 0.45, 0.0], "tree_c": [140, 1, 0.30, 0.0], "palm_a": [170, 1, 0.30, 0.0], "palm_b": [160, 1, 0.28, 0.0],
	"bush_a": [130, 0, 0.0, 0.0], "bush_b": [120, 0, 0.0, 0.0], "fern": [85, 0, 0.0, 0.0], "cactus_a": [150, 1, 0.0, 0.75], "cactus_b": [150, 1, 0.0, 0.65], "agave": [120, 0, 0.0, 0.8], "prickly": [130, 0, 0.0, 0.9],
	"rock_a": [340, 1, 1.0, 0.0], "rock_b": [700, 1, 2.3, 0.0], "rock_c": [95, 0, 0.0, 0.0],
	"lamp": [220, 1, 0.0, 0.45], "bench": [120, 0, 0.0, 0.9], "stall": [220, 1, 0.0, 1.6], "bunting": [200, 0, 0.0, 0.0], "barrier": [200, 0, 0.0, 0.0], "cone": [120, 0, 0.0, 0.4], "hay": [180, 1, 0.0, 0.9], "tyres": [160, 1, 0.0, 0.8], "umbrella": [200, 1, 0.0, 1.2], "chevron": [260, 0, 0.0, 0.7], "fence4": [230, 0, 0.0, 2.1], "wall4": [320, 0, -1, 0.0], "guardrail": [320, 0, -1, 0.0], "pole": [420, 0, -1, 0.0], "flagpole": [360, 0, 0.0, 0.4],
	"person_a": [130, 0, 0.0, 0.0], "person_b": [130, 0, 0.0, 0.0], "person_c": [130, 0, 0.0, 0.0], "tent": [520, 1, -1, 0.0], "container": [420, 1, -1, 0.0], "truck": [320, 1, -1, 0.0], "bonus": [380, 1, 0.0, 1.9], "radar": [380, 0, 0.0, 0.0], "boat": [400, 1, 0.0, 0.0],
}

func h(x: float, z: float) -> float:
	var fx := clampf((x + HALF) * 0.5, 0.0, N - 1.001); var fz := clampf((z + HALF) * 0.5, 0.0, N - 1.001)
	var i := int(fx); var j := int(fz); var u := fx - i; var v := fz - j; var b := j * N + i
	return lerpf(lerpf(H[b], H[b + 1], u), lerpf(H[b + N], H[b + N + 1], u), v)
func normal(x: float, z: float) -> Vector3: return Vector3(h(x - 1.5, z) - h(x + 1.5, z), 3.0, h(x, z - 1.5) - h(x, z + 1.5)).normalized()
func _px(im: Image, x: float, z: float) -> Color: return im.get_pixel(clampi(int((x + HALF) * 0.5 + 0.5), 0, N - 1), clampi(int((z + HALF) * 0.5 + 0.5), 0, N - 1))
## 0 asphalt, 1 dirt, 2 sand, 3 grass, 4 cobble
func surface(x: float, z: float) -> int:
	var t := _px(tn_img, x, z); var town := t.a
	if t.b > 0.35: return 1 if dirt_road.has(Vector2i(int(x + HALF) >> 3, int(z + HALF) >> 3)) else (4 if town > 0.5 else 0)
	if town > 0.5: return 4
	var c := _px(ctrl_img, x, z)
	if c.r > 0.45: return 2
	return 3 if c.g + c.b > 0.45 else 1
var dirt_road := {}

# ------------------------------------------------------------------ boot
var _t0 := 0
func _lap(n: String) -> void:
	if Game.headless_test: print("build %s %d ms" % [n, Time.get_ticks_msec() - _t0])
	_t0 = Time.get_ticks_msec()
func build() -> void:
	var tree := get_tree()
	H = FileAccess.get_file_as_bytes("res://assets/world/height.bin").to_float32_array()
	ctrl_img = Image.new(); ctrl_img.load_png_from_buffer(FileAccess.get_file_as_bytes("res://assets/world/ctrl.bin"))
	tn_img = Image.new(); tn_img.load_png_from_buffer(FileAccess.get_file_as_bytes("res://assets/world/tn.bin"))
	ev = JSON.parse_string(FileAccess.get_file_as_string("res://assets/world/events.json"))
	progress.emit(0.08); await tree.process_frame
	_lap("files"); _materials(); _lap("materials"); progress.emit(0.18); await tree.process_frame
	_sky(); _terrain(); _lap("terrain"); progress.emit(0.32); await tree.process_frame
	_roads(); _lap("roads"); progress.emit(0.42); await tree.process_frame
	for g in ["town", "fest", "road", "veg"]: _load_props(g)
	_lap("props")
	progress.emit(0.55); await tree.process_frame
	await _place(); _lap("place"); progress.emit(0.9); await tree.process_frame
	_water(); _grass(); _rain(); _graph(); apply_quality(); set_time(tod); _lap("rest"); progress.emit(1.0)

func tex(n: String) -> Texture2D: return load(T + n + ".png")
func sm(sh: String, p := {}) -> ShaderMaterial:
	var m := ShaderMaterial.new(); m.shader = load("res://shaders/%s.gdshader" % sh)
	for k in p: m.set_shader_parameter(k, p[k])
	return m
func tiled(n: String, scale: float, p := {}) -> ShaderMaterial:
	var d := {"alb": tex(n + "_a"), "nrm": tex(n + "_n"), "scale": scale}; d.merge(p); return sm("tiled", d)

func _materials() -> void:
	mats = {
		"plaster": tiled("plaster", 0.30, {"palette": true, "grime": 1.0}), "trim": tiled("plaster", 0.5, {"tint": Color(0.98, 0.95, 0.88)}), "rooftile": tiled("rooftile", 0.42, {"bump": 1.2}), "planks": tiled("planks", 0.6), "concrete": tiled("concrete", 0.35),
		"blocks": tiled("blocks", 0.28, {"grime": 0.5}), "bark": tiled("bark", 0.9, {"tint": Color(1.3, 1.2, 1.1)}), "rock": tiled("rock", 0.32, {"bump": 1.3, "tint": Color(1.12, 1.05, 1.0)}), "cobble": tiled("cobble", 0.4),
		"window": sm("window"), "cactus": tiled("grass", 0.8, {"tint": Color(0.72, 0.95, 0.62), "bump": 0.4}), "glow_warm": sm("glow"), "glow_white": sm("glow", {"col": Color(1, 0.97, 0.92)}), "screen": sm("screen"), "cloth": sm("people"), "balloon": sm("balloon"), "flag": sm("flag"), "vc": sm("vc"),
	}
	var fol := tex("foliage")
	mats["leaf"] = sm("foliage", {"tex": fol})
	mats["leaf_tree"] = sm("foliage", {"tex": fol, "height": 10.0, "sway": 0.35, "tint_a": Color(0.98, 1.0, 0.85), "tint_b": Color(0.80, 0.92, 0.72)})
	mats["leaf_dry"] = sm("foliage", {"tex": fol, "height": 6.0, "sway": 0.3, "tint_a": Color(1.0, 0.98, 0.78), "tint_b": Color(0.92, 1.0, 0.74)})
	mats["leaf_palm"] = sm("foliage", {"tex": fol, "height": 8.0, "sway": 0.8, "tint_a": Color(1.05, 1.02, 0.82), "tint_b": Color(0.92, 1.0, 0.8)})
	mats["leaf_low"] = sm("foliage", {"tex": fol, "height": 1.4, "sway": 0.6, "tint_a": Color(1.0, 0.98, 0.78), "tint_b": Color(0.84, 0.96, 0.74)})
	mats["tentcloth"] = sm("people")

func fix(mesh: Mesh, type := "") -> Mesh:
	for i in mesh.get_surface_count():
		var m := mesh.surface_get_material(i); var n: String = m.resource_name.get_slice(".", 0) if m else "vc"
		if n == "leaf":
			if type.begins_with("tree_c"): n = "leaf_dry"
			elif type.begins_with("tree"): n = "leaf_tree"
			elif type.begins_with("palm"): n = "leaf_palm"
			elif type.begins_with("bush") or type == "fern": n = "leaf_low"
		if type == "agave": n = "vc_flat"
		if type.begins_with("person"): mesh.surface_set_material(i, mats["vc_people"] if n == "vc" else mats["cloth"]); continue
		if mats.has(n): mesh.surface_set_material(i, mats[n])
	return mesh

func _load_props(g: String) -> void:
	if not mats.has("vc_people"):
		var s3 := Shader.new(); s3.code = (load("res://shaders/vc.gdshader") as Shader).code.replace("shader_type spatial;", "shader_type spatial;\nrender_mode shadows_disabled;"); var m3 := ShaderMaterial.new(); m3.shader = s3; mats["vc_flat"] = m3
		var s := Shader.new(); s.code = (load("res://shaders/people.gdshader") as Shader).code.replace("ALBEDO = tn * COLOR.rgb", "ALBEDO = COLOR.rgb"); var m := ShaderMaterial.new(); m.shader = s; mats["vc_people"] = m
		var s2 := Shader.new(); s2.code = "shader_type spatial;\nrender_mode cull_back;\nvarying vec3 tn;\nconst vec3 C[5] = {vec3(.88,.86,.82),vec3(.85,.06,.30),vec3(.95,.45,.05),vec3(.04,.48,.52),vec3(.95,.70,.08)};\nvoid vertex(){ float a = atan(VERTEX.z, VERTEX.x); float s = step(0.5, fract(a * 8.0 / 6.28318)); tn = mix(C[0], C[int(floor(INSTANCE_CUSTOM.x*4.999))], 1.0); }\nvoid fragment(){ ALBEDO = tn * COLOR.rgb; ROUGHNESS = 0.85; BACKLIGHT = ALBEDO * 0.5; }"; var m2 := ShaderMaterial.new(); m2.shader = s2; mats["tentcloth"] = m2
	var sc: Node = (load("res://assets/props/%s.glb" % g) as PackedScene).instantiate()
	for c in sc.find_children("*", "MeshInstance3D", true, false):
		var nm := String(c.name); meshes[nm] = fix(c.mesh, nm)
		if nm == "tent": for i in c.mesh.get_surface_count(): if c.mesh.surface_get_material(i) == mats["cloth"]: c.mesh.surface_set_material(i, mats["tentcloth"])
	sc.free()

# ------------------------------------------------------------------ terrain
func _chunk_mesh(step: int) -> ArrayMesh:
	var n := 64 / step; var P := PackedVector3Array(); var C := PackedColorArray(); var I := PackedInt32Array(); var lod := step / 8.0
	for j in n + 1: for i in n + 1: P.append(Vector3(i * step * 2.0 - 64.0, 0, j * step * 2.0 - 64.0)); C.append(Color(0, lod, 0))
	for j in n:
		for i in n:
			var a := j * (n + 1) + i
			if (i + j) % 2 == 0: I.append_array([a, a + 1, a + n + 1, a + 1, a + n + 2, a + n + 1])
			else: I.append_array([a, a + 1, a + n + 2, a, a + n + 2, a + n + 1])
	for s in 4:
		var b := P.size()
		for k in n + 1:
			var g: Vector2i = [Vector2i(k, 0), Vector2i(n - k, n), Vector2i(0, n - k), Vector2i(n, k)][s]
			var p := Vector3(g.x * step * 2.0 - 64.0, 0, g.y * step * 2.0 - 64.0); P.append(p); C.append(Color(0, lod, 0)); P.append(p); C.append(Color(1, lod, 0))
		for k in n: var q := b + k * 2; I.append_array([q, q + 1, q + 2, q + 1, q + 3, q + 2])
	var A := []; A.resize(Mesh.ARRAY_MAX); A[Mesh.ARRAY_VERTEX] = P; A[Mesh.ARRAY_COLOR] = C; A[Mesh.ARRAY_INDEX] = I
	var m := ArrayMesh.new(); m.add_surface_from_arrays(Mesh.PRIMITIVE_TRIANGLES, A); return m

func _terrain() -> void:
	var hi := Image.create_from_data(N, N, false, Image.FORMAT_RF, H.to_byte_array()); mats["htex"] = ImageTexture.create_from_image(hi); mats["ctex"] = ImageTexture.create_from_image(ctrl_img); mats["ttex"] = ImageTexture.create_from_image(tn_img)
	var tm := sm("terrain", {"height_tex": mats.htex, "ctrl_tex": mats.ctex, "tn_tex": mats.ttex, "macro_tex": load("res://assets/world/macro.png"), "alb": load(T + "ground_a.png"), "nrm": load(T + "ground_n.png")})
	mats["terrain"] = tm
	for s in [1, 2, 4, 8]: var m := _chunk_mesh(s); m.surface_set_material(0, tm); lod_mesh.append(m)
	for cz in 24:
		for cx in 24:
			var x0 := cx * 64; var z0 := cz * 64; var lo := 1e9; var hi_ := -1e9
			for j in range(0, 65, 4): for i in range(0, 65, 4): var v := H[(z0 + j) * N + x0 + i]; lo = minf(lo, v); hi_ = maxf(hi_, v)
			if hi_ < -8.0: continue
			var mi := MeshInstance3D.new(); mi.mesh = lod_mesh[3]; mi.position = Vector3(cx * CHUNK - HALF + 64, 0, cz * CHUNK - HALF + 64)
			mi.custom_aabb = AABB(Vector3(-64, lo - 12, -64), Vector3(128, hi_ - lo + 20, 128)); mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF; mi.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF; add_child(mi)
			chunks.append([mi, Vector2(mi.position.x, mi.position.z), 3, (lo + hi_) * 0.5])
	var hs := HeightMapShape3D.new(); hs.map_width = N; hs.map_depth = N; var half := H.duplicate()
	for i in half.size(): half[i] *= 0.5
	hs.map_data = half
	var b := StaticBody3D.new(); b.collision_layer = 1; b.collision_mask = 0; var cs := CollisionShape3D.new(); cs.shape = hs; cs.scale = Vector3(2, 2, 2); b.add_child(cs); var pm := PhysicsMaterial.new(); pm.friction = 0.4; b.physics_material_override = pm; add_child(b)
	# invisible fence at the edge of the map
	for q in [[Vector3(0, 100, -1528), Vector3(3100, 400, 6)], [Vector3(0, 100, 1528), Vector3(3100, 400, 6)], [Vector3(1528, 100, 0), Vector3(6, 400, 3100)], [Vector3(-1420, 100, 0), Vector3(6, 400, 3100)]]:
		var c2 := CollisionShape3D.new(); var bx := BoxShape3D.new(); bx.size = q[1]; c2.shape = bx; c2.position = q[0]; b.add_child(c2)

func update_lod(cam: Vector3) -> void:
	var c := Vector2(cam.x, cam.z); var k := lerpf(0.75, 1.15, veg_scale)
	for q in chunks:
		var d: float = maxf(0.0, c.distance_to(q[1]) - 90.0); var l := 0 if d < 75.0 * k else (1 if d < 230.0 * k else (2 if d < 640.0 * k else 3))
		if l != q[2]: q[2] = l; q[0].mesh = lod_mesh[l]

func _roads() -> void:
	var sc: Node = (load("res://assets/world/roads.glb") as PackedScene).instantiate(); var rm := {}
	for c in sc.find_children("*", "MeshInstance3D", true, false):
		var n := String(c.name).split("__")[0]; var kind := n.split("_")[0]
		if not rm.has(n):
			var src: String = {"asphalt": "asphalt", "dirt": "dirt", "cobble": "cobble"}[kind]; var hw := float(c.mesh.surface_get_material(0).resource_name.split("_")[1])
			rm[n] = sm("road", {"alb": tex(src + "_a"), "nrm": tex(src + "_n"), "worn": tex("asphalt_worn_a"), "side": tex("dirt_a"), "noise_tex": tex("noise"), "hw": hw, "kind": {"asphalt": 0, "dirt": 1, "cobble": 2}[kind]})
		c.mesh.surface_set_material(0, rm[n]); c.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF; c.visibility_range_end = 1500.0; c.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF
		if kind == "dirt":
			var ab: AABB = c.mesh.get_aabb(); var arr: Array = c.mesh.surface_get_arrays(0); var g: Vector3 = c.position
			for v in arr[Mesh.ARRAY_VERTEX]: dirt_road[Vector2i(int(v.x + g.x + HALF) >> 3, int(v.z + g.z + HALF) >> 3)] = true
	add_child(sc)

# ------------------------------------------------------------------ objects
func _cell_body(p: Vector3) -> RID:
	var k := Vector2i(int(floorf(p.x / 128.0)), int(floorf(p.z / 128.0)))
	if not body_cells.has(k):
		var b := PhysicsServer3D.body_create(); PhysicsServer3D.body_set_mode(b, PhysicsServer3D.BODY_MODE_STATIC); PhysicsServer3D.body_set_collision_layer(b, 1); PhysicsServer3D.body_set_collision_mask(b, 0); PhysicsServer3D.body_set_param(b, PhysicsServer3D.BODY_PARAM_FRICTION, 0.15); PhysicsServer3D.body_set_param(b, PhysicsServer3D.BODY_PARAM_BOUNCE, 0.12); body_cells[k] = b
	return body_cells[k]
var shape_cache := {}

func _place() -> void:
	var f := FileAccess.open("res://assets/world/place.bin", FileAccess.READ); var hd: Dictionary = JSON.parse_string(f.get_buffer(f.get_32()).get_string_from_utf8())
	var imp: Dictionary = JSON.parse_string(FileAccess.get_file_as_string("res://assets/props/impostor.json")); var imp_t := tex("impostor"); var done := 0.0; var tl := Time.get_ticks_msec()
	for tn in hd.types:
		var type: String = tn[0]; var cnt := int(tn[1]); var D := f.get_buffer(cnt * 24).to_float32_array()
		var cfg: Array = TYPES.get(type, [2600, 1, -1, 0.0]); var cs := 128.0; var cells := {}
		for i in cnt:
			var k := Vector2i(int(floorf(D[i * 6] / cs)), int(floorf(D[i * 6 + 2] / cs)))
			if not cells.has(k): cells[k] = []
			cells[k].append(i)
		for k in cells:
			var ids: Array = cells[k]; var org := Vector3((k.x + 0.5) * cs, 0, (k.y + 0.5) * cs); org.y = D[ids[0] * 6 + 1]
			if cnt <= 12: org = Vector3(D[ids[0] * 6], org.y, D[ids[0] * 6 + 2])
			if type in ["ferris_wheel", "turbine_rotor", "balloon"]:
				for i in ids: _animated(type, Vector3(D[i * 6], D[i * 6 + 1], D[i * 6 + 2]), D[i * 6 + 3], D[i * 6 + 4], D[i * 6 + 5])
				continue
			var mm := MultiMesh.new(); mm.transform_format = MultiMesh.TRANSFORM_3D; mm.use_custom_data = true; mm.mesh = meshes[type]; mm.instance_count = ids.size()
			for n in ids.size():
				var i: int = ids[n]; var p := Vector3(D[i * 6], D[i * 6 + 1], D[i * 6 + 2]); var s := D[i * 6 + 4]; var b := Basis(Vector3.UP, D[i * 6 + 3])
				if type == "rock_a" or type == "rock_b" or type == "rock_c": b = Basis(Vector3(0, 1, 0).cross(normal(p.x, p.z)).normalized(), 0.0) if false else b
				mm.set_instance_transform(n, Transform3D(b.scaled(Vector3(s, s, s)), p - org)); mm.set_instance_custom_data(n, Color(D[i * 6 + 5], s, 0, 0))
				if cfg[2] > 0.0:
					var r: float = snappedf(cfg[2] * s, 0.1); var tall := not type.begins_with("rock"); var key := [r, tall]
					if not shape_cache.has(key): var c := CylinderShape3D.new(); c.radius = maxf(r, 0.2); c.height = 6.0 if tall else r * 1.6; shape_cache[key] = c
					PhysicsServer3D.body_add_shape(_cell_body(p), shape_cache[key].get_rid(), Transform3D(Basis(), p + Vector3(0, 3.0 if tall else r * 0.3, 0)))
				elif cfg[3] > 0.0:
					var g := Vector2i(int(floorf(p.x / 8.0)), int(floorf(p.z / 8.0)))
					if not grid.has(g): grid[g] = []
					grid[g].append([type, mm, n, p, cfg[3], i])
			var mi := MultiMeshInstance3D.new(); mi.multimesh = mm; mi.position = org; mi.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_ON if cfg[1] else GeometryInstance3D.SHADOW_CASTING_SETTING_OFF; mi.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF
			mi.set_meta("vr", float(cfg[0])); mi.add_to_group("vr"); add_child(mi)
			if imp.size.has(type):
				var ix: int = imp.order.find(type); var S: float = imp.size[type]; var key2 := "imp_" + type
				if not mats.has(key2):
					var src: ShaderMaterial = mats["leaf_palm"] if type.begins_with("palm") else (mats["leaf_dry"] if type == "tree_c" else mats["leaf_tree"])
					mats[key2] = sm("impostor", {"tex": imp_t, "cell": Vector2(ix % 4, ix / 4), "tint_a": src.get_shader_parameter("tint_a") if not type.begins_with("cactus") else Color(0.9, 0.95, 0.85), "tint_b": src.get_shader_parameter("tint_b") if not type.begins_with("cactus") else Color(0.9, 0.95, 0.85), "gain": 1.9 if type.begins_with("palm") else 1.15})
					var q := QuadMesh.new(); q.size = Vector2(S, S); q.center_offset = Vector3(0, S * 0.48, 0); q.material = mats[key2]; meshes[key2] = q
				var m2 := MultiMesh.new(); m2.transform_format = MultiMesh.TRANSFORM_3D; m2.use_custom_data = true; m2.mesh = meshes[key2]; m2.instance_count = ids.size(); var ab := AABB()
				for n in ids.size(): var i: int = ids[n]; var s := D[i * 6 + 4]; var o := Vector3(D[i * 6], D[i * 6 + 1], D[i * 6 + 2]) - org; m2.set_instance_transform(n, Transform3D(Basis(Vector3.UP, D[i * 6 + 3]).scaled(Vector3(s, s, s)), o)); m2.set_instance_custom_data(n, Color(D[i * 6 + 5], s, 0, 0)); ab = ab.expand(o)
				ab = ab.grow(S * 1.2); var mj := MultiMeshInstance3D.new(); mj.multimesh = m2; mj.position = org; mj.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF; mj.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF; mj.set_meta("vr", -float(cfg[0])); mj.add_to_group("vr"); add_child(mj)
				mj.custom_aabb = ab
		done += 1.0; 
		if Time.get_ticks_msec() - tl > 60: progress.emit(0.55 + 0.33 * done / hd.types.size()); await get_tree().process_frame; tl = Time.get_ticks_msec()
	var B := f.get_buffer(int(hd.boxes) * 28).to_float32_array()
	for i in int(hd.boxes):
		var o := i * 7; var sz := Vector3(B[o + 4], B[o + 5], B[o + 6]) * 2.0; var key := sz.snapped(Vector3.ONE * 0.05)
		if not shape_cache.has(key): var bs := BoxShape3D.new(); bs.size = key.max(Vector3.ONE * 0.05); shape_cache[key] = bs
		var p := Vector3(B[o], B[o + 1], B[o + 2]); PhysicsServer3D.body_add_shape(_cell_body(p), shape_cache[key].get_rid(), Transform3D(Basis(Vector3.UP, B[o + 3]), p))
	for r in ev.ramps:      # real slopes for the jump ramps
		var pts := PackedVector3Array(); var L := 11.0
		for k in 7: var t := k / 6.0; for s in [-3.2, 3.2]: pts.append(Vector3(s, 2.5 * pow(t, 1.75), L * 0.5 - L * t))
		for s in [-3.2, 3.2]: pts.append(Vector3(s, -0.5, -L * 0.5)); pts.append(Vector3(s, -0.5, L * 0.5))
		var tr := Transform3D(Basis(Vector3.UP, atan2(-r.dx, -r.dz)), Vector3(r.x, r.y, r.z)); var cell := _cell_body(Vector3(r.x, 0, r.z))
		for k in 6:            # concave curve -> one convex wedge per plank row
			var c := PackedVector3Array(); for q in [k * 2, k * 2 + 1, k * 2 + 2, k * 2 + 3]: c.append(pts[q]); c.append(Vector3(pts[q].x, -0.6, pts[q].z))
			var cv := ConvexPolygonShape3D.new(); cv.points = c; shape_cache["ramp%s%d" % [r.name, k]] = cv; PhysicsServer3D.body_add_shape(cell, cv.get_rid(), tr)
	for k in body_cells: PhysicsServer3D.body_set_space(body_cells[k], get_world_3d().space)

func _animated(type: String, p: Vector3, rot: float, s: float, tint: float) -> void:
	var piv := Node3D.new(); piv.position = p; piv.rotation.y = rot; piv.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF; add_child(piv)
	var mk := func(par: Node3D, mesh: String) -> MultiMeshInstance3D:
		var mm := MultiMesh.new(); mm.transform_format = MultiMesh.TRANSFORM_3D; mm.use_custom_data = true; mm.mesh = meshes[mesh]; mm.instance_count = 1; mm.set_instance_transform(0, Transform3D(Basis().scaled(Vector3(s, s, s)), Vector3.ZERO)); mm.set_instance_custom_data(0, Color(tint, s, 0)); var mi := MultiMeshInstance3D.new(); mi.multimesh = mm; par.add_child(mi); return mi
	if type == "ferris_wheel":
		var w := Node3D.new(); piv.add_child(w); mk.call(w, "ferris_rotor"); var cabs := []
		for k in 16: var c := Node3D.new(); c.position = Vector3(cos(TAU * k / 16) * 14, sin(TAU * k / 16) * 14, 0); w.add_child(c); mk.call(c, "ferris_cab"); cabs.append(c)
		spinners.append(["ferris", w, cabs])
	elif type == "turbine_rotor": var w := Node3D.new(); piv.add_child(w); mk.call(w, type); w.rotation.z = tint * 6; spinners.append(["rotor", w, 0.8 + tint * 0.3])
	else: mk.call(piv, type); spinners.append(["balloon", piv, p, tint * 40.0, absf(p.y - h(p.x, p.z)) > 5.0])

# ------------------------------------------------------------------ sky, sea, grass, rain
func _sky() -> void:
	sky_mat.shader = load("res://shaders/sky.gdshader"); sky_mat.set_shader_parameter("noise_tex", tex("noise"))
	var sky := Sky.new(); sky.sky_material = sky_mat; sky.radiance_size = Sky.RADIANCE_SIZE_128; sky.process_mode = Sky.PROCESS_MODE_INCREMENTAL
	env.background_mode = Environment.BG_SKY; env.sky = sky; env.ambient_light_source = Environment.AMBIENT_SOURCE_COLOR; env.reflected_light_source = Environment.REFLECTION_SOURCE_SKY; env.ambient_light_sky_contribution = 0.0
	env.tonemap_mode = Environment.TONE_MAPPER_ACES; env.tonemap_white = 5.0; env.tonemap_exposure = 1.05
	env.fog_enabled = true; env.fog_mode = Environment.FOG_MODE_EXPONENTIAL; env.fog_density = 0.00055; env.fog_sky_affect = 0.0; env.fog_aerial_perspective = 0.35; env.fog_sun_scatter = 0.18
	env.glow_enabled = true; env.glow_intensity = 0.55; env.glow_bloom = 0.04; env.glow_hdr_threshold = 1.15; env.glow_blend_mode = Environment.GLOW_BLEND_MODE_SOFTLIGHT if false else Environment.GLOW_BLEND_MODE_ADDITIVE
	env.adjustment_enabled = true; env.adjustment_saturation = 1.10; env.adjustment_contrast = 1.04
	we.environment = env; add_child(we)
	sun.shadow_enabled = true; sun.directional_shadow_mode = DirectionalLight3D.SHADOW_PARALLEL_2_SPLITS; sun.directional_shadow_max_distance = 130.0; sun.directional_shadow_split_1 = 0.18; sun.directional_shadow_fade_start = 0.75; sun.directional_shadow_blend_splits = false; sun.shadow_bias = 0.07; sun.shadow_normal_bias = 2.4; sun.light_angular_distance = 0.0; sun.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF; add_child(sun)

func _water() -> void:
	var m := PlaneMesh.new(); m.size = Vector2(9000, 9000); m.subdivide_width = 8; m.subdivide_depth = 8; m.material = sm("water", {"height_tex": mats.htex, "nrm": tex("water_n"), "noise_tex": tex("noise")})
	var w := MeshInstance3D.new(); w.mesh = m; w.position = Vector3(-1500, 0.0, 0); w.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF; add_child(w)

func _grass() -> void:
	grass = MultiMeshInstance3D.new(); var mm := MultiMesh.new(); mm.transform_format = MultiMesh.TRANSFORM_3D; mm.use_custom_data = true; var msh: ArrayMesh = meshes["grass"].duplicate(); msh.surface_set_material(0, sm("grass", {"tex": tex("foliage"), "height_tex": mats.htex, "ctrl_tex": mats.ctex, "tn_tex": mats.ttex, "noise_tex": tex("noise")})); mm.mesh = msh; mm.instance_count = 14000
	var r := RandomNumberGenerator.new(); r.seed = 5; var R := 90.0
	for i in mm.instance_count: mm.set_instance_transform(i, Transform3D(Basis(Vector3.UP, r.randf() * TAU), Vector3(r.randf() * R, 0, r.randf() * R))); mm.set_instance_custom_data(i, Color(r.randf(), r.randf(), 0, 0))
	grass.multimesh = mm; grass.custom_aabb = AABB(Vector3(-5000, -500, -5000), Vector3(10000, 1500, 10000)); grass.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF; grass.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF; add_child(grass)

func _rain() -> void:
	rain = MultiMeshInstance3D.new(); var mm := MultiMesh.new(); mm.transform_format = MultiMesh.TRANSFORM_3D; mm.use_custom_data = true; var q := QuadMesh.new(); q.size = Vector2(0.018, 0.95); var s := Shader.new()
	s.code = "shader_type spatial;\nrender_mode unshaded, cull_disabled, shadows_disabled, depth_draw_never, blend_add;\nglobal uniform vec3 cam_pos; global uniform float wind_t; uniform float amount = 0.0; uniform vec3 vel = vec3(0.0);\nvarying float a;\nvoid vertex(){ vec3 o = MODEL_MATRIX[3].xyz; float sp = 17.0 + INSTANCE_CUSTOM.x * 6.0; o.y -= wind_t * sp; vec3 R = vec3(26.0, 16.0, 26.0); vec3 p = o + floor((cam_pos + vec3(0.0,2.0,0.0) - o) / R + 0.5) * R; vec3 dir = normalize(vec3(0.6, -sp, 0.3) - vel); vec3 side = normalize(cross(dir, normalize(cam_pos - p))); float L = 1.0 + length(vel) * 0.02; vec3 w = p + side * VERTEX.x - dir * VERTEX.y * L; POSITION = PROJECTION_MATRIX * VIEW_MATRIX * vec4(w, 1.0); a = step(INSTANCE_CUSTOM.y, amount) * smoothstep(0.8, 3.0, distance(cam_pos, p)); }\nvoid fragment(){ ALBEDO = vec3(0.62, 0.70, 0.80); ALPHA = a * 0.30 * (1.0 - abs(UV.x * 2.0 - 1.0)); }"
	var m := ShaderMaterial.new(); m.shader = s; q.material = m; mats["rain"] = m; mm.mesh = q; mm.instance_count = 2600; var r := RandomNumberGenerator.new()
	for i in mm.instance_count: mm.set_instance_transform(i, Transform3D(Basis(), Vector3(r.randf() * 26, r.randf() * 16, r.randf() * 26))); mm.set_instance_custom_data(i, Color(r.randf(), r.randf(), 0, 0))
	rain.multimesh = mm; rain.custom_aabb = AABB(Vector3(-5000, -500, -5000), Vector3(10000, 1500, 10000)); rain.visible = false; rain.cast_shadow = GeometryInstance3D.SHADOW_CASTING_SETTING_OFF; rain.physics_interpolation_mode = Node.PHYSICS_INTERPOLATION_MODE_OFF; add_child(rain)

func apply_quality() -> void:
	var q: int = Game.set_.quality; veg_scale = [0.55, 0.8, 1.0, 1.25][q]
	for m in get_tree().get_nodes_in_group("vr"):
		var v: float = m.get_meta("vr"); var k := veg_scale if absf(v) < 600.0 else 1.0
		if v > 0.0: m.visibility_range_end = v * k; m.visibility_range_end_margin = 6.0
		else: m.visibility_range_begin = -v * k; m.visibility_range_end = 1500.0 * lerpf(0.6, 1.0, minf(veg_scale, 1.0))
	grass.visible = q > 0; grass.multimesh.visible_instance_count = [0, 4200, 8500, 14000][q]
	env.glow_enabled = q > 0; sun.directional_shadow_mode = DirectionalLight3D.SHADOW_ORTHOGONAL if q == 0 else DirectionalLight3D.SHADOW_PARALLEL_2_SPLITS; sun.directional_shadow_max_distance = [45.0, 75.0, 95.0, 140.0][q]
	RenderingServer.directional_shadow_atlas_set_size([1024, 2048, 2048, 4096][q], true)
	RenderingServer.directional_soft_shadow_filter_set_quality([RenderingServer.SHADOW_QUALITY_HARD, RenderingServer.SHADOW_QUALITY_SOFT_VERY_LOW, RenderingServer.SHADOW_QUALITY_SOFT_LOW, RenderingServer.SHADOW_QUALITY_SOFT_HIGH][q])

# sun height -> palette
const PALETTE := [ # elev, top, horizon, sun colour, sun energy, cloud lit, cloud shade, sky energy
	[-14.0, Color(0.020, 0.032, 0.082), Color(0.062, 0.078, 0.150), Color(0.62, 0.72, 0.95), 0.95, Color(0.05, 0.06, 0.10), Color(0.012, 0.016, 0.03), 0.9],
	[-5.0, Color(0.022, 0.045, 0.14), Color(0.27, 0.16, 0.22), Color(0.60, 0.52, 0.75), 0.60, Color(0.38, 0.18, 0.22), Color(0.05, 0.05, 0.10), 0.95],
	[2.0, Color(0.10, 0.17, 0.38), Color(0.86, 0.49, 0.29), Color(1.0, 0.57, 0.31), 1.35, Color(1.0, 0.52, 0.32), Color(0.28, 0.20, 0.30), 1.0],
	[12.0, Color(0.13, 0.27, 0.56), Color(0.86, 0.66, 0.46), Color(1.0, 0.74, 0.45), 2.3, Color(1.0, 0.84, 0.66), Color(0.48, 0.44, 0.50), 1.0],
	[35.0, Color(0.09, 0.26, 0.62), Color(0.58, 0.72, 0.86), Color(1.0, 0.93, 0.80), 2.9, Color(1.0, 0.99, 0.96), Color(0.58, 0.64, 0.74), 1.0],
	[80.0, Color(0.07, 0.23, 0.60), Color(0.52, 0.69, 0.87), Color(1.0, 0.97, 0.90), 3.1, Color(1.0, 1.0, 1.0), Color(0.60, 0.67, 0.78), 1.0],
]
func set_time(hr: float) -> void:
	tod = fposmod(hr, 24.0); var a := (tod - 6.0) / 12.0 * PI                    # 6h sunrise, 18h sunset
	var el := sin(a); var elev := rad_to_deg(asin(clampf(el * 0.92, -1, 1))); var d := Vector3(-cos(a) * 0.9 + 0.12, el, 0.42).normalized() if true else Vector3.UP
	d = Vector3(cos(a), maxf(el, -1.0), 0.45).normalized(); elev = rad_to_deg(asin(d.y))
	var i := 0
	while i < PALETTE.size() - 2 and elev > PALETTE[i + 1][0]: i += 1
	var k := clampf((elev - PALETTE[i][0]) / (PALETTE[i + 1][0] - PALETTE[i][0]), 0, 1); var p := []
	for j in range(1, 8): p.append(PALETTE[i][j].lerp(PALETTE[i + 1][j], k) if PALETTE[i][j] is Color else lerpf(PALETTE[i][j], PALETTE[i + 1][j], k))
	night = clampf(inverse_lerp(4.0, -5.0, elev), 0, 1); var gloom := raining * 0.85
	var grey := func(c: Color, dim: float) -> Color: var l := c.get_luminance() * dim; return c.lerp(Color(l * 0.95, l, l * 1.06), gloom)
	var top: Color = grey.call(p[0], 1.35); var hor: Color = grey.call(p[1], 0.80)
	var ld := d if elev > -4.0 else Vector3(-d.x * 0.6, 0.75, 0.35).normalized()      # moon takes over
	sky_mat.set_shader_parameter("top", top); sky_mat.set_shader_parameter("hor", hor); sky_mat.set_shader_parameter("sun_c", p[2] * (1.0 - gloom)); sky_mat.set_shader_parameter("sun_dir", ld); sky_mat.set_shader_parameter("cloud_c", grey.call(p[4], 0.62)); sky_mat.set_shader_parameter("cloud_s", grey.call(p[5], 0.70)); sky_mat.set_shader_parameter("cover", lerpf(0.42, 0.86, raining)); sky_mat.set_shader_parameter("stars", night * (1.0 - raining)); sky_mat.set_shader_parameter("energy", p[6]); sky_mat.set_shader_parameter("gnd", Color(0.20, 0.17, 0.13) * lerpf(1.0, 0.06, night))
	sun.look_at_from_position(ld * 100.0, Vector3.ZERO, Vector3.UP if absf(ld.y) < 0.98 else Vector3.RIGHT); sun.light_color = p[2]; sun.light_energy = p[3] * (1.0 - gloom * 0.80); sun.shadow_opacity = 1.0 - gloom * 0.5
	var am := hor.lerp(top, 0.45); env.ambient_light_color = am.lerp(Color(am.get_luminance(), am.get_luminance(), am.get_luminance()), lerpf(0.52, 0.66, night)); env.ambient_light_energy = lerpf(1.28, 4.2, night); RenderingServer.global_shader_parameter_set("sky_top", top); RenderingServer.global_shader_parameter_set("sky_hor", hor); RenderingServer.global_shader_parameter_set("sky_gnd", Color(0.115, 0.095, 0.075) * lerpf(1.0, 0.05, night) * (1.0 - 0.4 * gloom)); env.fog_light_color = hor.lerp(top, 0.25); env.fog_density = lerpf(0.00042, 0.0017, raining) ; env.fog_light_energy = 0.9; env.tonemap_exposure = lerpf(1.02, 1.30, night)
	RenderingServer.global_shader_parameter_set("night", night)

func set_weather(r: float, instant := false) -> void:
	rain_target = r
	if instant: raining = r; wet = r; set_time(tod)

func tick(dt: float, cam: Vector3, car: Vector3, car_vel: Vector3) -> void:
	windt = fposmod(windt + dt, 3600.0); cloud += dt * 0.00065
	tod = fposmod(tod + dt * tod_speed, 24.0); raining = move_toward(raining, rain_target, dt / 14.0); wet = move_toward(wet, 1.0 if raining > 0.35 else 0.0, dt / (12.0 if raining > 0.35 else 60.0))
	if Game.set_.has("wx") : pass
	weather_t -= dt
	if weather_t < 0.0: weather_t = randf_range(140, 300); rain_target = 1.0 if rain_target < 0.5 and randf() < 0.30 else 0.0
	sky_timer -= dt
	if sky_timer < 0.0: sky_timer = 2.0; set_time(tod); update_lod(cam)
	var rs := RenderingServer; rs.global_shader_parameter_set("cam_pos", cam); rs.global_shader_parameter_set("car_pos", car); rs.global_shader_parameter_set("car_dir", car_dir); rs.global_shader_parameter_set("wind_t", windt); rs.global_shader_parameter_set("cloud_t", cloud); rs.global_shader_parameter_set("wet", wet)
	rain.visible = raining > 0.05
	if rain.visible: mats["rain"].set_shader_parameter("amount", raining); mats["rain"].set_shader_parameter("vel", car_vel)
	for s in spinners:
		if s[0] == "ferris":
			s[1].rotation.z += dt * 0.10
			for c in s[2]: c.rotation.z = -s[1].rotation.z + sin(windt * 1.3 + c.position.x) * 0.06
		elif s[0] == "rotor": s[1].rotation.z -= dt * s[2]
		elif s[4]: s[1].position = s[2] + Vector3(sin(windt * 0.05 + s[3]) * 14.0, sin(windt * 0.21 + s[3]) * 3.0, cos(windt * 0.043 + s[3]) * 14.0); s[1].rotation.y = sin(windt * 0.03 + s[3])

## Hides breakable props around p; returns [type, position, id] for each one hit.
func smash(p: Vector3, r: float) -> Array:
	var out := []; var g := Vector2i(int(floorf(p.x / 8.0)), int(floorf(p.z / 8.0)))
	for gx in range(g.x - 1, g.x + 2):
		for gz in range(g.y - 1, g.y + 2):
			var L: Array = grid.get(Vector2i(gx, gz), []); var i := L.size() - 1
			while i >= 0:
				var o: Array = L[i]; var q: Vector3 = o[3]
				if Vector2(q.x - p.x, q.z - p.z).length() < r + o[4] and absf(q.y - p.y) < 2.6:
					var mm: MultiMesh = o[1]; var tr := mm.get_instance_transform(o[2]); mm.set_instance_transform(o[2], Transform3D(Basis().scaled(Vector3.ONE * 0.0001), tr.origin + Vector3(0, -50, 0)))
					out.append([o[0], q, o[5]]); broken.append([Time.get_ticks_msec(), Vector2i(gx, gz), o, tr]); L.remove_at(i)
				i -= 1
	return out
func restore_broken(cam: Vector3) -> void:
	for i in range(broken.size() - 1, -1, -1):
		var b: Array = broken[i]
		if b[2][0] != "bonus" and Time.get_ticks_msec() - b[0] > 45000 and cam.distance_to(b[2][3]) > 260.0: b[2][1].set_instance_transform(b[2][2], b[3]); grid[b[1]].append(b[2]); broken.remove_at(i)

func _graph() -> void:
	for i in ev.nodes.size(): var n: Array = ev.nodes[i]; astar.add_point(i, Vector3(n[0], n[1], n[2]))
	for e in ev.edges: astar.connect_points(int(e[0]), int(e[1]))
func gps(a: Vector3, b: Vector3) -> PackedVector3Array: return astar.get_point_path(astar.get_closest_point(a), astar.get_closest_point(b))

func _exit_tree() -> void:
	for k in body_cells: PhysicsServer3D.free_rid(body_cells[k])
