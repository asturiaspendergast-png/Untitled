"""Virtual filesystem mounts: host-backed and in-memory, one namespace.

The RPG needs to expose content without handing out arbitrary host paths, while
the shell still needs a way to inspect those mounts. This module provides the
mount table and the operations both consumers use:

* a **host mount** binds an existing directory at an absolute virtual path;
* a **memory mount** is an independent in-memory tree with no host path at all;
* the longest matching mount point wins, so a mount can be layered inside
  another mount;
* every operation stays inside the selected backend, including host symlinks.

There is no on-disk mount format and no persistence: a table belongs to one
session. Existing shell file builtins and child processes still use host paths;
:class:`Vfs` is the explicit namespace those consumers can opt into.
"""
from __future__ import annotations

import posixpath
from dataclasses import dataclass, field
from pathlib import Path
from typing import Iterable, Protocol


class VfsError(ValueError):
    """A path, mount operation or backend operation was refused."""


def normalize(path: str | Path, cwd: str = "/") -> str:
    """Return an absolute, collapsed virtual path with no trailing slash.

    Relative paths are resolved against ``cwd``. ``..`` is applied before the
    path is handed to a backend, so it cannot climb above the virtual root.
    """
    raw = str(path)
    if "\x00" in raw:
        raise VfsError("path contains a NUL byte")
    if not raw.startswith("/"):
        base = cwd if str(cwd).startswith("/") else "/" + str(cwd)
        raw = posixpath.join(base, raw)
    parts: list[str] = []
    for part in raw.split("/"):
        if not part or part == ".":
            continue
        if part == "..":
            if parts:
                parts.pop()
            continue
        parts.append(part)
    return "/" + "/".join(parts)


def _relative(path: str) -> str:
    """Convert an already-normalized virtual path to a backend-relative key."""
    return path.lstrip("/")


class Backend(Protocol):
    """The operations the mount table needs from a storage provider."""

    kind: str

    def source(self) -> str: ...

    def exists(self, relative: str) -> bool: ...

    def is_dir(self, relative: str) -> bool: ...

    def is_file(self, relative: str) -> bool: ...

    def listdir(self, relative: str) -> list[str]: ...

    def read_bytes(self, relative: str) -> bytes: ...

    def write_bytes(self, relative: str, data: bytes) -> None: ...

    def mkdir(self, relative: str) -> None: ...

    def remove(self, relative: str) -> None: ...

    def rmdir(self, relative: str) -> None: ...


class HostBackend:
    """A directory on the host, exposed only through its virtual mount point."""

    kind = "host"

    def __init__(self, root: str | Path) -> None:
        candidate = Path(root).expanduser()
        try:
            self.root = candidate.resolve(strict=True)
        except OSError as exc:
            raise VfsError(f"mount source {root}: {exc.strerror or exc}") from exc
        if not self.root.is_dir():
            raise VfsError(f"mount source {root}: not a directory")

    def source(self) -> str:
        return str(self.root)

    def _path(self, relative: str) -> Path:
        # Resolve existing symlinks and the parent of a new file. A target that
        # leaves the mount root is refused instead of silently escaping it.
        candidate = self.root / relative if relative else self.root
        try:
            resolved = candidate.resolve(strict=False)
        except OSError as exc:
            raise VfsError(f"{relative or '/'}: {exc.strerror or exc}") from exc
        if resolved != self.root and self.root not in resolved.parents:
            raise VfsError(f"{relative or '/'}: path escapes host mount")
        return resolved

    def exists(self, relative: str) -> bool:
        return self._path(relative).exists()

    def is_dir(self, relative: str) -> bool:
        return self._path(relative).is_dir()

    def is_file(self, relative: str) -> bool:
        return self._path(relative).is_file()

    def listdir(self, relative: str) -> list[str]:
        path = self._path(relative)
        try:
            return sorted(item.name for item in path.iterdir())
        except OSError as exc:
            raise VfsError(f"{relative or '/'}: {exc.strerror or exc}") from exc

    def read_bytes(self, relative: str) -> bytes:
        path = self._path(relative)
        try:
            return path.read_bytes()
        except OSError as exc:
            raise VfsError(f"{relative or '/'}: {exc.strerror or exc}") from exc

    def write_bytes(self, relative: str, data: bytes) -> None:
        path = self._path(relative)
        try:
            path.parent.mkdir(parents=True, exist_ok=True)
            path.write_bytes(data)
        except OSError as exc:
            raise VfsError(f"{relative or '/'}: {exc.strerror or exc}") from exc

    def mkdir(self, relative: str) -> None:
        path = self._path(relative)
        try:
            path.mkdir(parents=True, exist_ok=True)
        except OSError as exc:
            raise VfsError(f"{relative or '/'}: {exc.strerror or exc}") from exc

    def remove(self, relative: str) -> None:
        path = self._path(relative)
        try:
            path.unlink()
        except OSError as exc:
            raise VfsError(f"{relative or '/'}: {exc.strerror or exc}") from exc

    def rmdir(self, relative: str) -> None:
        path = self._path(relative)
        try:
            path.rmdir()
        except OSError as exc:
            raise VfsError(f"{relative or '/'}: {exc.strerror or exc}") from exc


