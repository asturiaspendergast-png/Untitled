"""Inventory model weight files without executing them.

    python scripts/blob_index.py path/to/dir            # human summary
    python scripts/blob_index.py model.gguf --json      # machine record
    python scripts/blob_index.py a.safetensors --compare b.npz
    python scripts/blob_index.py --check                # self-test, exit 0/1

Why this exists: four common blob formats execute arbitrary code when you merely
open them (PyTorch pickle, TF SavedModel, PaddlePaddle, TensorRT plans), so
"look at what is in this folder" is itself the unsafe step. This tool parses the
container and never deserialises the object graph. A pickle is reported, not
loaded.

It answers the identity question at the two levels that need no ML runtime:

  L0  sha256 of the file                      -- free, but breaks on re-sharding
  L1  per-tensor {name, shape, dtype, digest} -- survives reformatting

See catalog/BLOB_INDEX_PLAN.md for the ladder and for why L1 cannot tell you
which of two independently trained models is better.
"""
from __future__ import annotations

import argparse
import hashlib
import json
import struct
import sys
import zipfile
from pathlib import Path

MODEL_SUFFIXES = {
    ".safetensors", ".gguf", ".ggml", ".bin", ".pt", ".pth", ".ckpt", ".onnx",
    ".h5", ".keras", ".tflite", ".mlmodel", ".npz", ".npy", ".pdparams",
    ".engine", ".pte", ".msgpack", ".joblib", ".pkl",
}

PICKLE_MAGIC = (b"\x80\x02", b"\x80\x03", b"\x80\x04", b"\x80\x05")

# gguf tensor types -> (name, bytes per element) ; block formats store bytes
# per block, so no per-element size is claimed for them.
GGUF_TENSOR_TYPES = {
    0: "F32", 1: "F16", 2: "Q4_0", 3: "Q4_1", 6: "Q5_0", 7: "Q5_1",
    8: "Q8_0", 9: "Q8_1", 10: "Q2_K", 11: "Q3_K", 12: "Q4_K", 13: "Q5_K",
    14: "Q6_K", 15: "Q8_K", 16: "IQ2_XXS", 17: "IQ2_XS", 18: "IQ3_XXS",
    19: "IQ1_S", 20: "IQ4_NL", 21: "IQ3_S", 22: "IQ2_S", 23: "IQ4_XS",
    24: "I8", 25: "I16", 26: "I32", 27: "I64", 28: "F64", 29: "IQ1_M",
    30: "BF16",
}

# gguf metadata value types -> fixed struct format, or None for variable length
GGUF_SCALARS = {
    0: "<B", 1: "<b", 2: "<H", 3: "<h", 4: "<I", 5: "<i", 6: "<f", 7: "<?",
    10: "<Q", 11: "<q", 12: "<d",
}
GGUF_STRING, GGUF_ARRAY = 8, 9

# Every container spells the same dtype differently -- safetensors says F32,
# numpy says <f4, gguf says F32, ONNX says FLOAT. A fingerprint can only match
# across formats once the label is normalised away.
CANONICAL_DTYPE = {
    "F64": "f64", "F32": "f32", "F16": "f16", "BF16": "bf16",
    "I64": "i64", "I32": "i32", "I16": "i16", "I8": "i8", "U8": "u8",
    "BOOL": "bool", "F8_E4M3": "f8e4m3", "F8_E5M2": "f8e5m2",
    "FLOAT64": "f64", "FLOAT32": "f32", "FLOAT16": "f16",
    "INT64": "i64", "INT32": "i32", "INT16": "i16", "INT8": "i8",
    "UINT8": "u8", "BOOLEAN": "bool",
}
NUMPY_DTYPE = {
    "f8": "f64", "f4": "f32", "f2": "f16", "i8": "i64", "i4": "i32",
    "i2": "i16", "i1": "i8", "u8": "u64", "u4": "u32", "u2": "u16",
    "u1": "u8", "b1": "bool",
}


