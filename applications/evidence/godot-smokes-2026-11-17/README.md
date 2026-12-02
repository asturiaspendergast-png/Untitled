# Godot headless smoke evidence — 2026-11-17

Final run after the window drag/resize/focus, terminal-grid, QAZ and Vera panel
changes.

```bash
for name in avatar shell terminal reconnect qaz vera vera3d; do
  .tools/godot/Godot_v4.3-stable_linux.x86_64 --headless \
    --path vera_bishop/limbs/godot_project \
    --script "res://os/tests/smoke_$name.gd"
done
```

All seven exited `0`:

| Smoke | Recorded marker |
|---|---|
| avatar | `OS_SMOKE avatar body=main children=1` |
| shell | `OS_SMOKE shell phases=boot,login,desktop dock=left window=1 retry=ok` |
| terminal | `OS_SMOKE terminal bytes=ok frame=ok` |
| reconnect | `OS_SMOKE reconnect first=ok lost=ok retry=ok` |
| qaz | `OS_SMOKE qaz launch=ok scope=ok pathway=ok state=ok hint=ok complete=ok mastery=ok reject=visible eligibility=ok fallback=ok loss=clean retry=ok` |
| vera | `OS_SMOKE vera launch=ok status=ok ask=ok trace=ok error=local kill=ok` |
| vera3d | `OS_SMOKE vera3d enabled=ok connected=ok frame=ok` |

The logs contain expected dummy-renderer mesh warnings
(`Parameter "m" is null`) and, on the font-loading smokes, the expected
`Unable to load fontconfig` warnings. No `SCRIPT ERROR`, parse error or
assertion failure occurred.

These smokes use Godot's dummy renderer and cannot validate the live panel's
font metrics. The separate 1280×720 live interaction set is in
[`../godot-interaction-2026-11-17/`](../godot-interaction-2026-11-17/README.md).
