extends Control
## The visible state host. Python owns phase and windows; this script only
## chooses which layer is visible and forwards intents.

@onready var boot = $BootLayer
@onready var login = $LoginLayer
@onready var desktop = $DesktopLayer
@onready var client = $SessionClient


func _ready() -> void:
	client.state_received.connect(_on_state)
	client.terminal_frame.connect(_on_frame)
	client.connection_error.connect(_on_error)
	boot.finished.connect(_on_boot_finished)
	login.continue_pressed.connect(_on_login)
	desktop.terminal_requested.connect(_on_terminal)
	desktop.close_requested.connect(_on_close)
	desktop.input_received.connect(_on_input)
	desktop.move_received.connect(_on_move)
	desktop.logout_requested.connect(_on_logout)
	_show("booting")
	client.connect_to_session()


func _show(phase: String) -> void:
	boot.visible = phase == "booting"
	login.visible = phase == "login"
	desktop.visible = phase == "desktop"


func _on_state(state: Dictionary) -> void:
	var phase := str(state.get("phase", "booting"))
	_show(phase)
	if phase == "desktop":
		desktop.apply_state(state)
	elif phase == "login":
		login.visible = true
	elif phase == "exiting":
		get_tree().quit()


func _on_frame(frame: Dictionary) -> void:
	desktop.apply_frame(frame)


func _on_error(message: String) -> void:
	login.show_error(message)
	login.visible = true
	desktop.visible = false
	boot.visible = false


func _on_boot_finished() -> void:
	client.send_intent("boot_complete")


func _on_login() -> void:
	client.send_intent("login", {"profile": "default"})


func _on_terminal() -> void:
	client.send_intent("launch", {"app": "terminal"})


func _on_close(window: String) -> void:
	client.send_intent("close", {"window": window})


func _on_input(window: String, data: PackedByteArray) -> void:
	client.send_input(window, data)


func _on_move(window: String, x: int, y: int) -> void:
	client.send_intent("move", {"window": window, "x": x, "y": y})


func _on_logout() -> void:
	client.send_intent("logout")
