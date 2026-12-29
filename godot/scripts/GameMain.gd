extends Node2D

const WorldData = preload("res://scripts/WorldData.gd")
const Arena25D = preload("res://scripts/Arena25D.gd")
const SoundSynth = preload("res://scripts/SoundSynth.gd")

var screen: String = "title" # title, playing, paused, level_up, shrine, shop, game_over
var hero_idx: int = 0
var hero: Dictionary = {}
var diff_idx: int = 1
var difficulty: Dictionary = {}

var silver: int = 0
var best_wave: int = 0
var best_kills: int = 0
var crates_broken: int = 0
var meta_lvl: Dictionary = {"hp": 0, "dmg": 0, "spd": 0, "gold": 0}
var unlocked_trophies: Array = []

var stats: Dictionary = {}
var player_x: float = 0.0
var player_z: float = 0.0
var player_vx: float = 0.0
var player_vz: float = 0.0
var player_facing: float = 0.0
var player_r: float = 0.72
var player_hp: float = 110.0
var shield: int = 0
var shield_timer: float = 0.0
var hurt_timer: float = 0.0
var jump_timer: float = 0.0
var jump_y: float = 0.0
var jump_pad_cd: float = 0.0
var tp_cd: float = 0.0
var walk_phase: float = 0.0

var slam_cd: float = 0.0
var dash_cd: float = 0.0
var dash_timer: float = 0.0
var dash_dir := Vector2(0, 1)
var speed_boost_timer: float = 0.0

var cam_x: float = 0.0
var cam_z: float = 0.0
var shake_mag: float = 0.0
var hitstop_timer: float = 0.0
var world_time: float = 0.0

var wave: int = 1
var wave_time: float = 22.0
var spawn_timer: float = 0.45
var boss_spawned: bool = false

var xp: float = 0.0
var xp_to_next: float = 32.0
var level: int = 1
var pending_levels: int = 0
var pending_shrine: bool = false
var gold: int = 0
var kills: int = 0
var combo: int = 0
var max_combo: int = 0
var combo_timer: float = 0.0
var reroll_cost: int = 5
var silver_earned: int = 0
var toast_msg: String = ""
var toast_timer: float = 0.0

var weapons: Array = []
var enemies: Array = []
var projectiles: Array = []
var gems: Array = []
var crates: Array = []
var rings: Array = []
var bolts: Array = []
var particles: Array = []
var texts: Array = []
var shrine = null
var draft_choices: Array = []
var shop_offers: Array = []
var _next_id: int = 1

var _joy_touch_id: int = -1
var _joy_origin := Vector2.ZERO
var _joy_input := Vector2.ZERO

var arena: Node2D
var synth: Node
var ui_layer: CanvasLayer
var title_root: Control
var hud_root: Control
var overlay_root: Control
var _title_tab: int = 0
var _hud_refs: Dictionary = {}

func _ready() -> void:
	hero = WorldData.HEROES[0]
	difficulty = WorldData.DIFFICULTIES[1]
	_setup_input_actions()
	_load_save()
	synth = SoundSynth.new()
	add_child(synth)
	arena = Arena25D.new()
	arena.game = self
	add_child(arena)
	ui_layer = CanvasLayer.new()
	add_child(ui_layer)
	_build_ui()
	_refresh_screens()

func _setup_input_actions() -> void:
	_bind_keys("move_left", [KEY_A, KEY_LEFT])
	_bind_keys("move_right", [KEY_D, KEY_RIGHT])
	_bind_keys("move_up", [KEY_W, KEY_UP])
	_bind_keys("move_down", [KEY_S, KEY_DOWN])
	_bind_keys("dash", [KEY_SPACE])
	_bind_keys("ability", [KEY_E, KEY_SHIFT])

func _bind_keys(action: String, keys: Array) -> void:
	if not InputMap.has_action(action):
		InputMap.add_action(action)
	if InputMap.action_get_events(action).is_empty():
		for k in keys:
			var ev := InputEventKey.new()
			ev.keycode = k
			InputMap.action_add_event(action, ev)

func _load_save() -> void:
	var cfg := ConfigFile.new()
	if cfg.load("user://nexi_save.cfg") == OK:
		silver = int(cfg.get_value("meta", "silver", 0))
		best_wave = int(cfg.get_value("meta", "best_wave", 0))
		best_kills = int(cfg.get_value("meta", "best_kills", 0))
		crates_broken = int(cfg.get_value("meta", "crates", 0))
		meta_lvl["hp"] = int(cfg.get_value("meta", "m_hp", 0))
		meta_lvl["dmg"] = int(cfg.get_value("meta", "m_dmg", 0))
		meta_lvl["spd"] = int(cfg.get_value("meta", "m_spd", 0))
		meta_lvl["gold"] = int(cfg.get_value("meta", "m_gold", 0))
		var t_val = cfg.get_value("meta", "trophies", [])
		if t_val is Array:
			unlocked_trophies = t_val
		diff_idx = clampi(int(cfg.get_value("meta", "diff", 1)), 0, WorldData.DIFFICULTIES.size() - 1)
		difficulty = WorldData.DIFFICULTIES[diff_idx]

func _save_data() -> void:
	var cfg := ConfigFile.new()
	cfg.set_value("meta", "silver", silver)
	cfg.set_value("meta", "best_wave", best_wave)
	cfg.set_value("meta", "best_kills", best_kills)
	cfg.set_value("meta", "crates", crates_broken)
	cfg.set_value("meta", "m_hp", meta_lvl["hp"])
	cfg.set_value("meta", "m_dmg", meta_lvl["dmg"])
	cfg.set_value("meta", "m_spd", meta_lvl["spd"])
	cfg.set_value("meta", "m_gold", meta_lvl["gold"])
	cfg.set_value("meta", "trophies", unlocked_trophies)
	cfg.set_value("meta", "diff", diff_idx)
	cfg.save("user://nexi_save.cfg")

func _alloc_id() -> int:
	_next_id += 1
	return _next_id

func _toast(msg: String) -> void:
	toast_msg = msg
	toast_timer = 2.0

func _unlock_trophy(tid: String) -> void:
	if tid in unlocked_trophies:
		return
	for t in WorldData.TROPHIES:
		if t["id"] == tid:
			unlocked_trophies.append(tid)
			silver += int(t["reward"])
			_save_data()
			synth.play_sfx("shrine")
			_toast("TROPHY: %s! +%d Silver" % [t["name"], int(t["reward"])])
			return

func start_new_run() -> void:
	hero = WorldData.HEROES[hero_idx]
	difficulty = WorldData.DIFFICULTIES[diff_idx]
	stats = {
		"max_hp": float(hero["max_hp"]) * (1.0 + float(meta_lvl["hp"]) * 0.08),
		"speed": float(hero["speed"]) * (1.0 + float(meta_lvl["spd"]) * 0.05),
		"dmg": float(hero["dmg"]) + float(meta_lvl["dmg"]) * 0.06,
		"atk_spd": 1.0,
		"crit": float(hero["crit"]),
		"crit_dmg": float(hero["crit_dmg"]),
		"kb": 1.0,
		"aoe": float(hero["aoe"]),
		"regen": float(hero["regen"]),
		"lifesteal": float(hero["lifesteal"]),
		"armor": 0.0,
		"magnet": 4.2,
		"luck": float(hero["luck"]),
		"xp": float(hero["xp"]),
		"gold": 1.0 + float(meta_lvl["gold"]) * 0.10,
		"cd_mult": 1.0,
		"max_shield": int(hero["shield"]),
	}
	player_hp = float(stats["max_hp"])
	shield = int(stats["max_shield"])
	shield_timer = 0.0
	player_x = 0.0
	player_z = 0.0
	cam_x = 0.0
	cam_z = 0.0
	hurt_timer = 0.8
	slam_cd = 0.0
	dash_cd = 0.0
	dash_timer = 0.0
	speed_boost_timer = 0.0
	wave = 1
	xp = 0.0
	xp_to_next = 32.0
	level = 1
	pending_levels = 0
	pending_shrine = false
	gold = 0
	kills = 0
	combo = 0
	max_combo = 0
	combo_timer = 0.0
	reroll_cost = 5
	weapons = [{"id": _alloc_id(), "type": hero["weapon"], "tier": 1, "timer": 0.0, "aim": 0.0}]
	_start_wave(1)

