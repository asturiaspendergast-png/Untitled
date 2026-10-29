"""CI-02 lab: generate a deterministic manifest for synthetic project files."""
import hashlib, json
from pathlib import Path

def build_manifest(root):
    root = Path(root)
    rows = []
    for path in sorted(p for p in root.rglob("*") if p.is_file()):
        data = path.read_bytes()
        rows.append({"path": path.relative_to(root).as_posix(), "size": len(data), "sha256": hashlib.sha256(data).hexdigest()})
    return {"schema_version": 1, "files": rows}

if __name__ == "__main__":
    print(json.dumps(build_manifest(Path(__file__).parent), indent=2))
