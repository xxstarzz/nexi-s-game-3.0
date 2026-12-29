extends RefCounted

const ARENA_HALF: float = 50.0
const UNIT: float = 24.0
const Z_SCALE: float = 0.72
const MAX_WEAPONS: int = 5

const DIFFICULTIES := [
	{"id": "chill", "label": "Chill", "hp": 0.72, "spd": 0.88, "spawn": 0.80, "silver": 0.80},
	{"id": "normal", "label": "Normal", "hp": 1.0, "spd": 1.0, "spawn": 1.0, "silver": 1.0},
	{"id": "chaos", "label": "Chaos (+50%)", "hp": 1.38, "spd": 1.15, "spawn": 1.25, "silver": 1.50},
]

const HEROES := [
	{
		"id": "spud", "name": "Spud", "title": "Bonk Bat",
		"perk": "+10% Max HP • +15% XP",
		"ability_name": "BONK SLAM", "ability_desc": "Shockwave + 5 chain bolts",
		"ability_cd": 3.8, "ability_color": "#FFB830",
		"body": "#F5B064", "shade": "#C27932", "accent": "#EB3D47", "weapon": "bat",
		"max_hp": 110.0, "speed": 7.4, "dmg": 1.0, "crit": 0.08, "crit_dmg": 1.8,
		"aoe": 1.0, "regen": 0.0, "lifesteal": 0.0, "xp": 1.15, "shield": 0, "luck": 0.0,
	},
	{
		"id": "calcium", "name": "Calcium", "title": "Slingshot",
		"perk": "+22% Speed • +15% Crit",
		"ability_name": "BONE NOVA", "ability_desc": "12-bone ring + speed surge",
		"ability_cd": 3.1, "ability_color": "#E2E8F0",
		"body": "#E2E8F0", "shade": "#94A3B8", "accent": "#EF4444", "weapon": "slingshot",
		"max_hp": 85.0, "speed": 9.0, "dmg": 1.0, "crit": 0.20, "crit_dmg": 1.8,
		"aoe": 1.0, "regen": 0.0, "lifesteal": 0.0, "xp": 1.0, "shield": 0, "luck": 0.0,
	},
	{
		"id": "megachad", "name": "Megachad", "title": "Aura Ring",
		"perk": "1 Shield • +20% Size • +2 Regen",
		"ability_name": "AEGIS ROAR", "ability_desc": "+1 Shield, heal & knockback",
		"ability_cd": 5.4, "ability_color": "#38BDF8",
		"body": "#94A3B8", "shade": "#475569", "accent": "#38BDF8", "weapon": "aura",
		"max_hp": 120.0, "speed": 6.7, "dmg": 1.0, "crit": 0.08, "crit_dmg": 1.8,
		"aoe": 1.2, "regen": 2.0, "lifesteal": 0.0, "xp": 1.0, "shield": 1, "luck": 0.0,
	},
	{
		"id": "fox", "name": "Fox", "title": "Boomerang",
		"perk": "+25% Luck • +15% Crit DMG",
		"ability_name": "FLURRY", "ability_desc": "4 giant returning blades",
		"ability_cd": 3.4, "ability_color": "#FB923C",
		"body": "#FB923C", "shade": "#C2410C", "accent": "#FEF3C7", "weapon": "boomerang",
		"max_hp": 95.0, "speed": 8.2, "dmg": 1.0, "crit": 0.08, "crit_dmg": 1.95,
		"aoe": 1.0, "regen": 0.0, "lifesteal": 0.0, "xp": 1.0, "shield": 0, "luck": 0.25,
	},
	{
		"id": "amog", "name": "Amog", "title": "Blaster",
		"perk": "+8% Lifesteal • +10% DMG",
		"ability_name": "BLOOD DRAIN", "ability_desc": "Siphon HP from nearby foes",
		"ability_cd": 4.4, "ability_color": "#FF4D6D",
		"body": "#C084FC", "shade": "#581C87", "accent": "#BE123C", "weapon": "shotgun",
		"max_hp": 100.0, "speed": 7.2, "dmg": 1.10, "crit": 0.08, "crit_dmg": 1.8,
		"aoe": 1.0, "regen": 0.0, "lifesteal": 0.08, "xp": 1.0, "shield": 0, "luck": 0.0,
	},
]

