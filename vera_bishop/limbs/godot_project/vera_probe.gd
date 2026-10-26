extends Node
## vera_probe.gd — demo-only observer, not part of the bridge.
##
## It exists so a run leaves a transcript: where she is, which bones moved,
## whether a face arrived, and what the subtitle says. It never commands her;
## it only reports what vera_bridge.gd delivered, so a headless session can be
## read afterwards without a debugger.

@export var bridge_path: NodePath
@export var avatar_path: NodePath
@export var interval: float = 0.5

# Untyped on purpose: it calls describe() and is_travelling(), which belong to
# the avatar script rather than to Node3D.
var _avatar: Variant
var _bridge: Variant
var _label: Label
var _elapsed := 0.0
var _start := Vector3.ZERO
var _last_pose := ""
var _last_subtitle := ""
var _frames_at_last_report := 0


func _ready() -> void:
	_avatar = get_node_or_null(avatar_path)
	_bridge = get_node_or_null(bridge_path)
	_label = get_tree().get_first_node_in_group("vera_subtitle") as Label
	if _avatar != null:
		_start = _avatar.position
	var bones := 0
	var fallback := true
	if _avatar != null and _avatar.has_method("describe"):
		var info: Dictionary = _avatar.describe()
		bones = int(info.get("bones", 0))
		fallback = bool(info.get("fallback", true))
	print("PROBE_READY avatar=%s bones=%d fallback=%s bridge=%s label=%s" % [
		_avatar != null, bones, fallback, _bridge != null, _label != null])


func _process(delta: float) -> void:
	_elapsed += delta
	if _elapsed < interval or _avatar == null:
		return
	_elapsed = 0.0
	var pose := ""
	var travelling := false
	var frames := 0
	if _bridge != null and _bridge.has_method("describe"):
		var info: Dictionary = _bridge.describe()
		pose = str(info.get("pose", ""))
		frames = int(info.get("frames", 0))
	if _avatar.has_method("is_travelling"):
		travelling = _avatar.is_travelling()
	var subtitle := ""
	if _label != null:
		subtitle = _label.text
	var moved := _avatar.position.distance_to(_start)
	print("PROBE pos=%.2f,%.2f moved=%.2f pose=%s travelling=%s frames=%d subtitle=%s" % [
		_avatar.position.x, _avatar.position.z, moved, pose, travelling, frames, subtitle])
	if pose != _last_pose:
		print("PROBE_POSE %s -> %s" % [_last_pose, pose])
		_last_pose = pose
	if subtitle != _last_subtitle:
		print("PROBE_SUBTITLE %s" % subtitle)
		_last_subtitle = subtitle
	if frames != _frames_at_last_report:
		_frames_at_last_report = frames