func _start_wave(w_num: int) -> void:
	wave = w_num
	wave_time = maxf(14.0, 22.0 - floorf((wave - 1) / 3.0) * 1.2)
	spawn_timer = 0.45
	boss_spawned = false
	synth.is_boss_wave = (wave % 5 == 0)
	synth.is_playing_music = true
	enemies.clear()
	projectiles.clear()
	gems.clear()
	rings.clear()
	bolts.clear()
	particles.clear()
	texts.clear()
	crates.clear()
	for i in range(14):
		var rc: Vector2 = WorldData.ROOM_CENTERS[i % WorldData.ROOM_CENTERS.size()]
		var cx := rc.x + randf_range(-4.0, 4.0)
		var cz := rc.y + randf_range(-4.0, 4.0)
		if not WorldData.hits_wall(cx, cz, 1.0):
			crates.append({"id": _alloc_id(), "x": cx, "z": cz, "hp": 28.0 if i == 0 else 16.0, "chest": i == 0, "flash": 0.0})
	var src: Vector2 = WorldData.ROOM_CENTERS[randi() % WorldData.ROOM_CENTERS.size()]
	shrine = {"x": src.x + randf_range(-2.5, 2.5), "z": src.y + randf_range(-2.5, 2.5), "r": 2.5, "progress": 0.0, "done": false}
	screen = "playing"
	if wave % 5 == 0:
		_toast("BOSS WAVE %d!" % wave)
	_refresh_screens()

func trigger_dash() -> void:
	if screen != "playing" or dash_cd > 0.0:
		return
	var mv := _get_move_vec()
	dash_dir = mv.normalized() if mv.length() > 0.1 else Vector2(sin(player_facing), cos(player_facing))
	dash_timer = 0.17
	dash_cd = 2.2 * float(stats["cd_mult"])
	hurt_timer = maxf(hurt_timer, 0.24)
	synth.play_sfx("dash")
	_spawn_particles(player_x, 0.8, player_z, "#38BDF8", 8)

func trigger_ability() -> void:
	if screen != "playing" or slam_cd > 0.0:
		return
	slam_cd = float(hero["ability_cd"]) * float(stats["cd_mult"])
	var hid: String = hero["id"]
	var rng_r: float = 0.0
	var dmg: float = 0.0
	var heal: float = 0.0
	match hid:
		"spud":
			rng_r = 4.8 * float(stats["aoe"])
			dmg = 44.0 * float(stats["dmg"])
			rings.append({"x": player_x, "z": player_z, "max_r": rng_r, "color": "#FFB830", "life": 0.38, "max_life": 0.38})
			synth.play_sfx("megabonk")
			shake_mag = maxf(shake_mag, 0.45)
			var linked := 0
			for e in enemies.duplicate():
				if not e["dead"] and Vector2(float(e["x"]) - player_x, float(e["z"]) - player_z).length() < rng_r + float(e["def"]["r"]):
					_hit_enemy(e, dmg, 20.0 * float(stats["kb"]), atan2(float(e["x"]) - player_x, float(e["z"]) - player_z))
					if linked < 5:
						bolts.append({"x1": player_x, "z1": player_z, "x2": e["x"], "z2": e["z"], "color": "#38BDF8", "life": 0.2, "max_life": 0.2})
						linked += 1
			for c in crates.duplicate():
				if Vector2(float(c["x"]) - player_x, float(c["z"]) - player_z).length() < rng_r + 0.72:
					_damage_crate(c, dmg)
			var bonk_txt := "BONK SLAM!"
			if linked >= 2:
				bonk_txt = "BONK x%d!" % linked
			_add_text(player_x, 2.3, player_z, bonk_txt, "#FFE066", 20.0)
		"calcium":
			dmg = 26.0 * float(stats["dmg"])
			for ci in range(12):
				var ang_c := (float(ci) / 12.0) * TAU + player_facing
				projectiles.append({"x": player_x, "z": player_z, "vx": sin(ang_c) * 18.5, "vz": cos(ang_c) * 18.5, "dmg": dmg, "kb": 7.0 * float(stats["kb"]), "enemy": false, "color": "#E2E8F0", "range": 12.5 * float(stats["aoe"]), "dist": 0.0, "life": 1.1, "boomerang": false, "ret": false, "fireball": false, "hits": []})
			speed_boost_timer = 1.8
			rings.append({"x": player_x, "z": player_z, "max_r": 3.2, "color": "#E2E8F0", "life": 0.28, "max_life": 0.28})
			synth.play_sfx("shotgun")
			_add_text(player_x, 2.3, player_z, "BONE NOVA!", "#E2E8F0", 19.0)
		"megachad":
			rng_r = 5.6 * float(stats["aoe"])
			shield = mini(int(stats["max_shield"]) + 1, shield + 1)
			heal = float(stats["max_hp"]) * 0.14
			player_hp = minf(float(stats["max_hp"]), player_hp + heal)
			hurt_timer = maxf(hurt_timer, 0.9)
			rings.append({"x": player_x, "z": player_z, "max_r": rng_r, "color": "#38BDF8", "life": 0.45, "max_life": 0.45})
			synth.play_sfx("shrine")
			for e in enemies.duplicate():
				if not e["dead"] and Vector2(float(e["x"]) - player_x, float(e["z"]) - player_z).length() < rng_r + float(e["def"]["r"]):
					_hit_enemy(e, 28.0 * float(stats["dmg"]), 28.0 * float(stats["kb"]), atan2(float(e["x"]) - player_x, float(e["z"]) - player_z))
			_add_text(player_x, 2.3, player_z, "AEGIS +%d HP!" % int(heal), "#38BDF8", 19.0)
		"fox":
			dmg = 34.0 * float(stats["dmg"])
			for fi in range(4):
				var ang_f := player_facing + float(fi) * (PI * 0.5)
				projectiles.append({"x": player_x, "z": player_z, "vx": sin(ang_f) * 16.5, "vz": cos(ang_f) * 16.5, "dmg": dmg, "kb": 9.0 * float(stats["kb"]), "enemy": false, "color": "#FB923C", "range": 12.0 * float(stats["aoe"]), "dist": 0.0, "life": 3.2, "boomerang": true, "ret": false, "fireball": false, "hits": []})
			hurt_timer = maxf(hurt_timer, 0.4)
			rings.append({"x": player_x, "z": player_z, "max_r": 2.6, "color": "#FB923C", "life": 0.25, "max_life": 0.25})
			synth.play_sfx("dash")
			_add_text(player_x, 2.3, player_z, "FLURRY x4!", "#FB923C", 19.0)
		"amog":
			rng_r = 5.4 * float(stats["aoe"])
			dmg = 40.0 * float(stats["dmg"])
			rings.append({"x": player_x, "z": player_z, "max_r": rng_r, "color": "#FF4D6D", "life": 0.42, "max_life": 0.42})
			synth.play_sfx("fire")
			var drained := 0
			for e in enemies.duplicate():
				if not e["dead"] and Vector2(float(e["x"]) - player_x, float(e["z"]) - player_z).length() < rng_r + float(e["def"]["r"]):
					_hit_enemy(e, dmg, 11.0 * float(stats["kb"]), atan2(float(e["x"]) - player_x, float(e["z"]) - player_z))
					bolts.append({"x1": e["x"], "z1": e["z"], "x2": player_x, "z2": player_z, "color": "#FF4D6D", "life": 0.28, "max_life": 0.28})
					drained += 1
			heal = minf(float(stats["max_hp"]) * 0.35, float(drained) * 6.0)
			if heal > 0.0:
				player_hp = minf(float(stats["max_hp"]), player_hp + heal)
			var drain_txt := "BLOOD NOVA!"
			if heal > 0.0:
				drain_txt = "SIPHON +%d HP!" % int(heal)
			_add_text(player_x, 2.3, player_z, drain_txt, "#FF4D6D", 19.0)