const WEAPONS := {
	"bat": {"name": "Bonk Bat", "dmg": 24.0, "cd": 0.78, "range": 3.9, "speed": 0.0, "kb": 14.0, "price": 18, "color": "#D97706", "desc": "Heavy knockback arc"},
	"slingshot": {"name": "Slingshot", "dmg": 12.0, "cd": 0.42, "range": 12.0, "speed": 18.5, "kb": 4.5, "price": 16, "color": "#FDE047", "desc": "Fast long-range bolts"},
	"aura": {"name": "Aura Ring", "dmg": 14.0, "cd": 0.52, "range": 4.1, "speed": 0.0, "kb": 6.5, "price": 22, "color": "#38BDF8", "desc": "Shockwaves all around"},
	"boomerang": {"name": "Boomerang", "dmg": 18.0, "cd": 0.90, "range": 11.0, "speed": 15.0, "kb": 5.5, "price": 24, "color": "#34D399", "desc": "Piercing return blade"},
	"shotgun": {"name": "Blaster", "dmg": 10.0, "cd": 1.05, "range": 9.5, "speed": 16.5, "kb": 9.0, "price": 26, "color": "#FB923C", "desc": "5-pellet burst"},
	"lightning": {"name": "Zap Rod", "dmg": 22.0, "cd": 1.12, "range": 10.5, "speed": 0.0, "kb": 3.0, "price": 28, "color": "#7DD3FC", "desc": "3-target chain zap"},
	"firewand": {"name": "Fire Wand", "dmg": 28.0, "cd": 1.25, "range": 11.5, "speed": 12.5, "kb": 9.0, "price": 30, "color": "#FF5722", "desc": "Explosive fireballs"},
	"saw": {"name": "Saw Blade", "dmg": 16.0, "cd": 0.34, "range": 2.5, "speed": 0.0, "kb": 5.5, "price": 27, "color": "#E2E8F0", "desc": "Rapid close shredder"},
}

const ROOM_WALLS := [
	{"x": -14.0, "z": -16.0, "w": 18.0, "d": 1.6},
	{"x": 14.0, "z": -16.0, "w": 18.0, "d": 1.6},
	{"x": -14.0, "z": 16.0, "w": 18.0, "d": 1.6},
	{"x": 14.0, "z": 16.0, "w": 18.0, "d": 1.6},
	{"x": -16.0, "z": -11.0, "w": 1.6, "d": 11.0},
	{"x": -16.0, "z": 11.0, "w": 1.6, "d": 11.0},
	{"x": 16.0, "z": -11.0, "w": 1.6, "d": 11.0},
	{"x": 16.0, "z": 11.0, "w": 1.6, "d": 11.0},
	{"x": -18.0, "z": -33.0, "w": 1.6, "d": 16.0},
	{"x": 18.0, "z": -33.0, "w": 1.6, "d": 16.0},
	{"x": -18.0, "z": 33.0, "w": 1.6, "d": 16.0},
	{"x": 18.0, "z": 33.0, "w": 1.6, "d": 16.0},
	{"x": -34.0, "z": -18.0, "w": 16.0, "d": 1.6},
	{"x": -34.0, "z": 18.0, "w": 16.0, "d": 1.6},
	{"x": 34.0, "z": -18.0, "w": 16.0, "d": 1.6},
	{"x": 34.0, "z": 18.0, "w": 16.0, "d": 1.6},
]

const BIOME_PADS := [
	{"name": "Lava Foundry", "x": -34.0, "z": -34.0, "w": 28.0, "d": 28.0, "floor": "#4B1D1D", "border": "#FF6B35"},
	{"name": "Frost Garden", "x": 34.0, "z": -34.0, "w": 28.0, "d": 28.0, "floor": "#163349", "border": "#38BDF8"},
	{"name": "Neon Arcade", "x": -34.0, "z": 34.0, "w": 28.0, "d": 28.0, "floor": "#2E1A47", "border": "#C084FC"},
	{"name": "Mossy Ruins", "x": 34.0, "z": 34.0, "w": 28.0, "d": 28.0, "floor": "#16382B", "border": "#2ED573"},
	{"name": "Crystal Cavern", "x": -34.0, "z": 0.0, "w": 28.0, "d": 32.0, "floor": "#241C42", "border": "#EB59D9"},
	{"name": "Desert Oasis", "x": 34.0, "z": 0.0, "w": 28.0, "d": 32.0, "floor": "#5C4526", "border": "#FAC740"},
	{"name": "North Citadel", "x": 0.0, "z": -34.0, "w": 32.0, "d": 28.0, "floor": "#2E364D", "border": "#FAD152"},
	{"name": "Campfire Vault", "x": 0.0, "z": 34.0, "w": 32.0, "d": 28.0, "floor": "#332921", "border": "#F59438"},
]

