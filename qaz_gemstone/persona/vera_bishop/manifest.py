"""Authoritative canonical Vera Bishop package manifest contract (RV2.05)."""

from __future__ import annotations

CANONICAL_SUBPACKAGES: tuple[str, ...] = (
    "root",
    "bark",
    "trunk",
    "branches.perception",
    "branches.cognition",
    "branches.memory",
    "branches.affect",
    "branches.learning",
    "branches.expression",
    "branches.action",
    "sandbox",
    "limbs",
    "leaves",
    "tools",
    "tests",
)

DECLARED_BRIDGE_MODULES: tuple[str, ...] = (
    "vera_bishop",
    "vera_bishop.manifest",
    "vera_bishop.bridge_protocol",
)

EXTERNAL_ASSETS_MISSING_REGISTER: dict[str, str] = {
    "upstream_hashed_python_archive": "0 flat/hash-suffixed upstream vera_bishop .py files present in workspace; supply external archive to scripts/rehydrate_vera_bishop.py",
    "godot_project_and_glb": "0 .gd/.tscn/.glb/.gltf/.blend files present in workspace; visual avatar verification deferred to RV2.07",
}
