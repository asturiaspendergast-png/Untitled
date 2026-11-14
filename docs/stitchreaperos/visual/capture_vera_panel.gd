extends SceneTree
## Captures the opt-in Vera panel from the real session service.
## Run under X11 with STITCHREAPEROS_ENDPOINT pointing at a live server.
## This harness is not part of the automatic smoke suite.

const SHOT_SIZE := Vector2i(1280, 720)

var _out := ""
var _shell: Node
var _panel: Node
var _stage: Node
var _bridge: Node


func _initialize() -> void:
	_out = OS.get_environment("VISUAL_OUT")
	if _out.is_empty():
		_out = "/tmp/vera-visual"
	var made := DirAccess.make_dir_recursive_absolute(_out)
	assert(made == OK, "visual output directory must be writable: %s" % _out)

	var packed := load("res://os/scenes/session.tscn") as PackedScene
	assert(packed != null, "session scene must load")
	_shell = packed.instantiate()
	root.add_child(_shell)
	await process_frame
	await process_frame
	assert(root.size == SHOT_SIZE, "window must be 1280x720, got %s" % str(root.size))

	_stage = _shell.get_node("AvatarStage")
	var avatar := _stage.get_node("Viewport/Main/Avatar")
	var bounds := _mesh_bounds(avatar)
	assert(bounds.size.y > bounds.size.x * 1.5 and bounds.size.y > bounds.size.z * 2.0,
		"avatar must be the upright model, got bounds %s" % str(bounds.size))
	print("VISUAL_VERA_AVATAR bounds=%s" % str(bounds.size))

	var boot = _shell.get_node("BootLayer")
	var login = _shell.get_node("LoginLayer")
	var desktop = _shell.get_node("DesktopLayer")
	boot.set_process(false)
	boot.set_process_input(false)

	var login_ok := await _wait_until(func() -> bool: return login.visible and not boot.visible, 15.0)
	assert(login_ok, "the real service must reach the login phase")
	var ready := await _wait_until(func() -> bool: return login.continue_enabled(), 15.0)
	assert(ready, "the login button must be usable before pressing it")
	print("VISUAL_VERA_PHASE login")
	login.continue_pressed.emit()

	var desktop_ok := await _wait_until(func() -> bool: return desktop.visible, 15.0)
	assert(desktop_ok, "login must reach the desktop")
	await process_frame
	# Login opens a terminal by default; close it through the real intent so the
	# one canonical body is visible beside Vera instead of under a second window.
	var terminal := _find_terminal(desktop)
	if terminal != null:
		desktop.close_requested.emit(str(terminal.get("window_id")))
		var terminal_closed := await _wait_until(
			func() -> bool: return _find_terminal(desktop) == null, 15.0)
		assert(terminal_closed, "the default terminal must close")
		desktop.vera_requested.emit()

	_panel = await _wait_for_panel(15.0)
	assert(_panel != null, "the Vera panel must open")
	# Keep the one canonical body visible while the panel is on screen.
	_panel.position = Vector2(80, 42)
	_panel.size = Vector2(620, 650)
	await process_frame
	await process_frame
	print("VISUAL_VERA_LAYOUT panel=%s" % str(_panel.size))
	var status_ok := await _wait_until(func() -> bool: return _panel.has_status(), 15.0)
	assert(status_ok, "the panel must receive a status response")
	_request_status()
	var waiting := await _wait_until(func() -> bool: return "WAITING" in _panel.body_text(), 15.0)
	assert(waiting, "the body must report WAITING before a renderer connects; got %s" % _panel.body_text())
	print("VISUAL_VERA_STATE waiting status=%s body=%s" % [_panel.status_text(), _panel.body_text()])
	await _capture("08_vera_panel_waiting.png")

	# Connect the canonical body bridge only after WAITING was captured.
	_bridge = _stage.get_node("Viewport/Main/VeraBridge")
	_bridge.set("port", _bridge_port())
	_bridge.set("auto_connect", true)
	_bridge.set_process(true)
	_bridge.process_mode = Node.PROCESS_MODE_INHERIT
	_stage.set("_body_feed", true)
	_bridge.call("connect_to_vera")
	var connected := await _wait_until(
		func() -> bool: return bool(_bridge.call("describe").get("connected", false)), 5.0)
	assert(connected, "the Godot bridge must connect to the real feed")

	var live_ok := false
	for _attempt in range(60):
		_request_status()
		await _wait(0.2)
		var text: String = str(_panel.body_text())
		if "LIVE" in text and "0 frames" not in text:
			live_ok = true
			break
	assert(live_ok, "the body must report LIVE with received frames; got %s" % _panel.body_text())
	print("VISUAL_VERA_STATE live status=%s body=%s bridge=%s" % [
		_panel.status_text(), _panel.body_text(), JSON.stringify(_bridge.call("describe"))])
	await _capture("09_vera_panel_live.png")

	# OFFLINE can come from a failed bridge start or a tick failure; this
	# happy-path run induces neither. Render the real panel with an explicit
	# fixture so the state's composition can still be reviewed.
	_panel.apply_status({
		"enabled": true,
		"live": false,
		"tick": 1,
		"mood": "—",
		"memory_records": 0,
		"text": "visual state fixture: renderer disconnected",
		"error": "visual state fixture: renderer disconnected",
		"body": {
			"enabled": true,
			"connected": false,
			"frames": 0,
			"error": "visual state fixture: renderer disconnected",
		},
	})
	await process_frame
	print("VISUAL_VERA_STATE offline_fixture status=%s body=%s" % [
		_panel.status_text(), _panel.body_text()])
	await _capture("10_vera_panel_offline.png")

	print("VISUAL_VERA_CAPTURE size=1280x720 shots=3 out=%s" % _out)
	quit(0)


