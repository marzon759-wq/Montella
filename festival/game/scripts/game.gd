extends Node
## Global state: garage, economy, settings, save file, translations.

signal credits_changed
signal xp_changed(gain: int, why: String)
signal leveled(level: int)
signal settings_changed

const CARS := {
	"tuono": {"name": "Tuono RS", "maker": "Montella", "cls": "B", "hp": 385, "kg": 1360, "drive": 0.5, "grip": 1.02, "off": 0.88, "top": 262, "cyl": "i4", "price": 0, "h": 1.45, "color": Color(0.03, 0.20, 0.85), "color2": Color(0.10, 0.55, 1.0)},
	"classica": {"name": "Classica 63", "maker": "Bellomare", "cls": "C", "hp": 310, "kg": 1130, "drive": 0.0, "grip": 0.92, "off": 0.70, "top": 248, "cyl": "i6", "price": 4000, "h": 1.24, "color": Color(0.33, 0.44, 0.36), "color2": Color(0.62, 0.70, 0.52)},
	"duna": {"name": "Duna X4", "maker": "Sierra", "cls": "B", "hp": 470, "kg": 2050, "drive": 0.5, "grip": 0.90, "off": 1.12, "top": 215, "cyl": "v8", "price": 8000, "h": 1.83, "color": Color(0.88, 0.30, 0.02), "color2": Color(1.0, 0.55, 0.08)},
	"bisonte": {"name": "Bisonte 500", "maker": "Sierra", "cls": "A", "hp": 690, "kg": 1720, "drive": 0.0, "grip": 1.03, "off": 0.68, "top": 302, "cyl": "v8", "price": 13000, "h": 1.39, "color": Color(0.012, 0.045, 0.26), "color2": Color(0.05, 0.16, 0.6)},
	"kaze": {"name": "Kaze R", "maker": "Hoshino", "cls": "A", "hp": 610, "kg": 1430, "drive": 0.15, "grip": 1.12, "off": 0.70, "top": 312, "cyl": "i6", "price": 20000, "h": 1.30, "color": Color(0.70, 0.72, 0.77), "color2": Color(0.45, 0.55, 0.85)},
	"falco": {"name": "Falco V12", "maker": "Montella", "cls": "S", "hp": 860, "kg": 1380, "drive": 0.35, "grip": 1.24, "off": 0.62, "top": 372, "cyl": "v12", "price": 38000, "h": 1.135, "color": Color(0.93, 0.40, 0.01), "color2": Color(1.0, 0.72, 0.05)},
}
const ORDER := ["classica", "tuono", "duna", "bisonte", "kaze", "falco"]
const PAINTS := [
	[Color(0.75, 0.015, 0.012), Color(1.0, 0.12, 0.02)], [Color(0.93, 0.40, 0.01), Color(1.0, 0.72, 0.05)], [Color(0.92, 0.66, 0.02), Color(1.0, 0.9, 0.2)],
	[Color(0.05, 0.36, 0.09), Color(0.35, 0.75, 0.1)], [Color(0.01, 0.36, 0.38), Color(0.1, 0.8, 0.65)], [Color(0.03, 0.20, 0.85), Color(0.10, 0.55, 1.0)],
	[Color(0.012, 0.03, 0.20), Color(0.05, 0.16, 0.6)], [Color(0.24, 0.03, 0.55), Color(0.85, 0.1, 0.7)], [Color(0.80, 0.05, 0.32), Color(1.0, 0.3, 0.45)],
	[Color(0.80, 0.80, 0.78), Color(0.9, 0.92, 1.0)], [Color(0.33, 0.35, 0.38), Color(0.55, 0.6, 0.7)], [Color(0.012, 0.012, 0.015), Color(0.08, 0.09, 0.12)],
]
const UPG := {"engine": ["Motor", "Engine"], "tyres": ["Lastik", "Tyres"], "weight": ["Hafiflik", "Weight"], "brakes": ["Fren", "Brakes"]}
const TR := {
	"play": ["YOLA ÇIK", "DRIVE"], "events": ["ETKİNLİKLER", "EVENTS"], "garage": ["GARAJ", "GARAGE"], "settings": ["AYARLAR", "SETTINGS"], "map": ["HARİTA", "MAP"], "photo": ["FOTOĞRAF", "PHOTO"],
	"resume": ["DEVAM ET", "RESUME"], "quit_race": ["YARIŞTAN ÇIK", "QUIT RACE"], "restart": ["YENİDEN BAŞLAT", "RESTART"], "menu": ["ANA MENÜ", "MAIN MENU"], "buy": ["SATIN AL", "BUY"], "select": ["SEÇ", "SELECT"], "selected": ["SEÇİLİ", "SELECTED"], "back": ["GERİ", "BACK"],
	"start": ["YARIŞA BAŞLA", "START RACE"], "best": ["En iyi", "Best"], "reward": ["Ödül", "Reward"], "laps": ["tur", "laps"], "pos": ["SIRA", "POS"], "lap": ["TUR", "LAP"], "finish": ["BİTİŞ!", "FINISH!"], "level": ["SEVİYE", "LEVEL"], "continue": ["DEVAM", "CONTINUE"],
	"steer": ["Direksiyon", "Steering"], "s_btn": ["Butonlar", "Buttons"], "s_wheel": ["Sürgü", "Slider"], "s_tilt": ["Eğim", "Tilt"], "quality": ["Grafik", "Graphics"], "q0": ["Düşük", "Low"], "q1": ["Orta", "Medium"], "q2": ["Yüksek", "High"], "q3": ["Ultra", "Ultra"],
	"music": ["Müzik", "Music"], "sfx": ["Efekt sesi", "Effects"], "lang": ["Dil", "Language"], "assist": ["Sürüş yardımı", "Driving assist"], "a0": ["Simülasyon", "Simulation"], "a1": ["Dengeli", "Balanced"], "a2": ["Kolay", "Easy"], "autogas": ["Otomatik gaz", "Auto throttle"], "on": ["Açık", "On"], "off": ["Kapalı", "Off"], "difficulty": ["Rakip zorluğu", "Rival difficulty"], "d0": ["Acemi", "Rookie"], "d1": ["Usta", "Skilled"], "d2": ["Efsane", "Legend"], "qdown": ["Akıcılık için grafik kalitesi düşürüldü", "Graphics lowered to keep it smooth"], "dynres": ["Dinamik çözünürlük", "Dynamic resolution"], "units": ["Hız birimi", "Speed unit"],
	"drift": ["Drift", "Drift"], "air": ["Uçuş", "Air"], "near": ["Kıl Payı", "Near Miss"], "smash": ["Yıkım", "Wreckage"], "speed": ["Yüksek Hız", "High Speed"], "clean": ["Temiz Sürüş", "Clean Racing"], "draft": ["Rüzgâr Gölgesi", "Drafting"], "lost": ["Zincir kaybedildi", "Chain lost"],
	"radar": ["HIZ RADARI", "SPEED TRAP"], "dzone": ["DRİFT BÖLGESİ", "DRIFT ZONE"], "danger": ["TEHLİKE LEVHASI", "DANGER SIGN"], "board": ["XP LEVHASI", "XP BOARD"], "newrec": ["YENİ REKOR", "NEW RECORD"], "wrong": ["TERS YÖN", "WRONG WAY"], "tap_event": ["Yarışa gir", "Enter race"], "travel": ["HIZLI SEYAHAT", "FAST TRAVEL"], "route": ["ROTA ÇİZ", "SET ROUTE"], "nocash": ["Yetersiz kredi", "Not enough credits"], "loading": ["YÜKLENİYOR", "LOADING"], "paint": ["BOYA", "PAINT"], "upgrade": ["YÜKSELT", "UPGRADE"], "maxed": ["MAKS", "MAX"], "world": ["Zaman / Hava", "Time / Weather"], "weather": ["Hava", "Weather"], "w0": ["Değişken", "Dynamic"], "w1": ["Açık", "Clear"], "w2": ["Yağmurlu", "Rain"], "time": ["Saat", "Time"], "class": ["Sınıf", "Class"],
}

