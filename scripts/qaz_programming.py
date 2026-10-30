"""QAZ Academy Programming track.

The v2.3 CI-02 pack is treated as a historical candidate baseline, not copied.
Every file example here uses an isolated temporary directory, and the validator
refuses relative-path write/delete examples.
"""

from __future__ import annotations

from typing import Any

from qaz_common import TRACK_COLOURS, finalize, lesson, module, wire_prerequisites

SAFE_FILE_CODE = '''from pathlib import Path
import tempfile

with tempfile.TemporaryDirectory() as workspace:
    target = Path(workspace) / "note.txt"
    target.write_text("isolated write\\n", encoding="utf-8")
    text = target.read_text(encoding="utf-8")
    print(text.strip())
# The directory and its contents are removed when the with-block exits.
'''

SAFE_UNITTEST_CODE = '''def normalise_name(value: str) -> str:
    return " ".join(value.split()).title()

assert normalise_name("  ada   lovelace ") == "Ada Lovelace"
assert normalise_name("") == ""
print("boundary checks passed")
'''

SAFE_JSON_CODE = '''import json
from pathlib import Path
import tempfile

record = {"learner": "candidate", "mastery": 3, "evidence": ["lab-01"]}

with tempfile.TemporaryDirectory() as workspace:
    path = Path(workspace) / "progress.json"
    path.write_text(json.dumps(record, indent=2), encoding="utf-8")
    restored = json.loads(path.read_text(encoding="utf-8"))

assert restored == record
print("round-trip verified")
'''

SAFE_SQL_CODE = '''import sqlite3

connection = sqlite3.connect(":memory:")
connection.execute(
    "CREATE TABLE evidence (id INTEGER PRIMARY KEY, lesson TEXT NOT NULL, score INTEGER)"
)
connection.execute("INSERT INTO evidence (lesson, score) VALUES (?, ?)", ("PROG-L2-04-01", 4))
rows = connection.execute("SELECT lesson, score FROM evidence").fetchall()
assert rows == [("PROG-L2-04-01", 4)]
connection.close()
print("transactional in-memory check passed")
'''

SAFE_SERVER_CODE = '''from http.server import BaseHTTPRequestHandler, HTTPServer

class Handler(BaseHTTPRequestHandler):
    def do_GET(self):
        body = b"QAZ lab server: reachable\\n"
        self.send_response(200)
        self.send_header("Content-Type", "text/plain; charset=utf-8")
        self.send_header("Content-Length", str(len(body)))
        self.end_headers()
        self.wfile.write(body)

# Bind loopback only; stop with Ctrl+C.
HTTPServer(("127.0.0.1", 8080), Handler).serve_forever()
'''

SAFE_SOCKET_CODE = '''import socket

with socket.socket(socket.AF_INET, socket.SOCK_STREAM) as server:
    server.bind(("127.0.0.1", 0))  # port 0 asks the OS for a free loopback port
    server.listen(1)
    host, port = server.getsockname()
    print(f"listening on {host}:{port}")
'''

SAFE_ASYNC_CODE = '''import asyncio

async def fetch(name: str, delay: float) -> str:
    await asyncio.sleep(delay)
    return f"{name} ready"

async def main() -> None:
    results = await asyncio.gather(
        fetch("alpha", 0.02),
        fetch("beta", 0.01),
    )
    print(results)

asyncio.run(main())
'''

SAFE_ML_CODE = '''from statistics import mean

def train_threshold(examples: list[tuple[float, int]]) -> float:
    positives = [x for x, label in examples if label == 1]
    negatives = [x for x, label in examples if label == 0]
    if not positives or not negatives:
        raise ValueError("need both classes")
    return (mean(positives) + mean(negatives)) / 2

threshold = train_threshold([(0.1, 0), (0.2, 0), (0.8, 1), (0.9, 1)])
assert 0.4 < threshold < 0.6
print(f"threshold={threshold:.2f}")
'''

SAFE_HASH_CODE = '''import hashlib
import hmac

payload = b"qaz-lab-payload"
key = b"teaching-key-not-for-production"
digest = hashlib.sha256(payload).hexdigest()
tag = hmac.new(key, payload, hashlib.sha256).hexdigest()
tampered = payload[:-1] + b"X"
tampered_tag = hmac.new(key, tampered, hashlib.sha256).hexdigest()
assert hmac.compare_digest(tag, tampered_tag) is False
print(f"sha256={digest}")
print("tamper detected; do not use this teaching key in production")
'''


def _insert_after(modules: list[dict[str, Any]], target_id: str, additions: list[dict[str, Any]]) -> None:
    for index, item in enumerate(modules):
        if item["id"] == target_id:
            modules[index + 1:index + 1] = additions
            return
    raise ValueError(f"insertion target not found: {target_id}")


