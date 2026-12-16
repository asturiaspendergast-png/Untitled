"""QAZ Terminal — one prompt, a full command sweep over QAZ Store.

Every command is declared in ``COMMAND_TABLE``. ``help`` is generated from that
table, and the tests call every entry. The terminal never runs a host shell:
each command calls a store app or a real persona/package API.
"""
from __future__ import annotations

import ast
import math
import operator
import shlex
from typing import Any, Callable

from .academy_app import AcademyAppError
from .math_app import MathAppError
from .personas import PersonaError
from .rpg import RpgError
from .store import StoreError

MAX_HISTORY = 200
MAX_INPUT = 2000


class TerminalError(ValueError):
    """A command line the terminal refuses."""


_BINARY = {
    ast.Add: operator.add,
    ast.Sub: operator.sub,
    ast.Mult: operator.mul,
    ast.Div: operator.truediv,
    ast.FloorDiv: operator.floordiv,
    ast.Mod: operator.mod,
    ast.Pow: operator.pow,
}
_UNARY = {ast.UAdd: operator.pos, ast.USub: operator.neg}
_CONSTANTS = {"pi": math.pi, "e": math.e, "tau": math.tau}
_FUNCTIONS: dict[str, Callable[..., Any]] = {
    "sqrt": lambda x: math.sqrt(x) if x >= 0 else _raise("sqrt needs a non-negative number"),
    "abs": abs,
    "round": round,
    "floor": math.floor,
    "ceil": math.ceil,
    "sin": math.sin,
    "cos": math.cos,
    "tan": math.tan,
    "log": lambda x: math.log(x) if x > 0 else _raise("log needs a positive number"),
    "ln": lambda x: math.log(x) if x > 0 else _raise("ln needs a positive number"),
    "log10": lambda x: math.log10(x) if x > 0 else _raise("log10 needs a positive number"),
    "exp": math.exp,
    "min": min,
    "max": max,
}


def _raise(message: str) -> Any:
    raise TerminalError(message)


def _calc_node(node: ast.AST) -> float | int:
    if isinstance(node, ast.Expression):
        return _calc_node(node.body)
    if isinstance(node, ast.Constant):
        if isinstance(node.value, bool) or not isinstance(node.value, (int, float)):
            raise TerminalError("only numbers are allowed")
        return node.value
    if isinstance(node, ast.Name):
        if node.id in _CONSTANTS:
            return _CONSTANTS[node.id]
        raise TerminalError(f"unknown name: {node.id}")
    if isinstance(node, ast.BinOp):
        fn = _BINARY.get(type(node.op))
        if fn is None:
            raise TerminalError("that operator is not allowed")
        left = _calc_node(node.left)
        right = _calc_node(node.right)
        if isinstance(node.op, ast.Pow) and abs(float(right)) > 1000:
            raise TerminalError("exponent is too large")
        return fn(left, right)
    if isinstance(node, ast.UnaryOp):
        fn = _UNARY.get(type(node.op))
        if fn is None:
            raise TerminalError("that unary operator is not allowed")
        return fn(_calc_node(node.operand))
    if isinstance(node, ast.Call):
        if not isinstance(node.func, ast.Name) or node.func.id not in _FUNCTIONS:
            raise TerminalError("that function is not allowed")
        if node.keywords:
            raise TerminalError("keyword arguments are not allowed")
        args = [_calc_node(arg) for arg in node.args]
        if len(args) > 4:
            raise TerminalError("too many arguments")
        return _FUNCTIONS[node.func.id](*args)
    raise TerminalError("that expression is not allowed")


def safe_calc(expression: str) -> float | int:
    """Evaluate one arithmetic expression with an allow-list. No eval()."""
    text = (expression or "").strip()
    if not text:
        raise TerminalError("usage: calc <expression>")
    if len(text) > 200:
        raise TerminalError("expression is too long (200 characters max)")
    try:
        tree = ast.parse(text.replace("^", "**"), mode="eval")
    except SyntaxError as error:
        raise TerminalError(f"cannot parse expression: {error.msg}") from error
    value = _calc_node(tree)
    if isinstance(value, complex) or not math.isfinite(float(value)):
        raise TerminalError("the result is not a finite number")
    return value