def canonical_dtype(raw: object) -> str:
    """Normalise a dtype label so two formats can be compared at all."""
    text = str(raw).strip()
    if text in CANONICAL_DTYPE:
        return CANONICAL_DTYPE[text]
    bare = text.lstrip("<>=|")
    if bare in NUMPY_DTYPE:
        return NUMPY_DTYPE[bare]
    if bare.upper() in CANONICAL_DTYPE:
        return CANONICAL_DTYPE[bare.upper()]
    return text.lower()


class BlobError(Exception):
    """The file could not be described. Never raised for an unknown format."""


class _Cursor:
    """Sequential reader over an open binary file with bounds checks."""

    def __init__(self, handle) -> None:
        self.handle = handle

    def take(self, n: int) -> bytes:
        if n < 0 or n > 1 << 30:
            raise BlobError(f"refusing to read {n} bytes")
        data = self.handle.read(n)
        if len(data) != n:
            raise BlobError("file ended early")
        return data

    def unpack(self, fmt: str):
        size = struct.calcsize(fmt)
        return struct.unpack(fmt, self.take(size))[0]

    def string(self) -> str:
        return self.take(self.unpack("<Q")).decode("utf-8", "replace")

    def gguf_value(self, vtype: int, depth: int = 0):
        """Read one gguf metadata value, keeping scalars and shrinking arrays."""
        if vtype == GGUF_STRING:
            return self.string()
        if vtype == GGUF_ARRAY:
            item_type = self.unpack("<I")
            count = self.unpack("<Q")
            if depth > 2:
                raise BlobError("gguf array nested too deep")
            if count > 1 << 20:
                # Tokenizer vocabularies are legitimately enormous. Walk them
                # without materialising, so the rest of the file stays readable.
                for _ in range(count):
                    self.gguf_value(item_type, depth + 1)
                return {"array_of": item_type, "count": count, "elided": True}
            return {
                "array_of": item_type,
                "count": count,
                "items": [self.gguf_value(item_type, depth + 1) for _ in range(count)],
            }
        fmt = GGUF_SCALARS.get(vtype)
        if fmt is None:
            raise BlobError(f"unknown gguf metadata type {vtype}")
        return self.unpack(fmt)


def _npy_header(raw: bytes) -> dict:
    """A .npy header is a repr'd dict, not JSON -- single quotes and all."""
    import ast
    text = raw.decode("latin1").strip()
    value = ast.literal_eval(text)
    if not isinstance(value, dict):
        raise BlobError("npy header is not a dict")
    return value


def _digest_file(path: Path) -> str:
    sha = hashlib.sha256()
    with path.open("rb") as handle:
        for chunk in iter(lambda: handle.read(1 << 20), b""):
            sha.update(chunk)
    return sha.hexdigest()


def _digest_range(handle, start: int, length: int) -> str:
    handle.seek(start)
    sha = hashlib.sha256()
    remaining = length
    while remaining:
        chunk = handle.read(min(1 << 20, remaining))
        if not chunk:
            raise BlobError("file ended inside a tensor")
        sha.update(chunk)
        remaining -= len(chunk)
    return sha.hexdigest()


def detect(path: Path) -> str:
    """Identify a blob by content, falling back to the suffix."""
    with path.open("rb") as handle:
        head = handle.read(16)
        handle.seek(0)
        if head[:4] == b"GGUF":
            return "gguf"
        if head[:4] == b"GGML":
            return "ggml"
        if head[:6] == b"\x93NUMPY":
            return "npy"
        if head[:4] == b"PK\x03\x04":
            with zipfile.ZipFile(path) as archive:
                names = archive.namelist()
            if any(name.endswith("data.pkl") for name in names):
                return "torch-zip"
            if any(name.endswith(".npy") for name in names):
                return "npz"
            if any(name.endswith(".h5") or name.endswith(".hdf5") for name in names):
                return "keras3"
            return "zip"
        if head[:2] in PICKLE_MAGIC:
            return "pickle"
        # safetensors has no magic: 8-byte header length, then JSON.
        try:
            header_len = struct.unpack("<Q", head[:8])[0]
            if 2 <= header_len <= 100_000_000 and header_len + 8 <= path.stat().st_size:
                handle.seek(8)
                json.loads(handle.read(header_len))
                return "safetensors"
        except Exception:
            pass
    suffix = path.suffix.lower()
    return {".safetensors": "safetensors", ".gguf": "gguf", ".ggml": "ggml",
            ".npz": "npz", ".npy": "npy", ".onnx": "onnx", ".pt": "torch-zip",
            ".pth": "torch-zip", ".bin": "torch-zip", ".ckpt": "torch-zip",
            ".joblib": "pickle", ".pkl": "pickle"}.get(suffix, "unknown")


