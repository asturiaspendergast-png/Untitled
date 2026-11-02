extends Control
## A profile gate, not an authentication boundary. The real image uses greetd;
## 0.1 deliberately does not imply a password it does not have.

signal continue_pressed

var _error: Label


func _ready() -> void:
	var card := Panel.new()
	card.custom_minimum_size = Vector2(420, 300)
	card.size = Vector2(420, 300)
	card.position = (get_viewport_rect().size - card.size) * 0.5
	card.add_theme_stylebox_override("panel", _panel_style())
	add_child(card)

	var box := VBoxContainer.new()
	box.position = Vector2(32, 28)
	box.size = Vector2(356, 244)
	box.add_theme_constant_override("separation", 10)
	card.add_child(box)

	var title := Label.new()
	title.text = "STITCHREAPEROS"
	title.add_theme_color_override("font_color", Color(0.91, 0.88, 0.95))
	title.add_theme_font_size_override("font_size", 28)
	box.add_child(title)

	var caption := Label.new()
	caption.text = "SESSION / PROFILE"
	caption.add_theme_color_override("font_color", Color(0.55, 0.51, 0.62))
	caption.add_theme_font_size_override("font_size", 11)
	box.add_child(caption)

	var rule := ColorRect.new()
	rule.custom_minimum_size = Vector2(356, 1)
	rule.color = Color(0.30, 0.27, 0.37)
	box.add_child(rule)

	var profile := Label.new()
	profile.text = "default"
	profile.add_theme_color_override("font_color", Color(0.80, 0.75, 0.88))
	profile.add_theme_font_size_override("font_size", 22)
	box.add_child(profile)

	var note := Label.new()
	note.text = "A local profile. No password is claimed here."
	note.add_theme_color_override("font_color", Color(0.52, 0.49, 0.59))
	note.add_theme_font_size_override("font_size", 12)
	box.add_child(note)

	var button := Button.new()
	button.text = "Continue"
	button.custom_minimum_size = Vector2(0, 40)
	button.add_theme_color_override("font_color", Color(0.08, 0.07, 0.10))
	button.add_theme_color_override("font_hover_color", Color(0.04, 0.03, 0.06))
	button.add_theme_stylebox_override("normal", _button_style(Color(0.78, 0.71, 0.86)))
	button.add_theme_stylebox_override("hover", _button_style(Color(0.88, 0.82, 0.95)))
	button.add_theme_stylebox_override("pressed", _button_style(Color(0.66, 0.60, 0.75)))
	button.pressed.connect(func() -> void: continue_pressed.emit())
	box.add_child(button)

	_error = Label.new()
	_error.visible = false
	_error.autowrap_mode = TextServer.AUTOWRAP_WORD_SMART
	_error.add_theme_color_override("font_color", Color(0.93, 0.56, 0.55))
	_error.add_theme_font_size_override("font_size", 12)
	box.add_child(_error)


func show_error(message: String) -> void:
	if _error == null:
		return
	_error.text = message
	_error.visible = true


func _panel_style() -> StyleBoxFlat:
	var style := StyleBoxFlat.new()
	style.bg_color = Color(0.052, 0.048, 0.073, 0.97)
	style.border_color = Color(0.34, 0.30, 0.42, 0.95)
	style.set_border_width_all(1)
	style.set_corner_radius_all(2)
	return style


func _button_style(colour: Color) -> StyleBoxFlat:
	var style := StyleBoxFlat.new()
	style.bg_color = colour
	style.set_corner_radius_all(2)
	return style