def _format_number(value: float | int) -> str:
    if isinstance(value, int):
        return str(value)
    rounded = round(float(value), 10)
    if rounded == int(rounded):
        return str(int(rounded))
    return f"{rounded:g}"


COMMAND_TABLE: tuple[dict[str, Any], ...] = (
    {
        "name": "help",
        "aliases": ("?",),
        "usage": "help [command]",
        "summary": "List every command, or show one command in detail.",
        "sample": "help",
        "method": "_cmd_help",
    },
    {
        "name": "clear",
        "aliases": ("cls",),
        "usage": "clear",
        "summary": "Clear the terminal transcript.",
        "sample": "clear",
        "method": "_cmd_clear",
    },
    {
        "name": "version",
        "aliases": ("ver",),
        "usage": "version",
        "summary": "Show the QAZ Store version and the wired package versions.",
        "sample": "version",
        "method": "_cmd_version",
    },
    {
        "name": "status",
        "aliases": (),
        "usage": "status",
        "summary": "Show store, persona and RPG status in one place.",
        "sample": "status",
        "method": "_cmd_status",
    },
    {
        "name": "store",
        "aliases": ("apps",),
        "usage": "store [section]",
        "summary": "List the store sections and the apps inside them.",
        "sample": "store",
        "method": "_cmd_store",
    },
    {
        "name": "open",
        "aliases": (),
        "usage": "open <app-id>",
        "summary": "Open a QAZ Store app in the unified window.",
        "sample": "open rpg",
        "method": "_cmd_open",
    },
    {
        "name": "calc",
        "aliases": (),
        "usage": "calc <expression>",
        "summary": "Evaluate a safe arithmetic expression.",
        "sample": "calc 2 + 2 * 3",
        "method": "_cmd_calc",
    },
    {
        "name": "qaz",
        "aliases": (),
        "usage": "qaz <message>",
        "summary": "Talk to QAZ AI through the real qaz_persona session.",
        "sample": "qaz hello, who are you?",
        "method": "_cmd_qaz",
    },
    {
        "name": "vera",
        "aliases": (),
        "usage": "vera <message>",
        "summary": "Ask Vera Bishop through the real vera_bishop front router.",
        "sample": "vera 12 km/h to m/s",
        "method": "_cmd_vera",
    },
    {
        "name": "personas",
        "aliases": ("ai",),
        "usage": "personas",
        "summary": "Show both personas, their versions and their separate memory scopes.",
        "sample": "personas",
        "method": "_cmd_personas",
    },
    {
        "name": "vera-tick",
        "aliases": (),
        "usage": "vera-tick [1-20]",
        "summary": "Run the real Vera Bishop tick loop and report the state.",
        "sample": "vera-tick 1",
        "method": "_cmd_vera_tick",
    },
    {
        "name": "rpg",
        "aliases": (),
        "usage": "rpg [status|new|zones|travel|explore|boss|attack|sever|root|cut|break|guard|potion|flee|save|load|saves|help]",
        "summary": "Play Rootless Sword, the QAZ RPG.",
        "sample": "rpg status",
        "method": "_cmd_rpg",
    },
    {
        "name": "academy",
        "aliases": (),
        "usage": "academy [stats|tracks|search <query>|lesson <id>|help]",
        "summary": "Use the QAZ Academy app (inside QAZ Store).",
        "sample": "academy stats",
        "method": "_cmd_academy",
    },
    {
        "name": "math",
        "aliases": (),
        "usage": "math [summary|list|gen <subject> [easy|medium|hard|mixed] [count]|help]",
        "summary": "Use the Math Generator app (inside QAZ Store).",
        "sample": "math summary",
        "method": "_cmd_math",
    },
    {
        "name": "history",
        "aliases": (),
        "usage": "history",
        "summary": "Show the recent terminal commands.",
        "sample": "history",
        "method": "_cmd_history",
    },
    {
        "name": "whoami",
        "aliases": (),
        "usage": "whoami",
        "summary": "Show the operator identity and the persona scope names.",
        "sample": "whoami",
        "method": "_cmd_whoami",
    },
    {
        "name": "echo",
        "aliases": (),
        "usage": "echo <text>",
        "summary": "Print text back.",
        "sample": "echo qaz",
        "method": "_cmd_echo",
    },
)

