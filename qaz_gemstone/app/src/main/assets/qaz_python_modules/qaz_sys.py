"""QAZ Methodology `sys` module — honest runtime identity & execution budgets.

Zero CPython FFI claims: reports exact QAZ Python-Compatible Subset runtime limits,
canonical Beta_Version 1.0 identity, and monotonic Android versionCode.
"""

RUNTIME_NAME = "QAZ Python-Compatible Subset (Not CPython)"
MAX_STEPS = 50000
MAX_DEPTH = 64
TIMEOUT_MS = 3000
MAX_STDOUT_CHARS = 64000


def version():
    return f"{RUNTIME_NAME} · Beta_Version 1.0 (v1.0 / vc1)"


def version_info():
    return {
        "display": "Beta_Version 1.0",
        "version_name": "1.0",
        "version_code": 1,
        "ordinal": 100,
        "runtime": RUNTIME_NAME,
    }


def limits():
    return {
        "max_steps": MAX_STEPS,
        "max_recursion_depth": MAX_DEPTH,
        "timeout_ms": TIMEOUT_MS,
        "max_stdout_chars": MAX_STDOUT_CHARS,
    }


def platform():
    return "android-qaz-rootless-sandbox"


def verify_version():
    info = version_info()
    ok = info["version_code"] >= 1 and info["ordinal"] >= 100
    return {"passed": ok, "summary": version()}
