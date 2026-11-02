extends SubViewportContainer
## The desktop stage is the existing Vera room, rendered into a SubViewport.
## It is the one canonical body: no .glb or main.tscn copy lives under os/.

@onready var viewport: SubViewport = $Viewport


func _ready() -> void:
	var stage = preload("res://main.tscn").instantiate()
	var bridge = stage.get_node_or_null("VeraBridge")
	if bridge != null:
		bridge.set("auto_connect", false)
		bridge.set_process(false)
		bridge.process_mode = Node.PROCESS_MODE_DISABLED
	var hud = stage.get_node_or_null("HUD")
	if hud is CanvasLayer:
		hud.visible = false
	var probe = stage.get_node_or_null("VeraProbe")
	if probe != null:
		probe.set_process(false)
		probe.process_mode = Node.PROCESS_MODE_DISABLED
	viewport.add_child(stage)