def build() -> dict[str, Any]:
    modules: list[dict[str, Any]] = []

    # ------------------------------------------------------------------ L0
    modules.append(module(
        "PROG-L0-01", "Algorithms and Sequence", "L0", "computational-thinking",
        "A program is an ordered procedure precise enough for a machine and clear enough for a human to audit.",
        [
            "Write an algorithm as ordered steps.",
            "Trace a procedure and predict its output.",
            "Find the first step where a broken procedure diverges.",
            "Explain why order matters.",
        ],
        "Write a ten-step routine for a daily task, then swap two steps and document the failure.",
        "A procedure, a trace table, a deliberately broken variant and a repair note.",
        ["cs2023", "python-docs"],
        [
            lesson("PROG-L0-01", 1, "Everyday Algorithms",
                   "An algorithm is a finite, ordered, unambiguous procedure that transforms an input into an output.",
                   "Write an algorithm for making tea, then mark the input, the output and the decision points.",
                   "A numbered algorithm with input/output/decision labels.",
                   minutes=35, tags=["algorithms", "sequence"]),
            lesson("PROG-L0-01", 2, "Pseudocode and Trace Tables",
                   "Pseudocode removes syntax so the logic can be inspected; a trace table makes execution visible.",
                   "Convert a five-line pseudocode routine into a trace table for three inputs.",
                   "A trace table with every variable value at every step.",
                   minutes=40, tags=["pseudocode", "tracing"]),
            lesson("PROG-L0-01", 3, "Find the First Broken Step",
                   "Debugging is a search for the earliest divergence between expected and actual state.",
                   "Receive a broken routine, predict the output, then find and repair the first faulty step.",
                   "A prediction, a trace and a repair that restores the expected output.",
                   minutes=40, tags=["debugging", "tracing"],
                   deep="qaz_academy/lessons/programming/PROG-L0-01-03.md"),
        ],
    ))

    modules.append(module(
        "PROG-L0-02", "Patterns and Abstraction", "L0", "computational-thinking",
        "Decomposition makes a problem small enough to solve; abstraction removes detail that does not change the answer.",
        [
            "Break a problem into independent subproblems.",
            "Recognise a repeated pattern across examples.",
            "Name an abstraction and state what it hides.",
            "Generalise a solution without overfitting.",
        ],
        "Build three different towers from the same ten blocks and write the one rule that generates all three.",
        "A rule, three examples and one counterexample that breaks the rule.",
        ["cs2023", "python-docs"],
        [
            lesson("PROG-L0-02", 1, "Decomposition",
                   "A good decomposition produces pieces that can be tested and understood separately.",
                   "Break “plan a class trip” into five subproblems and draw the dependency arrows.",
                   "A decomposition diagram and a note on which piece is riskiest.",
                   minutes=35, tags=["decomposition", "planning"]),
            lesson("PROG-L0-02", 2, "Pattern Recognition",
                   "A pattern is a claim that two situations share a structure worth reusing.",
                   "Find the shared pattern in three number or shape sequences, then state the next item.",
                   "Three pattern claims with one counterexample tested.",
                   minutes=35, tags=["patterns", "generalisation"]),
            lesson("PROG-L0-02", 3, "Abstraction and What It Hides",
                   "Every abstraction is a trade: it removes detail to make a problem tractable, and that removed detail can matter.",
                   "Design a simple map abstraction for a school and list two details it hides.",
                   "An abstraction, a use case and a failure case caused by the hidden detail.",
                   minutes=40, tags=["abstraction", "modelling"]),
        ],
    ))

    modules.append(module(
        "PROG-L0-03", "Data and Representation", "L0", "data",
        "Computers do not store meaning; they store representations, and every representation has a range, a precision and a failure mode.",
        [
            "Represent small numbers in binary.",
            "Choose a variable type for a stated purpose.",
            "Explain how text is encoded as numbers.",
            "Identify one limitation of a representation.",
        ],
        "Encode a short word in ASCII/Unicode, decode a partner's hex string, and explain one character that does not fit ASCII.",
        "A binary/hex worksheet and a one-paragraph representation-limits note.",
        ["cs2023", "unicode", "python-docs"],
        [
            lesson("PROG-L0-03", 1, "Binary and Place Value",
                   "Binary is base-2 place value; each position represents a power of two.",
                   "Convert five numbers between binary and decimal, then add two binary numbers.",
                   "A conversion table with the place-value columns shown.",
                   minutes=40, tags=["binary", "number-systems"]),
            lesson("PROG-L0-03", 2, "Variables and Types",
                   "A type is a contract about representation, operations and valid values.",
                   "Choose a type for six values and test one choice that fails at a boundary.",
                   "A type table and a boundary failure example.",
                   minutes=40, tags=["types", "variables"]),
            lesson("PROG-L0-03", 3, "Encoding Text and Images",
                   "Text and images are numbers plus an agreed convention; change the convention and the meaning changes.",
                   "Encode your initials in code points, then describe how one pixel's colour is represented.",
                   "A code-point list and a three-channel colour explanation.",
                   minutes=40, tags=["encoding", "unicode"]),
        ],
    ))

    modules.append(module(
        "PROG-L0-04", "First Programs", "L0", "programming",
        "A first program is a complete input–process–output loop, not a collection of syntax exercises.",
        [
            "Build a program from input, process and output.",
            "Use a block or text environment to express a sequence.",
            "Test a program with normal and boundary inputs.",
            "Explain what the program does without reading the code.",
        ],
        "Build a number-guessing game with a secret number, a limited number of guesses and clear win/lose messages.",
        "The program, three test runs and a short explanation of the game loop.",
        ["python-docs", "cs2023"],
        [
            lesson("PROG-L0-04", 1, "Input, Process, Output",
                   "The input–process–output frame is the smallest complete program design.",
                   "Design and run a program that asks for a name and prints a greeting with a character count.",
                   "The program and three runs with different names.",
                   minutes=45, tags=["program", "input-output"]),
            lesson("PROG-L0-04", 2, "Blocks and Text",
                   "Blocks make structure visible; text makes precision visible. Both are programming.",
                   "Recreate the same three-step interaction in a block environment and in Python.",
                   "Both versions and a note on which was easier to debug.",
                   minutes=45, tags=["scratch", "python"]),
            lesson("PROG-L0-04", 3, "Guessing-Game Mini-Project",
                   "A game loop combines state, comparison, feedback and termination.",
                   "Build a number-guessing game with five guesses and feedback after every attempt.",
                   "The program, a test log and one improvement for a second version.",
                   minutes=50, tags=["project", "loops"],
                   deep="qaz_academy/lessons/programming/PROG-L0-04-03.md"),
        ],
    ))

    # ------------------------------------------------------------------ L1
    modules.append(module(
        "PROG-L1-01", "Python: Values and Control", "L1", "python",
        "Python programs are built from values, expressions and control flow; mastery means predicting behaviour before running it.",
        [
            "Use Python's core types and operators correctly.",
            "Write conditionals with complete branch coverage.",
            "Choose between for and while loops.",
            "Trace a loop's state across iterations.",
        ],
        "Write a grade classifier with explicit boundary tests, then trace it for scores 59, 60, 89 and 90.",
        "The program, a boundary table and a trace for each boundary.",
        ["python-docs", "cs2023"],
        [
            lesson("PROG-L1-01", 1, "Types and Operators",
                   "Operators are type-specific; the same symbol can mean different things for different values.",
                   "Test +, -, *, /, //, %, and ** on integers, floats and strings; record one surprising result.",
                   "An operator table and a note on one type error.",
                   minutes=45, tags=["python", "types"]),
            lesson("PROG-L1-01", 2, "Conditionals and Boundary Cases",
                   "A conditional is only correct if its boundaries are correct.",
                   "Write a grade classifier, then test exactly the values at every boundary.",
                   "The program and a boundary test table with expected and actual results.",
                   minutes=50, tags=["python", "conditionals"]),
            lesson("PROG-L1-01", 3, "Loops and Accumulators",
                   "A loop needs an invariant: the statement that stays true after every iteration.",
                   "Write a loop that sums even numbers to 100 and state its invariant.",
                   "The program, the invariant and a trace of the first three iterations.",
                   minutes=50, tags=["python", "loops"]),
            lesson("PROG-L1-01", 4, "Numeric Precision",
                   "Binary floating point cannot represent every decimal fraction exactly; comparing and accumulating money-like values needs a deliberate numeric type.",
                   "Show that 0.1 + 0.2 is not 0.3, then recompute a five-item total with Decimal at two places and a tolerance-based comparison.",
                   "A float-versus-Decimal transcript, a table of the absolute error at each step and a written rule for when each type is acceptable.",
                   minutes=60, tags=["python", "numbers", "precision"],
                   why="A total that is wrong in the last cent is a bug even when every line looks correct; the error comes from the representation, not from the arithmetic.",
                   example="0.1 + 0.2 prints 0.30000000000000004 because each literal is stored as the nearest binary fraction. Decimal('0.1') + Decimal('0.2') is exactly Decimal('0.3'), while round(2.675, 2) gives 2.67 because 2.675 is stored just below the midpoint.",
                   terms=[("binary floating point", "a base-2 representation with a fixed number of significant bits, so most decimal fractions are approximate"), ("rounding mode", "the rule that decides which representable value an inexact result becomes"), ("tolerance", "the largest difference between two values that a comparison will still accept")],
                   code="""from decimal import Decimal\nimport math\n\nprint(0.1 + 0.2 == 0.3)                 # False\nprint(Decimal('0.1') + Decimal('0.2'))  # 0.3\nprint(math.isclose(0.1 + 0.2, 0.3))     # True, within tolerance\n\nunit = Decimal('0.10')\ntotal = sum((unit for _ in range(3)), Decimal('0'))\nprint(total == Decimal('0.30'))         # exact, unlike float\n"""),
        ],
    ))

    modules.append(module(
        "PROG-L1-02", "Python: Functions and Data", "L1", "python",
        "Functions turn repeated code into named contracts; data structures turn separate values into a shape that can be operated on.",
        [
            "Define functions with clear inputs and outputs.",
            "Explain local scope and avoid hidden state.",
            "Use lists, tuples and dictionaries for the right purpose.",
            "Import and use a standard-library module.",
        ],
        "Build a small vocabulary quiz that stores questions in a dictionary and scores answers in a function.",
        "The program, a function contract table and three test runs including an empty quiz.",
        ["python-docs", "cs2023"],
        [
            lesson("PROG-L1-02", 1, "Functions and Scope",
                   "A function's signature is a contract; its local names should not leak into the caller.",
                   "Write three functions with one input and one output, then demonstrate a scope error.",
                   "The functions, a call log and a short scope explanation.",
                   minutes=50, tags=["python", "functions"]),
            lesson("PROG-L1-02", 2, "Lists, Tuples and Dictionaries",
                   "The choice of container encodes what the program needs: order, uniqueness, lookup or immutability.",
                   "Model a small inventory in a list, a set and a dictionary, then choose one and justify it.",
                   "Three models and a written trade-off.",
                   minutes=50, tags=["python", "data-structures"]),
            lesson("PROG-L1-02", 3, "Modules and Imports",
                   "Imports are dependencies; every import adds a surface the program must trust.",
                   "Use pathlib, random and statistics in one script and list what each dependency provides.",
                   "A script and a dependency table with one standard-library alternative considered.",
                   minutes=45, tags=["python", "modules"]),
            lesson("PROG-L1-02", 4, "Recursion and Base Cases",
                   "A recursive function solves a problem by calling itself on a smaller input; it is correct only when a base case is reached and every call makes measurable progress.",
                   "Write recursive and iterative versions of a countdown and a tree-depth function, then remove the base case deliberately and explain the failure.",
                   "Both implementations, a call trace three levels deep and the traceback from the version with no base case.",
                   minutes=60, tags=["python", "recursion", "control-flow"],
                   why="Recursion is the natural shape for trees, grammars and divide-and-conquer; without a base case and a shrinking argument it is an infinite loop with a friendlier name.",
                   example="depth(node) calls depth on each child and returns 1 plus the largest child depth, with 0 for a leaf. Delete the leaf case and Python raises RecursionError after about a thousand frames; the default limit is a safety net, not a design budget.",
                   terms=[("base case", "the input for which the function returns without calling itself"), ("recursive case", "the branch that calls the function on a strictly smaller input"), ("call stack", "the record of active calls and their local state"), ("recursion limit", "the interpreter's cap on nested frames, which turns runaway recursion into an error")],
                   code="""def depth(node):\n    if not node.children:          # base case\n        return 0\n    return 1 + max(depth(child) for child in node.children)\n\ndef countdown(n):\n    if n <= 0:\n        return []\n    return [n] + countdown(n - 1)\n\nprint(countdown(3))  # [3, 2, 1]\n"""),
            lesson("PROG-L1-02", 5, "Pure and Impure Functions",
                   "A pure function's output depends only on its arguments and it changes nothing outside itself; naming the impurity is what makes caching, testing and concurrency tractable.",
                   "Classify ten functions as pure, read-only impure or mutating, then rewrite one mutating function as a pure core with a thin shell around it.",
                   "The classification table, both versions of the rewritten function and tests showing the pure core never touches shared state.",
                   minutes=60, tags=["python", "functions", "design"],
                   why="A pure function can be tested from its arguments alone and reused without hidden coupling; an impure one can only be tested against the world it reaches into.",
                   example="sorted(items) returns a new list and is pure; items.sort() mutates and returns None. A function that reads the clock is impure even when it takes no arguments, because the same call can return a different value.",
                   terms=[("pure function", "a function whose result depends only on its arguments and which has no observable side effects"), ("side effect", "a change outside the function's return value, such as mutation, I/O or a clock read"), ("referential transparency", "the property that an expression can be replaced by its value without changing the program")],
                   code="""def add_item_pure(items, item):\n    return items + [item]          # new list, input untouched\n\ndef add_item_impure(items, item):\n    items.append(item)             # caller's list changes\n    return None\n\noriginal = [1, 2]\nprint(add_item_pure(original, 3), original)  # [1, 2, 3] [1, 2]\n"""),
        ],
    ))

    modules.append(module(
        "PROG-L1-03", "Python: Files and Errors", "L1", "python",
        "File operations are consequential: they touch the learner's real machine, so isolation and cleanup are part of correctness.",
        [
            "Read and write files inside an isolated temporary directory.",
            "Catch specific exceptions and preserve the cause.",
            "Round-trip JSON and CSV data.",
            "Explain why relative-path writes are unsafe in examples.",
        ],
        "Build a notes program that writes JSON only inside a temporary workspace and proves cleanup afterward.",
        "The program, a test proving the directory is gone, and a short unsafe-pattern analysis.",
        ["python-docs", "nist-ssdf"],
        [
            lesson("PROG-L1-03", 1, "Isolated File I/O",
                   "A file example must never assume the caller's current directory is disposable.",
                   "Run the safe temporary-directory example, then rewrite it to use pathlib and verify cleanup.",
                   "The running script plus proof that the workspace no longer exists.",
                   minutes=55, tags=["python", "files", "safety"], code=SAFE_FILE_CODE),
            lesson("PROG-L1-03", 2, "Exceptions and Causes",
                   "Catch only what you can handle; re-raise or chain what you cannot.",
                   "Trigger three exceptions, catch two specifically, and let one propagate with a clear message.",
                   "The script and an exception table naming the handled and unhandled cases.",
                   minutes=50, tags=["python", "exceptions"]),
            lesson("PROG-L1-03", 3, "JSON and CSV Round-Trip",
                   "Serialisation is a contract; a round-trip test proves the contract holds for the data you actually use.",
                   "Write a record to JSON and CSV, read both back and compare with the original.",
                   "The round-trip script and a diff table showing any type changes.",
                   minutes=50, tags=["python", "json", "csv"], code=SAFE_JSON_CODE),
        ],
    ))

    modules.append(module(
        "PROG-L1-04", "Testing and Craft", "L1", "testing",
        "A test is an executable claim about behaviour; a good test suite records the boundaries and the failure paths, not only the happy path.",
        [
            "Write assertions for normal, boundary and failure cases.",
            "Use unittest or pytest to organise tests.",
            "Debug from a failing test rather than guessing.",
            "Package a small CLI with a README and exit codes.",
        ],
        "Turn the vocabulary quiz into a tested CLI with at least nine tests across three categories.",
        "The CLI, the test suite, a coverage note and a README a stranger can follow.",
        ["python-docs", "nist-ssdf", "cs2023"],
        [
            lesson("PROG-L1-04", 1, "Assertions and Boundaries",
                   "An assertion turns an expected behaviour into a failure that cannot be ignored.",
                   "Write normal, boundary and failure assertions for a name-normalising function.",
                   "The test file and a table mapping each assertion to a risk.",
                   minutes=50, tags=["testing", "assertions"], code=SAFE_UNITTEST_CODE),
            lesson("PROG-L1-04", 2, "Debugging from a Failure",
                   "A failing test is evidence; the first task is to locate the smallest reproduction.",
                   "Take a failing test, reduce it to three lines and repair the cause without weakening the assertion.",
                   "The reduced reproduction, the repair and the passing suite.",
                   minutes=50, tags=["debugging", "testing"]),
            lesson("PROG-L1-04", 3, "CLI Mini-Project",
                   "A CLI is an interface contract: arguments, output, exit status and documentation must agree.",
                   "Package the quiz as a CLI with --help, a non-zero failure exit and a README.",
                   "The package, a command transcript and an exit-status test.",
                   minutes=60, tags=["project", "cli"],
                   deep="qaz_academy/lessons/programming/PROG-L1-04-03.md"),
            lesson("PROG-L1-04", 4, "Test Doubles and Fixtures",
                   "A test double stands in for a dependency so a test can control time, failure and cost; a fixture builds the state a test needs and tears it down.",
                   "Test a function that charges a payment gateway without touching the network, using one stub for success, one stub for timeout and a spy that records its calls.",
                   "The test file, the double definitions, a passing run and one assertion that would fail if the double were removed.",
                   minutes=60, tags=["testing", "doubles", "fixtures"],
                   why="A test that needs the network is slow, flaky and sometimes unsafe; a double makes a failure mode reachable that production rarely produces on demand.",
                   example="A Clock protocol with now(). The real implementation returns time.time(); the fake returns a fixed instant, so an expiry test is deterministic instead of waiting an hour or sleeping.",
                   terms=[("test double", "a stand-in object that replaces a real dependency inside a test"), ("stub", "a double that returns prepared answers without recording how it was used"), ("spy", "a double that records calls so the test can assert on them"), ("fixture", "setup and teardown code that puts the system into a known state for a test")],
                   code="""class FakeGateway:\n    def __init__(self, fail=False):\n        self.fail = fail\n        self.calls = []\n\n    def charge(self, cents):\n        self.calls.append(cents)\n        if self.fail:\n            raise TimeoutError(\"gateway timed out\")\n        return \"ok\"\n\ndef take_payment(gateway, cents):\n    return gateway.charge(cents)\n\nspy = FakeGateway()\nassert take_payment(spy, 500) == \"ok\"\nassert spy.calls == [500]\n"""),
        ],
    ))

    # ------------------------------------------------------------------ L2
    modules.append(module(
        "PROG-L2-01", "Data Structures and Complexity", "L2", "data-structures",
        "Choosing a data structure is choosing which operations are cheap and which are expensive.",
        [
            "Implement a stack and a queue.",
            "Use sets and maps for membership and lookup.",
            "Estimate time complexity from a loop structure.",
            "Choose a structure from an access pattern.",
        ],
        "Benchmark list search, set membership and dictionary lookup on 100,000 items, then explain the difference.",
        "A benchmark script, a results table and a complexity explanation that matches the measurements.",
        ["python-docs", "cs2023"],
        [
            lesson("PROG-L2-01", 1, "Stacks and Queues",
                   "A stack is last-in-first-out; a queue is first-in-first-out. The discipline is the structure.",
                   "Implement both with lists and with collections.deque, then test the same sequence.",
                   "Two implementations, a shared test suite and a performance note.",
                   minutes=55, tags=["data-structures", "stack", "queue"]),
            lesson("PROG-L2-01", 2, "Sets and Maps",
                   "A set answers membership; a map answers lookup by key. Both trade memory for speed.",
                   "Deduplicate a word list with a set and count frequencies with a dictionary.",
                   "The script and a table of the operations each structure makes cheap.",
                   minutes=50, tags=["sets", "dictionaries"]),
            lesson("PROG-L2-01", 3, "Complexity from Loops",
                   "Complexity is a claim about growth, not a stopwatch reading.",
                   "Classify five functions by their loop structure, then confirm one with a measurement.",
                   "A classification table and one measured growth plot or table.",
                   minutes=55, tags=["complexity", "analysis"]),
        ],
    ))

    modules.append(module(
        "PROG-L2-02", "Object-Oriented Design", "L2", "design",
        "Objects bundle state and behaviour; good design keeps the boundary small enough to reason about.",
        [
            "Define a class with a clear invariant.",
            "Use composition before inheritance.",
            "Apply encapsulation to protect invariants.",
            "Use dataclasses or protocols for lightweight contracts.",
        ],
        "Model a library loan system with three classes, one invariant each and a test that tries to break each invariant.",
        "The model, an invariant table and three adversarial tests.",
        ["python-docs", "cs2023"],
        [
            lesson("PROG-L2-02", 1, "Classes and Invariants",
                   "An invariant is a statement that must remain true for every valid object.",
                   "Write a BankAccount class whose balance cannot go negative without an explicit overdraft rule.",
                   "The class, its invariant and two tests that attempt to violate it.",
                   minutes=55, tags=["oop", "invariants"]),
            lesson("PROG-L2-02", 2, "Composition over Inheritance",
                   "Inheritance couples a subclass to its parent's implementation; composition couples it to a smaller interface.",
                   "Refactor an inheritance hierarchy into composition and list what became easier to change.",
                   "Both versions and a change-impact note.",
                   minutes=55, tags=["oop", "composition"]),
            lesson("PROG-L2-02", 3, "Dataclasses and Protocols",
                   "A dataclass removes boilerplate; a protocol describes behaviour without forcing a base class.",
                   "Replace a hand-written record class with a dataclass and define a protocol for its storage backend.",
                   "The refactor and a test using two different protocol implementations.",
                   minutes=55, tags=["python", "typing"]),
            lesson("PROG-L2-02", 4, "State Machines and Transitions",
                   "A state machine names a finite set of states and the legal transitions between them; anything absent from the table is refused rather than silently allowed.",
                   "Model an order as draft, submitted, paid, shipped and delivered with one cancellation path, implement the transition table and refuse an illegal jump with a raised error.",
                   "The state diagram, the transition table, the implementation and tests for one legal and one illegal transition out of every state.",
                   minutes=60, tags=["design", "state-machine", "invariants"],
                   why="Boolean flags multiply into impossible combinations; an explicit table makes those states unrepresentable and the refusals testable.",
                   example="With is_paid and is_shipped, the pair is_shipped=True, is_paid=False is a representable lie. In a transition table, shipped can only be entered from paid, so the bad pair cannot be constructed.",
                   terms=[("state", "one of a finite set of conditions the object can be in"), ("transition", "a permitted move from one state to another, optionally with a guard"), ("guard", "a condition that must hold for a transition to fire"), ("terminal state", "a state with no outgoing transitions")],
                   code="""TRANSITIONS = {\n    \"draft\": {\"submitted\", \"cancelled\"},\n    \"submitted\": {\"paid\", \"cancelled\"},\n    \"paid\": {\"shipped\", \"cancelled\"},\n    \"shipped\": {\"delivered\"},\n    \"delivered\": set(),\n    \"cancelled\": set(),\n}\n\ndef move(state, target):\n    if target not in TRANSITIONS[state]:\n        raise ValueError(f\"{state} cannot become {target}\")\n    return target\n\nprint(move(\"draft\", \"submitted\"))\n"""),
        ],
    ))

    modules.append(module(
        "PROG-L2-03", "Web and HTTP", "L2", "web",
        "The web is a request–response protocol with explicit methods, status codes and representations; every framework is a convenience over that contract.",
        [
            "Explain the request–response cycle.",
            "Read and write HTTP methods, headers and status codes.",
            "Build a semantic HTML page with CSS.",
            "Serve a small JSON API from a local process.",
        ],
        "Build a local JSON API with one GET and one POST route, then exercise it with a client and a status-code table.",
        "The server, a client transcript, a status-code table and a note on one failure path.",
        ["mdn", "owasp", "python-docs"],
        [
            lesson("PROG-L2-03", 1, "Requests, Responses and Status Codes",
                   "A status code is a contract about what happened, not decoration.",
                   "Map eight scenarios to the correct 2xx/4xx/5xx status and explain one ambiguous choice.",
                   "A status-code table and a short ambiguity note.",
                   minutes=50, tags=["http", "web"]),
            lesson("PROG-L2-03", 2, "Semantic HTML and CSS",
                   "Semantic markup describes meaning; CSS describes presentation. Mixing them makes both harder to maintain.",
                   "Rebuild a page using landmarks, headings and labels, then style it without changing the markup.",
                   "The HTML/CSS and a note on one accessibility improvement.",
                   minutes=55, tags=["html", "css", "accessibility"]),
            lesson("PROG-L2-03", 3, "A Local JSON API",
                   "An API is a versioned contract with inputs, outputs and failures.",
                   "Serve one GET and one POST route on loopback, validate the input and return 400 on bad JSON.",
                   "The server, a client transcript and two failure tests.",
                   minutes=60, tags=["api", "http"], code=SAFE_SERVER_CODE),
        ],
    ))

    modules.append(module(
        "PROG-L2-04", "Databases and SQL", "L2", "databases",
        "A database is a set of constraints that keeps data true across concurrent operations.",
        [
            "Design a normalised schema with keys and constraints.",
            "Write SELECT, INSERT, UPDATE and DELETE statements.",
            "Use joins and indexes for a stated query.",
            "Explain transaction boundaries and parameterised queries.",
        ],
        "Design a study-log schema, implement it in SQLite and answer five questions with SQL.",
        "The schema, five queries with results and a note on one index that changed the plan.",
        ["sqlite-docs", "owasp", "cs2023"],
        [
            lesson("PROG-L2-04", 1, "Schema, Keys and Constraints",
                   "Constraints are executable rules that prevent bad states, not suggestions in a diagram.",
                   "Design a study-log schema with a primary key, a foreign key and one CHECK constraint.",
                   "The schema and two inserts that the constraints correctly reject.",
                   minutes=55, tags=["sql", "schema"], code=SAFE_SQL_CODE),
            lesson("PROG-L2-04", 2, "Joins and Indexes",
                   "A join combines relations by a matching rule; an index changes the cost of finding rows.",
                   "Write a two-table join and compare the query plan before and after adding an index.",
                   "The queries, the plans and a one-paragraph interpretation.",
                   minutes=55, tags=["sql", "joins", "indexes"]),
            lesson("PROG-L2-04", 3, "Transactions and Injection",
                   "A transaction groups changes into one atomic decision; parameterisation keeps data out of the SQL grammar.",
                   "Demonstrate a rollback and rewrite a string-built query as a parameterised query.",
                   "The transaction log and the before/after query with a security note.",
                   minutes=55, tags=["sql", "transactions", "security"]),
        ],
    ))

    # ------------------------------------------------------------------ L3
    modules.append(module(
        "PROG-L3-01", "C and Memory", "L3", "systems",
        "C exposes the machine's memory model; safety comes from explicit ownership, bounds and lifetime discipline.",
        [
            "Explain the difference between values, pointers and arrays.",
            "Allocate and free heap memory with a clear owner.",
            "Use a sanitizer to find a memory error.",
            "Diagnose a buffer overrun or use-after-free.",
        ],
        "Write a small C program with a deliberate off-by-one, detect it with AddressSanitizer, then repair it.",
        "The failing program, the sanitizer output and the repaired program with a passing run.",
        ["cpp-core", "cs2023"],
        [
            lesson("PROG-L3-01", 1, "Values, Pointers and Arrays",
                   "A pointer is an address with a type; an array name is not a pointer, even when it decays to one.",
                   "Draw the memory layout of an array and two pointers, then predict three expressions.",
                   "A memory diagram and a prediction table verified by running the program.",
                   minutes=60, tags=["c", "pointers"]),
            lesson("PROG-L3-01", 2, "Heap Lifetime and Ownership",
                   "Every allocation needs one clear owner and one clear free path.",
                   "Implement a growable buffer with an explicit owner and a cleanup function.",
                   "The code, an ownership table and a leak check.",
                   minutes=65, tags=["c", "memory"]),
            lesson("PROG-L3-01", 3, "Sanitizers and Undefined Behaviour",
                   "Undefined behaviour is not a wrong answer; it is the absence of any guarantee.",
                   "Compile a buggy program with AddressSanitizer, explain the first report and repair the cause.",
                   "The sanitizer transcript and a repair note.",
                   minutes=65, tags=["c", "debugging"],
                   deep="qaz_academy/lessons/programming/PROG-L3-01-03.md"),
        ],
    ))

    modules.append(module(
        "PROG-L3-02", "Linux Processes and Shell", "L3", "systems",
        "A Unix process is a program with an address space, file descriptors, a signal mask and a parent.",
        [
            "Explain process creation and exit status.",
            "Use signals and job control safely.",
            "Reason about permissions and file descriptors.",
            "Build a shell pipeline that fails closed.",
        ],
        "Write a shell script that processes a log, handles a missing file and exits non-zero on failure.",
        "The script, a shellcheck pass or review note, and transcripts for success and failure.",
        ["python-docs", "nist-ssdf", "cs2023"],
        [
            lesson("PROG-L3-02", 1, "Processes and Exit Status",
                   "An exit status is the smallest report a process can make to its parent.",
                   "Run three commands, capture their statuses and explain one non-zero result.",
                   "A command transcript with `$?` values and an explanation.",
                   minutes=55, tags=["linux", "processes"]),
            lesson("PROG-L3-02", 2, "Signals and Job Control",
                   "Signals are asynchronous notifications; handling one changes what the program promises.",
                   "Send SIGINT to a long-running loop, handle it cleanly and verify the cleanup path.",
                   "The script and a transcript showing graceful shutdown.",
                   minutes=60, tags=["linux", "signals"]),
            lesson("PROG-L3-02", 3, "Pipelines That Fail Closed",
                   "A pipeline's exit status is only as trustworthy as the shell options around it.",
                   "Build a three-stage pipeline with pipefail and a missing-input test.",
                   "The script and a failure transcript proving the pipeline stops.",
                   minutes=55, tags=["shell", "pipelines"]),
        ],
    ))

    modules.append(module(
        "PROG-L3-03", "Git and Collaboration", "L3", "tooling",
        "Version control is a history of decisions; a good history makes review and rollback possible.",
        [
            "Create small, coherent commits.",
            "Use branches for isolated change.",
            "Resolve a merge conflict deliberately.",
            "Review a diff for correctness and risk.",
        ],
        "Take a messy working tree, split it into three logical commits and review a peer's diff.",
        "A commit graph, three commit messages and a structured review with one blocking comment.",
        ["git-book", "nist-ssdf"],
        [
            lesson("PROG-L3-03", 1, "Commits and History",
                   "A commit should be one reversible decision with a message that explains why.",
                   "Split a mixed change into three commits and write messages that survive `git log --oneline`.",
                   "The commit graph and the three messages.",
                   minutes=50, tags=["git", "commits"]),
            lesson("PROG-L3-03", 2, "Branches and Conflicts",
                   "A conflict is a disagreement the human must resolve; Git only marks the overlap.",
                   "Create two branches that edit the same function, merge them and resolve the conflict.",
                   "The merge transcript and a note on which behaviour was kept.",
                   minutes=55, tags=["git", "merge"]),
            lesson("PROG-L3-03", 3, "Code Review and CI",
                   "Review is a risk conversation, not a style contest; CI is the repeatable part of the same conversation.",
                   "Review a diff using correctness, security, tests and readability, then add one CI check.",
                   "A review with severity labels and a passing CI configuration.",
                   minutes=55, tags=["review", "ci"]),
        ],
    ))

    modules.append(module(
        "PROG-L3-04", "Concurrency", "L3", "concurrency",
        "Concurrency is interleaving; correctness requires identifying shared state and controlling the interleavings that can break it.",
        [
            "Distinguish concurrency from parallelism.",
            "Protect shared state with a lock.",
            "Recognise a race condition.",
            "Choose between threads and async I/O.",
        ],
        "Reproduce a race condition with two threads, fix it with a lock, then measure the cost.",
        "The failing and fixed programs, a race timeline and a short trade-off note.",
        ["python-docs", "cs2023"],
        [
            lesson("PROG-L3-04", 1, "Threads and Shared State",
                   "A thread is an independent execution path that shares memory with its siblings.",
                   "Write two threads that increment a shared counter and observe the lost update.",
                   "The program, a run log and a race explanation.",
                   minutes=60, tags=["threads", "race-condition"], code=SAFE_ASYNC_CODE),
            lesson("PROG-L3-04", 2, "Locks and Critical Sections",
                   "A lock makes a critical section atomic at the cost of contention.",
                   "Add a lock to the counter, prove correctness and measure the slowdown.",
                   "The corrected program and a before/after timing table.",
                   minutes=60, tags=["locks", "concurrency"]),
            lesson("PROG-L3-04", 3, "Async I/O and the Event Loop",
                   "Async concurrency multiplexes waiting; it does not make CPU-bound work faster.",
                   "Fetch three simulated resources with asyncio.gather and compare with sequential waits.",
                   "The program and a timing comparison that explains the difference.",
                   minutes=60, tags=["async", "event-loop"]),
        ],
    ))

    # ------------------------------------------------------------------ L4
    modules.append(module(
        "PROG-L4-01", "Networks and Protocols", "L4", "networking",
        "A protocol is an agreed vocabulary plus a state machine; reliability is a design property, not a library feature.",
        [
            "Explain TCP and UDP trade-offs.",
            "Write a loopback client and server.",
            "Reason about TLS and certificate validation.",
            "Design a small application protocol with explicit states.",
        ],
        "Implement a length-prefixed loopback protocol, then write a state table for normal and malformed messages.",
        "The client/server pair, a state table and malformed-input tests.",
        ["mdn", "python-docs", "cs2023"],
        [
            lesson("PROG-L4-01", 1, "Sockets and Transport",
                   "TCP provides ordered bytes, not messages; the application must frame them.",
                   "Send three messages over a loopback TCP socket and demonstrate a frame boundary bug.",
                   "The programs and a short framing explanation.",
                   minutes=65, tags=["networking", "tcp"], code=SAFE_SOCKET_CODE),
            lesson("PROG-L4-01", 2, "TLS and Certificate Trust",
                   "TLS protects a channel only if the endpoint identity is verified.",
                   "Inspect a certificate chain and explain one validation failure.",
                   "A certificate note and a client configuration that refuses an invalid hostname.",
                   minutes=65, tags=["tls", "security"]),
            lesson("PROG-L4-01", 3, "Protocol Design",
                   "A protocol needs explicit states, error codes and version negotiation.",
                   "Design a three-state request protocol and draw its state machine.",
                   "A state diagram, message table and malformed-message policy.",
                   minutes=65, tags=["protocol", "design"]),
        ],
    ))

    modules.append(module(
        "PROG-L4-02", "Security Engineering", "L4", "security",
        "Security is a property of the whole system: assets, boundaries, adversaries and the assumptions that connect them.",
        [
            "Build a threat model with assets and trust boundaries.",
            "Validate input at the boundary where trust changes.",
            "Store and compare credentials safely.",
            "Audit dependencies and secrets.",
        ],
        "Threat-model a small local service, then implement two controls and one test for each.",
        "A threat model, controls with tests and a residual-risk note.",
        ["owasp", "nist-ssdf", "python-docs"],
        [
            lesson("PROG-L4-02", 1, "Threat Modelling",
                   "A threat model names what is valuable, who can reach it and where trust changes.",
                   "Draw a data-flow diagram for a local service and apply STRIDE to three boundaries.",
                   "The diagram and a threat table with mitigations.",
                   minutes=65, tags=["security", "threat-model"]),
            lesson("PROG-L4-02", 2, "Input Validation and Authentication",
                   "Validation belongs at the boundary; authentication is a claim about identity that must be verified.",
                   "Add schema validation and a constant-time credential comparison to a small API.",
                   "The code, tests for malformed input and a timing note.",
                   minutes=70, tags=["security", "validation"]),
            lesson("PROG-L4-02", 3, "Secrets and Dependency Risk",
                   "A secret in a repository is compromised the moment it is committed; a dependency is code you did not write.",
                   "Scan a project for secrets and vulnerable dependencies, then write a remediation plan.",
                   "A scan report and a prioritized remediation table.",
                   minutes=65, tags=["security", "supply-chain"]),
            lesson("PROG-L4-02", 4, "Fuzzing and Randomised Inputs",
                   "A fuzzer generates inputs nobody thought to write, and treats a crash or an unhandled exception as a finding rather than noise.",
                   "Fuzz a small parser with ten thousand seeded random byte strings, triage every failure into crash, refusal or accepted, and repair the one that escapes the contract.",
                   "The harness with a fixed seed, a failure table by category, the repaired parser and a regression test built from the smallest failing input.",
                   minutes=60, tags=["security", "testing", "fuzzing"],
                   why="Hand-written tests sample what the author imagined; a fuzzer samples the space the contract actually allows, including the inputs that break its assumptions.",
                   example="A CSV splitter accepts quotes until the input ends inside one. Random bytes find that in seconds; the repair returns a typed error and the minimised input becomes a permanent regression test.",
                   terms=[("fuzzing", "supplying generated inputs to find crashes and contract violations"), ("seed", "the value that makes a pseudo-random sequence reproducible"), ("minimisation", "reducing a failing input to the smallest one that still fails"), ("oracle", "the rule that decides whether an observed result is a failure")],
                   code="""import random\n\ndef split_fields(text):\n    if text.count('\"') % 2:\n        raise ValueError(\"unbalanced quote\")\n    return text.split(\",\")\n\nrng = random.Random(0)\nfor _ in range(1000):\n    raw = bytes(rng.randrange(32, 127) for _ in range(rng.randrange(0, 12))).decode()\n    try:\n        split_fields(raw)\n    except ValueError:\n        pass\nprint(\"1000 inputs, no unhandled crash\")\n"""),
        ],
    ))

    modules.append(module(
        "PROG-L4-03", "Architecture and APIs", "L4", "architecture",
        "Architecture is the set of boundaries that make change local, failure contained and behaviour observable.",
        [
            "Define module boundaries and contracts.",
            "Version an API without breaking clients.",
            "Design for failure and observability.",
            "Write an architecture decision record.",
        ],
        "Refactor a monolith into three modules with explicit contracts, then write the ADR and a failure-mode table.",
        "The module map, contract tests, ADR and failure-mode table.",
        ["nist-ssdf", "cs2023", "mdn"],
        [
            lesson("PROG-L4-03", 1, "Boundaries and Contracts",
                   "A boundary is useful only if both sides can change independently.",
                   "Map a small program's modules and mark one boundary that leaks implementation detail.",
                   "A module map and a refactor that removes the leak.",
                   minutes=65, tags=["architecture", "modules"]),
            lesson("PROG-L4-03", 2, "API Versioning and Failure",
                   "A version is a promise about compatibility; a failure mode is a promise about behaviour when the promise breaks.",
                   "Add a v2 response to an API while keeping v1 clients working, then test a timeout.",
                   "The two versions, a client compatibility test and a timeout behaviour note.",
                   minutes=70, tags=["api", "versioning"]),
            lesson("PROG-L4-03", 3, "Observability and ADRs",
                   "Logs, metrics and traces answer different questions; an ADR records why a boundary exists.",
                   "Add structured logging and one metric, then write an ADR for the change.",
                   "The instrumented code, a sample log and the ADR.",
                   minutes=65, tags=["observability", "adr"]),
            lesson("PROG-L4-03", 4, "Dependency Injection and Test Seams",
                   "Injection passes a dependency in from outside instead of constructing it inside; the seam it creates is where a test can substitute behaviour without patching internals.",
                   "Refactor a service that builds its own clock and HTTP client to accept both as constructor arguments, then test the timeout path with a stub and no network.",
                   "Before and after constructors, the composition root that wires the real dependencies, two tests using stubs and a note on what patching used to hide.",
                   minutes=60, tags=["architecture", "testing", "dependency-injection"],
                   why="A constructor that builds its own dependency fixes a decision the caller cannot change; injection moves that decision to a visible place where a test can replace it.",
                   example="Report(clock=SystemClock()) is wired once at the edge; Report(clock=FrozenClock(...)) runs in a test. The class no longer imports time, so it cannot silently read the real clock.",
                   terms=[("dependency injection", "supplying an object's collaborators from outside rather than constructing them inside"), ("seam", "a place where behaviour can be substituted without editing the code under test"), ("composition root", "the single place near the entry point where real dependencies are assembled")],
                   code="""class FrozenClock:\n    def __init__(self, moment):\n        self.moment = moment\n\n    def now(self):\n        return self.moment\n\nclass Report:\n    def __init__(self, clock):\n        self.clock = clock\n\n    def stamp(self):\n        return f\"generated at {self.clock.now()}\"\n\nprint(Report(FrozenClock(\"2026-01-01T00:00Z\")).stamp())\n"""),
        ],
    ))

    modules.append(module(
        "PROG-L4-04", "Cloud and DevOps", "L4", "devops",
        "Deployment is a repeatable, reversible process, not a manual event; infrastructure must be described and tested like code.",
        [
            "Build a reproducible container.",
            "Write a CI pipeline with a test gate.",
            "Describe infrastructure declaratively.",
            "Plan a deployment and rollback.",
        ],
        "Containerise a small service, add a CI test gate and write a rollback runbook.",
        "The Dockerfile, CI configuration, runbook and a local end-to-end run.",
        ["docker-docs", "k8s-docs", "nist-ssdf"],
        [
            lesson("PROG-L4-04", 1, "Containers and Reproducibility",
                   "A container is a packaged filesystem and process contract, not a virtual machine.",
                   "Write a minimal Dockerfile, pin the base image and run the service locally.",
                   "The Dockerfile, image size note and a clean build transcript.",
                   minutes=65, tags=["docker", "reproducibility"]),
            lesson("PROG-L4-04", 2, "CI/CD and Infrastructure as Code",
                   "A pipeline is executable policy; IaC is executable infrastructure.",
                   "Add a test gate and a declarative service definition to a sample project.",
                   "The pipeline, the declaration and a failed-gate transcript.",
                   minutes=70, tags=["ci", "iac"]),
            lesson("PROG-L4-04", 3, "Deployment and Rollback",
                   "A deployment is not complete until rollback is rehearsed.",
                   "Write a deployment plan with health checks, a rollback trigger and a data migration rule.",
                   "The runbook and a tabletop rollback exercise.",
                   minutes=65, tags=["deployment", "rollback"]),
        ],
    ))

    # ------------------------------------------------------------------ L5
    modules.append(module(
        "PROG-L5-01", "Algorithms and Optimisation", "L5", "algorithms",
        "Algorithm design is the search for a structure that makes the hard case tractable.",
        [
            "Recognise overlapping subproblems and optimal substructure.",
            "Implement dynamic programming and graph traversal.",
            "Explain NP-hardness and the role of heuristics.",
            "Measure and justify an optimisation.",
        ],
        "Solve a shortest-path or scheduling problem twice: exact and heuristic, then compare quality and runtime.",
        "Both implementations, benchmarks and an argument for when each is appropriate.",
        ["cs2023", "python-docs"],
        [
            lesson("PROG-L5-01", 1, "Dynamic Programming",
                   "Dynamic programming trades memory for repeated work by storing subproblem results.",
                   "Implement a memoised and a tabulated solution to the same recurrence.",
                   "Both solutions, a trace and a complexity comparison.",
                   minutes=75, tags=["algorithms", "dynamic-programming"]),
            lesson("PROG-L5-01", 2, "Graphs and Traversal",
                   "A graph is a set of relations; traversal is a policy for exploring those relations.",
                   "Implement BFS and DFS, then use one to find the shortest unweighted path.",
                   "The implementations and a test graph with expected orders.",
                   minutes=75, tags=["graphs", "bfs", "dfs"]),
            lesson("PROG-L5-01", 3, "Hard Problems and Heuristics",
                   "NP-hardness is a claim about worst-case structure; a heuristic is a bet about the instances you actually face.",
                   "Build a greedy heuristic for a small scheduling problem and compare it with exhaustive search.",
                   "The heuristic, an optimality gap table and a limitation note.",
                   minutes=75, tags=["optimisation", "heuristics"]),
        ],
    ))

    modules.append(module(
        "PROG-L5-02", "Compilers and Programming Languages", "L5", "compilers",
        "A language is a grammar plus a semantics; a compiler is a pipeline of representations that preserves meaning.",
        [
            "Tokenise and parse a small expression language.",
            "Build an AST and an evaluator.",
            "Explain type checking and scope.",
            "Identify one optimisation and its safety condition.",
        ],
        "Build a calculator language with a lexer, parser, AST, evaluator and ten tests.",
        "The five-stage implementation, a grammar, a test suite and one optimisation note.",
        ["cs2023", "python-docs"],
        [
            lesson("PROG-L5-02", 1, "Lexing and Parsing",
                   "Lexing recognises tokens; parsing imposes hierarchical structure.",
                   "Write a lexer for integers, operators and parentheses, then a recursive-descent parser.",
                   "The lexer/parser and a token-to-tree trace.",
                   minutes=80, tags=["compilers", "parsing"]),
            lesson("PROG-L5-02", 2, "AST and Evaluation",
                   "The AST is the program's meaning made explicit; evaluation is a traversal of that structure.",
                   "Build an AST evaluator with clear errors for division by zero and malformed input.",
                   "The evaluator and tests for normal, boundary and failure cases.",
                   minutes=80, tags=["ast", "interpreter"]),
            lesson("PROG-L5-02", 3, "Types, Scope and Optimisation",
                   "A type system rules out some programs; an optimisation is only valid if it preserves observable behaviour.",
                   "Add variable binding and one constant-folding pass, then prove equivalence on five programs.",
                   "The extended language and an equivalence test table.",
                   minutes=80, tags=["types", "optimisation"],
                   deep="qaz_academy/lessons/programming/PROG-L5-02-03.md"),
        ],
    ))

    modules.append(module(
        "PROG-L5-03", "Distributed Systems", "L5", "distributed",
        "Distribution makes failure normal: messages are delayed, processes disagree and the network can partition.",
        [
            "Explain consistency and availability trade-offs.",
            "Reason about replication and idempotency.",
            "Describe consensus at a level that supports design decisions.",
            "Test a system under injected failure.",
        ],
        "Build a two-process key-value store with replication and an injected partition, then document the observed behaviour.",
        "The system, a failure-injection log and a consistency analysis.",
        ["cs2023", "nist-ssdf"],
        [
            lesson("PROG-L5-03", 1, "Consistency and Replication",
                   "Replication improves availability and durability but creates disagreement about the current state.",
                   "Simulate two replicas with delayed writes and classify the observed reads.",
                   "A timeline, a read classification and a consistency choice.",
                   minutes=80, tags=["distributed", "consistency"]),
            lesson("PROG-L5-03", 2, "Idempotency and Queues",
                   "At-least-once delivery requires idempotent consumers; exactly-once is usually a system property, not a message property.",
                   "Build a consumer that processes the same message twice without duplicating the effect.",
                   "The consumer, a duplicate-delivery test and a deduplication key.",
                   minutes=75, tags=["queues", "idempotency"]),
            lesson("PROG-L5-03", 3, "Failure Injection",
                   "A failure test is only meaningful if the system is expected to detect, contain or recover from it.",
                   "Inject latency, a dropped message and a process crash, then record the system's response.",
                   "A failure matrix and a recovery note.",
                   minutes=80, tags=["testing", "resilience"]),
        ],
    ))

    modules.append(module(
        "PROG-L5-04", "AI and Data Systems", "L5", "ai",
        "A model is a compressed statistical claim; evaluation, provenance and failure analysis determine whether it is usable.",
        [
            "Frame a supervised learning problem.",
            "Build a baseline and a held-out evaluation.",
            "Audit a model for bias and leakage.",
            "Integrate an LLM with explicit limits and human review.",
        ],
        "Build a small classifier with a baseline, a held-out test and an error analysis by subgroup.",
        "The pipeline, evaluation table, error analysis and a deployment-risk memo.",
        ["cs2023", "nist-ssdf", "arxiv", "python-docs"],
        [
            lesson("PROG-L5-04", 1, "Learning Problems and Baselines",
                   "A baseline is the cheapest prediction that a model must beat to justify its complexity.",
                   "Frame a classification task, build a majority-class baseline and split the data before training.",
                   "The problem statement, baseline score and split protocol.",
                   minutes=75, tags=["ml", "baseline"], code=SAFE_ML_CODE),
            lesson("PROG-L5-04", 2, "Evaluation, Leakage and Bias",
                   "A score is only as meaningful as the split and the subgroup analysis behind it.",
                   "Audit a dataset for leakage, then compare model errors across two subgroups.",
                   "A leakage checklist and an error table by subgroup.",
                   minutes=80, tags=["evaluation", "bias"]),
            lesson("PROG-L5-04", 3, "LLM Integration and Human Review",
                   "An LLM is an untrusted generator; the system around it must constrain, verify and record.",
                   "Design an LLM-assisted feature with input limits, output validation and a human escalation path.",
                   "A design memo, a threat model and three adversarial prompts.",
                   minutes=80, tags=["llm", "safety"],
                   deep="qaz_academy/lessons/programming/PROG-L5-04-03.md"),
        ],
    ))

    # ---------------------------------------------------------------- L3/L4/L5 additions
    modules.append(module(
        "PROG-L3-05", "Cryptography and Trust", "L3", "security",
        "Cryptography is adversarial engineering: the primitive is only one layer, and key lifecycle, randomness, protocol context and misuse decide safety.",
        [
            "Distinguish hashing, encryption, authentication and signatures.",
            "Explain why a hash is not encryption and a MAC is not a signature.",
            "Trace a certificate chain and name the trust anchor.",
            "Design a key-rotation and recovery plan with an explicit threat model.",
        ],
        "Build a hash-and-HMAC tamper check over synthetic bytes, then write a key-lifecycle plan for a small service.",
        "A tamper-detection transcript, a primitive-selection table and a key-lifecycle threat model.",
        ["owasp", "nist-ssdf", "python-docs", "arxiv"],
        [
            lesson("PROG-L3-05", 1, "Hashing and Integrity",
                   "A cryptographic hash is a fixed-size digest; it detects accidental or malicious change but does not hide the input.",
                   "Hash a synthetic byte string, change one bit, hash again, and record both digests and the verification result.",
                   "A transcript with both digests and a one-paragraph explanation of why the change was detected.",
                   minutes=55, tags=["security", "hash", "integrity"],
                   code=SAFE_HASH_CODE),
            lesson("PROG-L3-05", 2, "Symmetric and Public-Key Crypto",
                   "Symmetric crypto shares one secret; public-key crypto separates public verification from private capability, but neither solves key trust by itself.",
                   "Compare AES-GCM, HMAC and Ed25519 for confidentiality, integrity and authenticity; state one misuse for each.",
                   "A primitive-selection table with a concrete misuse and a mitigation for each row.",
                   minutes=60, tags=["security", "encryption", "signatures"]),
            lesson("PROG-L3-05", 3, "TLS, PKI and Key Management",
                   "TLS combines key exchange, authentication and record protection; PKI is a trust system whose failures are often operational, not mathematical.",
                   "Trace a certificate chain in an isolated lab, identify the trust anchor, and design a rotation and revocation plan.",
                   "A chain diagram, a failure analysis and a rotation plan with an owner and rollback.",
                   minutes=65, tags=["security", "tls", "pki"]),
        ],
        requires="PROG-L3-04",
    ))

    modules.append(module(
        "PROG-L4-05", "Reverse Engineering and Binary Analysis", "L4", "systems",
        "Reverse engineering is evidence-driven reading of a compiled artifact: formats, calling conventions, control flow and dynamic behaviour must agree before a claim is made.",
        [
            "Identify ELF/PE sections and the information each exposes.",
            "Read disassembly alongside source-level intent.",
            "Use a debugger to test a hypothesis about control flow.",
            "Write a bounded lab report that separates observation from inference.",
        ],
        "Analyse a purpose-built teaching binary in an isolated VM; map one function, test one hypothesis and report the evidence.",
        "A annotated disassembly, a debugger transcript, a behaviour table and a lab report with limitations.",
        ["ghidra", "linux-kernel", "microsoft-learn", "nist-ssdf"],
        [
            lesson("PROG-L4-05", 1, "ELF, PE and Toolchains",
                   "A binary format is a contract: headers, sections, symbols and relocations tell the loader and the analyst different things.",
                   "Inspect a teaching binary with file, readelf or objdump and map four sections to their purpose.",
                   "A section map with command output and a note on what is stripped or missing.",
                   minutes=65, tags=["reverse-engineering", "binary", "elf"]),
            lesson("PROG-L4-05", 2, "Disassembly and Debugging",
                   "Disassembly is not source code; the analyst reconstructs control flow and data flow from instructions and observed state.",
                   "Trace one function in a debugger, annotate the calling convention and predict the return value before stepping.",
                   "An annotated function listing and a prediction that was confirmed or corrected by the debugger.",
                   minutes=75, tags=["reverse-engineering", "debugging", "abi"]),
            lesson("PROG-L4-05", 3, "Controlled Binary Lab and Reporting",
                   "A reverse-engineering claim is only as good as the isolation, the recorded evidence and the stated uncertainty.",
                   "Run the teaching binary in an isolated VM, record its inputs and observable behaviour, and write a report with one open question.",
                   "A lab report, a behaviour table and a signed scope statement.",
                   minutes=80, tags=["reverse-engineering", "reporting", "safety"]),
        ],
        requires="PROG-L4-04",
    ))

    modules.append(module(
        "PROG-L4-06", "Windows, Android and Kernel Foundations", "L4", "systems",
        "Most real systems are not a Linux shell: Windows, Android and the kernel each expose different process, identity, storage and boot boundaries.",
        [
            "Map a Windows process, service and registry key.",
            "Explain the Android sandbox and the limits of Termux without root.",
            "Trace a Linux boot chain from firmware to userspace.",
            "Compare the security boundary each system relies on.",
        ],
        "Build a three-column boundary table for Windows, Android and Linux, then trace one operation across each boundary.",
        "A boundary table, one operation trace per system and a failure-mode note.",
        ["microsoft-learn", "android-docs", "linux-kernel", "cs2023"],
        [
            lesson("PROG-L4-06", 1, "Windows Processes, Registry and Services",
                   "Windows separates user processes, services and kernel objects; the registry is configuration and attack surface, not a database of truth.",
                   "Inspect a process, its token and one service configuration; explain which boundary each object crosses.",
                   "A process/service map and a least-privilege note.",
                   minutes=65, tags=["windows", "processes", "identity"]),
            lesson("PROG-L4-06", 2, "Android Sandbox, Termux and AOSP",
                   "Android runs each app under a Linux UID and a permission model; Termux is a userspace environment, not a bypass of the Android sandbox.",
                   "Map an Android app's storage and permission boundaries, then explain one thing Termux cannot do without root.",
                   "A sandbox diagram and a capability-boundary note.",
                   minutes=65, tags=["android", "sandbox", "permissions"]),
            lesson("PROG-L4-06", 3, "Linux Kernel and Boot Chain",
                   "Booting is a chain of trust and handoff: firmware, bootloader, kernel, initramfs and userspace each assume a different contract.",
                   "Trace a boot log from firmware to userspace and mark where the kernel hands off to init.",
                   "An annotated boot trace and a table of failure modes.",
                   minutes=70, tags=["linux", "kernel", "boot"]),
        ],
        requires="PROG-L4-05",
    ))

    modules.append(module(
        "PROG-L5-05", "Forensics, Detection and Incident Response", "L5", "security",
        "Defensive work is an evidence discipline: collect without contaminating, detect without flooding, respond without destroying the record.",
        [
            "Build a timeline from heterogeneous evidence.",
            "Write a detection rule with a measurable false-positive cost.",
            "Run a tabletop incident response with explicit authority.",
            "Write a post-incident report that separates fact, inference and recommendation.",
        ],
        "Run a tabletop intrusion on synthetic logs, produce a timeline, one detection rule and an incident report.",
        "A timeline, a tested detection rule, an incident timeline and a report with a corrective action.",
        ["nist-csf", "mitre-attack", "nist-ssdf", "owasp"],
        [
            lesson("PROG-L5-05", 1, "Evidence, Timelines and Chain of Custody",
                   "Forensic evidence must be identifiable, preserved and reproducible; a timeline is a hypothesis built from many clocks.",
                   "Build a timeline from three synthetic sources with different time zones and one missing event.",
                   "A normalized timeline, a provenance table and a note on the missing evidence.",
                   minutes=75, tags=["forensics", "evidence", "timeline"]),
            lesson("PROG-L5-05", 2, "Detection Engineering and SIEM",
                   "A detection is a testable claim about behaviour; precision and recall cost analyst attention, so the rule needs a measurable trade-off.",
                   "Write one detection rule for a synthetic log source, then measure its true and false positives on a labelled set.",
                   "The rule, a confusion matrix and a tuning decision.",
                   minutes=80, tags=["detection", "siem", "measurement"]),
            lesson("PROG-L5-05", 3, "Incident Response and Reporting",
                   "Incident response is a sequence of authority-bound decisions under incomplete information, not a script.",
                   "Run a tabletop exercise with a written authority matrix, then write a post-incident report with one corrective action.",
                   "A tabletop log, an authority matrix and a report separating fact, inference and recommendation.",
                   minutes=85, tags=["incident-response", "reporting", "governance"]),
        ],
        requires="PROG-L5-04",
    ))

    modules.append(module(
        "PROG-L5-06", "Game Engines, Simulation and RPG Systems", "L5", "systems",
        "A game engine is a real-time system: the frame budget, state ownership and determinism decide what can be simulated and saved.",
        [
            "Explain the engine loop and frame budget.",
            "Separate fixed-step simulation from variable rendering.",
            "Design RPG state that can be saved, migrated and tested.",
            "Contain a subsystem failure without corrupting the save.",
        ],
        "Build a tiny fixed-step simulation with a deterministic seed and a save/load round-trip, then inject one subsystem failure.",
        "A running simulation, a frame-budget note, a save schema and a failure-containment test.",
        ["cs2023", "python-docs", "mdn", "arxiv"],
        [
            lesson("PROG-L5-06", 1, "Engine Loop, Rendering and Input",
                   "The loop separates input, simulation and presentation; a frame budget is a resource contract, not a target.",
                   "Instrument a small loop, measure time per stage and explain one frame-budget decision.",
                   "A timing table, a frame-budget note and one measured regression.",
                   minutes=70, tags=["game-engine", "rendering", "performance"]),
            lesson("PROG-L5-06", 2, "Physics, Animation and Simulation",
                   "A simulation is deterministic only when the step, order and numeric representation are controlled.",
                   "Compare a fixed-step and a variable-step update for the same motion; record divergence.",
                   "Two traces, a divergence measurement and a recommendation.",
                   minutes=75, tags=["simulation", "physics", "determinism"]),
            lesson("PROG-L5-06", 3, "RPG State, Quests and Save Systems",
                   "RPG state is a schema with migrations: quests, inventory and world flags must survive version changes and partial failure.",
                   "Design a save schema, run a save/load round-trip and migrate one field from v1 to v2.",
                   "A schema, a round-trip test, a migration note and a rollback plan.",
                   minutes=80, tags=["rpg", "schema", "save-systems"]),
        ],
        requires="PROG-L5-05",
    ))

    # ------------------------------------------------------------ v5.2 depth
    performance = module(
        "PROG-L4-07", "Performance, Profiling and Reliability", "L4", "performance",
        "Performance is a measurement discipline, and reliability is designed: a fast system that fails without a bound is not an engineering result.",
        [
            "Build a benchmark that reports a distribution, not one lucky run.",
            "Profile CPU and memory to locate a real hotspot.",
            "Add timeouts, bounded retries and backpressure without hiding failures.",
            "Prove that an optimisation preserves behaviour.",
        ],
        "Take a deliberately slow Python function, benchmark it, profile it, optimise one hotspot and prove correctness with tests.",
        "A benchmark harness, a profile report, a patch with tests and a before/after table with variance and limitations.",
        ["python-docs", "mit-ocw-math", "nist-ssdf"],
        [
            lesson("PROG-L4-07", 1, "Measure Before Optimising",
                   "A benchmark is an experiment: it needs a workload, a warm-up, repeated trials and a reported distribution.",
                   "Write a benchmark harness for three implementations of the same function; run five trials and report median and range.",
                   "The harness, a results table and one sentence on why the fastest single run is not the result.",
                   minutes=65, tags=["performance", "benchmark", "measurement"],
                   why="Optimising without a measurement is guessing with extra steps; a median without a range hides instability.",
                   example="One run reports 0.41 s, 0.44 s, 0.43 s, 1.9 s and 0.42 s. The median is about 0.43 s, but the outlier must be explained before the mean is trusted.",
                   terms=[("benchmark", "a repeatable measurement of a workload under stated conditions"), ("median", "the middle value of an ordered sample"), ("warm-up", "a preliminary run that stabilises caches and imports")],
                   code="""import time, statistics\n\ndef work(n):\n    return sum(i * i for i in range(n))\n\ndef bench(fn, n, trials=5):\n    samples = []\n    fn(n)\n    for _ in range(trials):\n        start = time.perf_counter()\n        fn(n)\n        samples.append(time.perf_counter() - start)\n    return statistics.median(samples), min(samples), max(samples)\n\nprint(bench(work, 100_000))\n"""),
            lesson("PROG-L4-07", 2, "Profile CPU and Memory",
                   "A profiler attributes cost to functions and lines; the first hotspot is a hypothesis to verify, not a verdict.",
                   "Profile a slow script with cProfile and tracemalloc, then explain the top three costs with evidence.",
                   "A profile excerpt, a hotspot table and a one-line change that reduces the dominant cost without changing output.",
                   minutes=70, tags=["profiling", "cpu", "memory"],
                   why="Wall-clock timing says something is slow; a profile says where, and memory profiling catches growth that timing never shows.",
                   example="A list built with repeated string concatenation dominates CPU. Replacing it with a list and ''.join() keeps output identical and removes quadratic copying.",
                   terms=[("profiler", "a tool that records where a program spends time or memory"), ("hotspot", "a function or line with disproportionate cost"), ("allocation", "reserving memory for an object or buffer")],
                   code="""import cProfile, pstats, io\n\ndef build_report(rows):\n    out = \"\"\n    for row in rows:\n        out += f\"{row}:ok\\n\"\n    return out\n\npr = cProfile.Profile()\npr.enable()\nbuild_report(range(20_000))\npr.disable()\nbuf = io.StringIO()\npstats.Stats(pr, stream=buf).sort_stats(\"cumtime\").print_stats(5)\nprint(buf.getvalue())\n"""),
            lesson("PROG-L4-07", 3, "Timeouts, Retries and Backpressure",
                   "Retries help only when the failure is transient and the operation is safe to repeat; timeouts and backpressure stop a local failure becoming a cascade.",
                   "Wrap a simulated flaky operation with a timeout, a bounded retry with exponential backoff and jitter, and a queue limit; test success, exhaustion and cancellation.",
                   "The implementation, three passing tests and a failure-mode table naming what is retried and what is not.",
                   minutes=75, tags=["reliability", "retry", "backpressure", "timeout"],
                   why="An unbounded retry loop turns a brief outage into a self-inflicted denial of service; idempotency decides whether a retry is safe at all.",
                   example="A payment charge must not be retried blindly without an idempotency key, while a read-only lookup can retry with backoff. The policy follows the operation, not the error message.",
                   terms=[("idempotency", "the property that repeating an operation has the same effect as performing it once"), ("backoff", "increasing the delay between retries"), ("backpressure", "slowing or rejecting work when a downstream system is saturated")],
                   code="""import random, time\n\ndef retry(op, attempts=4, base=0.05, timeout=1.0):\n    for attempt in range(attempts):\n        try:\n            deadline = time.monotonic() + timeout\n            result = op(deadline)\n            return result\n        except TimeoutError:\n            if attempt == attempts - 1:\n                raise\n            delay = base * (2 ** attempt) * (0.5 + random.random())\n            time.sleep(delay)\n    raise RuntimeError(\"unreachable\")\n"""),
            lesson("PROG-L4-07", 4, "Coverage and Its Limits",
                   "Coverage measures which lines or branches executed, not which behaviours were checked; a high number can coexist with an unasserted, wrong program.",
                   "Write a function with three branches, run an assertion-free test suite under coverage, then add the missing assertion and show the percentage unchanged while the test's strength changes.",
                   "Two coverage reports with the same percentage, the assertion that distinguishes them and a written rule for the evidence coverage cannot replace.",
                   minutes=60, tags=["testing", "coverage", "reliability"],
                   why="Coverage is a searchlight for untested code, not proof of tested behaviour. Treated as a target it rewards tests that execute lines without checking outcomes.",
                   example="A test calls classify(75) and asserts nothing. Line coverage reads 100 per cent while a mutation from >= to > passes unnoticed. Branch coverage plus a specific assertion catches it.",
                   terms=[("line coverage", "the share of executable lines that ran during the test suite"), ("branch coverage", "the share of decision outcomes that were taken at least once"), ("mutation testing", "deliberately altering the code to check whether tests notice, which measures assertion strength rather than execution")],
                   code="""def classify(score):
    if score >= 90:
        return "A"
    if score >= 70:
        return "B"
    return "C"

def weak_test():
    classify(95); classify(75); classify(10)  # no assertions

def strong_test():
    assert classify(90) == "A"
    assert classify(70) == "B"
    assert classify(69) == "C"

weak_test(); strong_test(); print("both suites execute every line")
"""),
        ],
        requires="PROG-L4-06",
    )
    _insert_after(modules, "PROG-L4-06", [performance])

    embedded = module(
        "PROG-L5-07", "Embedded, Real-Time and Safety-Critical Systems", "L5", "systems",
        "When software touches the physical world, timing, memory and failure are safety properties; a missed deadline can be a broken machine, not a slow page.",
        [
            "Explain memory-mapped I/O, volatile access and why ordinary optimisation can break a device driver.",
            "Analyse task deadlines and utilisation for a fixed-priority real-time system.",
            "Write a safety case with hazards, mitigations, evidence and residual risk.",
            "Model one safety invariant and explain what the model does not cover.",
        ],
        "Design a watchdog-supervised sensor loop with a fixed time budget and a fail-safe state, then audit the design against one hazard.",
        "A memory map, a response-time analysis, a safety case and a model of one invariant with an explicit limitation.",
        ["cpp-core", "rust-book", "linux-kernel", "nist-ssdf", "cs2023"],
        [
            lesson("PROG-L5-07", 1, "Memory-Mapped I/O and Volatile",
                   "A device register is memory with side effects; the compiler must be told that every access matters.",
                   "Write an annotated C snippet that polls a status register through volatile, then explain what breaks if the qualifier is removed.",
                   "The snippet, a register map and a compiler-reordering failure explanation.",
                   minutes=80, tags=["embedded", "memory", "volatile"],
                   why="Without volatile, a compiler may cache a status read or delete a write that appears redundant, leaving a loop that never observes the device.",
                   example="while (REG->STATUS & READY) {} can become an infinite loop if STATUS is cached; volatile forces a fresh load each iteration. It does not make the access atomic.",
                   terms=[("memory-mapped I/O", "device registers addressed like ordinary memory"), ("volatile", "a qualifier requiring the compiler to preserve accesses"), ("atomicity", "the property that an operation is indivisible to observers")],
                   code="""// Illustrative pseudo-C; do not run against real hardware.\n#include <stdint.h>\n#include <stdbool.h>\n\ntypedef struct { volatile uint32_t STATUS; volatile uint32_t DATA; } Device;\n\nbool wait_ready(Device *dev) {\n    for (int i = 0; i < 1000000; i++) {\n        if (dev->STATUS & 1u) return true;\n    }\n    return false;\n}\n"""),
            lesson("PROG-L5-07", 2, "Real-Time Scheduling and WCET",
                   "A real-time system is correct only when every task completes before its deadline under the stated assumptions.",
                   "Compute utilisation and response time for three fixed-priority periodic tasks, then identify the first missed deadline.",
                   "A task table, a schedule diagram, a response-time calculation and one assumption that could invalidate the result.",
                   minutes=85, tags=["real-time", "scheduling", "wcet"],
                   why="Average throughput is the wrong metric when a control loop must finish every 10 ms; the worst case is the design case.",
                   example="Tasks with execution times 1, 2 and 3 ms and periods 10, 20 and 50 ms use 10% + 10% + 6% = 26% utilisation, but utilisation alone does not prove each deadline is met under fixed priorities.",
                   terms=[("WCET", "worst-case execution time under stated conditions"), ("deadline", "the time by which a task must complete"), ("preemption", "interrupting a running task to run a higher-priority one")]),
            lesson("PROG-L5-07", 3, "Safety Cases and Formal Methods",
                   "A safety case is a structured argument that a system is acceptably safe in a defined context; formal methods strengthen specific claims but do not prove the whole system.",
                   "Write a safety case for the sensor loop with hazard, cause, mitigation, evidence and residual risk; model one invariant and state what the model omits.",
                   "A safety case, an invariant model and a limitations note reviewed against a hazard checklist.",
                   minutes=90, tags=["safety", "formal-methods", "hazards"],
                   why="Evidence without an argument is a pile of test logs; an argument without evidence is a promise. A safety case connects the two and keeps residual risk visible.",
                   example="‘The watchdog resets the controller if the loop misses its deadline’ is a mitigation; the evidence is an injected-delay test, and the residual risk is a watchdog that shares the same clock fault.",
                   terms=[("safety case", "a structured argument supported by evidence that a system is acceptably safe"), ("invariant", "a property that must remain true in every reachable state"), ("residual risk", "risk remaining after mitigations")]),
        ],
        requires="PROG-L5-06",
    )
    _insert_after(modules, "PROG-L5-06", [embedded])

    wire_prerequisites(modules)
    return {
        "id": "programming",
        "title": "Programming",
        "subtitle": "Computational thinking to systems, security and AI",
        "description": (
            "A six-level computing ladder from algorithms and representation through Python, software "
            "engineering, C and memory, concurrency, networks, security, architecture, cloud and "
            "advanced algorithms, compilers, distributed systems and AI. Every file example is isolated."
        ),
        "colour": TRACK_COLOURS["programming"],
        "progression": [
            "L0 — algorithms, patterns, data representation, first programs",
            "L1 — Python values, functions, files, testing",
            "L2 — data structures, OOP, web/HTTP, databases",
            "L3 — C/memory, Linux, Git, concurrency",
            "L4 — networks, security, architecture, cloud",
            "L5 — algorithms, compilers, distributed systems, AI",
        ],
        "scope_note": (
            "This track supersedes the candidate CI-02 v2.3 content for new learners while preserving "
            "v2.3 as a historical release. The unsafe relative-path file example identified in the v2.4 "
            "review is not reproduced; see docs/CI02_REMEDIATION.md."
        ),
        "status": "authored",
        "modules": finalize(modules),
    }
