extends Node2D

const WorldData = preload("res://scripts/WorldData.gd")

var game: Node = null

const INK := Color("#0C0F21")
const SHIELD_CYAN := Color("#38BDF8")

func _draw_oval(center: Vector2, rx: float, ry: float, color: Color, filled: bool = true, width: float = 2.0) -> void:
	if rx <= 0.5 or ry <= 0.5:
		return
	draw_set_transform(center, 0.0, Vector2(1.0, ry / rx))
	if filled:
		draw_circle(Vector2.ZERO, rx, color)
	else:
		draw_arc(Vector2.ZERO, rx, 0.0, TAU, 28, color, width)
	draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)

func _sort_z(a: Dictionary, b: Dictionary) -> bool:
	return float(a["z"]) < float(b["z"])

func _draw() -> void:
	if game == null:
		return
	var vp := get_viewport_rect().size
	var u: float = clampf(vp.y / 38.0, 18.0, 30.0)
	var uz: float = u * WorldData.Z_SCALE
	var half_w := vp.x * 0.5
	var half_h := vp.y * 0.5

	var shake_x := sin(game.world_time * 90.0) * game.shake_mag * u * 0.45 if game.shake_mag > 0.0 else 0.0
	var shake_z := cos(game.world_time * 110.0) * game.shake_mag * uz * 0.45 if game.shake_mag > 0.0 else 0.0
	var cam_off_x: float = half_w - game.cam_x * u + shake_x
	var cam_off_y: float = half_h - game.cam_z * uz + shake_z

	# Outer void
	draw_rect(Rect2(Vector2.ZERO, vp), Color("#090C1C"))

	var arena_w := WorldData.ARENA_HALF * 2.0 * u
	var arena_h := WorldData.ARENA_HALF * 2.0 * uz
	var arena_left: float = cam_off_x - WorldData.ARENA_HALF * u
	var arena_top: float = cam_off_y - WorldData.ARENA_HALF * uz
	var border_h := 1.8 * u

	# North extruded outer wall
	draw_rect(Rect2(arena_left - 14.0, arena_top - border_h, arena_w + 28.0, border_h), Color("#28305C"))
	draw_rect(Rect2(arena_left - 14.0, arena_top - border_h - 8.0, arena_w + 28.0, 10.0), Color("#FFB830"))

	# Courtyard floor + tiles
	draw_rect(Rect2(arena_left, arena_top, arena_w, arena_h), Color("#1A2040"))
	var step := 4.0
	var start_tx := maxf(-WorldData.ARENA_HALF, floorf((game.cam_x - half_w / u) / step) * step - step)
	var end_tx := minf(WorldData.ARENA_HALF, floorf((game.cam_x + half_w / u) / step) * step + step)
	var start_tz := maxf(-WorldData.ARENA_HALF, floorf((game.cam_z - half_h / uz) / step) * step - step)
	var end_tz := minf(WorldData.ARENA_HALF, floorf((game.cam_z + half_h / uz) / step) * step + step)
	var tx := start_tx
	while tx < end_tx:
		var tz := start_tz
		while tz < end_tz:
			if (int(tx / step) + int(tz / step)) & 1 == 0:
				draw_rect(Rect2(cam_off_x + tx * u, cam_off_y + tz * uz, step * u, step * uz), Color("#222A54"))
			tz += step
		tx += step

	# 8 Biome Pads
	for b in WorldData.BIOME_PADS:
		var bl: float = cam_off_x + (float(b["x"]) - float(b["w"]) * 0.5) * u
		var bt: float = cam_off_y + (float(b["z"]) - float(b["d"]) * 0.5) * uz
		var bw: float = float(b["w"]) * u
		var bd: float = float(b["d"]) * uz
		draw_rect(Rect2(bl, bt, bw, bd), Color(String(b["floor"])))
		draw_rect(Rect2(bl, bt, bw, bd), Color(String(b["border"]), 0.75), false, 3.5)
		_draw_oval(Vector2(cam_off_x + float(b["x"]) * u, cam_off_y + float(b["z"]) * uz), 4.2 * u, 4.2 * uz, Color(String(b["border"]), 0.20))

	# Center Nexus Hub
	var hub := Vector2(cam_off_x, cam_off_y)
	_draw_oval(hub, 7.2 * u, 7.2 * uz, Color("#2CE8F5", 0.10))
	_draw_oval(hub, 6.8 * u, 6.8 * uz, Color("#2CE8F5", 0.36), false, 3.0)
	_draw_oval(hub, 3.2 * u, 3.2 * uz, Color("#FFB830", 0.45), false, 2.5)

	# Side & South outer rails
	draw_rect(Rect2(arena_left - 14.0, arena_top, 14.0, arena_h + 14.0), Color("#28305C"))
	draw_rect(Rect2(arena_left + arena_w, arena_top, 14.0, arena_h + 14.0), Color("#28305C"))
	draw_rect(Rect2(arena_left - 14.0, arena_top + arena_h, arena_w + 28.0, 16.0), Color("#1F254A"))
	draw_rect(Rect2(arena_left - 14.0, arena_top + arena_h - 2.0, arena_w + 28.0, 5.0), Color("#FFB830"))

	# 8 Jump Pads
	for jp in WorldData.JUMP_PADS:
		var p := Vector2(cam_off_x + jp.x * u, cam_off_y + jp.y * uz)
		var pulse := 0.9 + sin(game.world_time * 5.0 + jp.x) * 0.1
		_draw_oval(p + Vector2(0.0, 5.0), 1.48 * u, 1.48 * uz, Color("#0A4F63"))
		_draw_oval(p, 1.45 * u, 1.45 * uz, Color("#0E7490"))
		_draw_oval(p, 1.15 * u * pulse, 1.15 * uz * pulse, Color("#22D3EE"), false, 3.5)
		draw_polyline(PackedVector2Array([
			p + Vector2(-u * 0.45, uz * 0.2),
			p + Vector2(0.0, -uz * 0.38),
			p + Vector2(u * 0.45, uz * 0.2)
		]), Color("#E0F2FE"), 3.5)

	# 2 Teleporters
	for tp in WorldData.TELEPORTERS:
		var p := Vector2(cam_off_x + float(tp["fx"]) * u, cam_off_y + float(tp["fz"]) * uz)
		var col := Color(String(tp["color"]))
		_draw_oval(p, 1.75 * u, 1.75 * uz, Color(col, 0.28))
		draw_set_transform(p, 0.0, Vector2(1.0, WorldData.Z_SCALE))
		var ang: float = game.world_time * 3.0
		draw_arc(Vector2.ZERO, 1.35 * u, ang, ang + 2.4, 18, col, 6.0)
		draw_arc(Vector2.ZERO, 1.35 * u, ang + PI, ang + PI + 2.4, 18, Color(1, 1, 1, 0.85), 5.0)
		draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)

	# Campfires & Shrine rings
	for cf in WorldData.CAMPFIRES:
		var p := Vector2(cam_off_x + float(cf["x"]) * u, cam_off_y + float(cf["z"]) * uz)
		_draw_oval(p, float(cf["r"]) * u, float(cf["r"]) * uz, Color("#4ADE80", 0.14))
		_draw_oval(p, float(cf["r"]) * u, float(cf["r"]) * uz, Color("#4ADE80", 0.55), false, 2.8)
	if game.shrine != null:
		var sh: Dictionary = game.shrine
		var sp := Vector2(cam_off_x + float(sh["x"]) * u, cam_off_y + float(sh["z"]) * uz)
		var scol := Color("#4ADE80") if sh["done"] else Color("#38BDF8")
		_draw_oval(sp, float(sh["r"]) * u, float(sh["r"]) * uz, Color(scol, 0.16))
		_draw_oval(sp, float(sh["r"]) * u, float(sh["r"]) * uz, Color(scol, 0.55), false, 3.0)
		if not sh["done"] and float(sh["progress"]) > 0.0:
			draw_set_transform(sp, 0.0, Vector2(1.0, WorldData.Z_SCALE))
			draw_arc(Vector2.ZERO, float(sh["r"]) * u, -PI * 0.5, -PI * 0.5 + TAU * float(sh["progress"]), 32, Color("#FDE047"), 8.0)
			draw_set_transform(Vector2.ZERO, 0.0, Vector2.ONE)

	# Shock rings
	for rg in game.rings:
		var ratio := clampf(1.0 - float(rg["life"]) / float(rg["max_life"]), 0.0, 1.0)
		var rx: float = float(rg["max_r"]) * u * (0.25 + ratio * 0.75)
		_draw_oval(Vector2(cam_off_x + float(rg["x"]) * u, cam_off_y + float(rg["z"]) * uz), rx, rx * WorldData.Z_SCALE, Color(String(rg["color"]), (1.0 - ratio) * 0.85), false, (1.0 - ratio) * 8.0 + 2.0)

	# Wall floor shadows
	for w in WorldData.ROOM_WALLS:
		draw_rect(Rect2(cam_off_x + (float(w["x"]) - float(w["w"]) * 0.5) * u + 10.0, cam_off_y + (float(w["z"]) - float(w["d"]) * 0.5) * uz + 12.0, float(w["w"]) * u, float(w["d"]) * uz), Color(0, 0, 0, 0.32))

	# Unified Z-Sorted 2.5D Queue
	var q: Array = []
	for w in WorldData.ROOM_WALLS:
		q.append({"z": float(w["z"]) + float(w["d"]) * 0.5, "t": "wall", "d": w})
	for c in game.crates:
		q.append({"z": float(c["z"]) + 0.45, "t": "crate", "d": c})
	for cf in WorldData.CAMPFIRES:
		q.append({"z": float(cf["z"]), "t": "fire", "d": cf})
	if game.shrine != null:
		q.append({"z": float(game.shrine["z"]) + 0.35, "t": "shrine", "d": game.shrine})
	for g in game.gems:
		q.append({"z": float(g["z"]), "t": "gem", "d": g})
	for e in game.enemies:
		if not e["dead"]:
			q.append({"z": float(e["z"]), "t": "enemy", "d": e})
	q.append({"z": game.player_z, "t": "hero", "d": null})
	for p in game.projectiles:
		q.append({"z": float(p["z"]), "t": "proj", "d": p})

	q.sort_custom(_sort_z)

	for item in q:
		match item["t"]:
			"wall":
				var wd_w: Dictionary = item["d"]
				_draw_wall(wd_w, cam_off_x + (float(wd_w["x"]) - float(wd_w["w"]) * 0.5) * u, cam_off_y + (float(wd_w["z"]) - float(wd_w["d"]) * 0.5) * uz, u, uz)
			"crate":
				var c: Dictionary = item["d"]
				_draw_crate(c, cam_off_x + float(c["x"]) * u, cam_off_y + float(c["z"]) * uz, u, uz)
			"fire":
				var cf: Dictionary = item["d"]
				_draw_campfire(cam_off_x + float(cf["x"]) * u, cam_off_y + float(cf["z"]) * uz, u)
			"shrine":
				var shd: Dictionary = item["d"]
				_draw_shrine(shd, cam_off_x + float(shd["x"]) * u, cam_off_y + float(shd["z"]) * uz, u)
			"gem":
				var g: Dictionary = item["d"]
				_draw_gem(g, cam_off_x + float(g["x"]) * u, cam_off_y + float(g["z"]) * uz)
			"enemy":
				var e: Dictionary = item["d"]
				_draw_enemy(e, cam_off_x + float(e["x"]) * u, cam_off_y + float(e["z"]) * uz, u)
			"hero":
				_draw_hero(cam_off_x + game.player_x * u, cam_off_y + game.player_z * uz, u, uz)
			"proj":
				var pr: Dictionary = item["d"]
				_draw_projectile(pr, cam_off_x + float(pr["x"]) * u, cam_off_y + float(pr["z"]) * uz, u)

	# Lightning bolts
	for b in game.bolts:
		var alpha := clampf(float(b["life"]) / float(b["max_life"]), 0.0, 1.0)
		var p1 := Vector2(cam_off_x + float(b["x1"]) * u, cam_off_y + float(b["z1"]) * uz - u * 0.45)
		var p2 := Vector2(cam_off_x + float(b["x2"]) * u, cam_off_y + float(b["z2"]) * uz - u * 0.45)
		var mid := p1.lerp(p2, 0.5) + Vector2(sin(game.world_time * 80.0 + float(b["x1"])) * 14.0, cos(game.world_time * 80.0 + float(b["z1"])) * 14.0)
		draw_polyline(PackedVector2Array([p1, mid, p2]), Color(String(b["color"]), alpha), 4.5)
		draw_polyline(PackedVector2Array([p1, mid, p2]), Color(1, 1, 1, alpha), 1.8)

	# Particles
	for pt in game.particles:
		var alpha := clampf(float(pt["life"]) / float(pt["max_life"]), 0.0, 1.0)
		draw_circle(Vector2(cam_off_x + float(pt["x"]) * u, cam_off_y + float(pt["z"]) * uz - float(pt["y"]) * u * 0.7), 4.5 * alpha + 1.5, Color(String(pt["color"]), alpha))

	# Floating damage texts
	var font := ThemeDB.fallback_font
	if font != null:
		for ft in game.texts:
			var alpha := clampf(float(ft["life"]) / float(ft["max_life"]), 0.0, 1.0)
			var pos := Vector2(cam_off_x + float(ft["x"]) * u, cam_off_y + float(ft["z"]) * uz - float(ft["y"]) * u * 0.75)
			draw_string(font, pos + Vector2(2, 2), String(ft["text"]), HORIZONTAL_ALIGNMENT_LEFT, -1, int(ft["size"]), Color(0, 0, 0, alpha))
			draw_string(font, pos, String(ft["text"]), HORIZONTAL_ALIGNMENT_LEFT, -1, int(ft["size"]), Color(String(ft["color"]), alpha))

	if game.screen == "playing":
		_draw_minimap(vp)

