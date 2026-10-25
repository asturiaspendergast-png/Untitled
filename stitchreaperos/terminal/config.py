"""StitchRIP's own settings, kept in one small file the user can read.

The shell must not depend on a config file to start, must not crash on a
half-written one, and must not silently overwrite a file it failed to
understand. So: every key has a default, every unknown key is reported rather
than fatal, a corrupt file is moved aside before the next save, and a save is an
atomic replace so a power cut cannot leave a truncated config.

Location, in order: ``$STITCHRIP_HOME``, ``%APPDATA%/stitchrip`` on Windows,
``$XDG_CONFIG_HOME/stitchrip``, ``~/.config/stitchrip``. If none is writable the
shell still runs; ``config path`` says which file it would have used.
"""
from __future__ import annotations

import json
import os
import time
from dataclasses import dataclass, field, fields
from pathlib import Path
from typing import Any, Mapping

PROMPT_MODES = ("auto", "full", "short", "minimal")
GLYPH_MODES = ("auto", "unicode", "ascii")
COLOUR_MODES = ("auto", "truecolour", "256", "16", "none")

DEFAULTS: dict[str, Any] = {
    "palette": "prism",
    "prompt": "auto",
    "glyphs": "auto",
    "colour": "auto",
    "history_size": 500,
    "history_ignore_space": True,
    "history_dedupe": True,
    "audit": False,
}


def config_home(env: Mapping[str, str] | None = None) -> Path:
    env = env if env is not None else os.environ
    override = env.get("STITCHRIP_HOME")
    if override:
        return Path(override).expanduser()
    if os.name == "nt" and env.get("APPDATA"):
        return Path(env["APPDATA"]) / "stitchrip"
    xdg = env.get("XDG_CONFIG_HOME")
    if xdg:
        return Path(xdg).expanduser() / "stitchrip"
    home = env.get("HOME")
    if home:
        return Path(home).expanduser() / ".config" / "stitchrip"
    # A container with no HOME: use the working directory rather than guess
    # at /root and fail. It is visible, and `config path` prints it.
    return Path.cwd() / ".stitchrip"


def config_path(home: Path | None = None) -> Path:
    return (home or config_home()) / "config.json"


def history_path(home: Path | None = None) -> Path:
    return (home or config_home()) / "history"


def log_dir(home: Path | None = None) -> Path:
    return (home or config_home()) / "logs"


#: key -> validator. Each returns the coerced value or raises ValueError.
def _as_bool(value: str) -> bool:
    lowered = value.strip().lower()
    if lowered in ("1", "true", "yes", "on"):
        return True
    if lowered in ("0", "false", "no", "off"):
        return False
    raise ValueError(f"expected a boolean, got {value!r}")


def validate(key: str, value: Any) -> Any:
    """Coerce and check one setting; the single rule used by load, set and CLI."""
    from . import theme

    if key == "palette":
        if str(value) not in theme.names():
            raise ValueError("palette must be one of " + ", ".join(theme.names()))
        return str(value)
    if key == "prompt":
        if str(value) not in PROMPT_MODES:
            raise ValueError("prompt must be one of " + ", ".join(PROMPT_MODES))
        return str(value)
    if key == "glyphs":
        if str(value) not in GLYPH_MODES:
            raise ValueError("glyphs must be one of " + ", ".join(GLYPH_MODES))
        return str(value)
    if key == "colour":
        if str(value) not in COLOUR_MODES:
            raise ValueError("colour must be one of " + ", ".join(COLOUR_MODES))
        return str(value)
    if key == "history_size":
        number = int(value)
        if not 0 <= number <= 100_000:
            raise ValueError("history_size must be between 0 and 100000")
        return number
    if key in ("history_ignore_space", "history_dedupe", "audit"):
        return _as_bool(value) if isinstance(value, str) else bool(value)
    raise ValueError(f"unknown setting {key!r}; known: " + ", ".join(DEFAULTS))