func _input(event: InputEvent) -> void:
	if screen == "playing":
		if event.is_action_pressed("dash"):
			trigger_dash()
		elif event.is_action_pressed("ability"):
			trigger_ability()
		elif event is InputEventScreenTouch:
			var vp := get_viewport().get_visible_rect().size
			if event.pressed and _joy_touch_id == -1:
				if not (event.position.x > vp.x - 280.0 and event.position.y > vp.y - 150.0):
					_joy_touch_id = event.index
					_joy_origin = event.position
					_joy_input = Vector2.ZERO
			elif not event.pressed and event.index == _joy_touch_id:
				_joy_touch_id = -1
				_joy_input = Vector2.ZERO
		elif event is InputEventScreenDrag and event.index == _joy_touch_id:
			var d := event.position - _joy_origin
			_joy_input = d.limit_length(58.0) / 58.0

func _get_move_vec() -> Vector2:
	var kb := Input.get_vector("move_left", "move_right", "move_up", "move_down")
	if kb.length() > 0.05:
		return kb
	return _joy_input

func _process(raw_dt: float) -> void:
	var dt := clampf(raw_dt, 0.0, 0.05)
	world_time += dt
	if toast_timer > 0.0:
		toast_timer -= dt
		if toast_timer <= 0.0:
			toast_msg = ""

	if screen == "playing":
		_step_game(dt)
		_update_hud()
	arena.queue_redraw()

func _has_living_boss() -> bool:
	for e in enemies:
		if e["boss"] and not e["dead"]:
			return true
	return false

func _step_game(dt: float) -> void:
	shake_mag = maxf(0.0, shake_mag - dt * 2.6)
	if hitstop_timer > 0.0:
		hitstop_timer = maxf(0.0, hitstop_timer - dt)
		return

	if wave % 5 == 0 and not boss_spawned and wave_time < maxf(14.0, 22.0 - floorf((wave - 1) / 3.0) * 1.2) - 3.5:
		boss_spawned = true
		var tier := maxi(1, int(wave / 5))
		var hp: float = (260.0 + float(tier - 1) * 130.0) * float(difficulty["hp"])
		var bdef := {"id": "boss", "name": "KING BLOB LV.%d" % tier, "r": 1.65, "color": "#8B5CF6", "hp": hp, "spd": 2.4, "dmg": 26.0, "xp": 120 + tier * 30, "gold": 40 + tier * 10, "shape": "boss"}
		enemies.append({"id": _alloc_id(), "def": bdef, "x": 0.0, "z": -30.0, "hp": hp, "max_hp": hp, "dmg": 26.0 * float(difficulty["hp"]), "spd": 2.4 * float(difficulty["spd"]), "boss": true, "vx": 0.0, "vz": 0.0, "flash": 0.0, "atk_cd": 2.2, "walk": 0.0, "dead": false})
		synth.play_sfx("megabonk")
		_toast("KING BLOB LV.%d!" % tier)

	# Player update
	if dash_timer > 0.0:
		dash_timer -= dt
		player_vx = dash_dir.x * 24.0
		player_vz = dash_dir.y * 24.0
	else:
		if speed_boost_timer > 0.0:
			speed_boost_timer -= dt
		var bmul := 1.42 if speed_boost_timer > 0.0 else 1.0
		var mv := _get_move_vec()
		if mv.length() > 0.08:
			var u := mv.normalized()
			var sp: float = float(stats["speed"]) * bmul * minf(1.0, mv.length())
			player_vx = u.x * sp
			player_vz = u.y * sp
			player_facing = atan2(u.x, u.y)
			walk_phase += dt * 12.0 * bmul
		else:
			player_vx *= 0.78
			player_vz *= 0.78

	var res := WorldData.resolve_walls(player_x + player_vx * dt, player_z + player_vz * dt, player_r)
	player_x = res.x
	player_z = res.y

	# Jump pads
	if jump_timer > 0.0:
		jump_timer -= dt
		jump_y = sin((1.0 - maxf(0.0, jump_timer) / 0.44) * PI) * 2.6
	else:
		jump_y = 0.0
		jump_pad_cd -= dt
		for jp in WorldData.JUMP_PADS:
			if Vector2(player_x - jp.x, player_z - jp.y).length() < 1.55 and jump_pad_cd <= 0.0:
				jump_timer = 0.44
				jump_pad_cd = 0.65
				hurt_timer = maxf(hurt_timer, 0.45)
				synth.play_sfx("boing")
				rings.append({"x": jp.x, "z": jp.y, "max_r": 2.8, "color": "#22D3EE", "life": 0.35, "max_life": 0.35})

	# Campfires
	for cf in WorldData.CAMPFIRES:
		if Vector2(player_x - float(cf["x"]), player_z - float(cf["z"])).length() < float(cf["r"]):
			player_hp = minf(float(stats["max_hp"]), player_hp + 9.0 * dt)

	# Teleporters
	if tp_cd > 0.0:
		tp_cd -= dt
	for tp in WorldData.TELEPORTERS:
		if Vector2(player_x - float(tp["fx"]), player_z - float(tp["fz"])).length() < 1.65 and tp_cd <= 0.0:
			player_x = float(tp["tx"])
			player_z = float(tp["tz"])
			cam_x = player_x
			cam_z = player_z
			tp_cd = 0.95
			synth.play_sfx("zap")
			_toast("WARPED!")

	if slam_cd > 0.0:
		slam_cd -= dt
	if dash_cd > 0.0:
		dash_cd -= dt
	if hurt_timer > 0.0:
		hurt_timer -= dt
	if float(stats["regen"]) > 0.0:
		player_hp = minf(float(stats["max_hp"]), player_hp + float(stats["regen"]) * dt)
	if int(stats["max_shield"]) > 0 and shield < int(stats["max_shield"]):
		shield_timer += dt
		if shield_timer >= 9.0:
			shield_timer = 0.0
			shield += 1
			_add_text(player_x, 2.2, player_z, "SHIELD UP!", "#38BDF8", 16.0)

	# Shrine
	if shrine != null and not shrine["done"]:
		if Vector2(float(shrine["x"]) - player_x, float(shrine["z"]) - player_z).length() < float(shrine["r"]):
			shrine["progress"] = float(shrine["progress"]) + dt * 0.36
			if float(shrine["progress"]) >= 1.0:
				shrine["progress"] = 1.0
				shrine["done"] = true
				pending_shrine = true
				synth.play_sfx("shrine")
				_unlock_trophy("shrine")
		else:
			shrine["progress"] = maxf(0.0, float(shrine["progress"]) - dt * 0.16)

	_update_weapons(dt)
	_update_enemies(dt)
	_update_projectiles(dt)
	_update_gems_and_fx(dt)

	spawn_timer -= dt
	if spawn_timer <= 0.0:
		spawn_timer = maxf(0.42, 1.45 - wave * 0.055) / float(difficulty["spawn"]) * randf_range(0.8, 1.2)
		if enemies.size() < 18 + wave * 2:
			_spawn_enemy(WorldData.pick_enemy_def(wave))

	if wave_time > 0.0:
		wave_time -= dt
	if wave_time <= 0.0 and not _has_living_boss():
		_open_shop()
		return

	if pending_levels > 0:
		_open_draft(false)
		return
	if pending_shrine:
		_open_draft(true)
		return

	if combo_timer > 0.0:
		combo_timer -= dt
		if combo_timer <= 0.0:
			combo = 0
	cam_x = lerpf(cam_x, player_x, minf(1.0, dt * 6.5))
	cam_z = lerpf(cam_z, player_z, minf(1.0, dt * 6.5))

