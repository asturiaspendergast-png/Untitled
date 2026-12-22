"""QAZ Methodology `pathlib` module — traversal-proof sandbox path arithmetic."""


def is_safe(raw_path):
    s = str(raw_path)
    low = s.lower()
    blocked = ["..", "\x00", "\\", "%2e", "%2f", "%5c", "%00"]
    if s.startswith("/"):
        return False
    return not any(tok in low for tok in blocked)


def safe_join(base, child):
    if not is_safe(base) or not is_safe(child):
        raise ValueError("SandboxPathError: unsafe or traversal path rejected")
    b = str(base).strip("/")
    c = str(child).strip("/")
    return f"{b}/{c}" if b else c


def stem(path):
    name = str(path).rsplit("/", 1)[-1]
    return name.rsplit(".", 1)[0] if "." in name else name


def suffix(path):
    name = str(path).rsplit("/", 1)[-1]
    return "." + name.rsplit(".", 1)[1] if "." in name else ""


def parent(path):
    cleaned = str(path).strip("/")
    return cleaned.rsplit("/", 1)[0] if "/" in cleaned else ""
