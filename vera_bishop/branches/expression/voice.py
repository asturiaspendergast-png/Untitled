"""Expression — voice.

Vera's speech is built from what she actually perceived and how she actually
feels, plus her Irish voice. It never states a fact she has no evidence for:
if the only thing she knows is that something is new, she says that.
"""
from __future__ import annotations

from ...bark.contracts import Intent, PerceptSet

IRISH_TAGS = {
    "alarmed": "Steady now.",
    "annoyed": "Right, that's enough.",
    "happy": "Isn't that grand.",
    "affectionate": "You're good to me.",
    "curious": "Go on, then.",
    "playful": "Sure look at us.",
    "sad": "Ah, never mind.",
    "neutral": "",
}


class Voice:
    def __init__(self, *, accent: str = "Irish", max_words: int = 26) -> None:
        self.accent = accent
        self.max_words = max_words

    def _trim(self, text: str) -> str:
        words = text.split()
        if len(words) <= self.max_words:
            return text
        return " ".join(words[: self.max_words]).rstrip(",;:") + "."

    def describe(self, percepts: PerceptSet, affect: dict[str, float]) -> str:
        top = percepts.top(3)
        if not top:
            return "It's quiet in here."
        parts = []
        for percept in top:
            if percept.sense.value == "hearing" and percept.label.startswith("voice:"):
                parts.append(f"I can hear {percept.label.split(':', 1)[1]}")
            elif percept.sense.value == "taste":
                parts.append(f"there's {percept.label.split(':', 1)[1]} on my tongue")
            elif percept.sense.value == "scent":
                parts.append(f"I can smell {percept.label}")
            elif percept.sense.value == "touch":
                parts.append(f"I can feel the {percept.label}")
            else:
                parts.append(f"I can see the {percept.label}")
        if len(parts) == 1:
            body = parts[0]
        else:
            body = ", ".join(parts[:-1]) + " and " + parts[-1]
        # Capitalise only the first character: str.capitalize() would lowercase
        # every proper noun in the sentence.
        return self._trim(body[:1].upper() + body[1:] + ".")

    def say(self, intent: Intent, percepts: PerceptSet, affect: dict[str, float],
            mood: str = "neutral") -> str:
        text = intent.parameters.get("text") if intent.parameters else None
        if not text:
            text = self.describe(percepts, affect)
        tag = IRISH_TAGS.get(mood, "")
        if tag and tag not in text:
            text = f"{text} {tag}"
        return self._trim(text)
