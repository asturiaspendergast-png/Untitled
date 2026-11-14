# Script diagnostics

`stitchreaperos/dev/diagnostics.py` is the small end-of-script logger for
repository tools. It has no dependencies, writes a JSONL record plus a readable
log, captures uncaught exceptions from the main thread and worker threads, and
records the file, line, function and source line for every traceback frame.

## Use it

Add this near the top of a script while developing. It is intentionally left
commented out by default; committed scripts should not create log files just by
being imported.

```python
# from stitchreaperos.dev.diagnostics import install
# _diagnostics = install("qaz_science.py")
```

Run the script normally. By default the files are:

- `logs/dev/script-diagnostics.jsonl` — one JSON object per run
- `logs/dev/script-diagnostics.log` — one readable line, plus a traceback on failure

Override the directory with `install(..., directory="path/to/logs")` or
`STITCHREAPEROS_LOG_DIR`. A clean run writes:

```json
{"status":"no_error_yet_found","script":"qaz_science.py","message":"qaz_science.py no error yet found 2026-11-14T12:34:56.789+00:00", "...":"..."}
```

A failing run writes `status: "error"`, the exception type and message, and a
`frames` list. The last frame is normally the line that raised:

```json
{"status":"error","script":"probe.py","frames":[{"file":"probe.py","line":2,"function":"explode","source":"raise RuntimeError('boom')"}],"traceback":"..."}
```

The logger records only the first uncaught exception as the primary failure, and
keeps `error_count`. `record_error("...")` is available for handled validation
failures that should still mark the run as failed.

The loop is deliberately process-scoped: `install()` registers the exception
hooks once, and `atexit` writes either the error or the clean record exactly
once. Do not paste the hook into every script; one shared module means fixes to
the format or path apply everywhere.
