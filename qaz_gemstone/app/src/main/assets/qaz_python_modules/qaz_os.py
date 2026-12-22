"""QAZ Methodology `os` module — rootless 4-tier workspace introspection.

Strict boundary: L1-L4 are logical app-sandbox tiers, never root or kernel namespaces.
"""

TIERS = {
    "L1": "tier1_system_core (read-only diagnostics & audit)",
    "L2": "tier2_terminal_shell (shell config & aliases)",
    "L3": "tier3_dev_workflow (projects, notes, Vim, C++20)",
    "L4": "tier4_py_storage (Python scripts & persistent volumes)",
}


def uname():
    return {
        "sysname": "QAZ-GEMSTONE",
        "release": "Beta_Version 1.0",
        "version": "1.0 (vc1)",
        "mode": "rootless-standalone",
    }


def tiers():
    return TIERS


def getenv(key, default=""):
    defaults = {
        "QAZ_MODE": "offline-first",
        "QAZ_CONTAINER": "tier4-py-storage",
        "QAZ_ROOTLESS": "true",
        "QAZ_TERMUX_BLOCKED": "true",
    }
    return defaults.get(str(key), default)


def normpath(path):
    parts = []
    for seg in str(path).replace("\\", "/").split("/"):
        if not seg or seg == ".":
            continue
        if seg == "..":
            raise ValueError("PathTraversalBlocked: '..' is forbidden in QAZ sandbox")
        parts.append(seg)
    return "/".join(parts)


def is_rootless():
    return True