const ROOM_CENTERS := [
	Vector2(-34.0, -34.0), Vector2(34.0, -34.0),
	Vector2(-34.0, 34.0), Vector2(34.0, 34.0),
	Vector2(-34.0, 0.0), Vector2(34.0, 0.0),
	Vector2(0.0, -34.0), Vector2(0.0, 34.0),
]

const JUMP_PADS := [
	Vector2(0.0, -16.0), Vector2(0.0, 16.0),
	Vector2(-16.0, 0.0), Vector2(16.0, 0.0),
	Vector2(-18.0, -34.0), Vector2(18.0, -34.0),
	Vector2(-18.0, 34.0), Vector2(18.0, 34.0),
]

const CAMPFIRES := [
	{"x": 0.0, "z": 34.0, "r": 3.5},
	{"x": 34.0, "z": 0.0, "r": 3.5},
]

const TELEPORTERS := [
	{"fx": -42.0, "fz": 0.0, "tx": 42.0, "tz": 0.0, "color": "#F259E6"},
	{"fx": 42.0, "fz": 0.0, "tx": -42.0, "tz": 0.0, "color": "#40EBE0"},
]

const MONSTERS := [
	{"id": "blob", "name": "Blob", "min_wave": 1, "r": 0.70, "color": "#84CC16", "hp": 22.0, "spd": 3.2, "dmg": 8.0, "xp": 14, "gold": 4, "shape": "blob"},
	{"id": "dasher", "name": "Dasher", "min_wave": 1, "r": 0.60, "color": "#F97316", "hp": 16.0, "spd": 5.4, "dmg": 10.0, "xp": 15, "gold": 4, "shape": "dasher"},
	{"id": "spitter", "name": "Spitter", "min_wave": 2, "r": 0.65, "color": "#A855F7", "hp": 24.0, "spd": 2.8, "dmg": 9.0, "xp": 18, "gold": 5, "shape": "spitter", "ranged": true},
	{"id": "brute", "name": "Brute", "min_wave": 2, "r": 0.95, "color": "#EF4444", "hp": 68.0, "spd": 2.4, "dmg": 15.0, "xp": 30, "gold": 8, "shape": "brute", "armored": true},
	{"id": "phantom", "name": "Phantom", "min_wave": 3, "r": 0.80, "color": "#38BDF8", "hp": 42.0, "spd": 4.0, "dmg": 12.0, "xp": 26, "gold": 7, "shape": "phantom"},
	{"id": "bomber", "name": "Bomber", "min_wave": 2, "r": 0.70, "color": "#64748B", "hp": 26.0, "spd": 3.6, "dmg": 18.0, "xp": 22, "gold": 6, "shape": "bomber", "explodes": true},
	{"id": "frost_imp", "name": "Frost Imp", "min_wave": 1, "r": 0.54, "color": "#7DD3FC", "hp": 18.0, "spd": 4.1, "dmg": 7.0, "xp": 12, "gold": 3, "shape": "flyer"},
	{"id": "ember_mite", "name": "Ember Mite", "min_wave": 1, "r": 0.44, "color": "#FB923C", "hp": 12.0, "spd": 4.6, "dmg": 6.0, "xp": 9, "gold": 2, "shape": "bug"},
	{"id": "moss_crab", "name": "Moss Crab", "min_wave": 1, "r": 0.68, "color": "#4ADE80", "hp": 34.0, "spd": 2.5, "dmg": 9.0, "xp": 14, "gold": 4, "shape": "shell", "armored": true},
	{"id": "spark_bug", "name": "Spark Bug", "min_wave": 1, "r": 0.46, "color": "#FACC15", "hp": 14.0, "spd": 4.4, "dmg": 7.0, "xp": 10, "gold": 3, "shape": "bug"},
	{"id": "toxic_shroom", "name": "Toxic Shroom", "min_wave": 1, "r": 0.62, "color": "#A3E635", "hp": 26.0, "spd": 2.2, "dmg": 8.0, "xp": 13, "gold": 4, "shape": "box"},
	{"id": "stone_golem", "name": "Stone Golem", "min_wave": 2, "r": 0.90, "color": "#94A3B8", "hp": 75.0, "spd": 2.0, "dmg": 16.0, "xp": 34, "gold": 9, "shape": "golem", "armored": true},
	{"id": "shadow_bat", "name": "Shadow Bat", "min_wave": 2, "r": 0.48, "color": "#6366F1", "hp": 18.0, "spd": 5.2, "dmg": 8.0, "xp": 14, "gold": 4, "shape": "flyer"},
	{"id": "crystal_spider", "name": "Crystal Spider", "min_wave": 2, "r": 0.62, "color": "#22D3EE", "hp": 36.0, "spd": 3.4, "dmg": 10.0, "xp": 18, "gold": 5, "shape": "bug", "armored": true},
	{"id": "lava_slime", "name": "Lava Slime", "min_wave": 2, "r": 0.78, "color": "#F43F5E", "hp": 46.0, "spd": 2.6, "dmg": 12.0, "xp": 20, "gold": 6, "shape": "box"},
	{"id": "neon_wisp", "name": "Neon Wisp", "min_wave": 2, "r": 0.42, "color": "#E879F9", "hp": 16.0, "spd": 5.0, "dmg": 8.0, "xp": 13, "gold": 4, "shape": "wisp"},
	{"id": "rattle_box", "name": "Rattle Box", "min_wave": 2, "r": 0.60, "color": "#D97706", "hp": 44.0, "spd": 2.4, "dmg": 11.0, "xp": 22, "gold": 7, "shape": "box", "armored": true},
	{"id": "ice_knight", "name": "Ice Knight", "min_wave": 3, "r": 0.85, "color": "#BAE6FD", "hp": 66.0, "spd": 2.8, "dmg": 14.0, "xp": 30, "gold": 8, "shape": "knight", "armored": true},
	{"id": "bone_mage", "name": "Bone Mage", "min_wave": 3, "r": 0.72, "color": "#F1F5F9", "hp": 38.0, "spd": 2.6, "dmg": 12.0, "xp": 26, "gold": 7, "shape": "knight", "ranged": true},
	{"id": "magma_hound", "name": "Magma Hound", "min_wave": 3, "r": 0.60, "color": "#FB7185", "hp": 40.0, "spd": 4.8, "dmg": 13.0, "xp": 24, "gold": 6, "shape": "wyrm"},
	{"id": "thunder_drone", "name": "Thunder Drone", "min_wave": 3, "r": 0.52, "color": "#7DD3FC", "hp": 30.0, "spd": 4.2, "dmg": 10.0, "xp": 22, "gold": 6, "shape": "drone", "ranged": true},
	{"id": "ghost_wisp", "name": "Ghost Wisp", "min_wave": 3, "r": 0.48, "color": "#C4B5FD", "hp": 24.0, "spd": 4.6, "dmg": 9.0, "xp": 20, "gold": 6, "shape": "wisp"},
	{"id": "plasma_orb", "name": "Plasma Orb", "min_wave": 3, "r": 0.50, "color": "#F0ABFC", "hp": 28.0, "spd": 3.4, "dmg": 11.0, "xp": 24, "gold": 7, "shape": "wisp", "ranged": true},
	{"id": "frost_giant", "name": "Frost Giant", "min_wave": 4, "r": 1.0, "color": "#60A5FA", "hp": 110.0, "spd": 1.9, "dmg": 20.0, "xp": 44, "gold": 12, "shape": "golem", "armored": true},
	{"id": "sand_wyrm", "name": "Sand Wyrm", "min_wave": 4, "r": 0.78, "color": "#FBBF24", "hp": 72.0, "spd": 3.2, "dmg": 15.0, "xp": 34, "gold": 9, "shape": "wyrm"},
	{"id": "violet_imp", "name": "Violet Imp", "min_wave": 4, "r": 0.58, "color": "#A78BFA", "hp": 42.0, "spd": 4.6, "dmg": 12.0, "xp": 26, "gold": 8, "shape": "flyer"},
	{"id": "obsidian_brute", "name": "Obsidian Brute", "min_wave": 4, "r": 1.0, "color": "#475569", "hp": 120.0, "spd": 2.2, "dmg": 22.0, "xp": 48, "gold": 13, "shape": "golem", "armored": true},
	{"id": "blood_bat", "name": "Blood Bat", "min_wave": 4, "r": 0.50, "color": "#EF4444", "hp": 34.0, "spd": 5.4, "dmg": 12.0, "xp": 24, "gold": 7, "shape": "flyer"},
	{"id": "dire_wolf", "name": "Dire Wolf", "min_wave": 4, "r": 0.72, "color": "#CBD5E1", "hp": 58.0, "spd": 5.0, "dmg": 15.0, "xp": 32, "gold": 9, "shape": "wyrm"},
	{"id": "verdant_treant", "name": "Verdant Treant", "min_wave": 5, "r": 1.05, "color": "#22C55E", "hp": 140.0, "spd": 1.8, "dmg": 24.0, "xp": 55, "gold": 15, "shape": "golem", "armored": true},
	{"id": "storm_caller", "name": "Storm Caller", "min_wave": 5, "r": 0.78, "color": "#818CF8", "hp": 70.0, "spd": 2.6, "dmg": 16.0, "xp": 44, "gold": 12, "shape": "wisp", "ranged": true},
]

