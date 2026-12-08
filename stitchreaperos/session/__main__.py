"""Launch the Python session service and the Godot shell."""
from __future__ import annotations

import argparse
import os
import shutil
import subprocess
import sys
import threading
from pathlib import Path

from .server import SessionServer

DEFAULT_SCENE = "res://os/scenes/session.tscn"


def project_root() -> Path:
    return Path(__file__).resolve().parents[2] / "vera_bishop" / "limbs" / "godot_project"


def find_godot() -> str | None:
    configured = os.environ.get("GODOT", "").strip()
    if configured:
        return configured
    return shutil.which("godot4") or shutil.which("godot")


def godot_command(executable: str, project: Path, scene: str = DEFAULT_SCENE) -> list[str]:
    return [str(executable), "--path", str(project), scene]


def _parser() -> argparse.ArgumentParser:
    parser = argparse.ArgumentParser(
        prog="stitch-session",
        description="Run the StitchReaperOS session service and Godot shell.",
    )
    parser.add_argument("--home", type=Path, default=None,
                        help="session home (default: $STITCHREAPEROS_HOME)")
    parser.add_argument("--skip-boot", action="store_true",
                        help="start at the login screen")
    parser.add_argument("--vera", action="store_true",
                        help="enable the opt-in Vera panel (default: off)")
    parser.add_argument("--vera-3d", action="store_true",
                        help="also start the opt-in 3D body feed (implies --vera)")
    parser.add_argument("--launch-godot", action="store_true",
                        help="launch the Godot shell (the default unless --no-godot)")
    parser.add_argument("--no-godot", action="store_true",
                        help="serve the session without starting Godot")
    parser.add_argument("--godot", default=None, metavar="PATH",
                        help="Godot executable (default: $GODOT, godot4, godot)")
    parser.add_argument("--scene", default=DEFAULT_SCENE,
                        help="Godot scene to run")
    parser.add_argument("--doctor", action="store_true",
                        help="check the endpoint and explain any failure, then exit")
    return parser


def main(argv: list[str] | None = None) -> int:
    args = _parser().parse_args(argv)
    if args.doctor:
        from .doctor import diagnose, failed, report_lines

        checks = diagnose(args.home)
        for line in report_lines(checks):
            print(line)
        return 0 if not failed(checks) else 1
    server = SessionServer(
        home=args.home,
        skip_boot=args.skip_boot,
        enable_vera=args.vera or args.vera_3d,
        enable_vera_3d=args.vera_3d,
    )
    try:
        server.start()
    except RuntimeError as exc:
        print(f"stitch-session: {exc}", file=sys.stderr)
        return 1

    if args.no_godot:
        print(f"session endpoint: {server.endpoint_path}", flush=True)
        try:
            server.serve_forever()
        except KeyboardInterrupt:
            pass
        finally:
            server.stop()
        return 0

    executable = args.godot or find_godot()
    if not executable:
        print("Godot 4.3 not found; install it or set GODOT to its executable.",
              file=sys.stderr)
        server.stop()
        return 2

    command = godot_command(executable, project_root(), args.scene)
    env = os.environ.copy()
    env["STITCHREAPEROS_HOME"] = str(server.store.home)
    env["STITCHREAPEROS_ENDPOINT"] = str(server.endpoint_path)
    if args.vera or args.vera_3d:
        env["STITCHREAPEROS_VERA"] = "1"
    if args.vera_3d:
        env["STITCHREAPEROS_VERA_3D"] = "1"
        env["STITCHREAPEROS_VERA_BRIDGE_PORT"] = "8765"
    thread = threading.Thread(target=server.serve_forever, daemon=True,
                              name="stitch-session-server")
    thread.start()
    try:
        child = subprocess.Popen(command, env=env, stdin=subprocess.DEVNULL)
    except OSError as exc:
        print(f"could not start Godot: {exc}", file=sys.stderr)
        server.stop()
        return 2

    try:
        code = child.wait()
    except KeyboardInterrupt:
        child.terminate()
        try:
            child.wait(timeout=5.0)
        except subprocess.TimeoutExpired:
            child.kill()
            child.wait()
        code = 0
    finally:
        server.stop()
    return code


if __name__ == "__main__":
    raise SystemExit(main())