@dataclass
class Config:
    palette: str = "prism"
    prompt: str = "auto"
    glyphs: str = "auto"
    colour: str = "auto"
    history_size: int = 500
    history_ignore_space: bool = True
    history_dedupe: bool = True
    audit: bool = False
    aliases: dict[str, str] = field(default_factory=dict)
    #: Problems found while loading. Not serialised; reported by `doctor`.
    problems: list[str] = field(default_factory=list)
    source: str = ""

    # ------------------------------------------------------------- reading
    @classmethod
    def load(cls, path: Path | None = None) -> "Config":
        target = path or config_path()
        config = cls(source=str(target))
        if not target.exists():
            return config
        try:
            raw = json.loads(target.read_text(encoding="utf-8"))
        except (OSError, UnicodeDecodeError) as exc:
            config.problems.append(f"could not read {target}: {exc}")
            return config
        except json.JSONDecodeError as exc:
            config.problems.append(f"{target} is not valid JSON ({exc.msg}); using defaults")
            return config
        if not isinstance(raw, dict):
            config.problems.append(f"{target} does not contain an object; using defaults")
            return config
        for key, value in raw.items():
            if key == "aliases":
                if isinstance(value, dict):
                    config.aliases = {str(k): str(v) for k, v in value.items()}
                else:
                    config.problems.append("aliases is not an object; ignored")
                continue
            if key not in DEFAULTS:
                config.problems.append(f"unknown setting {key!r}; ignored")
                continue
            try:
                setattr(config, key, validate(key, value))
            except (ValueError, TypeError) as exc:
                config.problems.append(f"{key}: {exc}; using default")
        return config

    # ------------------------------------------------------------- writing
    def to_dict(self) -> dict[str, Any]:
        data = {name: getattr(self, name) for name in DEFAULTS}
        if self.aliases:
            data["aliases"] = dict(sorted(self.aliases.items()))
        return data

    def save(self, path: Path | None = None) -> Path:
        target = path or config_path()
        target.parent.mkdir(parents=True, exist_ok=True)
        if target.exists():
            try:
                json.loads(target.read_text(encoding="utf-8"))
            except (OSError, UnicodeDecodeError, json.JSONDecodeError):
                # Keep the broken file: it is evidence, and the user may want it.
                aside = target.with_suffix(f".corrupt-{int(time.time())}")
                try:
                    target.replace(aside)
                    self.problems.append(f"moved unreadable config to {aside}")
                except OSError:
                    pass
        temporary = target.with_name(target.name + ".tmp")
        payload = json.dumps(self.to_dict(), indent=2, sort_keys=True) + "\n"
        temporary.write_text(payload, encoding="utf-8")
        os.replace(temporary, target)
        self.source = str(target)
        return target

    # -------------------------------------------------------------- helpers
    def set(self, key: str, value: Any) -> Any:
        coerced = validate(key, value)
        setattr(self, key, coerced)
        return coerced

    def reset(self) -> None:
        for name, default in DEFAULTS.items():
            setattr(self, name, default)
        self.aliases.clear()
        self.problems.clear()

    def keys(self) -> list[str]:
        return list(DEFAULTS)

    def get(self, key: str) -> Any:
        if key not in DEFAULTS:
            raise KeyError(key)
        return getattr(self, key)


def env_for_caps(config: Config, env: Mapping[str, str] | None = None) -> dict[str, str]:
    """Overlay explicit settings onto the environment the probe reads.

    Nothing global is mutated: the shell reads its settings, the probe reads the
    overlay, and a subprocess still sees the user's real environment.
    """
    merged = dict(env if env is not None else os.environ)
    if config.colour != "auto":
        merged["STITCHRIP_COLOUR"] = config.colour
    if config.glyphs != "auto":
        merged["STITCHRIP_UNICODE"] = "1" if config.glyphs == "unicode" else "0"
    return merged