def read_safetensors(path: Path, hash_data: bool = True) -> dict:
    with path.open("rb") as handle:
        header_len = struct.unpack("<Q", handle.read(8))[0]
        if header_len > 100_000_000:
            raise BlobError(f"implausible header length {header_len}")
        header = json.loads(handle.read(header_len))
        base = 8 + header_len
        tensors, metadata = [], {}
        for name, info in header.items():
            if name == "__metadata__":
                metadata = info if isinstance(info, dict) else {}
                continue
            start, end = info["data_offsets"]
            entry = {
                "name": name,
                "dtype": info["dtype"],
                "canonical_dtype": canonical_dtype(info["dtype"]),
                "shape": list(info["shape"]),
                "nbytes": end - start,
            }
            if hash_data:
                entry["sha256"] = _digest_range(handle, base + start, end - start)
            tensors.append(entry)
    return {"format": "safetensors", "metadata": metadata, "tensors": tensors}


def read_gguf(path: Path, keep_values: int = 24) -> dict:
    with path.open("rb") as handle:
        cursor = _Cursor(handle)
        if cursor.take(4) != b"GGUF":
            raise BlobError("not a gguf file")
        version = cursor.unpack("<I")
        tensor_count = cursor.unpack("<Q")
        kv_count = cursor.unpack("<Q")
        if tensor_count > 1 << 24 or kv_count > 1 << 20:
            raise BlobError("implausible gguf header counts")
        metadata = {}
        for _ in range(kv_count):
            key = cursor.string()
            value = cursor.gguf_value(cursor.unpack("<I"))
            if len(metadata) < keep_values:
                metadata[key] = value
        tensors = []
        for _ in range(tensor_count):
            name = cursor.string()
            n_dims = cursor.unpack("<I")
            dims = [cursor.unpack("<Q") for _ in range(n_dims)]
            ttype = cursor.unpack("<I")
            offset = cursor.unpack("<Q")
            tensors.append({
                "name": name,
                "dims": dims,
                "gguf_type": GGUF_TENSOR_TYPES.get(ttype, f"type:{ttype}"),
                "offset": offset,
            })
    return {
        "format": "gguf",
        "version": version,
        "metadata": metadata,
        "tensors": tensors,
        "quantized": any("_" in t["gguf_type"] or t["gguf_type"].startswith("IQ")
                         for t in tensors),
    }


def read_zip_like(path: Path, fmt: str) -> dict:
    with zipfile.ZipFile(path) as archive:
        members = [{"name": i.filename, "nbytes": i.file_size}
                   for i in archive.infolist()]
    return {
        "format": fmt,
        "members": members,
        "unpickled": False,
        "note": ("pickle present, deliberately not loaded"
                 if fmt == "torch-zip" else "container listed only"),
    }


def read_npz(path: Path) -> dict:
    tensors = []
    with zipfile.ZipFile(path) as archive:
        for info in archive.infolist():
            if not info.filename.endswith(".npy"):
                continue
            with archive.open(info) as handle:
                version = handle.read(8)
                major = version[6]
                header_len = struct.unpack("<H", handle.read(2))[0] if major == 1 \
                    else struct.unpack("<I", handle.read(4))[0]
                header = _npy_header(handle.read(header_len))
                payload = hashlib.sha256(handle.read()).hexdigest()
            tensors.append({
                "name": info.filename[:-4],
                "dtype": str(header.get("descr")),
                "canonical_dtype": canonical_dtype(header.get("descr")),
                "shape": list(header.get("shape", [])),
                "nbytes": info.file_size,
                "sha256": payload,
            })
    return {"format": "npz", "tensors": tensors}