func _draw_wall(w: Dictionary, left: float, top: float, u: float, uz: float) -> void:
	var ww: float = float(w["w"]) * u
	var wd: float = float(w["d"]) * uz
	var wall_h := 1.6 * u
	draw_rect(Rect2(left, top + wd - wall_h, ww, wall_h), Color("#232A52"))
	draw_rect(Rect2(left, top - wall_h, ww, wd), Color("#42508F"))
	draw_rect(Rect2(left, top - wall_h, ww, wd + wall_h), INK, false, 2.4)
	draw_rect(Rect2(left + 1.5, top - wall_h + 1.5, ww - 3.0, wd - 3.0), Color("#FFB830", 0.65), false, 2.0)

func _draw_crate(c: Dictionary, cx: float, cy: float, u: float, uz: float) -> void:
	var w := u * (1.18 if c["chest"] else 0.96)
	var d := uz * (1.05 if c["chest"] else 0.88)
	var h := u * (0.90 if c["chest"] else 0.82)
	var top_col := Color.WHITE if float(c["flash"]) > 0.0 else (Color("#FFC947") if c["chest"] else Color("#B87039"))
	var front_col := Color("#E2E8F0") if float(c["flash"]) > 0.0 else (Color("#D98A16") if c["chest"] else Color("#834820"))
	_draw_oval(Vector2(cx + 3.0, cy + 2.0), w * 0.55, d * 0.40, Color(0, 0, 0, 0.34))
	draw_rect(Rect2(cx - w * 0.5, cy - h, w, h), front_col)
	draw_rect(Rect2(cx - w * 0.5, cy - h - d * 0.7, w, d * 0.7), top_col)
	draw_rect(Rect2(cx - w * 0.5, cy - h - d * 0.7, w, h + d * 0.7), INK, false, 2.2)