@dataclass
class MemoryBackend:
    """An in-memory tree; useful for sandbox state and tests."""

    kind = "memory"
    directories: set[str] = field(default_factory=lambda: {""})
    files: dict[str, bytes] = field(default_factory=dict)

    def source(self) -> str:
        return "memory"

    def _key(self, relative: str) -> str:
        key = posixpath.normpath(relative).lstrip("/")
        if key == ".":
            return ""
        if key == ".." or key.startswith("../"):
            raise VfsError(f"{relative or '/'}: path escapes memory mount")
        return key

    def _ensure_parents(self, key: str) -> None:
        if not key:
            return
        parent = posixpath.dirname(key)
        while parent:
            self.directories.add(parent)
            parent = posixpath.dirname(parent)

    def exists(self, relative: str) -> bool:
        key = self._key(relative)
        return key in self.directories or key in self.files

    def is_dir(self, relative: str) -> bool:
        return self._key(relative) in self.directories

    def is_file(self, relative: str) -> bool:
        return self._key(relative) in self.files

    def listdir(self, relative: str) -> list[str]:
        key = self._key(relative)
        if key not in self.directories:
            raise VfsError(f"{relative or '/'}: not a directory")
        names: set[str] = set()
        for item in self.directories | set(self.files):
            if not item or item == key:
                continue
            if posixpath.dirname(item) == key:
                names.add(posixpath.basename(item))
        return sorted(names)

    def read_bytes(self, relative: str) -> bytes:
        key = self._key(relative)
        if key not in self.files:
            raise VfsError(f"{relative or '/'}: no such file")
        return self.files[key]

    def write_bytes(self, relative: str, data: bytes) -> None:
        key = self._key(relative)
        if not key:
            raise VfsError("cannot write the memory mount root")
        if key in self.directories:
            raise VfsError(f"{relative}: is a directory")
        self._ensure_parents(key)
        self.files[key] = data

    def mkdir(self, relative: str) -> None:
        key = self._key(relative)
        if key in self.files:
            raise VfsError(f"{relative}: is a file")
        self._ensure_parents(key)
        self.directories.add(key)

    def remove(self, relative: str) -> None:
        key = self._key(relative)
        if key not in self.files:
            raise VfsError(f"{relative or '/'}: no such file")
        del self.files[key]

    def rmdir(self, relative: str) -> None:
        key = self._key(relative)
        if not key:
            raise VfsError("cannot remove the memory mount root")
        if key not in self.directories:
            raise VfsError(f"{relative or '/'}: no such directory")
        if any(item == key or item.startswith(key + "/") for item in self.files):
            raise VfsError(f"{relative}: directory is not empty")
        if any(item != key and item.startswith(key + "/") for item in self.directories):
            raise VfsError(f"{relative}: directory is not empty")
        self.directories.discard(key)


@dataclass(frozen=True)
class Mount:
    """One virtual mount point and its storage backend."""

    point: str
    backend: Backend
    read_only: bool = False
    label: str = ""

    @property
    def kind(self) -> str:
        return self.backend.kind

    @property
    def source(self) -> str:
        return self.backend.source()

    @property
    def mode(self) -> str:
        return "ro" if self.read_only else "rw"

    def matches(self, path: str) -> bool:
        return self.point == "/" or path == self.point or path.startswith(self.point + "/")

    def relative(self, path: str) -> str:
        if self.point == "/":
            return _relative(path)
        return _relative(path[len(self.point):])


@dataclass(frozen=True)
class Resolved:
    """The result of resolving a virtual path to a mount and relative path."""

    virtual: str
    mount: Mount
    relative: str

    @property
    def host_path(self) -> Path | None:
        backend = self.mount.backend
        return backend._path(self.relative) if isinstance(backend, HostBackend) else None