var credits := 2500
var xp := 0
var level := 1
var owned: Array = ["tuono"]
var current := "tuono"
var paint := {}
var upgrades := {}
var best := {}
var stars := {}
var boards: Array = []
var stats := {"km": 0.0, "wins": 0, "races": 0, "best_skill": 0}
var set_ := {"steer": 0, "quality": 1, "music": 0.55, "sfx": 0.85, "lang": 0, "assist": 1, "autogas": 0, "diff": 1, "dynres": 1, "mph": 0, "autoq": 1}
var headless_test := false

func _ready() -> void:
	headless_test = not OS.get_cmdline_user_args().is_empty()
	if not OS.get_locale_language().begins_with("tr"): set_.lang = 1
	load_game()

func t(k: String) -> String: return TR[k][set_.lang] if TR.has(k) else k

func spec(id: String) -> Dictionary:
	var s: Dictionary = CARS[id].duplicate(); var u: Dictionary = upgrades.get(id, {})
	s.hp = s.hp * (1.0 + 0.10 * u.get("engine", 0)); s.kg = s.kg * (1.0 - 0.045 * u.get("weight", 0)); s.grip += 0.055 * u.get("tyres", 0); s["brake"] = 1.0 + 0.12 * u.get("brakes", 0); s.top += 7 * u.get("engine", 0)
	s["pi"] = int(clampf(180.0 + s.hp / s.kg * 700.0 + (s.grip - 0.9) * 700.0 + s.top * 0.55, 100, 998)); return s