func _draw_campfire(cx: float, cy: float, u: float) -> void:
	var pulse := 0.92 + sin(game.world_time * 8.0) * 0.08
	_draw_oval(Vector2(cx, cy), u * 0.72, u * 0.34, Color("#475569"))
	draw_line(Vector2(cx - u * 0.45, cy - u * 0.1), Vector2(cx + u * 0.45, cy + u * 0.1), Color("#78350F"), 7.0)
	draw_line(Vector2(cx + u * 0.45, cy - u * 0.1), Vector2(cx - u * 0.45, cy + u * 0.1), Color("#78350F"), 7.0)
	draw_colored_polygon(PackedVector2Array([
		Vector2(cx - u * 0.34, cy - u * 0.05),
		Vector2(cx, cy - u * 1.15 * pulse),
		Vector2(cx + u * 0.34, cy - u * 0.05)
	]), Color("#FF6B35"))
	draw_circle(Vector2(cx, cy - u * 0.35), u * 0.22 * pulse, Color("#FDE047"))

func _draw_shrine(sh: Dictionary, cx: float, cy: float, u: float) -> void:
	var bob := sin(game.world_time * 4.0) * u * 0.14
	var col := Color("#4ADE80") if sh["done"] else Color("#38BDF8")
	_draw_oval(Vector2(cx, cy), u * 0.72, u * 0.26, Color(0, 0, 0, 0.34))
	draw_rect(Rect2(cx - u * 0.52, cy - u * 0.9, u * 1.04, u * 0.9), Color("#334155"))
	draw_rect(Rect2(cx - u * 0.60, cy - u * 1.1, u * 1.20, u * 0.26), Color("#64748B"))
	var pts := PackedVector2Array([
		Vector2(cx, cy - u * 2.4 + bob),
		Vector2(cx + u * 0.40, cy - u * 1.8 + bob),
		Vector2(cx, cy - u * 1.2 + bob),
		Vector2(cx - u * 0.40, cy - u * 1.8 + bob),
	])
	draw_colored_polygon(pts, col)
	draw_polyline(PackedVector2Array([pts[0], pts[1], pts[2], pts[3], pts[0]]), Color.WHITE, 2.0)

