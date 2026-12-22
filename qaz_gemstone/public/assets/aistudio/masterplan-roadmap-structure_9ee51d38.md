# Spatial Terminal Workspace: Masterplan & Architecture Roadmap

## 1. Vision & Core Paradigm
Traditional terminal emulators (Konsole, Terminator, Termux) are bound by a 1970s teletype scrollback buffer divided into rigid rectangular grids. **Spatial Workspace** respects their foundational strengths—raw speed, POSIX compliance, and keyboard-first ergonomics—while replacing static panes with an **infinite, GPU-accelerated 2D command canvas** designed for seamless desktop-to-mobile continuity.

### Core Pillars
1. **Zero-Latency GPU Rendering:** Built in Rust with `wgpu` for sub-frame input latency across dozens of live sessions.
2. **Keyboard-Driven Spatial Magnetism:** Eliminates mouse-dragging chaos via directional jumping (`Alt + HJKL`), magnetic auto-tiling, and semantic zoom.
3. **Semantic Zoom (Level of Detail):**
   - **100% Zoom:** Full interactive terminal with crisp glyph rendering and cursor control.
   - **50% Zoom:** Live status cards displaying active command, resource pulse, and trailing output lines.
4. **Visual Piping (`| spawn`):** Piping output to `spawn` materializes a connected child node beside the active prompt rather than splitting cramped panes.
5. **Cross-Device Viewport Continuity:** A single coordinate graph synced across devices; mobile screens act as a swipe-driven single-node viewport over the exact same spatial map.

---

## 2. Repository & Folder Structure

```text
spatial-workspace/
├── Cargo.toml                  # Workspace root defining shared dependencies & profiles
├── README.md                   # Project overview, build instructions, & quickstart
├── docs/                       # Architecture specs & protocol definitions
│   ├── architecture.md         # High-level crate dependency graph & data flow
│   ├── spatial-protocol.md     # IPC/Sync spec for mobile-to-desktop state
│   └── semantic-zoom.md        # Rendering rules for 100% vs. 50% zoom states
│
├── crates/                     # Core platform-agnostic Rust libraries
│   ├── core-pty/               # Pseudo-terminal (PTY) & process management
│   │   ├── Cargo.toml
│   │   └── src/
│   │       ├── lib.rs
│   │       ├── pty_session.rs  # Spawning & managing local/SSH shells
│   │       ├── vte_parser.rs   # ANSI escape code & VT100 stream parsing
│   │       └── visual_pipe.rs  # Handling `| spawn` & structured output objects
│   │
│   ├── spatial-engine/         # 2D infinite canvas & camera logic (headless)
│   │   ├── Cargo.toml
│   │   └── src/
│   │       ├── lib.rs
│   │       ├── canvas.rs       # 2D coordinate grid & spatial indexing (R-tree)
│   │       ├── magnetism.rs    # Auto-tiling, snapping, & cluster grouping
│   │       ├── navigation.rs   # Directional jumping (Alt+HJKL) & jump-to search
│   │       └── camera.rs       # Viewport math, smooth panning, & semantic zoom
│   │
│   ├── gpu-renderer/           # Hardware-accelerated rendering engine (wgpu)
│   │   ├── Cargo.toml
│   │   ├── shaders/            # WGSL shaders for text glyphs, threads, & cards
│   │   │   ├── glyph.wgsl
│   │   │   └── connection.wgsl
│   │   └── src/
│   │       ├── lib.rs
│   │       ├── atlas.rs        # Font rasterization & glyph texture caching
│   │       ├── lod_card.rs     # 50% zoom "live status card" renderer
│   │       └── pipeline.rs     # Render pass orchestration
│   │
│   └── sync-daemon/            # Session persistence & cross-device state
│       ├── Cargo.toml
│       └── src/
│           ├── lib.rs
│           ├── state_tree.rs   # Serializable workspace & node graph state
│           └── transport.rs    # Encrypted peer-to-peer / SSH state sync
│
├── apps/                       # Platform-specific entry points & input handling
│   ├── desktop/                # Linux, macOS, & Windows native windowing (winit)
│   │   ├── Cargo.toml
│   │   └── src/
│   │       ├── main.rs
│   │       ├── keybinds.rs     # Keyboard-first shortcuts & command palette
│   │       └── clipboard.rs    # Cross-platform clipboard & selection handling
│   │
│   └── mobile/                 # Android / iOS viewport wrapper
│       ├── Cargo.toml
│       └── src/
│           ├── lib.rs          # JNI / Swift FFI bindings
│           └── gestures.rs     # Swipe-to-glide viewport & touch controls
│
└── assets/                     # Default themes, bundled monospace fonts, & icons
    ├── fonts/
    └── themes/
```