func _spawn_enemy(edef: Dictionary) -> void:
	var x := 0.0
	var z := 0.0
	for _t in range(20):
		var a := randf() * TAU
		var d := randf_range(14.0, 26.0)
		x = clampf(player_x + cos(a) * d, -WorldData.ARENA_HALF + 2.0, WorldData.ARENA_HALF - 2.0)
		z = clampf(player_z + sin(a) * d, -WorldData.ARENA_HALF + 2.0, WorldData.ARENA_HALF - 2.0)
		if not WorldData.hits_wall(x, z, 1.2):
			break
	var hmul: float = float(difficulty["hp"]) * (1.0 + float(wave - 1) * 0.12)
	enemies.append({"id": _alloc_id(), "def": edef, "x": x, "z": z, "hp": float(edef["hp"]) * hmul, "max_hp": float(edef["hp"]) * hmul, "dmg": float(edef["dmg"]) * float(difficulty["hp"]), "spd": float(edef["spd"]) * float(difficulty["spd"]), "boss": false, "vx": 0.0, "vz": 0.0, "flash": 0.0, "atk_cd": randf_range(0.8, 2.0), "walk": 0.0, "dead": false})

func _update_weapons(dt: float) -> void:
	for w in weapons:
		w["timer"] = float(w["timer"]) - dt
		if float(w["timer"]) > 0.0:
			continue
		var def: Dictionary = WorldData.WEAPONS[w["type"]]
		w["timer"] = maxf(0.08, float(def["cd"]) / float(stats["atk_spd"]))
		var dmg: float = float(def["dmg"]) * float(stats["dmg"]) * (1.0 + float(int(w["tier"]) - 1) * 0.35)
		var kb: float = float(def["kb"]) * float(stats["kb"])
		var rng_r: float = float(def["range"]) * float(stats["aoe"])
		var nearest = null
		var best_d := 999.0
		for e in enemies:
			if not e["dead"]:
				var d := Vector2(float(e["x"]) - player_x, float(e["z"]) - player_z).length()
				if d < best_d:
					best_d = d
					nearest = e
		var aim := atan2(float(nearest["x"]) - player_x, float(nearest["z"]) - player_z) if (nearest != null and best_d <= rng_r + 2.0) else player_facing
		match w["type"]:
			"bat":
				for e in enemies.duplicate():
					if not e["dead"] and Vector2(float(e["x"]) - player_x, float(e["z"]) - player_z).length() <= rng_r + float(e["def"]["r"]):
						_hit_enemy(e, dmg, kb, atan2(float(e["x"]) - player_x, float(e["z"]) - player_z))
				for c in crates.duplicate():
					if Vector2(float(c["x"]) - player_x, float(c["z"]) - player_z).length() < rng_r + 0.72:
						_damage_crate(c, dmg)
				synth.play_sfx("bonk")
			"aura", "saw":
				if w["type"] == "aura":
					rings.append({"x": player_x, "z": player_z, "max_r": rng_r, "color": def["color"], "life": 0.30, "max_life": 0.30})
				for e in enemies.duplicate():
					if not e["dead"] and Vector2(float(e["x"]) - player_x, float(e["z"]) - player_z).length() <= rng_r + float(e["def"]["r"]):
						_hit_enemy(e, dmg, kb, atan2(float(e["x"]) - player_x, float(e["z"]) - player_z))
				for c in crates.duplicate():
					if Vector2(float(c["x"]) - player_x, float(c["z"]) - player_z).length() < rng_r + 0.72:
						_damage_crate(c, dmg)
			"slingshot":
				projectiles.append({"x": player_x, "z": player_z, "vx": sin(aim) * float(def["speed"]), "vz": cos(aim) * float(def["speed"]), "dmg": dmg, "kb": kb, "enemy": false, "color": def["color"], "range": rng_r, "dist": 0.0, "life": 2.4, "boomerang": false, "ret": false, "fireball": false, "hits": []})
				synth.play_sfx("shoot")
			"boomerang":
				projectiles.append({"x": player_x, "z": player_z, "vx": sin(aim) * float(def["speed"]), "vz": cos(aim) * float(def["speed"]), "dmg": dmg, "kb": kb, "enemy": false, "color": def["color"], "range": rng_r, "dist": 0.0, "life": 3.0, "boomerang": true, "ret": false, "fireball": false, "hits": []})
				synth.play_sfx("shoot")
			"shotgun":
				for i in range(5):
					var a := aim + float(i - 2) * 0.19
					projectiles.append({"x": player_x, "z": player_z, "vx": sin(a) * float(def["speed"]), "vz": cos(a) * float(def["speed"]), "dmg": dmg, "kb": kb, "enemy": false, "color": def["color"], "range": rng_r, "dist": 0.0, "life": 2.2, "boomerang": false, "ret": false, "fireball": false, "hits": []})
				synth.play_sfx("fire")
			"firewand":
				projectiles.append({"x": player_x, "z": player_z, "vx": sin(aim) * float(def["speed"]), "vz": cos(aim) * float(def["speed"]), "dmg": dmg, "kb": kb, "enemy": false, "color": def["color"], "range": rng_r, "dist": 0.0, "life": 2.4, "boomerang": false, "ret": false, "fireball": true, "hits": []})
				synth.play_sfx("fire")
			"lightning":
				var px := player_x
				var pz := player_z
				var hit_list: Array = []
				for _hop in range(3):
					var pick = null
					var bd := rng_r
					for e in enemies:
						if not e["dead"] and not (e["id"] in hit_list):
							var d := Vector2(float(e["x"]) - px, float(e["z"]) - pz).length()
							if d < bd:
								bd = d
								pick = e
					if pick == null:
						break
					hit_list.append(pick["id"])
					bolts.append({"x1": px, "z1": pz, "x2": pick["x"], "z2": pick["z"], "color": def["color"], "life": 0.2, "max_life": 0.2})
					_hit_enemy(pick, dmg, kb, atan2(float(pick["x"]) - px, float(pick["z"]) - pz))
					px = float(pick["x"])
					pz = float(pick["z"])
				if not hit_list.is_empty():
					synth.play_sfx("zap")

