# UE5 config

These files are a **starting point only**, not a validated project setup.
No UE5 editor or build has read them.

The project is content-only for now:

- `EngineAssociation` is blank; set it to the owner's installed UE5 version.
- `Modules` is empty; the C++ body, PTY and terminal components are not scaffolded
  yet.
- The map path points to a vertical-slice map that does not exist yet.

## Performance intent

The slice targets a 75 FPS cap and a 60 FPS floor at 1920×1080 on named desktop
hardware. That is a measurement target, not a claim.

After the first import, record the actual values rather than assuming:

```text
t.MaxFPS 75
r.VSync 0
r.DynamicGlobalIlluminationMethod 0
r.ReflectionMethod 0
r.Shadow.Virtual.Enable 0
```

The exact renderer path, upscaler and Lumen settings depend on the UE5 version
and the target hardware. Do not add a 65–75 FPS claim before
[VERTICAL_SLICE.md](../VERTICAL_SLICE.md) Gate 4 records CPU and GPU frame times.
