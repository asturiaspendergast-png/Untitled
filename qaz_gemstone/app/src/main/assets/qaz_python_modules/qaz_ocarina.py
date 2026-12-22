"""QAZ App-Native Bridge `qaz_ocarina` — touch-first acoustic PCM synthesis."""

NOTES_HZ = {
    "c5": 523.25,
    "d5": 587.33,
    "e5": 659.25,
    "f5": 698.46,
    "g5": 783.99,
    "a5": 880.00,
    "b5": 987.77,
    "c6": 1046.50,
    "d6": 1174.66,
}
TIMBRES = ["ceramic", "crystal", "nebula", "chime"]


def notes():
    return list(NOTES_HZ.keys())


def timbres():
    return TIMBRES


def note_hz(name):
    return NOTES_HZ.get(str(name).lower(), 523.25)


def privacy_contract():
    return {"touch_only_default": True, "mic_opt_in_only": True, "stored_raw_audio_files": 0}