func _hit_enemy(e: Dictionary, raw_dmg: float, kb: float, ang: float) -> void:
	if e["dead"]:
		return
	var crit := randf() < float(stats["crit"])
	var dmg := raw_dmg * (float(stats["crit_dmg"]) if crit else 1.0)
	e["hp"] = float(e["hp"]) - dmg
	e["flash"] = 0.14
	var kbm: float = kb * (0.28 if e["boss"] else 1.0)
	e["vx"] = float(e["vx"]) + sin(ang) * kbm
	e["vz"] = float(e["vz"]) + cos(ang) * kbm
	_add_text(float(e["x"]), 1.4, float(e["z"]), "%d%s" % [int(dmg), "!" if crit else ""], "#42C2FF" if crit else "#FFFFFF", 18.0 if crit else 14.0)
	_spawn_particles(float(e["x"]), 0.8, float(e["z"]), String(e["def"]["color"]), 5)
	if float(stats["lifesteal"]) > 0.0:
		player_hp = minf(float(stats["max_hp"]), player_hp + dmg * float(stats["lifesteal"]))
	if float(e["hp"]) <= 0.0:
		e["dead"] = true
		kills += 1
		combo += 1
		max_combo = maxi(max_combo, combo)
		combo_timer = 2.8
		_unlock_trophy("first")
		if combo >= 25:
			_unlock_trophy("combo25")
		if e["boss"]:
			_unlock_trophy("wave5")
		gems.append({"x": float(e["x"]), "z": float(e["z"]), "kind": "xp", "val": e["def"]["xp"], "life": 22.0, "bob": randf() * 6.0})
		gems.append({"x": float(e["x"]) + 0.4, "z": float(e["z"]), "kind": "gold", "val": e["def"]["gold"], "life": 22.0, "bob": randf() * 6.0})

func _damage_crate(c: Dictionary, dmg: float) -> void:
	c["hp"] = float(c["hp"]) - dmg
	c["flash"] = 0.12
	synth.play_sfx("bonk")
	if float(c["hp"]) <= 0.0:
		crates.erase(c)
		crates_broken += 1
		if crates_broken >= 10:
			_unlock_trophy("crates")
		_save_data()
		gems.append({"x": c["x"], "z": c["z"], "kind": "gold", "val": 18 if c["chest"] else 6, "life": 24.0, "bob": randf() * 6.0})

func _update_enemies(dt: float) -> void:
	var i := enemies.size() - 1
	while i >= 0:
		var e: Dictionary = enemies[i]
		if e["dead"]:
			enemies.remove_at(i)
			i -= 1
			continue
		if float(e["flash"]) > 0.0:
			e["flash"] = float(e["flash"]) - dt
		var dx: float = player_x - float(e["x"])
		var dz: float = player_z - float(e["z"])
		var dist := maxf(0.01, Vector2(dx, dz).length())
		var ux := dx / dist
		var uz := dz / dist
		e["walk"] = float(e["walk"]) + dt * 8.0
		var mvx := ux * float(e["spd"]) + float(e["vx"])
		var mvz := uz * float(e["spd"]) + float(e["vz"])
		e["vx"] = float(e["vx"]) * 0.85
		e["vz"] = float(e["vz"]) * 0.85
		var res := WorldData.resolve_walls(float(e["x"]) + mvx * dt, float(e["z"]) + mvz * dt, float(e["def"]["r"]))
		e["x"] = res.x
		e["z"] = res.y
		if e["def"].get("ranged", false):
			e["atk_cd"] = float(e["atk_cd"]) - dt
			if float(e["atk_cd"]) <= 0.0 and dist < 13.0:
				e["atk_cd"] = 2.4
				projectiles.append({"x": e["x"], "z": e["z"], "vx": ux * 9.5, "vz": uz * 9.5, "dmg": e["dmg"], "kb": 0.0, "enemy": true, "color": "#FF4D6D", "range": 14.0, "dist": 0.0, "life": 2.2, "boomerang": false, "ret": false, "fireball": false, "hits": []})
		if dist < player_r + float(e["def"]["r"]) and hurt_timer <= 0.0 and jump_y < 0.8:
			_damage_player(float(e["dmg"]))
		i -= 1

func _damage_player(raw: float) -> void:
	if hurt_timer > 0.0:
		return
	if shield > 0:
		shield -= 1
		hurt_timer = 0.75
		synth.play_sfx("zap")
		_add_text(player_x, 2.1, player_z, "SHIELD BLOCK!", "#38BDF8", 16.0)
		return
	var dmg := maxf(1.0, raw * (1.0 - float(stats["armor"])))
	player_hp -= dmg
	hurt_timer = 0.55
	combo = 0
	synth.play_sfx("hurt")
	shake_mag = maxf(shake_mag, 0.35)
	_add_text(player_x, 2.0, player_z, "-%d" % int(dmg), "#FF4D6D", 18.0)
	if player_hp <= 0.0:
		player_hp = 0.0
		_end_run()

func _update_projectiles(dt: float) -> void:
	var i := projectiles.size() - 1
	while i >= 0:
		var p: Dictionary = projectiles[i]
		p["life"] = float(p["life"]) - dt
		if p["boomerang"] and not p["ret"] and float(p["dist"]) > float(p["range"]) * 0.6:
			p["ret"] = true
			p["hits"].clear()
		if p["boomerang"] and p["ret"]:
			var to_p := Vector2(player_x - float(p["x"]), player_z - float(p["z"]))
			if to_p.length() < 1.0:
				projectiles.remove_at(i)
				i -= 1
				continue
			var dir := to_p.normalized()
			p["vx"] = dir.x * 16.0
			p["vz"] = dir.y * 16.0
		var step_x: float = float(p["vx"]) * dt
		var step_z: float = float(p["vz"]) * dt
		p["x"] = float(p["x"]) + step_x
		p["z"] = float(p["z"]) + step_z
		p["dist"] = float(p["dist"]) + Vector2(step_x, step_z).length()
		var remove_p := float(p["life"]) <= 0.0 or (not p["boomerang"] and (float(p["dist"]) > float(p["range"]) or WorldData.hits_wall(float(p["x"]), float(p["z"]), 0.25)))
		if p["enemy"]:
			if Vector2(float(p["x"]) - player_x, float(p["z"]) - player_z).length() < player_r + 0.3:
				_damage_player(float(p["dmg"]))
				remove_p = true
		else:
			for e in enemies.duplicate():
				if not e["dead"] and not (e["id"] in p["hits"]) and Vector2(float(p["x"]) - float(e["x"]), float(p["z"]) - float(e["z"])).length() < float(e["def"]["r"]) + 0.38:
					p["hits"].append(e["id"])
					_hit_enemy(e, float(p["dmg"]), float(p["kb"]), atan2(float(p["vx"]), float(p["vz"])))
					if p["fireball"]:
						rings.append({"x": p["x"], "z": p["z"], "max_r": 2.8, "color": "#FF5722", "life": 0.28, "max_life": 0.28})
						for e2 in enemies.duplicate():
							if not e2["dead"] and e2["id"] != e["id"] and Vector2(float(p["x"]) - float(e2["x"]), float(p["z"]) - float(e2["z"])).length() < 2.8 + float(e2["def"]["r"]):
								_hit_enemy(e2, float(p["dmg"]) * 0.7, float(p["kb"]), atan2(float(e2["x"]) - float(p["x"]), float(e2["z"]) - float(p["z"])))
					if not p["boomerang"]:
						remove_p = true
					break
		if remove_p:
			projectiles.remove_at(i)
		i -= 1