func _request_status() -> void:
	if _panel != null and not str(_panel.window_id).is_empty():
		_panel.status_requested.emit(_panel.window_id)


func _find_terminal(desktop: Node) -> Node:
	var layer := desktop.get_node("WindowLayer")
	for child in layer.get_children():
		if child.has_method("apply_frame") and not child.has_method("body_text"):
			return child
	return null


func _wait_for_panel(timeout: float) -> Node:
	var elapsed := 0.0
	while elapsed < timeout:
		var layer := _shell.get_node("DesktopLayer/WindowLayer")
		for child in layer.get_children():
			if child.has_method("body_text"):
				return child
		await _wait(0.1)
		elapsed += 0.1
	return null


func _wait_until(predicate: Callable, timeout: float) -> bool:
	var elapsed := 0.0
	while elapsed < timeout:
		if predicate.call():
			return true
		await _wait(0.1)
		elapsed += 0.1
	return predicate.call()


func _wait(seconds: float) -> void:
	await create_timer(seconds).timeout


func _capture(name: String) -> void:
	await process_frame
	await RenderingServer.frame_post_draw
	var image := root.get_texture().get_image()
	assert(image != null, "viewport must produce an image for %s" % name)
	assert(image.get_size() == SHOT_SIZE, "shot must be 1280x720: %s" % name)
	var path := _out.path_join(name)
	var error := image.save_png(path)
	assert(error == OK, "could not save %s: %s" % [path, error])
	print("VISUAL_VERA_SHOT %s %s" % [name, path])


func _bridge_port() -> int:
	var raw := OS.get_environment("STITCHREAPEROS_VERA_BRIDGE_PORT")
	if raw.is_valid_int():
		var value := int(raw)
		if value > 0 and value <= 65535:
			return value
	return 8765


func _mesh_bounds(node: Node) -> AABB:
	var bounds := AABB()
	var started := false
	for child in node.get_children():
		if child is MeshInstance3D:
			var mesh := child as MeshInstance3D
			var box := mesh.global_transform * mesh.get_aabb()
			bounds = box if not started else bounds.merge(box)
			started = true
		var nested := _mesh_bounds(child)
		if nested.size != Vector3.ZERO:
			bounds = nested if not started else bounds.merge(nested)
			started = true
	return bounds