_BY_NAME = {entry["name"]: entry for entry in COMMAND_TABLE}
_ALIASES = {alias: entry["name"] for entry in COMMAND_TABLE for alias in entry["aliases"]}


def command_specs() -> list[dict[str, Any]]:
    return [
        {
            "name": entry["name"],
            "aliases": list(entry["aliases"]),
            "usage": entry["usage"],
            "summary": entry["summary"],
        }
        for entry in COMMAND_TABLE
    ]


class Terminal:
    """A command dispatcher bound to one ``QazRuntime``."""

    def __init__(self, runtime: Any) -> None:
        self.runtime = runtime
        self.history: list[str] = []

    def run(self, line: str) -> dict[str, Any]:
        text = (line or "").strip()
        if len(text) > MAX_INPUT:
            return {"ok": False, "output": f"error: command is too long ({MAX_INPUT} characters max)", "error": "too long"}
        if not text:
            return {"ok": False, "output": "error: type a command; use help", "error": "empty"}
        self.history.append(text)
        if len(self.history) > MAX_HISTORY:
            self.history = self.history[-MAX_HISTORY:]
        head, _, rest = text.partition(" ")
        key = head.casefold()
        name = key if key in _BY_NAME else _ALIASES.get(key)
        if name is None:
            close = [n for n in _BY_NAME if n.startswith(key[:2])][:4] if key else []
            hint = f" Did you mean: {', '.join(close)}?" if close else ""
            message = f"error: unknown command {head!r}.{hint} Use help."
            return {"ok": False, "output": message, "error": "unknown command"}
        entry = _BY_NAME[name]
        handler = getattr(self, entry["method"])
        try:
            result = handler(rest.strip())
        except (TerminalError, RpgError, PersonaError, AcademyAppError, MathAppError, StoreError) as error:
            return {"ok": False, "output": f"error: {error}", "error": str(error)}
        except Exception as error:  # keep the terminal alive on an unexpected fault
            return {"ok": False, "output": f"error: {type(error).__name__}: {error}", "error": str(error)}
        payload: dict[str, Any] = {"ok": True, "output": ""}
        if result:
            payload.update(result)
        return payload

    # ---- command handlers ------------------------------------------------------

    def _cmd_help(self, rest: str) -> dict[str, Any]:
        if rest:
            key = rest.split()[0].casefold()
            name = key if key in _BY_NAME else _ALIASES.get(key)
            if name is None:
                raise TerminalError(f"unknown command {rest.split()[0]!r}")
            entry = _BY_NAME[name]
            lines = [
                f"{entry['name']} — {entry['summary']}",
                f"usage: {entry['usage']}",
            ]
            if entry["aliases"]:
                lines.append("aliases: " + ", ".join(entry["aliases"]))
            return {"output": "\n".join(lines)}
        lines = ["QAZ Terminal — command registry", ""]
        for entry in COMMAND_TABLE:
            lines.append(f"  {entry['usage']:<78} {entry['summary']}")
        lines.append("")
        lines.append("Every app in QAZ Store is reachable here. Try: rpg new, academy search place value, math gen Algebra easy 2")
        return {"output": "\n".join(lines)}

    def _cmd_clear(self, rest: str) -> dict[str, Any]:
        return {"output": "", "clear": True}

    def _cmd_version(self, rest: str) -> dict[str, Any]:
        rt = self.runtime
        academy_version = "unavailable"
        math_version = "unavailable"
        try:
            academy_version = rt.academy.summary()["version"]
        except AcademyAppError:
            pass
        try:
            math_version = rt.math.summary()["version"]
        except MathAppError:
            pass
        return {
            "output": "\n".join(
                (
                    f"QAZ Store {rt.store.version}",
                    f"Rootless Sword {rt.rpg.state()['version']}",
                    f"QAZ Academy {academy_version}",
                    f"Math Generator {math_version}",
                )
            )
        }

    def _cmd_status(self, rest: str) -> dict[str, Any]:
        rt = self.runtime
        personas = rt.personas.status()
        state = rt.rpg.state()
        lines = [
            f"QAZ Store {rt.store.version} · {len(rt.store.apps())} apps · unified layout",
            f"QAZ AI: v{personas['qaz'].get('version', '?')} · scope {personas['qaz'].get('scope', '?')}",
            f"Vera Bishop: v{personas['vera'].get('version', '?')} · scope {personas['vera'].get('scope', '?')}",
            f"Rootless Sword: Lv {state['player']['level']} at {state['zone']['name']} · roots {state['player']['roots']}/5",
        ]
        try:
            academy = rt.academy.summary()["stats"]
            lines.append(f"QAZ Academy: {academy.get('tracks')} tracks · {academy.get('modules')} modules · {academy.get('lessons')} lessons")
        except AcademyAppError as error:
            lines.append(f"QAZ Academy: unavailable ({error})")
        try:
            math_s = rt.math.summary()
            lines.append(f"Math Generator: {math_s['subject_count']} subjects · node {'ready' if math_s['node_available'] else 'missing'}")
        except MathAppError as error:
            lines.append(f"Math Generator: unavailable ({error})")
        return {"output": "\n".join(lines)}

    def _cmd_store(self, rest: str) -> dict[str, Any]:
        catalog = self.runtime.store.catalog()
        wanted = rest.split()[0].casefold() if rest else None
        rows = catalog["sections"]
        if wanted:
            rows = [section for section in rows if section["id"] == wanted]
            if not rows:
                raise StoreError(f"unknown section {wanted!r}; sections: {', '.join(s['id'] for s in catalog['sections'])}")
        lines = [f"QAZ Store {catalog['version']}"]
        for section in rows:
            lines.append("")
            lines.append(f"[{section['title']}] — {section['note']}")
            for app in section["apps"]:
                lines.append(f"  {app['id']:<11} {app['name']}: {app['tagline']}")
        lines.append("")
        lines.append("Open an app with: open <app-id>")
        return {"output": "\n".join(lines)}

    def _cmd_open(self, rest: str) -> dict[str, Any]:
        if not rest:
            raise TerminalError("usage: open <app-id>")
        opened = self.runtime.store.open(rest.split()[0])
        app = opened["app"]
        return {
            "output": f"Opened {app['name']} ({app['id']}). {app['tagline']}",
            "open_app": app["id"],
            "data": opened,
        }

    def _cmd_calc(self, rest: str) -> dict[str, Any]:
        value = safe_calc(rest)
        return {"output": f"{rest} = {_format_number(value)}", "data": {"expression": rest, "value": value}}

    def _cmd_qaz(self, rest: str) -> dict[str, Any]:
        if not rest:
            raise TerminalError("usage: qaz <message>")
        reply = self.runtime.personas.ask_qaz(rest)
        data = reply.data
        detail = f"[QAZ · move {data['move']} · scope {data['scope']}"
        if data.get("citation"):
            detail += f" · cite {data['citation']}"
        if not data.get("allowed", True):
            detail += " · refused"
        detail += "]"
        return {"output": f"{reply.text}\n{detail}", "data": reply.to_dict()}

    def _cmd_vera(self, rest: str) -> dict[str, Any]:
        if not rest:
            raise TerminalError("usage: vera <message>")
        reply = self.runtime.personas.ask_vera(rest)
        data = reply.data
        detail = f"[Vera Bishop · route {data['route']} · {data['verification']} · scope {data['scope']}]"
        if data.get("citations"):
            detail += "\ncitations: " + ", ".join(data["citations"])
        return {"output": f"{reply.text}\n{detail}", "data": reply.to_dict()}

    def _cmd_personas(self, rest: str) -> dict[str, Any]:
        status = self.runtime.personas.status()
        qaz = status["qaz"]
        vera = status["vera"]
        lines = ["Personas"]
        if "error" in qaz:
            lines.append(f"  QAZ AI: unavailable — {qaz['error']}")
        else:
            state = qaz.get("state", {})
            lines.append(f"  QAZ AI: v{qaz['version']} · scope {qaz['scope']} · turns {state.get('turns')} · move {state.get('last_move') or 'none'}")
        if "error" in vera:
            lines.append(f"  Vera Bishop AI: unavailable — {vera['error']}")
        else:
            identity = vera.get("identity", {})
            lines.append(f"  Vera Bishop AI: v{vera['version']} · scope {vera['scope']} · {identity.get('name', 'Vera Bishop')} ({identity.get('pronouns', '')})")
        scopes = status["scopes"]
        lines.append(f"  Memory scopes: qaz={scopes['qaz']} · vera={scopes['vera']} · shared terminal={scopes['shared_terminal']}")
        return {"output": "\n".join(lines), "data": status}

    def _cmd_vera_tick(self, rest: str) -> dict[str, Any]:
        ticks = 1
        if rest:
            try:
                ticks = int(rest.split()[0])
            except ValueError as error:
                raise TerminalError("usage: vera-tick [1-20]") from error
        result = self.runtime.personas.vera_tick(ticks)
        lines = [f"Vera Bishop ticked {result['ticks']} time(s). Mood: {result['mood']}."]
        for report in result["reports"]:
            lines.append(f"  {report['summary']}")
            lines.append(f"    saw: {', '.join(report['attention'])}")
            lines.append(f"    did: {report['action']} -> {report['target']} ({report['reason']})")
        return {"output": "\n".join(lines), "data": result}

    def _cmd_rpg(self, rest: str) -> dict[str, Any]:
        game = self.runtime.rpg
        parts = shlex.split(rest) if rest else []
        sub = parts[0].casefold() if parts else "status"
        args = parts[1:]
        if sub in ("status", "look"):
            return {"output": game.status_text(), "data": {"rpg": game.state()}}
        if sub == "new":
            name = " ".join(args) if args else "Bladebearer"
            state = game.new_game(name)
            return {"output": f"New game: {state['player']['name']} at {state['zone']['name']}.\n{game.status_text()}", "data": {"rpg": state}}
        if sub == "zones":
            lines = ["Zones:"]
            for zone in game.state()["zones"]:
                mark = "cleared" if zone["cleared"] else ("open" if zone["unlocked"] else "locked")
                lines.append(f"  {zone['id']:<16} {zone['name']:<16} {mark:<8} boss: {zone['boss_name']}")
            lines.append("Travel with: rpg travel <zone-id>")
            return {"output": "\n".join(lines), "data": {"rpg": game.state()}}
        if sub == "travel":
            if not args:
                raise TerminalError("usage: rpg travel <zone-id>")
            result = game.travel(args[0])
            return {"output": "\n".join(result["lines"]), "data": result}
        if sub in ("explore", "boss"):
            result = game.explore() if sub == "explore" else game.challenge_boss()
            return {"output": "\n".join(result["lines"]), "data": result}
        if sub in ("attack", "sever", "root", "cut", "break", "guard", "potion", "flee"):
            result = game.action(sub)
            lines = list(result["lines"])
            battle = result["state"].get("battle")
            if battle:
                enemy = battle["enemy"]
                lines.append(f"[{enemy['name']} {battle['enemy_hp']}/{battle['enemy_max_hp']} · you {result['state']['player']['hp']}/{result['state']['player']['max_hp']} HP, {result['state']['player']['sp']}/{result['state']['player']['max_sp']} SP]")
            return {"output": "\n".join(lines), "data": result}
        if sub == "save":
            slot = args[0] if args else "1"
            result = game.save(slot)
            return {"output": result["text"], "data": result}
        if sub == "load":
            slot = args[0] if args else "1"
            result = game.load(slot)
            return {"output": result["text"] + "\n" + game.status_text(), "data": result}
        if sub == "saves":
            slots = game.saves()
            text = "Saves: " + (", ".join(str(slot) for slot in slots) if slots else "none")
            return {"output": text, "data": {"saves": slots}}
        if sub == "help":
            return {
                "output": "\n".join(
                    (
                        "Rootless Sword — commands",
                        "  rpg status | new [name] | zones | travel <zone-id>",
                        "  rpg explore | boss",
                        "  in battle: attack | sever | root | cut | break | guard | potion | flee",
                        "  rpg save [1-5] | load [1-5] | saves",
                    )
                )
            }
        raise TerminalError(f"unknown rpg subcommand {sub!r}; use 'rpg help'")

    def _cmd_academy(self, rest: str) -> dict[str, Any]:
        app = self.runtime.academy
        parts = shlex.split(rest) if rest else []
        sub = parts[0].casefold() if parts else "stats"
        args = parts[1:]
        if sub in ("stats", "summary"):
            summary = app.summary()
            stats = summary["stats"]
            lines = [
                f"QAZ Academy v{summary['version']} — {stats.get('tracks')} tracks · {stats.get('modules')} modules · {stats.get('lessons')} lessons · {stats.get('hours')} hours",
            ]
            for track in summary["tracks"]:
                lines.append(f"  {track['id']:<12} {track['title']:<14} {track['modules']} modules · {track['lessons']} lessons")
            lines.append("Try: academy search place value  ·  academy lesson MATH-L0-01-01")
            return {"output": "\n".join(lines), "data": summary}
        if sub == "tracks":
            summary = app.summary()
            lines = [f"  {t['id']:<12} {t['title']:<14} {t['modules']} modules · {t['lessons']} lessons" for t in summary["tracks"]]
            return {"output": "\n".join(lines), "data": {"tracks": summary["tracks"]}}
        if sub == "search":
            query = rest[len(parts[0]):].strip()
            if not query:
                raise TerminalError("usage: academy search <query>")
            results = app.search(query, top=5)
            if not results:
                return {"output": f"No lessons matched {query!r}.", "data": {"results": []}}
            lines = [f"{len(results)} result(s) for {query!r}:"]
            for row in results:
                lines.append(f"  {row['id']:<18} {row['title']} — {row.get('track_title', row.get('track', ''))} {row.get('level', '')}")
                lines.append(f"    {row.get('focus', '')}")
            return {"output": "\n".join(lines), "data": {"results": results}}
        if sub == "lesson":
            if not args:
                raise TerminalError("usage: academy lesson <lesson-id>")
            lesson = app.lesson(args[0])
            lines = [
                f"{lesson['id']} — {lesson['title']} ({lesson.get('minutes')} min)",
                f"track: {lesson.get('track_title')} · module: {lesson.get('module_title')}",
                f"focus: {lesson.get('focus')}",
            ]
            if lesson.get("deep_markdown") or lesson.get("deep"):
                body = lesson.get("deep_markdown") or lesson.get("deep") or ""
                lines.append("")
                lines.append(body[:4000])
                if len(body) > 4000:
                    lines.append("\n[truncated in terminal; open the Academy app for the full pack]")
            return {"output": "\n".join(lines), "data": {"lesson": lesson}}
        if sub == "help":
            return {
                "output": "\n".join(
                    (
                        "QAZ Academy — commands",
                        "  academy stats | tracks",
                        "  academy search <query>",
                        "  academy lesson <lesson-id>",
                    )
                )
            }
        # Bare words are a search: `academy place value`
        results = app.search(rest, top=5)
        lines = [f"{len(results)} result(s) for {rest!r}:"] + [
            f"  {row['id']:<18} {row['title']}" for row in results
        ]
        return {"output": "\n".join(lines), "data": {"results": results}}

    def _parse_math_gen(self, raw: str) -> tuple[str, str, int]:
        text = raw.strip()
        if not text:
            raise TerminalError("usage: math gen <subject> [easy|medium|hard|mixed] [count]")
        app = self.runtime.math
        names = sorted(app.subjects(), key=len, reverse=True)
        folded = text.casefold()
        subject: str | None = None
        tail = ""
        for name in names:
            if folded == name.casefold() or folded.startswith(name.casefold() + " "):
                subject = name
                tail = text[len(name):].strip()
                break
        if subject is None:
            try:
                tokens = shlex.split(text)
            except ValueError as error:
                raise TerminalError(f"cannot parse arguments: {error}") from error
            subject = tokens[0]
            tail = " ".join(tokens[1:])
        try:
            rest_tokens = shlex.split(tail) if tail else []
        except ValueError as error:
            raise TerminalError(f"cannot parse arguments: {error}") from error
        difficulty = rest_tokens[0] if rest_tokens else "easy"
        count = 3
        if len(rest_tokens) > 1:
            try:
                count = int(rest_tokens[1])
            except ValueError as error:
                raise TerminalError("count must be a number from 1 to 20") from error
        return subject, difficulty, count

    def _cmd_math(self, rest: str) -> dict[str, Any]:
        app = self.runtime.math
        parts = shlex.split(rest) if rest else []
        sub = parts[0].casefold() if parts else "summary"
        if sub in ("summary", "status"):
            summary = app.summary()
            text = (
                f"Math Generator v{summary['version']} — {summary['subject_count']} subjects "
                f"({summary['generated_subjects']} with templates, {summary['template_count']} templates) · "
                f"node {'ready' if summary['node_available'] else 'missing'}"
            )
            return {"output": text, "data": summary}
        if sub in ("list", "subjects"):
            names = app.subjects()
            lines = [f"{index}. {name}" for index, name in enumerate(names, start=1)]
            return {"output": "\n".join(lines), "data": {"subjects": names}}
        if sub == "gen":
            raw = rest[len(parts[0]):].strip()
            subject, difficulty, count = self._parse_math_gen(raw)
            result = app.generate(subject, difficulty=difficulty, count=count)
            lines = [f"{result['subject']} · {result['difficulty']} · {len(result['problems'])} problem(s)"]
            for index, problem in enumerate(result["problems"], start=1):
                lines.append(f"\n{index}. {problem['expr']}")
                for step in problem.get("steps", []):
                    lines.append(f"   - {step}")
                lines.append(f"   Answer: {problem['answer']}")
            return {"output": "\n".join(lines), "data": result}
        if sub == "help":
            return {
                "output": "\n".join(
                    (
                        "Math Generator — commands",
                        "  math summary | list",
                        "  math gen <subject> [easy|medium|hard|mixed] [1-20]",
                        '  example: math gen "Algebra — Quadratic Equations" easy 2',
                    )
                )
            }
        raise TerminalError(f"unknown math subcommand {sub!r}; use 'math help'")

    def _cmd_history(self, rest: str) -> dict[str, Any]:
        if not self.history:
            return {"output": "No commands yet."}
        lines = [f"{index:>3}  {line}" for index, line in enumerate(self.history[-30:], start=1)]
        return {"output": "\n".join(lines)}

    def _cmd_whoami(self, rest: str) -> dict[str, Any]:
        status = self.runtime.personas.status()
        scopes = status["scopes"]
        lines = [
            f"you: operator (local, offline-first)",
            f"store: QAZ Store {self.runtime.store.version}",
            f"persona scopes: qaz={scopes['qaz']} · vera={scopes['vera']}",
            f"shared terminal: {scopes['shared_terminal']} · separate memory: True",
        ]
        return {"output": "\n".join(lines)}

    def _cmd_echo(self, rest: str) -> dict[str, Any]:
        return {"output": rest}