func _update_gems_and_fx(dt: float) -> void:
	var gi := gems.size() - 1
	while gi >= 0:
		var g: Dictionary = gems[gi]
		g["life"] = float(g["life"]) - dt
		var d := Vector2(player_x - float(g["x"]), player_z - float(g["z"]))
		if d.length() < float(stats["magnet"]):
			var pull := d.normalized() * 14.0 * dt
			g["x"] = float(g["x"]) + pull.x
			g["z"] = float(g["z"]) + pull.y
		if d.length() < 1.1:
			if g["kind"] == "xp":
				xp += float(g["val"]) * float(stats["xp"])
				while xp >= xp_to_next:
					xp -= xp_to_next
					level += 1
					xp_to_next = floorf(xp_to_next * 1.24 + 12.0)
					pending_levels += 1
					synth.play_sfx("level")
			else:
				gold += int(roundf(float(g["val"]) * float(stats["gold"])))
				if gold >= 120:
					_unlock_trophy("rich")
			synth.play_sfx("pickup")
			gems.remove_at(gi)
		elif float(g["life"]) <= 0.0:
			gems.remove_at(gi)
		gi -= 1

	for arr in [rings, bolts, particles, texts]:
		var idx: int = arr.size() - 1
		while idx >= 0:
			arr[idx]["life"] = float(arr[idx]["life"]) - dt
			if arr[idx].has("vy"):
				arr[idx]["x"] = float(arr[idx]["x"]) + float(arr[idx].get("vx", 0.0)) * dt
				arr[idx]["y"] = float(arr[idx]["y"]) + float(arr[idx]["vy"]) * dt
				arr[idx]["z"] = float(arr[idx]["z"]) + float(arr[idx].get("vz", 0.0)) * dt
			if float(arr[idx]["life"]) <= 0.0:
				arr.remove_at(idx)
			idx -= 1

func _spawn_particles(x: float, y: float, z: float, col: String, count: int) -> void:
	for _i in range(count):
		particles.append({"x": x, "y": y, "z": z, "vx": randf_range(-4.0, 4.0), "vy": randf_range(1.0, 4.5), "vz": randf_range(-4.0, 4.0), "color": col, "life": 0.36, "max_life": 0.36})

func _add_text(x: float, y: float, z: float, txt: String, col: String, sz: float) -> void:
	texts.append({"x": x, "y": y, "z": z, "vy": 1.4, "text": txt, "color": col, "size": sz, "life": 0.58, "max_life": 0.58})

func _open_draft(is_shrine: bool) -> void:
	screen = "shrine" if is_shrine else "level_up"
	var pool: Array = (WorldData.SHRINE_BOONS if is_shrine else WorldData.LEVEL_UPGRADES).duplicate()
	pool.shuffle()
	draft_choices = pool.slice(0, 3)
	_refresh_screens()

func _pick_draft(card: Dictionary) -> void:
	match card["id"]:
		"dmg":
			stats["dmg"] = float(stats["dmg"]) + 0.14
		"atk":
			stats["atk_spd"] = float(stats["atk_spd"]) + 0.12
		"hp":
			stats["max_hp"] = float(stats["max_hp"]) + 20.0
			player_hp = minf(float(stats["max_hp"]), player_hp + 20.0)
		"spd":
			stats["speed"] = float(stats["speed"]) + 0.72
		"crit":
			stats["crit"] = minf(0.75, float(stats["crit"]) + 0.08)
		"kb":
			stats["kb"] = float(stats["kb"]) + 0.22
		"aoe":
			stats["aoe"] = float(stats["aoe"]) + 0.14
		"regen":
			stats["regen"] = float(stats["regen"]) + 1.5
		"life":
			stats["lifesteal"] = minf(0.32, float(stats["lifesteal"]) + 0.04)
		"mag":
			stats["magnet"] = float(stats["magnet"]) + 1.5
		"shield":
			stats["max_shield"] = int(stats["max_shield"]) + 1
			shield += 1
		"luck":
			stats["luck"] = float(stats["luck"]) + 0.15
		"s_might":
			stats["dmg"] = float(stats["dmg"]) + 0.22
			stats["kb"] = float(stats["kb"]) + 0.15
		"s_haste":
			stats["atk_spd"] = float(stats["atk_spd"]) + 0.18
			stats["cd_mult"] = float(stats["cd_mult"]) * 0.85
		"s_aegis":
			stats["max_shield"] = int(stats["max_shield"]) + 1
			shield = int(stats["max_shield"])
			player_hp = float(stats["max_hp"])
		"s_greed":
			stats["gold"] = float(stats["gold"]) + 0.35
			stats["xp"] = float(stats["xp"]) + 0.35
		"s_crit":
			stats["crit"] = minf(0.8, float(stats["crit"]) + 0.12)
			stats["crit_dmg"] = float(stats["crit_dmg"]) + 0.3
	synth.play_sfx("buy")
	if screen == "shrine":
		pending_shrine = false
	else:
		pending_levels = maxi(0, pending_levels - 1)
	if pending_levels > 0:
		_open_draft(false)
	elif pending_shrine:
		_open_draft(true)
	else:
		screen = "playing"
		_refresh_screens()

func _open_shop() -> void:
	synth.is_playing_music = false
	screen = "shop"
	reroll_cost = 5 + wave * 2
	_roll_shop()
	_refresh_screens()

func _roll_shop() -> void:
	shop_offers.clear()
	var wkeys: Array = WorldData.WEAPONS.keys()
	wkeys.shuffle()
	for i in range(2):
		var wt: String = wkeys[i]
		var price := int(WorldData.WEAPONS[wt]["price"])
		shop_offers.append({"id": _alloc_id(), "kind": "weapon", "key": wt, "price": price, "bought": false})
	var items: Array = WorldData.SHOP_ITEMS.duplicate()
	items.shuffle()
	for i in range(4):
		var it: Dictionary = items[i]
		shop_offers.append({"id": _alloc_id(), "kind": "item", "item": it, "price": it["price"], "bought": false})

func _buy_offer(offer: Dictionary) -> void:
	if offer["bought"] or gold < int(offer["price"]):
		return
	if offer["kind"] == "weapon":
		var wt: String = offer["key"]
		var merged := false
		for w in weapons:
			if w["type"] == wt and int(w["tier"]) < 4:
				w["tier"] = int(w["tier"]) + 1
				merged = true
				break
		if not merged:
			if weapons.size() >= WorldData.MAX_WEAPONS:
				return
			weapons.append({"id": _alloc_id(), "type": wt, "tier": 1, "timer": 0.0, "aim": 0.0})
	else:
		var it: Dictionary = offer["item"]
		match it["id"]:
			"protein":
				stats["dmg"] = float(stats["dmg"]) + 0.12
				stats["max_hp"] = float(stats["max_hp"]) + 10.0
				player_hp += 10.0
			"boots":
				stats["speed"] = float(stats["speed"]) + 0.78
				stats["cd_mult"] = float(stats["cd_mult"]) * 0.88
			"armor":
				stats["armor"] = minf(0.65, float(stats["armor"]) + 0.1)
				stats["max_hp"] = float(stats["max_hp"]) + 15.0
				player_hp += 15.0
			"cheese":
				stats["lifesteal"] = minf(0.32, float(stats["lifesteal"]) + 0.06)
				stats["luck"] = float(stats["luck"]) + 0.12
			"gloves":
				stats["kb"] = float(stats["kb"]) + 0.30
				stats["crit"] = minf(0.75, float(stats["crit"]) + 0.08)
			"coil":
				stats["atk_spd"] = float(stats["atk_spd"]) + 0.16
				stats["aoe"] = float(stats["aoe"]) + 0.12
			"shield_orb":
				stats["max_shield"] = int(stats["max_shield"]) + 1
				shield = int(stats["max_shield"])
			"crown":
				stats["gold"] = float(stats["gold"]) + 0.25
				stats["xp"] = float(stats["xp"]) + 0.25
	gold -= int(offer["price"])
	offer["bought"] = true
	synth.play_sfx("buy")
	_refresh_screens()

func _end_run() -> void:
	synth.is_playing_music = false
	silver_earned = int((float(wave) * 4.0 + float(kills) / 3.0 + float(level) * 2.0) * float(difficulty["silver"]))
	best_wave = maxi(best_wave, wave)
	best_kills = maxi(best_kills, kills)
	silver += silver_earned
	_save_data()
	screen = "game_over"
	_refresh_screens()