class Vfs:
    """A session-local namespace of host and memory mounts."""

    def __init__(self) -> None:
        self._mounts: dict[str, Mount] = {}

    @property
    def mounts(self) -> tuple[Mount, ...]:
        return tuple(sorted(self._mounts.values(), key=lambda mount: mount.point))

    def mount_host(self, point: str, source: str | Path, *,
                   read_only: bool = False, label: str = "") -> Mount:
        target = normalize(point)
        if target in self._mounts:
            raise VfsError(f"{target}: already mounted")
        mount = Mount(target, HostBackend(source), read_only, label or str(Path(source).name))
        self._mounts[target] = mount
        return mount

    def mount_memory(self, point: str, *, read_only: bool = False,
                     label: str = "memory") -> Mount:
        target = normalize(point)
        if target in self._mounts:
            raise VfsError(f"{target}: already mounted")
        mount = Mount(target, MemoryBackend(), read_only, label)
        self._mounts[target] = mount
        return mount

    def unmount(self, point: str) -> Mount:
        target = normalize(point)
        if target not in self._mounts:
            raise VfsError(f"{target}: not mounted")
        prefix = "" if target == "/" else target + "/"
        if any(other.startswith(prefix) for other in self._mounts if other != target):
            raise VfsError(f"{target}: mounted children are still present")
        return self._mounts.pop(target)

    def resolve(self, path: str | Path, cwd: str = "/") -> Resolved:
        virtual = normalize(path, cwd)
        for mount in sorted(self._mounts.values(), key=lambda item: len(item.point), reverse=True):
            if mount.matches(virtual):
                return Resolved(virtual, mount, mount.relative(virtual))
        raise VfsError(f"{virtual}: no mount covers this path")

    def _operand(self, path: str | Path, cwd: str = "/", *,
                 write: bool = False) -> tuple[Resolved, str]:
        resolved = self.resolve(path, cwd)
        if write and resolved.mount.read_only:
            raise VfsError(f"{resolved.mount.point}: read-only mount")
        return resolved, resolved.relative

    def exists(self, path: str | Path, cwd: str = "/") -> bool:
        resolved, relative = self._operand(path, cwd)
        return resolved.mount.backend.exists(relative)

    def is_dir(self, path: str | Path, cwd: str = "/") -> bool:
        resolved, relative = self._operand(path, cwd)
        return resolved.mount.backend.is_dir(relative)

    def is_file(self, path: str | Path, cwd: str = "/") -> bool:
        resolved, relative = self._operand(path, cwd)
        return resolved.mount.backend.is_file(relative)

    def listdir(self, path: str | Path, cwd: str = "/") -> list[str]:
        resolved, relative = self._operand(path, cwd)
        return resolved.mount.backend.listdir(relative)

    def read_bytes(self, path: str | Path, cwd: str = "/") -> bytes:
        resolved, relative = self._operand(path, cwd)
        return resolved.mount.backend.read_bytes(relative)

    def read_text(self, path: str | Path, cwd: str = "/", *,
                  encoding: str = "utf-8") -> str:
        return self.read_bytes(path, cwd).decode(encoding, errors="replace")

    def write_bytes(self, path: str | Path, data: bytes, cwd: str = "/") -> None:
        resolved, relative = self._operand(path, cwd, write=True)
        resolved.mount.backend.write_bytes(relative, data)

    def write_text(self, path: str | Path, text: str, cwd: str = "/", *,
                   encoding: str = "utf-8") -> None:
        self.write_bytes(path, text.encode(encoding), cwd)

    def mkdir(self, path: str | Path, cwd: str = "/") -> None:
        resolved, relative = self._operand(path, cwd, write=True)
        resolved.mount.backend.mkdir(relative)

    def remove(self, path: str | Path, cwd: str = "/") -> None:
        resolved, relative = self._operand(path, cwd, write=True)
        if not relative:
            raise VfsError("cannot remove a mount root")
        resolved.mount.backend.remove(relative)

    def rmdir(self, path: str | Path, cwd: str = "/") -> None:
        resolved, relative = self._operand(path, cwd, write=True)
        if not relative:
            raise VfsError("cannot remove a mount root")
        resolved.mount.backend.rmdir(relative)


def mount_lines(vfs: Vfs) -> list[str]:
    """Stable text rows for ``mount`` / ``vfs`` listings."""
    if not vfs.mounts:
        return []
    rows = ["MOUNT       MODE  KIND    SOURCE"]
    for mount in vfs.mounts:
        rows.append(f"{mount.point:<11} {mount.mode:<5} {mount.kind:<7} {mount.source}")
    return rows


def mount_rows(vfs: Vfs) -> Iterable[tuple[str, str, str, str]]:
    for mount in vfs.mounts:
        yield mount.point, mount.mode, mount.kind, mount.source