func _draw_gem(g: Dictionary, px: float, py: float) -> void:
	var bob := sin(game.world_time * 5.0 + float(g["bob"])) * 4.0
	_draw_oval(Vector2(px, py + 2.0), 6.0, 2.5, Color(0, 0, 0, 0.26))
	var gy := py - 8.0 + bob
	if g["kind"] == "xp":
		draw_colored_polygon(PackedVector2Array([
			Vector2(px, gy - 8.0), Vector2(px + 6.0, gy), Vector2(px, gy + 8.0), Vector2(px - 6.0, gy)
		]), Color("#5EF28E"))
	else:
		draw_circle(Vector2(px, gy), 7.0, Color("#FFB830"))
		draw_circle(Vector2(px - 1.5, gy - 1.5), 3.0, Color("#FDE047"))

func _draw_enemy(e: Dictionary, sx_p: float, sy_p: float, u: float) -> void:
	var edef: Dictionary = e["def"]
	var r: float = float(edef["r"]) * u
	var bob := sin(float(e["walk"])) * u * 0.08
	var y := sy_p - r * 0.58 + bob
	var col := Color.WHITE if float(e["flash"]) > 0.0 else Color(String(edef["color"]))
	var dark := Color("#E2E8F0") if float(e["flash"]) > 0.0 else col.darkened(0.35)
	_draw_oval(Vector2(sx_p, sy_p), r * 0.92, r * 0.24, Color(0, 0, 0, 0.36))

	if e["boss"]:
		var pulse := 1.0 + sin(game.world_time * 4.0) * 0.04
		var br := r * pulse
		_draw_oval(Vector2(sx_p, y), br * 1.05, br * 0.92, col)
		_draw_oval(Vector2(sx_p, y), br * 1.05, br * 0.92, INK, false, 3.5)
		draw_circle(Vector2(sx_p, y + br * 0.08), br * 0.44, Color("#FF6B35", 0.55))
		var crown := PackedVector2Array([
			Vector2(sx_p - br * 0.55, y - br * 0.72), Vector2(sx_p - br * 0.65, y - br * 1.38),
			Vector2(sx_p - br * 0.22, y - br * 1.0), Vector2(sx_p, y - br * 1.50),
			Vector2(sx_p + br * 0.22, y - br * 1.0), Vector2(sx_p + br * 0.65, y - br * 1.38),
			Vector2(sx_p + br * 0.55, y - br * 0.72),
		])
		draw_colored_polygon(crown, Color("#FFD43B"))
		draw_polyline(crown, INK, 2.8)
	else:
		var shape: String = edef["shape"]
		match shape:
			"brute", "golem", "box":
				draw_rect(Rect2(sx_p - r * 0.92, y - r * 0.92, r * 1.84, r * 1.80), col)
				draw_rect(Rect2(sx_p - r * 0.92, y + r * 0.22, r * 1.84, r * 0.64), dark)
				draw_rect(Rect2(sx_p - r * 0.92, y - r * 0.92, r * 1.84, r * 1.80), INK, false, 2.6)
			"flyer":
				var wing := sin(game.world_time * 18.0 + float(e["id"])) * r * 0.45
				draw_colored_polygon(PackedVector2Array([Vector2(sx_p, y), Vector2(sx_p - r * 1.5, y - r * 0.5 + wing), Vector2(sx_p - r * 0.8, y + r * 0.35)]), dark)
				draw_colored_polygon(PackedVector2Array([Vector2(sx_p, y), Vector2(sx_p + r * 1.5, y - r * 0.5 + wing), Vector2(sx_p + r * 0.8, y + r * 0.35)]), dark)
				draw_circle(Vector2(sx_p, y), r * 0.78, col)
				draw_arc(Vector2(sx_p, y), r * 0.78, 0.0, TAU, 24, INK, 2.2)
			"dasher", "wyrm":
				var pts := PackedVector2Array([Vector2(sx_p, y - r * 1.02), Vector2(sx_p + r * 0.95, y + r * 0.28), Vector2(sx_p, y + r * 0.88), Vector2(sx_p - r * 0.95, y + r * 0.28)])
				draw_colored_polygon(pts, col)
				draw_polyline(PackedVector2Array([pts[0], pts[1], pts[2], pts[3], pts[0]]), INK, 2.2)
			_:
				_draw_oval(Vector2(sx_p, y), r, r * 0.88, col)
				_draw_oval(Vector2(sx_p, y), r, r * 0.88, INK, false, 2.4)

	var eye_col := Color("#FDE047") if edef.get("ranged", false) else Color("#0A0D1C")
	var er := maxf(2.4, r * 0.15)
	draw_circle(Vector2(sx_p - r * 0.30, y - r * 0.14), er, eye_col)
	draw_circle(Vector2(sx_p + r * 0.30, y - r * 0.14), er, eye_col)