def read_npy(path: Path) -> dict:
    with path.open("rb") as handle:
        major = handle.read(8)[6]
        header_len = struct.unpack("<H", handle.read(2))[0] if major == 1 \
            else struct.unpack("<I", handle.read(4))[0]
        header = _npy_header(handle.read(header_len))
        payload = hashlib.sha256(handle.read()).hexdigest()
    tensor = {
        "name": path.stem,
        "dtype": str(header.get("descr")),
        "canonical_dtype": canonical_dtype(header.get("descr")),
        "shape": list(header.get("shape", [])),
        "nbytes": path.stat().st_size,
        "sha256": payload,
    }
    return {"format": "npy", "tensors": [tensor]}


READERS = {
    "safetensors": read_safetensors,
    "gguf": read_gguf,
    "npy": read_npy,
    "npz": read_npz,
}


def fingerprint(tensors: list[dict]) -> str | None:
    """One hash over the tensor set, format independent.

    Returns None when the record carries no per-tensor digests, because a
    fingerprint computed from names alone would compare two completely
    different models as identical.
    """
    if not tensors or any("sha256" not in t for t in tensors):
        return None
    lines = sorted(
        f"{t['name']}|{'x'.join(str(d) for d in t['shape'])}|"
        f"{t.get('canonical_dtype') or canonical_dtype(t['dtype'])}|{t['sha256']}"
        for t in tensors
    )
    return hashlib.sha256("\n".join(lines).encode()).hexdigest()


def manifest(path: Path, hash_data: bool = True) -> dict:
    fmt = detect(path)
    record = {
        "path": str(path),
        "bytes": path.stat().st_size,
        "blob_id": _digest_file(path),
        "format": fmt,
        "tensors": [],
        "warning": None,
    }
    if fmt in ("pickle", "torch-zip", "zip", "keras3"):
        record.update(read_zip_like(path, fmt) if fmt != "pickle"
                      else {"members": [], "unpickled": False})
        record["warning"] = ("pickle: refuses to load. Opening this would execute "
                            "code written by whoever produced it.")
    elif fmt in READERS:
        reader = READERS[fmt]
        described = reader(path, hash_data=hash_data) if fmt == "safetensors" else reader(path)
        record.update(described)
        record["tensors"] = described.get("tensors", [])
    elif fmt in ("ggml", "onnx", "unknown"):
        record["warning"] = f"no safe reader for {fmt}; not parsed"
    record["tensor_count"] = len(record["tensors"])
    record["fp"] = fingerprint(record["tensors"])
    if record["fp"] is None and record["tensors"]:
        record["warning"] = (record["warning"] or "") + \
            " no per-tensor digest, so no fingerprint; compare by behaviour instead"
    return record


def compare(left: dict, right: dict) -> dict:
    """Compare two manifests at L1, saying plainly when L1 cannot decide."""
    a = {t["name"]: t for t in left["tensors"]}
    b = {t["name"]: t for t in right["tensors"]}
    if not a or not b:
        return {"verdict": "NOT_COMPARABLE",
                "reason": "one side has no parsed tensors"}
    if any("sha256" not in t for t in list(a.values()) + list(b.values())):
        return {"verdict": "NOT_COMPARABLE",
                "reason": "no per-tensor digests (quantized or unparsed); compare logits"}
    shared = sorted(set(a) & set(b))
    differing = [n for n in shared if a[n]["sha256"] != b[n]["sha256"]]
    shape_only = [n for n in shared if a[n]["shape"] != b[n]["shape"]]
    result = {
        "shared": len(shared),
        "identical": len(shared) - len(differing),
        "differing": differing[:10],
        "shape_changed": shape_only[:10],
        "only_left": sorted(set(a) - set(b))[:10],
        "only_right": sorted(set(b) - set(a))[:10],
    }
    if differing or shape_only:
        result["verdict"] = "DIFFERENT"
    elif result["only_left"] or result["only_right"]:
        result["verdict"] = "RENAMED_OR_PARTIAL"
        result["reason"] = ("every shared tensor matches exactly, but the key sets "
                            "differ: same numbers under different labels")
    else:
        result["verdict"] = "IDENTICAL"
    result["same_fingerprint"] = left["fp"] is not None and left["fp"] == right["fp"]
    return result


# ---------------------------------------------------------------------------
# self-test
# ---------------------------------------------------------------------------