---

## 3. Development Roadmap

### Phase 1: Foundation & Headless Core (Weeks 1–4)
**Goal:** Establish a rock-solid PTY backend and testable 2D coordinate math without UI overhead.
- [ ] Initialize Cargo workspace (`Cargo.toml`) and configure CI linting/testing.
- [ ] Implement `core-pty`: Spawn local shells (`portable-pty`) and parse ANSI/VT100 escape streams (`vte`).
- [ ] Implement `spatial-engine`: Build 2D node bounding boxes, R-tree spatial indexing, and camera viewport transforms.
- [ ] Build magnetic auto-tiling (`magnetism.rs`) so newly spawned nodes snap cleanly next to parent nodes without overlap.
- [ ] Write unit tests verifying directional keyboard jumping (`Alt + HJKL`) across complex node layouts.

### Phase 2: GPU Canvas & Desktop MVP (Weeks 5–9)
**Goal:** Render a playable, ultra-fast 2D terminal canvas on Linux, macOS, and Windows.
- [ ] Set up `apps/desktop` windowing and event loop via `winit`.
- [ ] Build `gpu-renderer` text pipeline: Subpixel glyph atlas rasterization (`cosmic-text` or `swash`) and instanced quad rendering in `wgpu`.
- [ ] Implement smooth spring-damped camera panning and zooming (`camera.rs`).
- [ ] Add `Ctrl + P` Command Palette for instant fuzzy jump-to-node navigation by directory, title, or running process.
- [ ] Implement zero-friction GUI settings overlay backed by a human-readable TOML config file.

### Phase 3: Semantic Zoom & Visual Piping (Weeks 10–14)
**Goal:** Deliver the signature spatial workflows that differentiate the platform from legacy grid terminals.
- [ ] Implement Semantic Zoom threshold transitions: Morph full terminal views into `lod_card.rs` live status cards below 60% zoom.
- [ ] Build `visual_pipe.rs` and custom shell integration hooks to intercept `| spawn` commands.
- [ ] Render Bezier connection threads (`connection.wgsl`) linking parent prompts to spawned child output nodes.
- [ ] Add cluster collapse/archive actions to fold completed command trees with a single keystroke.

### Phase 4: Persistence & Cross-Device Mobile Viewport (Weeks 15–20)
**Goal:** Bridge desktop power workflows with mobile monitoring and session continuity.
- [ ] Implement `sync-daemon` background service to keep PTY sessions alive independently of the UI window (replacing `tmux`).
- [ ] Build encrypted state serialization (`state_tree.rs`) for syncing node coordinates, scrollback buffers, and active layouts.
- [ ] Scaffold `apps/mobile` (Android NDK / iOS FFI) rendering the `wgpu` surface on mobile GPUs.
- [ ] Implement mobile viewport snapping and directional swipe gestures (`gestures.rs`) to glide across the desktop spatial grid.

---

## 4. Key Technical Risks & Mitigations

| Risk | Impact | Mitigation Strategy |
| :--- | :--- | :--- |
| **Spatial Disorientation** | Users lose track of active terminals on an infinite canvas. | Enforce magnetic grid alignment, provide a corner semantic radar/minimap, and bind `Ctrl+P` instant search. |
| **GPU Memory Bloat** | Rendering 30+ full-resolution terminal buffers exhausts VRAM. | Use frustum culling (render only visible nodes) and switch off-focus/zoomed-out nodes to lightweight `lod_card` summaries. |
| **Mobile Bandwidth / Battery** | Streaming raw high-frequency terminal output drains mobile devices. | Delta-encode terminal grid updates in `sync-daemon` and throttle background node refresh rates when zoomed out. |
| **Shell Integration Friction** | Custom `| spawn` syntax breaks standard POSIX scripts. | Implement `spawn` as a lightweight standalone CLI binary communicating over a local Unix domain socket / named pipe. |

---

## 5. Immediate Next Steps
1. **Scaffold the Workspace:** Create the directory tree and initialize `crates/spatial-engine` first.
2. **Prototype Camera & Magnetism:** Validate keyboard navigation (`Alt + HJKL`) using simple colored rectangles in `wgpu` before integrating full font rendering.
3. **Define the Socket Protocol:** Specify the JSON/MessagePack schema used by the `spawn` helper binary to request new child nodes from the host workspace.
