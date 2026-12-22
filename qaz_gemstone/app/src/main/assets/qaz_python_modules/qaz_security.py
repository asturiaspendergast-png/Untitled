"""QAZ Methodology `secrets` & Zero-Trust guard module."""

import hashlib
import uuid


def token_hex(nbytes=16):
    seed = f"{uuid.uuid4()}-{uuid.uuid4()}"
    return hashlib.sha256(seed)[:max(4, min(64, int(nbytes) * 2))]


def audit_path(path):
    raw = str(path)
    low = raw.lower()
    for bad in ["..", "\x00", "%2e", "%2f", ".so", ".dex", ".jar", ".apk"]:
        if bad in low:
            return {"safe": False, "reason": f"Blocked token: {bad}"}
    return {"safe": True, "reason": "Canonical sandbox path permitted"}


def policy_summary():
    return {
        "offline_first": True,
        "rootless": True,
        "no_termux_tmux": True,
        "no_dcl": True,
        "least_privilege_permissions": ["INTERNET", "ACCESS_NETWORK_STATE"],
    }