def _write_safetensors(path: Path, tensors: dict[str, tuple[str, list[int], bytes]]) -> None:
    header, offset = {}, 0
    for name, (dtype, shape, payload) in tensors.items():
        header[name] = {"dtype": dtype, "shape": shape,
                        "data_offsets": [offset, offset + len(payload)]}
        offset += len(payload)
    blob = json.dumps(header).encode()
    with path.open("wb") as handle:
        handle.write(struct.pack("<Q", len(blob)))
        handle.write(blob)
        for _, _, payload in tensors.values():
            handle.write(payload)


def _write_gguf(path: Path) -> None:
    def gstr(text: str) -> bytes:
        raw = text.encode()
        return struct.pack("<Q", len(raw)) + raw

    body = b"GGUF" + struct.pack("<IQQ", 3, 1, 2)
    body += gstr("general.architecture") + struct.pack("<I", GGUF_STRING) + gstr("llama")
    body += gstr("llama.block_count") + struct.pack("<I", 4) + struct.pack("<I", 24)
    body += gstr("blk.0.attn_q.weight") + struct.pack("<I", 2)
    body += struct.pack("<QQ", 896, 896) + struct.pack("<IQ", 12, 0)   # Q4_K
    path.write_bytes(body)


def selftest() -> int:
    import tempfile

    failures: list[str] = []
    checked = 0

    def check(label: str, condition: bool, detail: str = "") -> None:
        nonlocal checked
        checked += 1
        if not condition:
            failures.append(f"{label}{': ' + detail if detail else ''}")

    with tempfile.TemporaryDirectory() as tmp:
        root = Path(tmp)
        w = struct.pack("<2f", 1.5, -2.25)
        b = struct.pack("<2f", 0.0, 1.0)
        spec = {"layer.0.weight": ("F32", [2], w), "layer.0.bias": ("F32", [2], b)}

        a_path = root / "a.safetensors"
        _write_safetensors(a_path, spec)
        a = manifest(a_path)
        check("safetensors detected", a["format"] == "safetensors")
        check("two tensors", a["tensor_count"] == 2, str(a["tensor_count"]))
        check("shape read", a["tensors"][0]["shape"] == [2])
        check("digest present", a["fp"] is not None)
        check("digest stable", manifest(a_path)["fp"] == a["fp"])

        # numpy keeps the same row-major little-endian bytes, so the same tensors
        # must fingerprint identically across two unrelated container formats.
        import numpy as np
        np.savez(root / "a.npz", **{k: np.frombuffer(v[2], dtype="<f4").reshape(v[1])
                                   for k, v in spec.items()})
        z = manifest(root / "a.npz")
        check("npz detected", z["format"] == "npz")
        check("cross-format fingerprint matches", z["fp"] == a["fp"],
              f"{z['fp']} != {a['fp']}")

        # Same numbers, different labels: the case the user asked about directly.
        renamed = {"blocks.0.q.weight": ("F32", [2], w), "blocks.0.q.bias": ("F32", [2], b)}
        _write_safetensors(root / "renamed.safetensors", renamed)
        r = manifest(root / "renamed.safetensors")
        verdict = compare(a, r)
        check("renaming changes the fingerprint", r["fp"] != a["fp"])
        check("renaming is reported, not hidden",
              verdict["verdict"] == "RENAMED_OR_PARTIAL", verdict["verdict"])

        # A different value in one tensor must read as DIFFERENT.
        changed = dict(spec)
        changed["layer.0.bias"] = ("F32", [2], struct.pack("<2f", 0.0, 1.0001))
        _write_safetensors(root / "changed.safetensors", changed)
        check("value change is DIFFERENT",
              compare(a, manifest(root / "changed.safetensors"))["verdict"] == "DIFFERENT")

        _write_gguf(root / "m.gguf")
        g = manifest(root / "m.gguf")
        check("gguf detected", g["format"] == "gguf")
        check("gguf metadata read", g["metadata"].get("general.architecture") == "llama")
        check("gguf quant type read", g["tensors"][0]["gguf_type"] == "Q4_K")
        check("gguf marked quantized", g["quantized"] is True)
        check("gguf has no fingerprint", g["fp"] is None)
        check("gguf compare refuses", compare(a, g)["verdict"] == "NOT_COMPARABLE")

        pickle_path = root / "model.pt"
        with zipfile.ZipFile(pickle_path, "w") as archive:
            archive.writestr("archive/data.pkl", b"\x80\x04N.")
            archive.writestr("archive/data/0", w)
        p = manifest(pickle_path)
        check("torch zip detected", p["format"] == "torch-zip")
        check("pickle not loaded", p["unpickled"] is False)
        check("pickle warned about", bool(p["warning"]))

        raw_pickle = root / "raw.bin"
        raw_pickle.write_bytes(b"\x80\x04\x95\x00\x00\x00\x00\x00\x00\x00\x00.")
        check("bare pickle recognised", manifest(raw_pickle)["format"] == "pickle")

    for failure in failures:
        print(f"FAIL  {failure}")
    print(f"{checked - len(failures)}/{checked} checks passed")
    return 1 if failures else 0