const META_UPGRADES := [
	{"id": "hp", "name": "Vitality", "cost": 15, "max": 5, "desc": "+8% Max HP per level"},
	{"id": "dmg", "name": "Brute Force", "cost": 20, "max": 5, "desc": "+6% Damage per level"},
	{"id": "spd", "name": "Quick Feet", "cost": 18, "max": 5, "desc": "+5% Move Speed per level"},
	{"id": "gold", "name": "Golden Touch", "cost": 15, "max": 5, "desc": "+10% Gold Gain per level"},
]

const TROPHIES := [
	{"id": "first", "name": "First Bonk", "desc": "Defeat your first enemy", "reward": 10},
	{"id": "crates", "name": "Crate Smasher", "desc": "Smash 10 crates or chests", "reward": 10},
	{"id": "shrine", "name": "Shrine Master", "desc": "Charge a room shrine", "reward": 10},
	{"id": "combo25", "name": "Combo King", "desc": "Reach a x25 bonk combo", "reward": 10},
	{"id": "wave5", "name": "Boss Slayer", "desc": "Defeat a Wave 5+ Boss", "reward": 10},
	{"id": "rich", "name": "Gold Hoarder", "desc": "Hold 120+ gold in a run", "reward": 10},
]

const LEVEL_UPGRADES := [
	{"id": "dmg", "title": "Bonk Power", "sub": "+14% Damage", "color": "#D6E0F5", "tier": "T1"},
	{"id": "atk", "title": "Turbo Arms", "sub": "+12% Attack Speed", "color": "#D6E0F5", "tier": "T1"},
	{"id": "hp", "title": "Chunky HP", "sub": "+20 Max HP & Heal", "color": "#D6E0F5", "tier": "T1"},
	{"id": "spd", "title": "Zoomies", "sub": "+10% Move Speed", "color": "#D6E0F5", "tier": "T1"},
	{"id": "crit", "title": "Lucky Bonk", "sub": "+8% Crit Chance", "color": "#5EF28E", "tier": "T2"},
	{"id": "kb", "title": "Mega Knock", "sub": "+22% Knockback", "color": "#D6E0F5", "tier": "T1"},
	{"id": "aoe", "title": "Big Hitbox", "sub": "+14% Size & Range", "color": "#5EF28E", "tier": "T2"},
	{"id": "regen", "title": "Cozy Regen", "sub": "+1.5 HP/sec", "color": "#5EF28E", "tier": "T2"},
	{"id": "life", "title": "Vampire Bite", "sub": "+4% Life Steal", "color": "#2CE8F5", "tier": "T3"},
	{"id": "mag", "title": "XP Magnet", "sub": "+40% Pickup Range", "color": "#D6E0F5", "tier": "T1"},
	{"id": "shield", "title": "Bubble Shield", "sub": "+1 Max Shield", "color": "#2CE8F5", "tier": "T3"},
	{"id": "luck", "title": "Four-Leaf", "sub": "+15% Luck", "color": "#5EF28E", "tier": "T2"},
]