func _build_ui() -> void:
	title_root = Control.new()
	ui_layer.add_child(title_root)
	title_root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)

	hud_root = Control.new()
	hud_root.mouse_filter = Control.MOUSE_FILTER_IGNORE
	ui_layer.add_child(hud_root)
	hud_root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)

	overlay_root = Control.new()
	ui_layer.add_child(overlay_root)
	overlay_root.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)

func _clear_children(n: Node) -> void:
	for c in n.get_children():
		n.remove_child(c)
		c.queue_free()

func _refresh_screens() -> void:
	title_root.visible = (screen == "title")
	hud_root.visible = (screen != "title")
	overlay_root.visible = (screen in ["paused", "level_up", "shrine", "shop", "game_over"])
	if screen == "title":
		_rebuild_title()
	else:
		_rebuild_hud()
		if overlay_root.visible:
			_rebuild_overlay()

func _on_select_diff(ci: int) -> void:
	diff_idx = ci
	_save_data()
	_rebuild_title()

func _on_select_tab(ct: int) -> void:
	_title_tab = ct
	_rebuild_title()

func _on_select_hero(ci: int) -> void:
	hero_idx = ci
	_rebuild_title()

func _on_buy_meta(uid: String, cost: int, max_lv: int) -> void:
	if silver >= cost and int(meta_lvl[uid]) < max_lv:
		silver -= cost
		meta_lvl[uid] = int(meta_lvl[uid]) + 1
		_save_data()
		synth.play_sfx("buy")
		_rebuild_title()

func _on_toggle_sfx() -> void:
	synth.sfx_enabled = not synth.sfx_enabled
	_refresh_screens()

func _on_toggle_music() -> void:
	synth.music_enabled = not synth.music_enabled
	_refresh_screens()

func _on_pause_pressed() -> void:
	if screen == "playing":
		screen = "paused"
		synth.is_playing_music = false
		_refresh_screens()

func _on_resume_pressed() -> void:
	screen = "playing"
	synth.is_playing_music = true
	_refresh_screens()

func _on_menu_pressed() -> void:
	synth.is_playing_music = false
	screen = "title"
	_refresh_screens()

func _on_reroll_shop() -> void:
	if gold >= reroll_cost:
		gold -= reroll_cost
		reroll_cost += 3
		_roll_shop()
		_refresh_screens()

func _on_next_wave() -> void:
	_start_wave(wave + 1)

func _rebuild_title() -> void:
	_clear_children(title_root)
	var bg := ColorRect.new()
	bg.color = Color("#12152B", 0.96)
	title_root.add_child(bg)
	bg.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)

	var pad := MarginContainer.new()
	for s in ["margin_left", "margin_right", "margin_top", "margin_bottom"]:
		pad.add_theme_constant_override(s, 28)
	title_root.add_child(pad)
	pad.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)

	var hbox := HBoxContainer.new()
	hbox.add_theme_constant_override("separation", 24)
	pad.add_child(hbox)

	var left := VBoxContainer.new()
	left.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	left.size_flags_stretch_ratio = 0.44
	left.add_theme_constant_override("separation", 14)
	hbox.add_child(left)

	var stats_lbl := Label.new()
	stats_lbl.text = "SILVER: %d   •   BEST WAVE: %d" % [silver, best_wave]
	stats_lbl.add_theme_color_override("font_color", Color("#FFB830"))
	left.add_child(stats_lbl)

	var title_lbl := Label.new()
	title_lbl.text = "NEXI'S PLAYGROUND"
	title_lbl.add_theme_font_size_override("font_size", 36)
	title_lbl.add_theme_color_override("font_color", Color("#2CE8F5"))
	left.add_child(title_lbl)

	var diff_row := HBoxContainer.new()
	for i in range(WorldData.DIFFICULTIES.size()):
		var b := Button.new()
		b.text = WorldData.DIFFICULTIES[i]["label"]
		b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		if i == diff_idx:
			b.modulate = Color("#FFB830")
		b.pressed.connect(_on_select_diff.bind(i))
		diff_row.add_child(b)
	left.add_child(diff_row)

	var play_btn := Button.new()
	play_btn.text = "ENTER PLAYGROUND"
	play_btn.custom_minimum_size = Vector2(0, 62)
	play_btn.modulate = Color("#FFB830")
	play_btn.pressed.connect(start_new_run)
	left.add_child(play_btn)

	var audio_row := HBoxContainer.new()
	var sfx_btn := Button.new()
	sfx_btn.text = "SFX: ON" if synth.sfx_enabled else "SFX: OFF"
	sfx_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	sfx_btn.pressed.connect(_on_toggle_sfx)
	var mus_btn := Button.new()
	mus_btn.text = "MUSIC: ON" if synth.music_enabled else "MUSIC: OFF"
	mus_btn.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	mus_btn.pressed.connect(_on_toggle_music)
	audio_row.add_child(sfx_btn)
	audio_row.add_child(mus_btn)
	left.add_child(audio_row)

	var hint_lbl := Label.new()
	hint_lbl.text = "Move: WASD / Arrows or Drag   •   Dash: Space   •   Ability: E / Shift"
	hint_lbl.autowrap_mode = TextServer.AUTOWRAP_WORD
	hint_lbl.add_theme_color_override("font_color", Color("#94A3B8"))
	left.add_child(hint_lbl)

	var right := VBoxContainer.new()
	right.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	right.size_flags_stretch_ratio = 0.56
	hbox.add_child(right)

	var tabs := HBoxContainer.new()
	var tab_names := ["Heroes", "Upgrades", "Trophies (%d/%d)" % [unlocked_trophies.size(), WorldData.TROPHIES.size()]]
	for t_i in range(3):
		var tb := Button.new()
		tb.text = tab_names[t_i]
		tb.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		if t_i == _title_tab:
			tb.modulate = Color("#2CE8F5")
		tb.pressed.connect(_on_select_tab.bind(t_i))
		tabs.add_child(tb)
	right.add_child(tabs)

	var scroll := ScrollContainer.new()
	scroll.size_flags_vertical = Control.SIZE_EXPAND_FILL
	right.add_child(scroll)
	var list := VBoxContainer.new()
	list.size_flags_horizontal = Control.SIZE_EXPAND_FILL
	scroll.add_child(list)

	if _title_tab == 0:
		for i in range(WorldData.HEROES.size()):
			var hd: Dictionary = WorldData.HEROES[i]
			var b := Button.new()
			b.text = "%s (%s) — %s | %s: %s" % [hd["name"], hd["title"], hd["perk"], hd["ability_name"], hd["ability_desc"]]
			b.alignment = HORIZONTAL_ALIGNMENT_LEFT
			b.custom_minimum_size = Vector2(0, 56)
			if i == hero_idx:
				b.modulate = Color(String(hd["accent"]))
			b.pressed.connect(_on_select_hero.bind(i))
			list.add_child(b)
	elif _title_tab == 1:
		for u in WorldData.META_UPGRADES:
			var lvl: int = int(meta_lvl[u["id"]])
			var max_lv: int = int(u["max"])
			var cost: int = int(u["cost"]) * (lvl + 1)
			var b := Button.new()
			var status_txt := "MAX" if lvl >= max_lv else ("%d Silver" % cost)
			b.text = "%s Lv %d/%d — %s [%s]" % [u["name"], lvl, max_lv, u["desc"], status_txt]
			b.disabled = lvl >= max_lv or silver < cost
			b.pressed.connect(_on_buy_meta.bind(String(u["id"]), cost, max_lv))
			list.add_child(b)
	else:
		for t in WorldData.TROPHIES:
			var lbl := Label.new()
			var ok: bool = t["id"] in unlocked_trophies
			var reward_txt := "EARNED"
			if not ok:
				reward_txt = "+%d Silver" % int(t["reward"])
			lbl.text = "%s — %s (%s)" % [t["name"], t["desc"], reward_txt]
			lbl.add_theme_color_override("font_color", Color("#5EF28E") if ok else Color("#AAB8D9"))
			list.add_child(lbl)

