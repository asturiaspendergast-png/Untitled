extends Control
## The desktop is a view of the Python window list. It creates one terminal
## window per state entry and removes windows the server has closed.

signal terminal_requested
signal close_requested(window: String)
signal input_received(window: String, data: PackedByteArray)
signal move_received(window: String, x: int, y: int)
signal logout_requested

@onready var dock = $Dock
@onready var layer = $WindowLayer

var _windows: Dictionary = {}


func _ready() -> void:
	dock.terminal_pressed.connect(func() -> void: terminal_requested.emit())
	var logout := Button.new()
	logout.text = "Log out"
	logout.position = Vector2(1160, 18)
	logout.size = Vector2(92, 30)
	logout.add_theme_color_override("font_color", Color(0.76, 0.72, 0.82))
	logout.add_theme_stylebox_override("normal", _button_style(Color(0.08, 0.07, 0.10)))
	logout.add_theme_stylebox_override("hover", _button_style(Color(0.16, 0.14, 0.20)))
	logout.pressed.connect(func() -> void: logout_requested.emit())
	add_child(logout)


func apply_state(state: Dictionary) -> void:
	var live: Dictionary = {}
	for entry in state.get("windows", []):
		if typeof(entry) != TYPE_DICTIONARY:
			continue
		if str(entry.get("app", "")) != "terminal":
			continue
		var window_id := str(entry.get("id", ""))
		if window_id.is_empty():
			continue
		live[window_id] = true
		var node = _windows.get(window_id)
		if node == null:
			node = load("res://os/scenes/terminal_window.tscn").instantiate()
			node.window_id = window_id
			node.position = Vector2(
				float(entry.get("x", 244)),
				float(entry.get("y", 92))
			)
			node.size = Vector2(
				float(entry.get("w", 960)),
				float(entry.get("h", 600))
			)
			node.closed.connect(_on_closed)
			node.input_sent.connect(_on_input)
			node.moved.connect(_on_moved)
			layer.add_child(node)
			_windows[window_id] = node
		else:
			node.position = Vector2(
				float(entry.get("x", 244)),
				float(entry.get("y", 92))
			)
			node.size = Vector2(
				float(entry.get("w", 960)),
				float(entry.get("h", 600))
			)
		node.set_window_title("StitchRIP")
	var stale: Array[String] = []
	for window_id in _windows.keys():
		if not live.has(window_id):
			stale.append(str(window_id))
	for window_id in stale:
		var node = _windows[window_id]
		node.queue_free()
		_windows.erase(window_id)
	dock.set_running(not _windows.is_empty())


func apply_frame(frame: Dictionary) -> void:
	var window_id := str(frame.get("window", ""))
	var node = _windows.get(window_id)
	if node != null:
		node.apply_frame(frame)


func _on_closed(window: String) -> void:
	close_requested.emit(window)


func _on_input(window: String, data: PackedByteArray) -> void:
	input_received.emit(window, data)


func _on_moved(window: String, x: int, y: int) -> void:
	move_received.emit(window, x, y)


func _button_style(colour: Color) -> StyleBoxFlat:
	var style := StyleBoxFlat.new()
	style.bg_color = colour
	style.set_corner_radius_all(2)
	return style