const SHRINE_BOONS := [
	{"id": "s_might", "title": "Shrine of Might", "sub": "+22% DMG & +15% KB", "color": "#B96BFF", "tier": "T4"},
	{"id": "s_haste", "title": "Shrine of Haste", "sub": "+18% Atk Spd • -15% CD", "color": "#B96BFF", "tier": "T4"},
	{"id": "s_aegis", "title": "Shrine of Aegis", "sub": "+1 Max Shield & Full Heal", "color": "#B96BFF", "tier": "T4"},
	{"id": "s_greed", "title": "Shrine of Greed", "sub": "+35% Gold & XP Gain", "color": "#B96BFF", "tier": "T4"},
	{"id": "s_crit", "title": "Shrine of Crit", "sub": "+12% Crit • +30% Crit DMG", "color": "#B96BFF", "tier": "T4"},
]

const SHOP_ITEMS := [
	{"id": "protein", "name": "Bonk Shake", "desc": "+12% DMG • +10 Max HP", "price": 16, "color": "#D6E0F5", "tier": "T1"},
	{"id": "boots", "name": "Spring Boots", "desc": "+12% Speed • -12% CD", "price": 15, "color": "#5EF28E", "tier": "T2"},
	{"id": "armor", "name": "Spud Helmet", "desc": "+10% Armor • +15 Max HP", "price": 18, "color": "#D6E0F5", "tier": "T1"},
	{"id": "cheese", "name": "Moldy Cheese", "desc": "+6% Lifesteal • +12% Luck", "price": 20, "color": "#5EF28E", "tier": "T2"},
	{"id": "gloves", "name": "Boxing Gloves", "desc": "+30% KB • +8% Crit", "price": 17, "color": "#5EF28E", "tier": "T2"},
	{"id": "coil", "name": "Turbo Coil", "desc": "+16% Atk Spd • +12% Size", "price": 22, "color": "#2CE8F5", "tier": "T3"},
	{"id": "shield_orb", "name": "Aegis Orb", "desc": "+1 Max Shield Charge", "price": 25, "color": "#2CE8F5", "tier": "T3"},
	{"id": "crown", "name": "Greed Crown", "desc": "+25% Gold & XP Gain", "price": 19, "color": "#B96BFF", "tier": "T4"},
]