def summarize(record: dict) -> str:
    lines = [
        f"{record['path']}",
        f"  {record['format']:<12} {record['bytes']:,} bytes  "
        f"{record['tensor_count']} tensors  id {record['blob_id'][:16]}",
    ]
    if record.get("fp"):
        lines.append(f"  fingerprint  {record['fp'][:32]}")
    if record.get("quantized") is not None:
        lines.append(f"  quantized    {record['quantized']}")
    if record.get("warning"):
        lines.append(f"  warning      {record['warning']}")
    for tensor in record["tensors"][:6]:
        shape = tensor.get("shape") or tensor.get("dims")
        dtype = tensor.get("dtype") or tensor.get("gguf_type")
        lines.append(f"    {tensor['name']:<44} {str(shape):<16} {dtype}")
    if record["tensor_count"] > 6:
        lines.append(f"    ... {record['tensor_count'] - 6} more")
    return "\n".join(lines)


def main(argv: list[str] | None = None) -> int:
    parser = argparse.ArgumentParser(prog="blob-index", description=__doc__.split("\n")[0])
    parser.add_argument("paths", nargs="*", type=Path, help="blob files or directories")
    parser.add_argument("--json", action="store_true", help="emit JSON")
    parser.add_argument("--compare", type=Path, metavar="OTHER",
                        help="compare the single given path against OTHER")
    parser.add_argument("--no-data-hash", action="store_true",
                        help="skip per-tensor digests (fast; no fingerprint)")
    parser.add_argument("--check", action="store_true", help="run the self-test and exit")
    args = parser.parse_args(argv)

    if args.check:
        return selftest()

    targets: list[Path] = []
    for path in args.paths:
        if path.is_dir():
            targets += sorted(p for p in path.rglob("*")
                              if p.is_file() and p.suffix.lower() in MODEL_SUFFIXES)
        elif path.exists():
            targets.append(path)
        else:
            print(f"blob-index: no such path: {path}", file=sys.stderr)
            return 2
    if not targets:
        parser.error("nothing to read: give a blob file or a directory containing them")

    if args.compare:
        if len(targets) != 1:
            parser.error("--compare takes exactly one path plus --compare OTHER")
        one = manifest(targets[0], hash_data=not args.no_data_hash)
        two = manifest(args.compare, hash_data=not args.no_data_hash)
        for record in (one, two):
            if not args.json:
                print(summarize(record))
        verdict = compare(one, two)
        if args.json:
            print(json.dumps({"left": one, "right": two, "comparison": verdict}, indent=2))
        else:
            print("\n" + json.dumps(verdict, indent=2))
        return 0 if verdict["verdict"] in ("IDENTICAL", "RENAMED_OR_PARTIAL") else 1

    records = [manifest(path, hash_data=not args.no_data_hash) for path in targets]
    if args.json:
        print(json.dumps(records, indent=2, default=str))
        return 0
    for index, record in enumerate(records):
        if index:
            print()
        print(summarize(record))
    formats = sorted({r["format"] for r in records})
    print(f"\n{len(records)} blob(s), formats: {', '.join(formats)}")
    return 0


if __name__ == "__main__":
    sys.exit(main())