func _rebuild_hud() -> void:
	_clear_children(hud_root)
	_hud_refs.clear()

	var hp_lbl := Label.new()
	hp_lbl.position = Vector2(20, 14)
	hud_root.add_child(hp_lbl)
	_hud_refs["hp"] = hp_lbl

	var wave_lbl := Label.new()
	hud_root.add_child(wave_lbl)
	wave_lbl.set_anchors_preset(Control.PRESET_CENTER_TOP)
	wave_lbl.offset_left = -200.0
	wave_lbl.offset_right = 200.0
	wave_lbl.offset_top = 14.0
	wave_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	_hud_refs["wave"] = wave_lbl

	var toast_lbl := Label.new()
	hud_root.add_child(toast_lbl)
	toast_lbl.set_anchors_preset(Control.PRESET_CENTER_TOP)
	toast_lbl.offset_left = -240.0
	toast_lbl.offset_right = 240.0
	toast_lbl.offset_top = 48.0
	toast_lbl.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
	toast_lbl.add_theme_color_override("font_color", Color("#FDE047"))
	_hud_refs["toast"] = toast_lbl

	var pause_btn := Button.new()
	pause_btn.text = "PAUSE"
	hud_root.add_child(pause_btn)
	pause_btn.set_anchors_preset(Control.PRESET_TOP_RIGHT)
	pause_btn.offset_left = -110.0
	pause_btn.offset_right = -18.0
	pause_btn.offset_top = 14.0
	pause_btn.offset_bottom = 58.0
	pause_btn.pressed.connect(_on_pause_pressed)

	var dash_btn := Button.new()
	dash_btn.text = "DASH"
	hud_root.add_child(dash_btn)
	dash_btn.set_anchors_preset(Control.PRESET_BOTTOM_RIGHT)
	dash_btn.offset_left = -268.0
	dash_btn.offset_right = -172.0
	dash_btn.offset_top = -106.0
	dash_btn.offset_bottom = -20.0
	dash_btn.pressed.connect(trigger_dash)
	_hud_refs["dash"] = dash_btn

	var ab_btn := Button.new()
	ab_btn.text = hero["ability_name"]
	hud_root.add_child(ab_btn)
	ab_btn.set_anchors_preset(Control.PRESET_BOTTOM_RIGHT)
	ab_btn.offset_left = -156.0
	ab_btn.offset_right = -20.0
	ab_btn.offset_top = -120.0
	ab_btn.offset_bottom = -20.0
	ab_btn.pressed.connect(trigger_ability)
	_hud_refs["ability"] = ab_btn
	_update_hud()

func _update_hud() -> void:
	if _hud_refs.has("hp"):
		_hud_refs["hp"].text = "HP %d/%d  |  LV %d  |  Gold %d  |  KOs %d  |  Shield %d" % [int(player_hp), int(stats["max_hp"]), level, gold, kills, shield]
	if _hud_refs.has("wave"):
		_hud_refs["wave"].text = "WAVE %d (%ds) • %s" % [wave, int(maxf(0.0, wave_time)), WorldData.current_biome(player_x, player_z)]
	if _hud_refs.has("toast"):
		_hud_refs["toast"].text = toast_msg if toast_timer > 0.0 else ""
	if _hud_refs.has("dash"):
		_hud_refs["dash"].modulate = Color("#2CE8F5") if dash_cd <= 0.0 else Color(0.5, 0.5, 0.5)
	if _hud_refs.has("ability"):
		_hud_refs["ability"].modulate = Color(String(hero["ability_color"])) if slam_cd <= 0.0 else Color(0.5, 0.5, 0.5)

func _rebuild_overlay() -> void:
	_clear_children(overlay_root)
	var dim := ColorRect.new()
	dim.color = Color("#0C0F21", 0.84)
	overlay_root.add_child(dim)
	dim.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)

	var center := CenterContainer.new()
	overlay_root.add_child(center)
	center.set_anchors_and_offsets_preset(Control.PRESET_FULL_RECT)

	var box := VBoxContainer.new()
	box.custom_minimum_size = Vector2(760, 0)
	box.add_theme_constant_override("separation", 12)
	center.add_child(box)

	if screen in ["level_up", "shrine"]:
		var t := Label.new()
		t.text = "SHRINE BLESSING!" if screen == "shrine" else "LEVEL UP! (Choose 1)"
		t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		t.add_theme_font_size_override("font_size", 28)
		box.add_child(t)
		var row := HBoxContainer.new()
		for c in draft_choices:
			var b := Button.new()
			b.text = "%s\n%s" % [c["title"], c["sub"]]
			b.size_flags_horizontal = Control.SIZE_EXPAND_FILL
			b.custom_minimum_size = Vector2(0, 120)
			b.pressed.connect(_pick_draft.bind(c))
			row.add_child(b)
		box.add_child(row)
	elif screen == "shop":
		var t := Label.new()
		t.text = "WAVE %d SHOP   |   Gold: %d   |   Weapons: %d/%d" % [wave, gold, weapons.size(), WorldData.MAX_WEAPONS]
		t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		box.add_child(t)
		for off in shop_offers:
			var b := Button.new()
			if off["kind"] == "weapon":
				var wd: Dictionary = WorldData.WEAPONS[off["key"]]
				b.text = "%s (%s) — %d Gold" % [wd["name"], wd["desc"], int(off["price"])]
			else:
				b.text = "%s (%s) — %d Gold" % [off["item"]["name"], off["item"]["desc"], int(off["price"])]
			b.disabled = off["bought"] or gold < int(off["price"])
			b.pressed.connect(_buy_offer.bind(off))
			box.add_child(b)
		var nav := HBoxContainer.new()
		var rr := Button.new()
		rr.text = "REROLL (%d)" % reroll_cost
		rr.disabled = gold < reroll_cost
		rr.pressed.connect(_on_reroll_shop)
		var nx := Button.new()
		nx.text = "NEXT WAVE"
		nx.size_flags_horizontal = Control.SIZE_EXPAND_FILL
		nx.pressed.connect(_on_next_wave)
		nav.add_child(rr)
		nav.add_child(nx)
		box.add_child(nav)
	elif screen == "paused":
		var pt := Label.new()
		pt.text = "PAUSED — Wave %d" % wave
		pt.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		pt.add_theme_font_size_override("font_size", 28)
		box.add_child(pt)
		var rb := Button.new()
		rb.text = "RESUME"
		rb.pressed.connect(_on_resume_pressed)
		var rs := Button.new()
		rs.text = "RESTART"
		rs.pressed.connect(start_new_run)
		var hb := Button.new()
		hb.text = "MENU"
		hb.pressed.connect(_on_menu_pressed)
		box.add_child(rb)
		box.add_child(rs)
		box.add_child(hb)
	elif screen == "game_over":
		var t := Label.new()
		t.text = "BONKED! Wave %d • %d KOs • +%d Silver" % [wave, kills, silver_earned]
		t.horizontal_alignment = HORIZONTAL_ALIGNMENT_CENTER
		t.add_theme_font_size_override("font_size", 26)
		box.add_child(t)
		var rt := Button.new()
		rt.text = "PLAY AGAIN"
		rt.pressed.connect(start_new_run)
		var mn := Button.new()
		mn.text = "MENU"
		mn.pressed.connect(_on_menu_pressed)
		box.add_child(rt)
		box.add_child(mn)