static func current_biome(x: float, z: float) -> String:
	for b in BIOME_PADS:
		if absf(x - b["x"]) < b["w"] * 0.5 and absf(z - b["z"]) < b["d"] * 0.5:
			return b["name"]
	if z < -10.0:
		return "North Hall"
	elif z > 10.0:
		return "Campfire Vault"
	return "Center Courtyard"

static func resolve_walls(x: float, z: float, r: float) -> Vector2:
	var nx := clampf(x, -ARENA_HALF + r, ARENA_HALF - r)
	var nz := clampf(z, -ARENA_HALF + r, ARENA_HALF - r)
	for w in ROOM_WALLS:
		var hw: float = w["w"] * 0.5
		var hd: float = w["d"] * 0.5
		var cx := clampf(nx, w["x"] - hw, w["x"] + hw)
		var cz := clampf(nz, w["z"] - hd, w["z"] + hd)
		var dx := nx - cx
		var dz := nz - cz
		var d_sq := dx * dx + dz * dz
		if d_sq < r * r:
			var d := sqrt(d_sq)
			if d > 0.0001:
				var push := r - d
				nx += (dx / d) * push
				nz += (dz / d) * push
			else:
				var px := hw + r - absf(nx - w["x"])
				var pz := hd + r - absf(nz - w["z"])
				if px < pz:
					nx += -px if nx < w["x"] else px
				else:
					nz += -pz if nz < w["z"] else pz
	return Vector2(nx, nz)

static func hits_wall(x: float, z: float, r: float) -> bool:
	if absf(x) > ARENA_HALF - r or absf(z) > ARENA_HALF - r:
		return true
	for w in ROOM_WALLS:
		var hw: float = w["w"] * 0.5
		var hd: float = w["d"] * 0.5
		var cx := clampf(x, w["x"] - hw, w["x"] + hw)
		var cz := clampf(z, w["z"] - hd, w["z"] + hd)
		var dx := x - cx
		var dz := z - cz
		if dx * dx + dz * dz < r * r:
			return true
	return false

static func pick_enemy_def(wave: int) -> Dictionary:
	var weighted: Array = []
	for e in MONSTERS:
		if e["min_wave"] <= wave:
			var weight := maxi(1, 5 - int((wave - e["min_wave"]) / 3.0))
			for _i in range(weight):
				weighted.append(e)
	return weighted[randi() % weighted.size()]