func _draw_hero(cx: float, cy: float, u: float, uz: float) -> void:
	var h: Dictionary = game.hero
	if h.is_empty():
		return
	var jump_off: float = game.jump_y * u * 0.72
	var bob := sin(game.walk_phase * 2.0) * u * 0.07 if game.jump_y <= 0.01 else 0.0
	var dy := cy - u * 0.40 - jump_off + bob

	var sh_scale := clampf(1.0 - game.jump_y * 0.16, 0.45, 1.0)
	_draw_oval(Vector2(cx, cy + u * 0.12), u * 0.80 * sh_scale, u * 0.22 * sh_scale, Color(0, 0, 0, 0.42 * sh_scale))

	var body_col := Color(String(h["body"]))
	var shade_col := Color(String(h["shade"]))
	var accent_col := Color(String(h["accent"]))
	var flash := game.hurt_timer > 0.0 and game.dash_timer <= 0.0 and (int(game.world_time * 18.0) % 2 == 0)
	if flash:
		body_col = Color.WHITE
		shade_col = Color("#E2E8F0")

	var leg := sin(game.walk_phase) * u * 0.22
	_draw_oval(Vector2(cx - u * 0.24 + leg, dy + u * 0.44), u * 0.18, u * 0.12, shade_col.darkened(0.25))
	_draw_oval(Vector2(cx + u * 0.24 - leg, dy + u * 0.44), u * 0.18, u * 0.12, shade_col.darkened(0.25))

	# Weapon orbit & tethers
	var w_count := maxi(1, game.weapons.size())
	for i in range(game.weapons.size()):
		var w: Dictionary = game.weapons[i]
		var oa := (float(i) / w_count) * TAU + game.world_time * 0.55
		var wx := cx + cos(oa) * u * 1.48
		var wy := dy + sin(oa) * uz * 1.48 - u * 0.14
		var wcol := Color(String(WorldData.WEAPONS[w["type"]]["color"]))
		draw_line(Vector2(cx, dy), Vector2(wx, wy), Color(wcol, 0.30), 2.2)
		draw_circle(Vector2(wx, wy), u * 0.26, wcol)
		draw_arc(Vector2(wx, wy), u * 0.26, 0.0, TAU, 16, INK, 2.0)

	# Hero body
	match h["id"]:
		"spud":
			_draw_oval(Vector2(cx, dy - u * 0.14), u * 0.64, u * 0.58, body_col)
			_draw_oval(Vector2(cx, dy - u * 0.14), u * 0.64, u * 0.58, INK, false, 2.8)
			draw_rect(Rect2(cx - u * 0.60, dy - u * 0.42, u * 1.20, u * 0.22), accent_col)
			draw_colored_polygon(PackedVector2Array([Vector2(cx, dy - u * 0.72), Vector2(cx + u * 0.32, dy - u * 1.22), Vector2(cx - u * 0.06, dy - u * 1.08)]), Color("#4ADE80"))
		"calcium":
			draw_rect(Rect2(cx - u * 0.34, dy - u * 0.02, u * 0.68, u * 0.34), shade_col)
			draw_circle(Vector2(cx, dy - u * 0.22), u * 0.58, body_col)
			draw_arc(Vector2(cx, dy - u * 0.22), u * 0.58, 0.0, TAU, 24, INK, 2.8)
			draw_rect(Rect2(cx - u * 0.58, dy - u * 0.50, u * 1.16, u * 0.20), accent_col)
		"megachad":
			draw_rect(Rect2(cx - u * 0.66, dy - u * 0.80, u * 1.32, u * 1.22), body_col)
			draw_rect(Rect2(cx - u * 0.52, dy + u * 0.06, u * 1.04, u * 0.34), shade_col)
			draw_rect(Rect2(cx - u * 0.66, dy - u * 0.80, u * 1.32, u * 1.22), INK, false, 3.0)
			draw_rect(Rect2(cx - u * 0.62, dy - u * 0.56, u * 1.24, u * 0.20), accent_col)
		"fox":
			draw_colored_polygon(PackedVector2Array([Vector2(cx - u * 0.52, dy - u * 0.40), Vector2(cx - u * 0.38, dy - u * 1.10), Vector2(cx - u * 0.06, dy - u * 0.64)]), body_col)
			draw_colored_polygon(PackedVector2Array([Vector2(cx + u * 0.52, dy - u * 0.40), Vector2(cx + u * 0.38, dy - u * 1.10), Vector2(cx + u * 0.06, dy - u * 0.64)]), body_col)
			_draw_oval(Vector2(cx, dy - u * 0.16), u * 0.62, u * 0.54, body_col)
			_draw_oval(Vector2(cx, dy - u * 0.16), u * 0.62, u * 0.54, INK, false, 2.8)
			_draw_oval(Vector2(cx, dy + u * 0.10), u * 0.34, u * 0.18, accent_col)
		"amog":
			draw_colored_polygon(PackedVector2Array([Vector2(cx - u * 0.76, dy - u * 0.80), Vector2(cx, dy - u * 0.40), Vector2(cx + u * 0.76, dy - u * 0.80), Vector2(cx + u * 0.66, dy + u * 0.42), Vector2(cx - u * 0.66, dy + u * 0.42)]), shade_col)
			draw_rect(Rect2(cx - u * 0.54, dy - u * 0.68, u * 1.08, u * 1.04), body_col)
			draw_rect(Rect2(cx - u * 0.54, dy - u * 0.68, u * 1.08, u * 1.04), INK, false, 2.8)
			draw_rect(Rect2(cx - u * 0.36, dy - u * 0.36, u * 0.72, u * 0.24), Color("#170F29"))

	var eye_c := Color("#FF4D6D") if h["id"] == "amog" else Color("#0A0D1C")
	var shift: float = sin(game.player_facing) * u * 0.12
	draw_circle(Vector2(cx - u * 0.18 + shift, dy - u * 0.20), u * 0.10, eye_c)
	draw_circle(Vector2(cx + u * 0.18 + shift, dy - u * 0.20), u * 0.10, eye_c)

	if game.shield > 0:
		var pulse := 1.0 + sin(game.world_time * 5.0) * 0.06
		draw_circle(Vector2(cx, dy - u * 0.15), u * 1.0 * pulse, Color(SHIELD_CYAN, 0.20))
		draw_arc(Vector2(cx, dy - u * 0.15), u * 1.0 * pulse, 0.0, TAU, 32, Color(SHIELD_CYAN, 0.88), 2.8)