func colors(id: String) -> Array: return PAINTS[paint[id]] if paint.has(id) else [CARS[id].color, CARS[id].color2]
func upg_cost(id: String, k: String) -> int: return int((800 + CARS[id].price * 0.10) * (1 + upgrades.get(id, {}).get(k, 0)))
func upg_level(id: String, k: String) -> int: return upgrades.get(id, {}).get(k, 0)
func buy_upgrade(id: String, k: String) -> bool:
	var c := upg_cost(id, k)
	if upg_level(id, k) >= 3 or credits < c: return false
	if not upgrades.has(id): upgrades[id] = {}
	upgrades[id][k] = upg_level(id, k) + 1; add_credits(-c); return true

func add_credits(n: int) -> void:
	credits = max(0, credits + n); credits_changed.emit(); save_game()

func level_need(l: int) -> int: return 1500 + 650 * l
func add_xp(n: int, why := "") -> void:
	xp += n; xp_changed.emit(n, why)
	while xp >= level_need(level):
		xp -= level_need(level); level += 1; credits += 750 + 100 * level; credits_changed.emit(); leveled.emit(level)

func save_game() -> void:
	if headless_test: return
	var f := FileAccess.open("user://save.tmp", FileAccess.WRITE)
	if f == null: return
	f.store_string(JSON.stringify({"v": 1, "credits": credits, "xp": xp, "level": level, "owned": owned, "current": current, "paint": paint, "upgrades": upgrades, "best": best, "stars": stars, "boards": boards, "stats": stats, "set": set_})); f.close()
	DirAccess.rename_absolute("user://save.tmp", "user://save.json")

func load_game() -> void:
	if not FileAccess.file_exists("user://save.json"): return
	var d = JSON.parse_string(FileAccess.get_file_as_string("user://save.json"))
	if not d is Dictionary: return
	credits = int(d.get("credits", credits)); xp = int(d.get("xp", 0)); level = int(d.get("level", 1)); best = d.get("best", {}); stars = d.get("stars", {})
	owned = d.get("owned", owned).filter(func(c): return CARS.has(c)); if owned.is_empty(): owned = ["tuono"]
	current = d.get("current", current); if not current in owned: current = owned[0]
	for k in d.get("paint", {}): paint[k] = clampi(int(d.paint[k]), 0, PAINTS.size() - 1)
	for k in d.get("upgrades", {}):
		upgrades[k] = {}
		for q in d.upgrades[k]: upgrades[k][q] = int(d.upgrades[k][q])
	boards = d.get("boards", []).map(func(b): return int(b))
	for k in d.get("stats", {}): stats[k] = d.stats[k]
	for k in d.get("set", {}): if set_.has(k): set_[k] = d.set[k] if set_[k] is float else int(d.set[k])

func _notification(what: int) -> void:
	if what == NOTIFICATION_APPLICATION_PAUSED or what == NOTIFICATION_WM_CLOSE_REQUEST or what == NOTIFICATION_WM_GO_BACK_REQUEST: save_game()
