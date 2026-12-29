extends Node

var sfx_enabled: bool = true
var music_enabled: bool = true
var is_playing_music: bool = false
var is_boss_wave: bool = false

var _player: AudioStreamPlayer
var _playback: AudioStreamGeneratorPlayback = null
var _sample_rate: float = 22050.0
var _active_tones: Array = []
var _music_timer: float = 0.0
var _beat_idx: int = 0
const ARP_NOTES := [261.63, 329.63, 392.0, 523.25, 392.0, 329.63, 293.66, 349.23]

func _ready() -> void:
	_player = AudioStreamPlayer.new()
	var gen := AudioStreamGenerator.new()
	gen.mix_rate = _sample_rate
	gen.buffer_length = 0.12
	_player.stream = gen
	_player.volume_db = -8.0
	add_child(_player)
	_player.play()
	_playback = _player.get_stream_playback() as AudioStreamGeneratorPlayback

func play_sfx(kind: String) -> void:
	if not sfx_enabled:
		return
	var tone := {"phase": 0.0, "t": 0.0, "dur": 0.14, "f0": 220.0, "f1": 90.0, "noise": 0.15, "vol": 0.32}
	match kind:
		"bonk":
			tone = {"phase": 0.0, "t": 0.0, "dur": 0.14, "f0": 230.0, "f1": 75.0, "noise": 0.25, "vol": 0.36}
		"megabonk":
			tone = {"phase": 0.0, "t": 0.0, "dur": 0.26, "f0": 180.0, "f1": 48.0, "noise": 0.35, "vol": 0.45}
		"shoot":
			tone = {"phase": 0.0, "t": 0.0, "dur": 0.08, "f0": 640.0, "f1": 240.0, "noise": 0.05, "vol": 0.22}
		"shotgun", "fire":
			tone = {"phase": 0.0, "t": 0.0, "dur": 0.16, "f0": 220.0, "f1": 80.0, "noise": 0.50, "vol": 0.34}
		"zap":
			tone = {"phase": 0.0, "t": 0.0, "dur": 0.12, "f0": 980.0, "f1": 330.0, "noise": 0.12, "vol": 0.26}
		"dash":
			tone = {"phase": 0.0, "t": 0.0, "dur": 0.13, "f0": 300.0, "f1": 720.0, "noise": 0.20, "vol": 0.28}
		"boing":
			tone = {"phase": 0.0, "t": 0.0, "dur": 0.22, "f0": 210.0, "f1": 680.0, "noise": 0.0, "vol": 0.32}
		"shrine", "level":
			tone = {"phase": 0.0, "t": 0.0, "dur": 0.34, "f0": 523.0, "f1": 1046.0, "noise": 0.0, "vol": 0.30}
		"pickup":
			tone = {"phase": 0.0, "t": 0.0, "dur": 0.07, "f0": 660.0, "f1": 990.0, "noise": 0.0, "vol": 0.22}
		"hurt":
			tone = {"phase": 0.0, "t": 0.0, "dur": 0.18, "f0": 165.0, "f1": 70.0, "noise": 0.32, "vol": 0.36}
		"buy":
			tone = {"phase": 0.0, "t": 0.0, "dur": 0.14, "f0": 740.0, "f1": 1108.0, "noise": 0.0, "vol": 0.28}
	if _active_tones.size() < 8:
		_active_tones.append(tone)

func _process(delta: float) -> void:
	if _playback == null:
		if _player != null and _player.playing:
			_playback = _player.get_stream_playback() as AudioStreamGeneratorPlayback
		if _playback == null:
			return
	if sfx_enabled and music_enabled and is_playing_music:
		_music_timer += delta
		if _music_timer >= 0.26:
			_music_timer = 0.0
			var freq: float = ARP_NOTES[_beat_idx % ARP_NOTES.size()] * (0.75 if is_boss_wave else 1.0)
			_beat_idx += 1
			if _active_tones.size() < 8:
				_active_tones.append({"phase": 0.0, "t": 0.0, "dur": 0.15, "f0": freq, "f1": freq, "noise": 0.0, "vol": 0.09})

	var frames := _playback.get_frames_available()
	if frames <= 0:
		return
	var dt := 1.0 / _sample_rate
	for _i in range(frames):
		var mix := 0.0
		var j := _active_tones.size() - 1
		while j >= 0:
			var tn: Dictionary = _active_tones[j]
			tn["t"] = float(tn["t"]) + dt
			var p: float = float(tn["t"]) / float(tn["dur"])
			if p >= 1.0:
				_active_tones.remove_at(j)
				j -= 1
				continue
			var f := lerpf(float(tn["f0"]), float(tn["f1"]), p)
			tn["phase"] = float(tn["phase"]) + TAU * f * dt
			var env := exp(-p * 5.0)
			var n := float(tn["noise"])
			var sig := sin(float(tn["phase"])) * (1.0 - n) + (randf() * 2.0 - 1.0) * n
			mix += sig * env * float(tn["vol"])
			j -= 1
		var clamped := clampf(mix, -0.9, 0.9)
		_playback.push_frame(Vector2(clamped, clamped))