func _draw_projectile(p: Dictionary, px: float, py: float, u: float) -> void:
	_draw_oval(Vector2(px, py + 2.0), 5.0, 2.0, Color(0, 0, 0, 0.22))
	var gy := py - u * 0.42
	var c := Color(String(p["color"]))
	if p["boomerang"]:
		draw_circle(Vector2(px, gy), 9.0, c)
		draw_arc(Vector2(px, gy), 9.0, 0.0, TAU, 16, INK, 2.0)
	elif p["fireball"]:
		draw_circle(Vector2(px, gy), 13.0, Color(c, 0.42))
		draw_circle(Vector2(px, gy), 8.5, c)
		draw_circle(Vector2(px, gy), 4.0, Color("#FDE047"))
	else:
		draw_circle(Vector2(px, gy), 6.5, Color("#FF4D6D") if p["enemy"] else c)
		draw_circle(Vector2(px, gy), 2.6, Color.WHITE)

func _draw_minimap(vp: Vector2) -> void:
	var map_sz := 116.0
	var mx := vp.x - map_sz - 18.0
	var my := 76.0
	var s := map_sz / (WorldData.ARENA_HALF * 2.0)
	draw_rect(Rect2(mx - 3, my - 3, map_sz + 6, map_sz + 6), Color("#0C0F21", 0.80))
	for b in WorldData.BIOME_PADS:
		draw_rect(Rect2(mx + (float(b["x"]) - float(b["w"]) * 0.5 + WorldData.ARENA_HALF) * s, my + (float(b["z"]) - float(b["d"]) * 0.5 + WorldData.ARENA_HALF) * s, float(b["w"]) * s, float(b["d"]) * s), Color(String(b["floor"]), 0.9))
	for w in WorldData.ROOM_WALLS:
		draw_rect(Rect2(mx + (float(w["x"]) - float(w["w"]) * 0.5 + WorldData.ARENA_HALF) * s, my + (float(w["z"]) - float(w["d"]) * 0.5 + WorldData.ARENA_HALF) * s, maxf(1.5, float(w["w"]) * s), maxf(1.5, float(w["d"]) * s)), Color("#64748B"))
	if game.shrine != null and not game.shrine["done"]:
		draw_circle(Vector2(mx + (float(game.shrine["x"]) + WorldData.ARENA_HALF) * s, my + (float(game.shrine["z"]) + WorldData.ARENA_HALF) * s), 3.5, Color("#FDE047"))
	draw_circle(Vector2(mx + (game.player_x + WorldData.ARENA_HALF) * s, my + (game.player_z + WorldData.ARENA_HALF) * s), 4.0, Color("#2CE8F5"))
	draw_rect(Rect2(mx - 3, my - 3, map_sz + 6, map_sz + 6), Color("#2CE8F5", 0.60), false, 2.0)
