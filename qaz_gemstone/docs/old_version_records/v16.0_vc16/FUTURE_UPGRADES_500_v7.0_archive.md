# QAZ GEMSTONE OS — Historical Upgrades Archive (520 Items)

> **Historical Archive Notice (v11.0 Reconciliation):** This 520-item backlog was captured from the earlier Phase 6.0 / `v7.0` snapshot and is preserved strictly for historical reference. The canonical, actionable 500-item specification is now [`docs/QAZ_GEMSTONE_500_UPGRADE_ROADMAP.md`](./QAZ_GEMSTONE_500_UPGRADE_ROADMAP.md).

---

## 1. Android Portrait Mode & Glass Quick Shade (Items 1–52)
1. Support live backdrop blur via `RenderEffect.createBlurEffect` on Android 12+ (`API 31+`) behind `QazGlassQuickShade`.
2. Add adjustable glass opacity slider (`0.60` to `0.98`) in Settings for `QazGlassQuickShade`.
3. Add second swipe page inside `QazGlassQuickShade` for expanded media controls and tier shortcuts.
4. Show live Wi-Fi link speed (Mbps) and signal bar tier inside the Network quick tile via `NetworkCapabilities`.
5. Show live USB / ADB / Reverse-Tethering state detection in the Hotspot quick tile when available.
6. Add live battery charging wattage / current (`BATTERY_PROPERTY_CURRENT_NOW`) readout in the Battery quick tile.
7. Add long-press handler on each `GlassQuickTile` to inspect raw capability diagnostics inline.
8. Add Do-Not-Disturb / Zen status tile opening OS Notification Zen Settings via zero-permission intent.
9. Add Location status quick tile opening OS Location Settings panel without requesting `ACCESS_FINE_LOCATION`.
10. Add NFC toggle status readout & OS NFC Settings shortcut inside `QazGlassQuickShade`.
11. Add per-profile saved desktop icon pin layouts bound to `OPERATOR`, `DEV_ROOTLESS`, `MEDIA_DJ`, and `AUDIT_SEC`.
12. Add per-profile saved power policy and default isolation tier bindings on profile switch.
13. Add custom operator profile creator modal (custom badge name + neon accent tint).
14. Support vertical fling velocity thresholds so quick gentle pulls still expand/collapse `QazGlassQuickShade` smoothly.
15. Add scrim tap-outside dismissal overlay underneath `QazGlassQuickShade` when expanded in portrait mode.
16. Add dynamic portrait status clock & seconds toggle inside the Android top status bar.
17. Add portrait launcher page indicators and horizontal paged app grids for >16 pinned icons.
18. Add pull-up bottom app drawer gesture on portrait home screen mirroring Android launcher ergonomics.
19. Support folder grouping of desktop coin icons in portrait mode (e.g., `Dev`, `Media`, `Android`).
20. Add drag-to-reorder grid slots persisted into `DesktopAppEntity.sortOrder` in Room.
21. Add drag-over floating Trash Bin zone in portrait mode to unpin/remove shortcuts visually.
22. Add one-handed reachability shrink mode toggle inside the portrait Quick Shade.
23. Persist `AndroidAppsPlacePanel` selected category filter and search query across rotations.
24. Add pinned-widget strip slot (Clock, System RSS, Mini SkullGems v1.0) on Portrait Page 2.
25. Add foldable hinge posture awareness via Jetpack `WindowInfoTracker` for table-top media playback.
26. Add predictive back gesture scale preview animation (`PredictiveBackHandler`) for closing floating windows.
27. Add portrait notification log buffer collecting QAZ local events (SAF exports, cron runs, LLM imports).
28. Add quick brightness preview curve synced with Settings display panel launch.
29. Add haptic feedback option toggle synchronized with sound effect packs on tile press.
30. Support quick screenshot capture of Compose desktop canvas exported straight into Tier 3 `exports/`.
31. Add pinned web bookmark favicon fetching/monogram fallback using `QazDynamicCoinIconGenerator`.
32. Add quick share-sheet intent receiver so external Android links can be saved as `dyn:` coin shortcuts.
33. Add portrait multi-window split-screen vertical stack (Terminal top + Vim/Files bottom).
34. Add keyboard-aware bottom bar auto-hide when IME is open inside Terminal or Messenger.
35. Support quick-switch pill on bottom navigation long-press to jump directly to L1–L4 tiers.
36. Add compact Mini SkullGems bar above Android bottom navigation when audio is playing on Desktop.
37. Add per-tile accent color customization in Settings (Cyan, Magenta, Emerald, Amber).
38. Add accessibility high-contrast border mode for `QazGlassQuickShade` glass cards.
39. Add TalkBack semantic state descriptions (`stateDescription`) on every `GlassQuickTile`.
40. `[DONE - Phase 6.4]` Add battery thermal warning pill directly inside `QazGlassQuickShade` when `THERMAL_STATE >= MODERATE`.
41. Add Airplane Mode warning banner inside curl/network screens when `tileStatus.airplaneModeOn` is true.
42. Add portrait lock-screen / idle ambient screensaver with clock & rotating StitchReaper gemstone.
43. Support portrait home grid density presets (`3x4`, `4x5`, `5x6`).
44. Add quick toggle for showing/hiding floating `QazCompanionFloatingCoin` per layout mode.
45. Save floating coin X/Y position across restarts via DataStore preferences.
46. Add magnetic edge snap for `QazCompanionFloatingCoin` so it never obscures important nav buttons.
47. Add quick gesture from `QazCompanionFloatingCoin` (swipe up to open Companion, double-tap for Messenger).
48. Add search bar shortcut pill inside Portrait `DesktopShellScreen` for instant app/command filtering.
49. Add pinned recent Tier 3 files section inside the Portrait Quick Shade expandable drawer.
50. Add per-route onboarding tooltips in Portrait Mode dismissible once read.
51. Add orientation-lock override chip directly inside `QazGlassQuickShade`.
52. Support export/import of Portrait layout + DataStore preferences as a Tier 4 backup JSON bundle.

## 2. PS Vita Coin Iconography, Auto-Generator & StitchReaper Boot (Items 53–104)
53. Add specular tilt-reactive sheen driven by device `Sensor.TYPE_ROTATION_VECTOR` when user toggles gyro shimmer.
54. Add offline PNG rasterizer in Kotlin (`Bitmap` + `Canvas` -> Tier 1 icon cache) mirroring `scripts/generate_qaz_coin_icon.py`.
55. Add interactive Icon Studio preview dialog inside `ANDROID_SHORTCUTS` to customize monogram & palette before pinning.
56. Add 6 additional metallic alloy palettes in `QazDynamicCoinIconGenerator` (Titanium, Copper Rose, Cobalt, Obsidian, Jade, Plasma).
57. Add 4 new geometric crest vector motifs (Hexagon Core, Crowned Gem, Circuit Cross, Pulse Ring).
58. Add user-selectable image crop-to-coin import via zero-permission `PickVisualMedia` photo picker.
59. Add double-tap spin animation choice (`360°`, `720°`, `Flip-Bounce`, `None` for reduced motion).
60. Respect `Settings.Global.ANIMATOR_DURATION_SCALE` and accessibility Reduce Motion automatically on coin clicks.
61. Add long-press `App Info` sheet inside coin dropdown showing install size, launch target, and tier shield policy.
62. Add long-press `Pin to Dock` / `Unpin from Dock` action for portrait and landscape taskbars.
63. Persist regenerated `dyn:` coin keys cleanly for system apps too with a `Reset Original Badge` option.
64. Add batch remaster command in Package Manager (`Remaster All Icons to Vita Coins`).
65. Integrate `scripts/generate_qaz_coin_icon.py` into a Gradle build task for generating new density mipmaps/drawables.
66. Add anti-aliased bevel shadow ring around `dyn:` coins in `QazVitaCoinIcons.kt`.
67. Support multi-letter (1–3 char) monogram scaling automatically for compact abbreviations (`SSH`, `VIM`, `PY`, `X11`).
68. Add category micro-ring tinting (Emerald = Android, Cyan = Terminal/System, Magenta = Media/Companion, Amber = Dev).
69. Add smooth crossfade transition when `regenerateAppCoinIcon` swaps palette & variant on a coin.
70. Add StitchReaper Boot progress telemetry timeline showing real step status (`Init Tiers`, `Room Seed`, `Codec Codex`, `PTY Ready`).
71. Add `Skip on Tap` / `Hold to Replay Diagnostics` option on `StitchReaperBootOverlay`.
72. Add optional custom boot audio chord synced with `AudioPackTheme` when app cold-launches.
73. Add optical chromatic dispersion (subtle R/G/B offset halo) during gemstone facet rotation on boot.
74. Support user-selectable boot crest style (`StitchReaper OS`, `QAZ Minimal Gem`, `Fast Instant Boot`).
75. Add GPU-friendly layer caching (`graphicsLayer { compositingStrategy = CompositingStrategy.Offscreen }`) on `StitchReaperBootOverlay`.
76. Verify transparent crest crispness across `mdpi` through `xxxhdpi` displays using vector/WebP sizing rules.
77. Add animated coin sound wave ripple ring expanding outward on single tap for tactile clarity.
78. Add distinct visual glow flash when double-tap triggers `openDesktopAppAsFloating`.
79. Add Trash confirmation snackbar with `Undo` button when an Android shortcut or package is trashed via long-press.
80. Add dedicated `Trash Bin` sheet listing recently unpinned/removed shortcuts for instant restore.
81. Support exporting all `dyn:` SVG/PNG coin badges as a shareable icon pack ZIP in Tier 4 `volumes/`.
82. Add CLI command `qaz-icongen --export <AppName>` writing a PNG icon into Tier 3 using Kotlin Canvas rasterization.
83. Add live theme preview strip inside Settings showing 4 coin badges side-by-side in `VITA_HOLO` vs `CLASSIC`.
84. Support custom SVG path string input in `QazDynamicCoinIconGenerator` JSON presets.
85. Add subtle inner engraved notch tick marks (clockwork bezel) selectable per coin variant.
86. Ensure long app labels wrap gracefully at 2 lines with balanced ellipsis and zero clipping.
87. Add badge counter dot on Messenger coin icon reflecting unread channel messages.
88. Add playing-eq indicator ring around `SkullGems` coin icon only while audio playback is active.
89. Add subtle tier shield corner glyph option (`L1`..`L4`) toggleable in Settings.
90. Cache parsed `DynamicCoinSpec` objects in memory to avoid repeated string splitting during list scroll.
91. Add Robolectric pixel/render test validating `dyn:` coin key round-trips across all 6 palettes and 4 variants.
92. Add dark vs AMOLED pure-black background optimization behind borderless transparent coins.
93. Add desktop wallpaper dimming slider in Settings so borderless coins always pop cleanly over `neon_fuji`.
94. Support custom user wallpaper upload via zero-permission `PickVisualMedia` stored in Tier 1 `wallpapers/`.
95. Add parallax tilt option for wallpaper background layer synchronized subtly with scroll offsets.
96. Allow `QazShortcutCatalog` to auto-generate a `dyn:` icon key during first-time template pinning as a user option.
97. Add icon size preset slider (`Compact 52dp`, `Standard 62dp`, `Large 74dp`) in Settings.
98. Add haptic micro-tick option synchronized with long-press `DropdownMenu` reveal.
99. Add icon search highlight ring when filtering apps in `DesktopShellScreen`.
100. Provide deterministic unit coverage for `QazDynamicCoinIconGenerator.regenerateKey` full cycle coverage.
101. Document `scripts/generate_qaz_coin_icon.py` flags and color table in `/docs/MASTER_PLAN.md`.
102. Add Android App Shortcut (`ShortcutManager` static/dynamic shortcuts) launching directly into Terminal, Files, or SkullGems v1.0.
103. Render adaptive monochrome themed icon (`res/mipmap-anydpi-v26/ic_launcher.xml` `<monochrome>`) for Material You home screens.
104. Add custom QAZ SplashScreen API (`Theme.SplashScreen`) color-matched to `StitchReaperBootOverlay` for zero white flash on launch.

## 3. SkullGems QAZ Music Player v1.0 & Audio DSP (Items 105–156)
105. Rename internal class comments and remaining helper docs cleanly to match `SkullGems QAZ Music Player v1.0`.
106. Add real `Equalizer` + `BassBoost` + `Visualizer` Android audio session bindings (attached to `MediaPlayer.audioSessionId`) for external SAF files.
107. Implement genuine 5-band biquad IIR filter bank in Kotlin inside `QazSynthTrackRenderer` so EQ bands shape real SAF PCM if decoded.
108. Add `.m3u` / `.m3u8` / `.pls` playlist file import and export via SAF in `SkullGems` media menu.
109. Extract embedded ID3 / Vorbis comment metadata (`MediaMetadataRetriever`: title, artist, album, album art bitmap, bitrate, duration) on SAF track load.
110. Render extracted embedded album art inside a spinning PS Vita disc coin beside the track display.
111. Add gapless crossfade transition (configurable `0s`–`6s`) between playlist tracks.
112. Add A-B loop marker pins for practicing or looping audio stems inside `SkullGems v1.0`.
113. Add 10-band Winamp-classic parametric EQ mode toggle alongside the 5-band compact EQ.
114. Add custom user EQ preset saving & deleting persisted via JSON in Tier 4 `audio/eq_presets.json`.
115. Add stereo balance L/R slider and mono fold-down diagnostic switch.
116. Add real-time FFT spectral flux beat detector driving visualizer peak hold bars.
117. Add `Visualizer` permission-free fallback + optional runtime `RECORD_AUDIO` visualization mode disclosure (never required!).
118. Add Winamp-classic `.wsz` color palette skin presets (`Base Cyber`, `Amber CRT`, `Emerald Matrix`, `Crimson Skull`).
119. Add audio sleep timer (`15m`, `30m`, `60m`, `End of Track`) integrated with Power Manager recommendations.
120. Add audio format converter/WAV bounce utility exporting any 6 procedural synth loops to Tier 4 `.wav` files.
121. Add tempo BPM fine-tuner & independent pitch-shift control for the procedural DSP synth voices.
122. Add per-track waveform overview scrub cache so seeking shows instant amplitude peaks.
123. Add queue drag-reorder handles and `Play Next` context action on playlist rows.
124. Add playlist search & genre/codec filter pills above the queue list.
125. Add duplicate-track deduplication check when importing multiple folders via `OpenDocumentTree`.
126. Add persisted queue & last playback position restoration across app restarts via JSON store.
127. Add `MediaSession` + foreground notification bar transport controls (when user actively plays audio in background, compliant with Play policy).
128. Add audio focus handling (`AudioManager.requestAudioFocus`) to duck or pause cleanly during incoming calls/navigation prompts.
129. Add `ACTION_AUDIO_BECOMING_NOISY` receiver to pause playback automatically when headphones unplug.
130. Add USB/Bluetooth audio output device detection badge (`MediaRouter` / `AudioManager.getDevices`) in `SkullGems v1.0`.
131. `[DONE - Phase 6.4]` Add `SkullGems` terminal remote control CLI (`qaz-amp next|prev|pause|play|eq <preset>|status`).
132. Add 4 new procedural synth genres (`Cyberpunk Industrial`, `Vaporwave Tape`, `Breakbeat Glitch`, `Acoustic Pluck`).
133. Add harmonic distortion & bitcrusher DSP effect toggles in the SkullGems FX menu.
134. Add live stereo phase correlation goniometer (Lissajous X-Y scope) as Visualizer Style #9.
135. Add Codec Codex filter tabs (`Hardware Codecs`, `Software Codecs`, `Container Support`, `Bitrate Ranges`).
136. Query `MediaCodecInfo.AudioCapabilities.supportedSampleRates` and bitrate bounds cleanly inside `QazMediaCodecProbe`.
137. Add external SAF track test-decode diagnostic button verifying whether Android `MediaExtractor` can parse headers.
138. Add `Export Codec Codex Report` button saving JSON/Markdown hardware decoder table to Tier 3.
139. Add lockable Mini Deck floating window mode (`280x160dp` compact SkullGems strip in Freeform Stage).
140. Add bookmark/favorites star toggle per track saved in Room or local JSON library.
141. Add recently played history drawer inside Media Menu.
142. Add keyboard shortcuts (`Space` Play/Pause, `N` Next, `P` Prev, `+`/`-` Volume) for external hardware keyboards.
143. Add LUFS / RMS loudness meter bar alongside L/R Peak VU meters.
144. Add audio cue-sheet `.cue` parser splitting long mixes into virtual track chapters.
145. Add procedural ambient rain / server-fan / vinyl-crackle noise bed layer mixer with independent gain slider.
146. Add batch SAF folder recursive depth limit control (`Top Only` vs `Recursive 3 Levels`).
147. Add error retry banner on corrupt/moved SAF audio URIs with one-tap re-locate.
148. Add customizable audio pack synthesizer envelopes (ADSR tuning) for UI SFX in `QazAudioEngine`.
149. Add custom `.wav`/`.ogg` user SFX slot overrides inside Tier 1 `sfx/` for coin and folder flip sounds.
150. Add per-sound-effect mute switches (mute coin click while keeping Messenger chime active).
151. Pre-warm `AudioTrack` buffer safely to eliminate first-tap latency on older Android API 26–28 devices.
152. Add automated Robolectric unit tests verifying `MediaMetadataRetriever` error safety and `.m3u` parser edge cases.
153. Add power-consumption readout tag inside Power Manager showing live `SkullGems` audio FPS cadence (`60Hz` vs `12Hz` Efficiency).
154. Add MIDI `.mid` note event preview inspector inside Codec Codex when a MIDI file is picked.
155. Add equalizer auto-gain compensation toggle to avoid clipping when `+12dB` sliders are raised.
156. Add `SkullGems v1.0` changelog & keyboard legend dialog under its `Help` menu.

## 4. Offline AI LLM Import Bridge & QAZ Companion NPC (Items 157–208)
157. Add GGUF tokenizer & chat template inspector (`tokenizer.chat_template`, `tokenizer.ggml.model`) in `LocalLlmBridge`.
158. Add GGUF quantization type decoder (`Q4_K_M`, `Q8_0`, `F16`, etc. via `general.file_type`) displayed on the Companion card.
159. Add ONNX protobuf varint wire parser in pure Kotlin to inspect ONNX `ir_version`, `producer_name`, and input/output tensor names.
160. Add TFLite FlatBuffer root table parser inspecting model description string and tensor count without loading weights into RAM.
161. Add multi-model registry list allowing operators to import and switch among several `.gguf`/`.json` manifests instead of one active slot.
162. Support editing custom `localServerUrl` (`http://127.0.0.1:<port>`) directly in QAZ Companion UI with validation enforcing loopback-only hosts.
163. Support OpenAI-compatible `/v1/chat/completions` streaming SSE (`text/event-stream`) from local `127.0.0.1` runtimes (`llama-server`, `ollama`).
164. Add `/api/tags` model dropdown auto-populated from detected local loopback Ollama daemon models.
165. Add temperature, top-p, max-tokens, and system prompt sliders for local loopback `127.0.0.1` queries.
166. Add `Abort Generation` button cancelling in-flight loopback HTTP calls immediately via coroutine `Job.cancel()`.
167. Add optional user-supplied native JNI runtime plugin contract (`libqaz_llama_bridge.so` loader check) disabled by default with honest status.
168. `[DONE - Phase 6.4]` Expand JSON Adapter Manifest schema to support context variables (`{tier}`, `{track}`, `{pty_count}`, `{model}`).
169. Add built-in JSON Adapter Manifest template generator (`Create Sample Persona JSON`) exporting to Tier 3 `companion/persona.json`.
170. Add prompt library presets (`Inspect Active Tier Errors`, `Summarize Tier 3 Workspace`, `Explain Hex Dump`, `Audit Power Policy`).
171. Add one-tap context attachment chips (`Attach qazfetch`, `Attach Power Snapshot`, `Attach Last Terminal Output`) sent into local prompt.
172. Add QAZ Companion mood animations (avatar rim aura shifting Cyan -> Emerald -> Coral -> Violet smoothly by mood).
173. Add optional 4-pose QAZ avatar expression pack (`Attentive`, `Coding`, `Music`, `Alert`) generated cleanly at build time.
174. `[DONE - Phase 6.4]` Add `Clear Chat History` and `Export Chat as Markdown` buttons inside QAZ Companion.
175. Add offline markdown code-block formatting + `Run in Terminal` / `Open in Vim` action chips inside Companion replies.
176. Add RAM pre-flight advisory inside Companion warning when a 7B GGUF file exceeds `deviceAvailableBytes` memory headroom.
177. Add disk space warning before caching manifests when `internalAppVolumeAvailableBytes < 256 MB`.
178. Add latency timer badge (`elapsedMs` + `tokens/sec` when returned by loopback server) on each response bubble.
179. Add SHA-256 verification status button allowing user to re-verify persisted SAF URI integrity on demand.
180. Add friendly recovery action button (`Re-grant SAF Read Permission`) when a previously pinned external `.gguf` URI becomes inaccessible.
181. `[DONE - Phase 6.4]` Add Messenger `#qaz-companion` bridge parity so `#qaz-companion` also evaluates imported JSON rules and reachable `127.0.0.1` loopback daemon!
182. `[DONE - Phase 6.4]` Add terminal command `qaz-llm ask "<prompt>"` that prints QAZ Companion or reachable loopback response directly to shell stdout.
183. `[DONE - Phase 6.4]` Add terminal command `qaz-llm probe <port>` testing custom localhost inference ports cleanly.
184. Add Companion reminder notes backed by Room/JSON checklists inside Tier 1 `companion/tasks.json`.
185. Add voice input button wired to zero-cloud Android `SpeechRecognizer` (gracefully hidden if unavailable) strictly optional and user-initiated.
186. Add offline Android `TextToSpeech` toggle for QAZ replies with pitch/rate controls and immediate stop button.
187. Add JSON schema validator UI highlighting syntax line/column errors when a user imports a malformed `.json` manifest.
188. Add `CompanionMood` trigger badge when long-running `python` or `tar` operations succeed or fail.
189. `[DONE - Phase 6.4]` Add searchable chat history filter inside QAZ Companion.
190. Add Companion quick-help overlay tutorial guiding users through setting up a local llama.cpp HTTP server on localhost.
191. Ensure strict zero-outbound-internet guarantee by validating `isLoopbackUrl()` inside both Kotlin unit tests and connection layer.
192. Add unit test coverage for `evaluateJsonRulesText` case-insensitivity, regex-free safety, and fallback `default_reply`.
193. Add GGUF v2 and v3 endianness & unsigned `uint32` edge-case fuzz tests in JVM unit suite.
194. Add SAF `SecurityException` recovery test verifying `importError` populates cleanly and clears `isImportingModel`.
195. Add idle auto-sleep state on `QazCompanionFloatingCoin` under `PowerProfile.LOW_RESOURCE`.
196. `[DONE - Phase 6.4]` Add custom persona greeting message override loaded from imported `.json` manifest `greeting` field.
197. Add Companion knowledge indexing of Tier 3 local `README.md` / `NOTES` files via pure-Kotlin BM25 / keyword search (0 cloud, 100% deterministic!).
198. `[DONE - Phase 6.4]` Add `Inspect Model Tensors` dialog summarizing GGUF header metadata without allocating tensor buffers.
199. Add QAZ Companion mini floating overlay mode (`floating window`) toggleable from desktop dock.
200. Support pasting model SHA-256 checksum to verify downloaded external `.gguf` against expected publisher hash.
201. Add `Reset Companion Bridge` button clearing both manifest and loopback host cache cleanly.
202. Add multi-line Shift+Enter prompt composer with character count inside `QazCompanionScreen`.
203. Add keyboard navigation (`Up`/`Down` prompt history recall) inside Companion input bar.
204. Add automatic Companion tip notice when Termux-free native `/system/bin/sh` or Python container logs an error.
205. Add Companion theme skin matching QAZ wallpapers (`Neon Fuji`, `Neon Cat`, `Classic Dark`).
206. Add exportable Bridge Diagnostics summary showing GGUF inspect latency (`ms`), fingerprint type, and loopback probe status.
207. Verify zero accidental `INTERNET` data exfiltration in Companion bridge with static code audit test.
208. Keep zero Gemini/OpenAI/Anthropic SDK dependencies across Gradle configuration permanently.

## 5. Terminal Engine, Custom Programmer Keyboard & Linux Toolkit (Items 209–260)
209. Cross-compile `libqazpty.so` ARM64/x86_64 C++20 JNI binaries in CI with NDK r27c and bundle prebuilt `.so` libs into `jniLibs/`.
210. Add interactive `ioctl(TIOCSWINSZ)` column/row auto-resizing synchronized with `BoxWithConstraints` terminal character grid width.
211. `[DONE - Phase 6.4]` Upgrade `AnsiTextParser` to support 256-color (`\u001b[38;5;Nm`) and 24-bit TrueColor (`\u001b[38;2;R;G;Bm`) SGR sequences.
212. Support alternate screen buffer (`\u001b[?1049h` / `\u001b[?1049l`) for interactive pager workflows inside `TerminalWorkspaceScreen`.
213. Add real VT100 cursor movement and line-erase (`\u001b[K`, `\u001b[2K`, `\r` progress overwrite) for clean `top`/progress bar output.
214. Add custom built-in Hacker/Programmer virtual keyboard drawer with full QWERTY + `Ctrl`, `Alt`, `Esc`, `Tab`, `|`, `~`, `{`, `}`, `[`, `]`, arrows.
215. Add non-destructive `Minimize Native IME` button chip on keyboard overlay allowing instant switch to QAZ Programmer Keyboard without losing shell focus.
216. Support pinch-to-zoom font scaling (`10sp`–`22sp`) inside terminal output viewport, synced with DataStore `terminalFontSizeSp`.
217. `[DONE - Phase 6.4]` Add `Ctrl+R` interactive reverse-search bar searching persisted per-tab command history (`TerminalSessionEntity.commandHistory`).
218. `[DONE - Phase 6.4]` Add terminal command palette modal listing all `qaz-*` and GNU/QAZ tools with parameter templates.
219. Add collapsible left/right Terminal Side Panel tabs (`Sessions`, `Active Tier Files`, `Env & Mounts`, `Quick Snippets`) riced cleanly in cyan/magenta glass.
220. Add clickable file paths in terminal stdout (`ls`, `grep`, `sha256sum`) opening directly in `VimEditorScreen` or `Files`.
221. Add clickable HTTPS URLs in terminal stdout opening safely via zero-permission browser intent.
222. Implement real built-in POSIX utilities in Kotlin (`wc`, `head`, `tail`, `sort`, `uniq`, `diff`, `base64`, `xxd`, `stat`) operating strictly within active tier boundaries.
223. Support shell pipeline chaining (`|`) and `>` / `>>` tier-safe file redirection inside `QazTerminalBuiltins` fallback chains.
224. Add `tar -tzf` and `tar -xzf` extraction inside `LinuxToolkitEngine` with strict zip-slip canonical path validation.
225. Add `git diff` unified hunk viewer and `git checkout <commit>` snapshot restore inside `qaz-git` (Tier 3 `.qazgit`).
226. Add real-time `watch -n 2 <builtin>` periodic output view inside Terminal and `LinuxAppsSuiteScreen`.
227. Add `curl` custom HTTP headers, POST JSON body editor, timing waterfall (DNS/Connect/TTFB), and response save-to-Tier-3 button.
228. `[DONE - Phase 6.4]` Add `nslookup` / `InetAddress.getAllByName` DNS inspection tool (`qaz-dns <host>`) with no privileged raw sockets.
229. Add `ping` TCP connect latency probe (`Socket.connect` on port `443`/`80` when ICMP raw sockets are restricted on rootless Android).
230. Add `man` full-text search + interactive `Try Example` button executing examples directly inside the active PTY tab.
231. Add custom `.qazrc` alias editor allowing users to persist custom command aliases across app launches.
232. Add split horizontal/vertical terminal pane layout inside a single workspace tab (`Split H` / `Split V`).
233. Add terminal bell visual flash + optional audio pack ping on `\u0007` bell character.
234. Add session logging toggle recording timestamped PTY transcripts cleanly to Tier 2 `logs/`.
235. Add text selection + one-tap `Copy Selection` and `Send to Messenger Snippet` actions in terminal output.
236. `[DONE - Phase 6.4]` Add pattern highlighting (`[L1..L4]`, `127.0.0.1`, URLs) in terminal view.
237. **[DONE - Phase 6.5]** Add `/proc/cpuinfo`, `/proc/loadavg`, `/proc/meminfo` graceful SELinux-aware viewer showing exact permitted kernel lines + honest `Denied by SELinux` where blocked (`QazSecDevWorkbench.inspectProcEntry`, `qaz-proc`, SecDev Lab Proc tab).
238. **[DONE - Phase 6.5]** Add `qaz-env` tool to create, edit, and persist custom per-tier environment variables (`QAZ_PROJECT`, `EDITOR=vim`) persisted in Tier 2 `qaz_env.json` and surfaced in `env`.
239. Add `qaz-tree` ASCII directory tree printer scoped to active tier with depth flag (`-L 2`).
240. Add `qaz-find` file finder supporting size (`+10k`), extension (`*.py`), and modified time filters.
241. Add interactive `cron` daemon foreground tick toggle while QAZ app is in foreground, recording actual `lastRunSummary` timestamps.
242. Add `X11` loopback protocol handshake metrics (real TCP socket connection counter + active canvas FPS).
243. Add `xdraw` PNG/SVG export button saving drawings straight to Tier 3 `art/`.
244. Add `xcalc` expression parser supporting parentheses, trigonometry (`sin`, `cos`, `sqrt`), and hex/binary conversions.
245. Add `xsysmon` live sparkline graph history using actual periodic `DeviceSnapshot` readings.
246. Add multi-tab drag reordering on Terminal workspace tab bar.
247. `[DONE - Phase 6.4]` Add per-tab custom title rename dialog (`Shell 1` -> `Build Tier 3`).
248. Add keyboard macro recorder (`Record Sequence` -> `Bind Quick Key`).
249. Add per-tier color-coded left terminal prompt gutter bar matching `TIER_1`..`TIER_4` badge palette.
250. Add `clear-all-history` privacy wipe action clearing `commandHistory` and `transcriptTail` in Room.
251. `[DONE - Phase 6.4]` Add JSON pretty-printer (`jq`-style Kotlin formatter `qaz-jq <file.json>`) in terminal builtins.
252. `[DONE - Phase 6.4]` Add CSV column table formatter (`qaz-csv <file.csv>`) for quick terminal inspection of Tier 4 datasets.
253. Add `hexedit` byte search + in-place hex byte patch mode (with automatic `.bak` backup before write) inside `LinuxAppsSuiteScreen`.
254. Add `hexdump -C` mode inside `QazTerminalBuiltins`.
255. `[DONE - Phase 6.4]` Add `which <cmd>` resolver reporting whether a command is a QAZ Builtin, Linux App, or `/system/bin/sh` binary.
256. `[DONE - Phase 6.4]` Add `uptime` reporting real QAZ process uptime (`SystemClock.elapsedRealtime()` / process start delta) and device boot uptime.
257. `[DONE - Phase 6.4]` Add `date -u` and ISO-8601 formatter in terminal.
258. Add automated Robolectric tests covering every new `QazTerminalBuiltins` command (`uname`, `id`, `env`, `df`, `free`, `ps`, `sha256sum`, `qaz-rescue`, `qaz-icongen`).
259. Maintain zero Termux or tmux references forever via CI grep gate check.
260. `[DONE - Phase 6.4]` Add `Terminal` quick-launch widget/tile in `QazGlassQuickShade` opening straight into the active PTY tab.

## 6. Developer IDE, Multi-Language Framework & Python Tier 4 Container (Items 261–312)
261. Build an internal QAZ Project Inspector & Sandbox IDE view allowing users to browse app template/workspace files inside `Tier 3` safely without claiming APK self-recompilation on device.
262. Add Read/Write multi-file Code Editor tabs inside `VimEditorScreen` (switch open buffers without losing unsaved edits).
263. `[DONE - Phase 6.4]` Add syntax highlighting themes (`Dracula`, `Monokai`, `Gemstone`, `Solarized`) in `VimEditorScreen`.
264. Add line numbers gutter, active line highlight, matching bracket indicator, and indentation guide lines to `VimEditorScreen`.
265. `[DONE - Phase 6.4]` Add `yy`/`dd`/`p` yank/delete/put register clipboard and `u`/`Ctrl+R` undo-redo history stack in `VimEngine`.
266. Add `:split` / `:vsplit` dual-file side-by-side comparison inside `VimEditorScreen`.
267. Add `:find <pattern>` across all Tier 3 workspace files jumping directly to matched line numbers.
268. `[DONE - Phase 6.4]` Upgrade `PythonContainerEngine` with list comprehensions (`[x * 2 for x in nums if x > 1]`).
269. `[DONE - Phase 6.4]` Add tuple unpacking (`for k, v in data.items():`) in `PythonContainerEngine`.
270. `[DONE - Phase 6.4]` Add boolean logic operators (`and`, `or`, `not`, `in`, `not in`) inside `PythonContainerEngine`.
271. `[DONE - Phase 6.4]` Add `try / except Exception as e / finally` error handling blocks inside `PythonContainerEngine`.
272. Add simple `class` definition & instance attribute/method dispatch inside `PythonContainerEngine`.
273. `[DONE - Phase 6.4]` Add `any`, `all`, `enumerate`, `zip` builtins in `PythonContainerEngine`.
274. `[DONE - Phase 6.4]` Add `random` module (`random.randint`, `random.choice`, `random.random`) inside `PythonContainerEngine`.
275. `[DONE - Phase 6.4]` Add `datetime` module (`datetime.now`, `today`, `strftime`) inside `PythonContainerEngine`.
276. `[DONE - Phase 6.4]` Add `hashlib` module (`hashlib.sha256`, `hashlib.md5`) inside `PythonContainerEngine`.
277. `[DONE - Phase 6.4]` Add `statistics` module (`mean`, `median`, `stdev`) inside `PythonContainerEngine`.
278. `[DONE - Phase 6.4]` Add `re` regex module (`re.search`, `re.findall`, `re.sub`) inside `PythonContainerEngine`.
279. **[DONE - Phase 6.5]** Add `csv` module (`csv.parse`, `csv.dict_parse`, `csv.stringify`) inside `PythonStdlibModules`.
280. Add `qaz_plot` inline ASCII/Canvas chart output helper inside Python Lab returning interactive `Vico`/Compose charts for notebook outputs.
281. Add interactive Python REPL single-line input prompt bar below Python Lab output.
282. Support loading & saving `.py` scripts directly from/to mounted SAF folders via Tier 4 bridge.
283. Add JavaScript / TypeScript syntax validator & Rhino/QuickJS-free pure expression evaluator preview or WebView-free JSON/AST linter.
284. Add JSON Schema validator & formatter tool inside Dev IDE.
285. Add XML / AndroidManifest / Gradle syntax validator helper inside Dev IDE for exported project inspection.
286. Add Kotlin coroutine & Gradle snippet templates library inside Dev IDE (`Kotlin`, `Python`, `Bash`, `Makefile`, `Dockerfile` templates).
267. Add project scaffolder (`New Project`) creating starter `Python CLI`, `Bash Utility Suite`, `JSON LLM Rules Pack`, or `Web Static Bundle` in Tier 3.
288. Add Tier 3 Markdown live preview split pane for documentation editing (`README.md`, `WORKFLOW.md`).
289. Add code diff comparison view comparing live Tier 3 working files against latest `.qazgit` commit hash.
290. Add `.qazignore` pattern support inside `LinuxToolkitEngine.inspectGitStatus`.
291. Add line/column cursor telemetry and unsaved `[*] modified` badge in Vim statusline.
292. `[DONE - Phase 6.4]` Add configurable Tab width (`2` vs `4` spaces) and auto-indent in `VimEditorScreen`.
293. `[DONE - Phase 6.4]` Add find-and-replace bar & `:%s/old/new/g` substitution in `VimEditorScreen`.
294. Add file rename / duplicate / new directory buttons directly inside `VimEditorScreen` file picker sheet.
295. `[DONE - Phase 6.4]` Add `Read-Only L1 Guard` badge when opening files inside `TIER_1_SANDBOX_ROOT`.
296. `[DONE - Phase 6.4]` Add script execution budget (`50,000` steps) & recursion guard in `PythonContainerEngine`.
297. **[DONE - Phase 6.5]** Add traceback line reporting (`Traceback (line N): ...`) on `PythonContainerEngine` runtime errors.
298. **[DONE - Phase 6.5]** Add `print(..., end="")` and `sep=` keyword argument support in `PythonContainerEngine`.
299. **[DONE - Phase 6.5]** Add bitwise operators (`&`, `|`, `^`, `<<`, `>>`) plus `0x`/`0b` literals and `hex`/`bin`/`ord`/`chr` builtins in `PythonContainerEngine`.
300. `[DONE - Phase 6.4]` Add slice notation (`items[1:4]`, `text[::-1]`) in `PythonContainerEngine`.
301. `[DONE - Phase 6.4]` Add augmented assignment (`+=`, `-=`, `*=`, `/=`) inside `PythonContainerEngine`.
302. `[DONE - Phase 6.4]` Add `assert cond, "msg"` statement support for in-app unit test scripts inside `PythonContainerEngine`.
303. Add unit tests inside `PythonLab` runnable with a `Run Self-Tests` chip.
304. Add multi-language snippet share button posting formatted terminal/code cards directly to `#dev-tier3` Messenger channel.
305. Add Tier 3 codebase backup export to external SAF `OpenDocumentTree` target with SHA-256 manifest.
306. Add optional dark/light syntax palette option for outdoor readability.
307. Support opening `.py`, `.sh`, `.json`, `.md`, `.txt` directly from Android `Files` app via `ACTION_VIEW` zero-permission intent filter.
308. Add IDE command history palette for Vim `:` Ex commands.
309. Add variable inspector drawer in Python Lab listing final `env` globals after script completion.
310. Add benchmark timing comparison between script runs inside `PythonContainerEngine`.
311. **[DONE - Phase 6.5]** Add `qaz-lint` static checker detecting unclosed delimiters, mixed indentation, exposed key patterns, and `eval`/`exec` issues in active tier scripts (`QazSecDevWorkbench.lintScript`).
312. Document complete Tier 4 Python container grammar and available modules in `man python`.

## 7. Hardware HUD, Power Manager & Display/Cast Compatibility (Items 313–364)
313. `[DONE - Phase 6.4]` Add historical ring-buffer sparklines (`last 60 samples`) for RAM % and battery % in `PowerManagerScreen`.
314. `[DONE - Phase 6.4]` Add JSON export of current `DeviceSnapshot` diagnostics to Tier 4 `volumes/diagnostics/` for bug reports.
315. Add Display `HDR Capabilities` (`Display.HdrCapabilities.supportedHdrTypes`), wide color gamut (`isWideColorGamut`), and cutout safe-insets readout inside `DisplayProbe`.
316. Add external monitor / HDMI / USB-C DP `DisplayManager.DisplayListener` toast alert when a secondary display connects or disconnects live!
317. Add optional Compose `Presentation` secondary-display support projecting X11 canvas or `SkullGems` visualizer onto a connected secondary display!
318. Add graceful Cast error-handling card inside Display HUD explaining OEM Miracast vs Chromecast availability when `ACTION_CAST_SETTINGS` is missing or restricted.
319. Add `AudioManager` connected output routing probe (`Speaker`, `Wired Headset`, `Bluetooth A2DP`, `USB Audio`) in HUD Audio/Display tab.
320. Add sensor capability inventory (`Accelerometer`, `Gyroscope`, `Magnetometer`, `Barometer` presence-only via `SensorManager.getSensorList`, zero background polling!).
321. Add Vulkan & OpenGL ES version capability readout (`PackageManager.FEATURE_VULKAN_HARDWARE_LEVEL`, `ActivityManager.deviceConfigurationInfo.glEsVersion`).
322. Add hardware keystore / StrongBox presence probe (`PackageManager.FEATURE_STRONGBOX_KEYSTORE`) in Device Identity tab.
323. Add real thermal zone sysfs check fallback with explicit `Restricted by SELinux` label rather than guessing temperatures.
324. Add Android `BatteryManager.BATTERY_PROPERTY_ENERGY_COUNTER` & `CHARGE_COUNTER` (uAh) honest nullable reporting when device supports them.
325. Add automated battery-drop warning rule in `PowerAdvisor` when `batteryPct <= 15 && chargingState != CHARGING` suggesting `LOW_RESOURCE` profile.
326. Add per-feature power attribution breakdown inside `PowerManagerScreen` (PTY poll vs SkullGems Visualizer FPS vs Telemetry Refresh).
327. Add scheduled auto-efficiency switch (`Switch to Efficiency when battery < 25%` app-local toggle) in Settings/Power Manager.
328. `[DONE - Phase 6.4]` Add one-tap `Trim All Idle Caches` button clearing `cacheDir` temporary files and reporting reclaimed KB.
329. Add Storage Analyzer breakdown bar inside HUD Storage tab showing exact MB used by Tier 1, Tier 2, Tier 3, Tier 4, Room DB, and Cache.
330. Add SAF mount permission health check probing every `VolumeMountEntity` URI with `takePersistableUriPermission` verification.
331. Add Display refresh rate cap selector (`Native`, `60Hz Friendly`, `30Hz Low-Power` canvas frame pacing) for QAZ visualizers and animations.
332. Add Network transport details inside HUD (Metered vs Unmetered `NET_CAPABILITY_NOT_METERED`, Validated `NET_CAPABILITY_VALIDATED`, VPN transport flag — zero MAC/BSSID!).
333. Add CPU ISA extension feature flags (`NEON`, `AES`, `SHA2`, `64-bit ABIs`) from `Build.SUPPORTED_64_BIT_ABIS`.
334. Add memory pressure callback observer (`ComponentCallbacks2.onTrimMemory`) logging real Android trim events into `PowerManagerScreen`.
335. `[DONE - Phase 6.4]` Add interactive `Power Profile Comparison` matrix table comparing `BALANCED`, `EFFICIENCY`, `LOW_RESOURCE`, and `PERFORMANCE_PREVIEW`.
336. Add Quick HUD pin toggle keeping a mini draggable 1-line `RAM / Bat / Tier` ticker chip docked in Landscape mode.
337. Add Doze / App Standby Bucket readout (`UsageStatsManager.getAppStandbyBucket()` on API 28+ — zero extra permissions needed!) in Power Manager.
338. Add background execution restriction indicator (`ActivityManager.isBackgroundRestricted()` on API 28+).
339. Add Play Store / Installer source label (`PackageManager.getInstallSourceInfo`) cleanly inside Host OS HUD tab.
340. Add thermal stress advisor prompt linking active visualizer frame delay directly to `PowerPolicy`.
341. Add unit test verifying `ThermalStateMapper` boundaries across all `PowerManager.THERMAL_STATUS_*` constants.
342. Add unit test verifying `PowerAdvisor` outputs deterministic sorted recommendations without duplicate IDs.
343. Add Accessibility large-text / high-contrast layout verification pass on `DeviceHudExpandedPanel` tabs under `fontScale = 1.5f`.
344. Add keyboard focus traversal (`focusProperties`) across all 7 HUD tabs on Chromebook/DeX hardware keyboards.
345. Add automatic pause of `QazTelemetryRepository` refresh job whenever screen turns off (`PowerManager.isInteractive == false`).
346. Add explicit clear distinction between JVM heap limit (`Runtime.maxMemory()`) and native C/Compose PSS (`Debug.MemoryInfo`).
347. Add `qaz-hud --watch` mode in Terminal printing delta changes in PSS, heap, battery %, and open windows every 3 seconds.
348. Add clickable troubleshooting guides next to `Unavailable` / `Unsupported` HUD fields explaining Android API level requirements.
349. Add storage low-space threshold check (`StorageManager.getAllocatableBytes`) safely on API 26+.
350. Add Display aspect-ratio & dp-bucket diagnostic (`Compact` / `Medium` / `Expanded`) inside Display HUD card.
351. Add Vulkan GPU driver vendor/renderer string probe via offscreen EGL query only when HUD Display tab is open.
352. Add real-time `AudioTrack` underrun counter (`AudioTrack.underrunCount` on API 24+) diagnostic in Power Manager Workload card.
353. Add multi-window frame budget monitor tracking Compose frame skips locally during heavy visualizers.
354. Add quick `Copy Diagnostic JSON` button in `DeviceHudExpandedPanel` header.
355. Add SAF URI revocation auto-cleanup prompt inside HUD Storage card.
356. Add verified `NO_ROOT / NO_DEVICE_OWNER / NO_MAC_ADDRESS` privacy compliance badge inside HUD footer.
357. Add support for adaptive dark/light telemetry severity pills for colorblind accessibility.
358. Add automated Robolectric test mocking `ConnectivityManager` capabilities to test `AndroidQuickTilesProbe` offline/wifi/cellular branches.
359. Add automated Robolectric test verifying `DisplayProbe` secondary display enumeration cleanly.
360. Add `PowerManager` preset hotkey (`Ctrl+Shift+B` Efficiency toggle) on physical keyboards.
361. Add battery charge ETA / time-remaining (`BatteryManager.computeChargeTimeRemaining()` on API 28+) honest nullable display.
362. Add USB OTG / external mass storage prompt directing user safely to `OpenDocumentTree` SAF mount picker.
363. Add thermal policy auto-throttle safeguard automatically disabling `previewRefreshEnabled` when `ThermalState >= SEVERE`.
364. Add thorough user-facing tooltips explaining why QAZ never forces CPU governors or kills sibling Android apps.

## 8. External File Management, SAF & 4-Tier Isolation Security (Items 365–416)
365. Add multi-select batch file operations (`Copy`, `Move`, `Delete`, `Zip Archive`) inside `DualFilesScreen`.
366. Add side-by-side dual-pane file transfer (`Tier L1–L4 <-> SAF Mount`) drag/button workflow in Landscape mode.
367. Add inline image thumbnail & full viewer inside `DualFilesScreen` for `.png`, `.jpg`, `.webp` files in containers and SAF mounts.
368. Add inline audio preview button inside `DualFilesScreen` sending selected `.mp3`/`.flac`/`.wav` directly to `SkullGems v1.0`.
369. Add `Conflict Resolution` dialog (`Overwrite`, `Auto-Rename (1)`, `Skip`) when copying/exporting duplicate filenames to SAF.
370. Add progress indicator + cancellation token when copying large files (`>10 MB`) between SAF DocumentFile streams and Tier 4.
371. Add streaming chunked SHA-256 verification (`Verify Checksum`) action inside file inspector modal.
372. `[DONE - Phase 6.4]` Add sort toggles (`Name`, `Size`, `Date`) in `DualFilesScreen`.
373. `[DONE - Phase 6.4]` Add search filter bar inside both the Container pane and the External SAF pane of `DualFilesScreen`.
374. Add `Quick Mount Bookmarks` panel letting users label and jump straight to deep SAF subdirectories cleanly.
375. Add read-only protection lock toggle on `TIER_1_SANDBOX_ROOT` preventing even internal file-manager deletes without unlock confirmation.
376. Add path-traversal fuzz test battery verifying symlink escapes, `../`, URL-encoded `%2e%2e`, and null-byte paths fail closed in `IsolationPolicyGuard`.
377. Add automatic `.nomedia` toggle inside container storage dirs if users ever store exports in shared SAF trees.
378. `[DONE - Phase 6.4]` Add ZIP archive browser (`Inspect .zip Contents`) letting operators peek inside archives without extracting.
379. Add partial ZIP extraction of individual files from a Tier 4 archive into Tier 3 `restored/`.
380. Add granular `TierProtectionPolicy` per-app override persistence in Room (`DesktopAppEntity` or DataStore map) when user selects `User Choice`.
381. Add audit log viewer inside `SystemVolumesScreen` recording every cross-tier copy and SAF export event.
382. Add `Trash` soft-delete folder inside each tier (with 7-day auto-purge or manual `Empty Trash` button).
383. Add hex preview tab inside file preview modal when `SafErrorKind.BINARY_FILE` triggers on non-UTF8 files!
384. Add automatic UTF-8 BOM & CRLF normalization option when exporting scripts from Windows/SAF into Tier 2/3.
385. Add `Share File via FileProvider` button inside `DualFilesScreen` exposing strictly user-selected container files via scoped `FileProvider` URI.
386. Add SAF `takePersistableUriPermission` audit badge showing `Read/Write` vs `Read-Only` grant mode per mount.
387. Add `Create Blank Script` quick templates (`.py`, `.sh`, `.md`, `.json`) inside container `+ New` dialog.
388. Add folder size recursive calculator (`Compute Folder Size`) background task per directory row.
389. Add storage quota warning slider per Tier inside `SystemVolumesScreen`.
390. Add `Tier 4 Python Volumes` direct shortcut button inside `DualFilesScreen` header.
391. Add keyboard shortcuts (`Del`, `F2` Rename, `F5` Refresh) when hardware keyboard is attached in `DualFilesScreen`.
392. Add automated SAF retry wrapper handling transient `DocumentFile` cache staleness cleanly.
393. Add JSON / XML pretty-preview toggle inside `DualFilesScreen` text inspector.
394. Add file permissions display (`r/w/x` for container local files via `File.canRead`/`canWrite`/`canExecute`).
395. `[DONE - Phase 6.4]` Add `Duplicate File` action (`foo.py` -> `foo_copy.py`) inside container context row.
396. Add `Open Terminal Here` action spawning a PTY tab in the active tier whose initial `cwd` is the inspected subdirectory.
397. Add symlink detection badge (`SYMLINK`) via `Files.isSymbolicLink` preventing cyclic directory traversal loops.
398. Add `Verify All Tier Checksums` integrity action for Tier 1 policy files.
399. Add `Export Workspace Snapshot Bundle` bundling Tier 1..4 configs + Room workspace state JSON into a single portable ZIP.
400. Add `Restore Workspace Snapshot Bundle` wizard validating manifest hashes before restoring user files.
401. Add `Reset Sandbox Tiers to Factory Defaults` safe action with confirmation input inside Settings.
402. Add SAF folder unmounted cleanup automatically refreshing `FilesBrowserUiState` without stale breadcrumbs.
403. Add unit test coverage for `SafWorkspaceRepository` failure states (`NOT_FOUND`, `BINARY_FILE`, `READ_ONLY`).
404. Add unit test coverage for `IsolationPolicyGuard` canonical prefix boundary edge cases (`tier1` vs `tier10` sibling prefix trap).
405. Add strict size guard (`>16 MB` text preview prompt) preventing OOM crashes when inspecting huge logs in `DualFilesScreen`.
406. Add line-buffered streaming tail viewer (`Last 500 lines`) for multi-megabyte log files.
407. Add markdown table rendering cleanly inside Tier 1/3 README viewers.
408. Add file-type-specific miniature vector icon badges inside `DualFilesScreen` rows.
409. Add drag-to-resize splitter bar between Container pane and SAF pane in Landscape Dual-Pane mode.
410. Add accessibility focus labels on breadcrumb chips so TalkBack announces full nested SAF path.
411. Add instant refresh after `vim :wq` saves a file inside the same active tier.
412. Add instant refresh after `git commit` or `tar` writes outputs into Tier 3/4.
413. Add automated check verifying no `WRITE_EXTERNAL_STORAGE` or `MANAGE_EXTERNAL_STORAGE` ever enters `AndroidManifest.xml`.
414. Add automated check verifying `FileProvider` `<paths>` (when added) covers only explicit `exports/` subfolder, never root `/`.
415. Support Android 15/16 partial photo picker integration strictly through `PickVisualMedia` where image assets are needed.
416. Keep zero runtime broad-storage permission dialogs across the entire user journey.

## 9. Messenger, Emoticons, Android Bridges & Landscape Prep (Items 417–468)
417. `[DONE - Phase 6.4]` Expand `QazEmoticonCatalog` to 24 categorized stickers (`Mood`, `Dev`, `Media`, `System`) with category tabs inside `QazEmoticonPickerRow`.
418. Add custom user emoticon / ASCII kaomoji designer saving personal stickers into Tier 1 `emoticons/custom.json`.
419. Add animated canvas hover/tap pulse on `QazEmoticonSticker` inside Messenger feed bubbles.
420. `[DONE - Phase 6.4]` Add emoji reactions bar underneath individual Messenger messages persisted in `QazMessengerStore`.
421. Add reply-to-message quote threading inside Messenger channels.
422. `[DONE - Phase 6.4]` Add `#skullgems-nowplaying` and `#dev-builds` default opt-in system channels in Messenger.
423. Add real local-subnet / Wi-Fi Direct optional P2P LAN bridge toggle (user opt-in, zero background broadcast) for local peer messaging between two QAZ devices.
424. `[DONE - Phase 6.4]` Add Markdown transcript export from any Messenger channel directly to Tier 3 `chats/`.
425. Add code/command syntax highlighting block inside `MessengerMessage.terminalSnippet` cards.
426. Add file attachment chip inside Messenger linking any Tier 3/4 relative path with one-tap `Inspect in Files`.
427. `[DONE - Phase 6.4]` Add search bar inside Messenger channels filtering sender, text, and snippets.
428. Add channel mute / pin-to-top / archive controls in Messenger channel drawer.
429. Add custom bridge templates in `QazShortcutCatalog` allowing users to specify `Intent` action, data URI, and MIME type without `QUERY_ALL_PACKAGES`.
430. Add `Installed Intent Handler Check` badge inside `AndroidAppsPlacePanel` graying out intents that have no `resolveActivity` on the user's device.
431. Add `Android Studio / Term-Free Utility` intent shortcuts (`Battery Usage`, `Developer Options` safely, `App Info`, `Default Apps`).
432. Add `Web App PWA Coin` mode opening pinned web URLs in Android Custom Tabs (`androidx.browser.customtabs`) with dark cyber toolbar matching QAZ!
433. Add Android `Intent.ACTION_SEND` / `ACTION_SENDTO` quick share composer templates inside Messenger and Android Tray.
434. Add dynamic coin tray sorting (`Most Used`, `Alphabetical`, `Category`) inside `AndroidAppCoinTrayOverlay`.
435. Add usage tap counter per `DesktopAppEntity` so frequently used Android coins surface at top of Tray & Search.
436. **Landscape Linux Desktop Mode Enhancements (Phase 6.1 Preview)**:
437. Add snap-to-edge magnetic window snapping (top = maximize, left/right = 50% split, corners = 25% quadrant) in `FreeformWindowStage`.
438. Add virtual multi-desktop workspace pager (`Workspace 1`, `Workspace 2`, `Workspace 3`, `Workspace 4`) mapped directly to Tiers L1–L4 in Landscape mode!
439. Add live hover preview tooltip thumbnails when hovering taskbar window pills with a mouse/stylus (`PointerEventType.Enter`) on Tablets/DeX.
440. Add keyboard shortcuts `Alt+Tab` window switcher overlay, `Alt+F4` close active floating window, and `Win/Meta` Applications menu toggle.
441. Add persistent floating window coordinates (`xDp`, `yDp`, `widthDp`, `heightDp`) saved across restarts in Room/DataStore.
442. Add multi-corner resize handles (bottom-left, bottom-right, side edges) on floating windows in Landscape desktop mode.
443. Add desktop right-click context menu (`New Terminal`, `Tile Windows`, `Cascade Windows`, `Change Wallpaper`, `Open QAZ Rescue`).
444. Add rubber-band desktop marquee selection box in Landscape mode for selecting multiple coin icons.
445. Add draggable desktop widget dock cards (System Telemetry, Mini SkullGems Deck, Quick Notes Sticky) in Landscape mode.
446. Add system tray icon overflow popover (`Wi-Fi`, `Battery`, `Audio`, `X11 :0`, `Profile`) matching `QazGlassQuickShade` in Landscape top/bottom panel!
447. Add Picture-in-Picture mini window pinning (`Always on Top` pin button) inside floating window titlebars.
448. Add window opacity slider on terminal floating windows (`75%`–`100%` glass terminal).
449. Add customizable Linux bottom taskbar vs top GNOME-style panel position toggle in Settings.
450. Add Application launcher Start Menu search box filtering all System, Linux, X11, Package, and Android shortcuts simultaneously.
451. Add window titlebar double-click to toggle maximize/restore inside `FreeformWindowStage`.
452. Add smooth physics spring on window cascade and tile operations.
453. Add window-tier lock indicator allowing each floating window to retain independent L1–L4 isolation badge visually.
454. Add DeX / ChromeOS external display DPI & mouse scroll-wheel smooth scrolling verification across all LazyColumns.
455. Add Landscape `Master-Detail` adaptive split inside `DualFilesScreen`, `MessengerScreen`, and `SettingsScreen` (`Expanded` window size class).
456. Add taskbar window grouping when 3+ Terminal or Linux windows are open simultaneously.
457. Add desktop trash bin widget on Landscape canvas supporting icon drag-and-drop removal.
458. Add optional scanline / subtle CRT vignette filter toggle strictly for retro Winamp/Terminal nostalgia fans.
459. Add custom cursor styling / hover highlight rings (`Modifier.hoverable`) on every coin icon and window button.
460. Add dual-channel Messenger + Terminal split workspace template (`Dev + Comms`) in Landscape Quick Presets.
461. Add external USB gamepad / D-pad navigation support (`onKeyEvent`) inspired by PS Vita LiveArea bubble selection!
462. Add `AndroidAppCoinTrayOverlay` quick category filter chips (`Comms`, `Media`, `System`, `Web`, `Custom`) matching the 22+ bridges.
463. Add Messenger sound notification tone chooser distinct per channel (`#general`, `#dev-tier3`, `#qaz-companion`).
464. Add quick `Pin Channel to Desktop` creating a `dyn:` Messenger coin shortcut launching straight to that channel.
465. Add offline Messenger backup auto-rotation keeping last 10 snapshots without unbounded Tier 1 disk growth.
466. Add `QazShortcutCatalog` validation helper preventing malformed schemes (`javascript:`, `file:///`) in custom URL shortcuts.
467. Add click-sound latency telemetry debug flag inside Settings for tuning audio responsiveness.
468. Add unified `Quick Switcher` (`Ctrl+K`) jumping across any open window, route, file, or Messenger channel.

## 10. Architecture, Build Quality, Testing & Google Play Compliance (Items 469–520)
469. Modularize `QazDesktopViewModel.kt` (~2000 lines) into focused coordinator delegates (`CompanionCoordinator`, `FilesCoordinator`, `TerminalCoordinator`, `WindowCoordinator`).
470. Migrate Room `@Database` schema export (`exportSchema = true`) with explicit JSON schema directory & migration tests before ever bumping DB `version = 2`.
471. Add Hilt or clean manual `AppContainer` dependency graph for cleanly swapping fake/real repositories in tests.
472. Add Kotlin explicit API / strict compiler warnings (`-Werror` optional profile) and Detekt / Ktlint code style checks.
473. Add baseline profile (`androidx.profileinstaller`) for faster cold startup on Android 12–16 devices.
474. Optimize APK size by shrinking unused PNG resolution duplicates and compressing hero assets as lossless/90% WebP.
475. Enable R8 full-mode shrinking + resource shrinking (`isMinifyEnabled = true`, `isShrinkResources = true`) cleanly on `release` builds with verified ProGuard keep rules.
476. Add ProGuard/R8 rules verification test ensuring `kotlinx.serialization`, `Room`, and JNI `NativePty` signatures stay intact in release builds.
477. Add automated Robolectric UI test suite covering Portrait -> Landscape configuration changes (`RuntimeEnvironment.setQualifiers("+land")`) without state loss.
478. Add automated screenshot regression tests (Paparazzi or Roborazzi) for `StitchReaperBootOverlay`, `QazGlassQuickShade`, `QazVitaCoinIcons`, and `SkullGems`.
479. Add benchmark test (`Macrobenchmark` documentation / local micro-benchmark) measuring `QazVitaCoinIcons` lazy grid scroll frame times with zero idle `rememberInfiniteTransition`.
480. Add automated test asserting `LocalLlmBridge.importFromSafUri` completes `< 500 ms` on a synthetic 50 MB sparse stream without reading every byte into SHA-256.
481. Add automated unit test verifying `LocalLlmBridge.isLoopbackUrl` blocks external IPv4/IPv6/domain SSRF URLs strictly.
482. Add automated check in Gradle verifying zero `Termux` or `tmux` package names, strings, or Gradle dependencies exist anywhere in the repo.
483. Add automated check verifying zero ad SDKs and zero prohibited Play Creator Program permissions (`QUERY_ALL_PACKAGES`, `BLUETOOTH_CONNECT`, `MANAGE_EXTERNAL_STORAGE`, etc.) exist in merged manifest.
484. Add `StrictMode` debug initialization in `Debug` builds (`detectDiskReads`, `detectNetwork`) catching any accidental main-thread I/O early.
485. Add Compose stability report inspection (`composeCompilerMetrics`) confirming `QazDesktopUiState` and sub-states skip recompositions cleanly.
486. Convert immutable UI collections to `kotlinx.collections.immutable.ImmutableList` where hot-loop animations or sliders update frequently.
487. Add proper Coroutine `CoroutineExceptionHandler` + structured error boundary logging to Tier 1 `logs/crash_guard.log`.
488. Add in-app `Diagnostic Log Viewer` allowing operators to inspect QAZ-local non-PII logs and export them safely via SAF.
489. Add automated memory-leak verification checklist (LeakCanary in `debugImplementation` optional profile) verifying `AudioTrack`, `MediaPlayer`, and `QazPtySession` close cleanly on `onCleared()`.
490. Add full internationalization (`res/values/strings.xml`) audit extracting remaining hardcoded English strings from Compose screens for localization readiness.
491. Add Right-to-Left (RTL) layout mirroring verification (`+ldrtl` Robolectric test) on `QazGlassQuickShade`, `TerminalWorkspaceScreen`, and `MessengerScreen`.
492. Add Dynamic Color (`dynamicDarkColorScheme` toggle in Settings) honoring Android 12+ Wallpaper Monet accents alongside QAZ Cyber theme.
493. Add complete Accessibility Scanner audit ensuring every interactive surface meets `>= 48.dp` touch target and `>= 4.5:1` text contrast.
494. Add hardware keyboard focus ring (`Indication` + `focusable()`) styling across every custom `Surface(clickable = ...)` component.
495. Add `DataStore` corruption handler (`ReplaceFileCorruptionHandler`) preventing startup crashes if preferences protobuf gets truncated.
496. Add `RoomDatabase.Callback` fallback integrity check ensuring seed rows remain idempotent on partial migrations.
497. Add unit tests verifying `QazPreferencesRepository` persistence round-trips for `operatorProfile`, `powerProfile`, `audioPackTheme`, and `iconPackStyle`.
498. Add `QazPtySession` unit test verifying stream buffer cap, control-C signal propagation, and clean process termination on `close()`.
499. Add `AnsiStreamFilter` comprehensive fuzz tests covering incomplete escape sequences split across chunk reads.
500. Add `FreeformWindowStage` boundary clamping test verifying windows cannot be dragged completely offscreen on narrow phones.
501. Add `QazMediaEngine` concurrency stress test verifying rapid play/pause/next/stop calls never deadlock or leak `AudioTrack` instances.
502. Add `AndroidManifest` `<queries>` documentation explaining the justification for every explicit intent action for Play Store App Content declarations.
503. Add Privacy Policy & Data Safety matrix in `/docs/` confirming 0 collected user telemetry, 0 third-party SDKs, and 100% local SAF/tier storage.
504. Add automated APK reproducible metadata & SHA-256 verification script under `/scripts/`.
505. Add GitHub Actions / CI workflow definition running `:app:testDebugUnitTest`, `:app:lintDebug`, Termux/Play-policy grep checks, and debug APK build on every commit.
506. Add interactive `What's New` modal shown once per `versionCode` bump summarizing Phase highlights cleanly.
507. Add `Backup & Restore Preferences` option exporting DataStore + pinned shortcuts + channels into one encrypted-ready or plaintext Tier 4 JSON file.
508. Add battery-friendly frame-rate throttling inside `QazMediaEngine` (`visualizerDelayMs`) tested against `PowerPolicy` constants.
509. Add verified signature & APK alignment check (`apksigner verify`) to release checklist documentation.
510. Add Android Auto / Wear companion remote-control stub evaluation (SkullGems play/next trigger via MediaSession) for future Play extension.
511. Add Chromebooks / Android Desktop multi-instance window awareness (`FLAG_ACTIVITY_LAUNCH_ADJACENT`) documentation for future splits.
512. Add automated Compose semantics test suite ensuring zero `onClick` elements lack meaningful `contentDescription` or `Text`.
513. Add unit test coverage for `QazAudioEngine` synthesis waveform bounds (no PCM `Short` overflow clipping across themes).
514. Add `PythonContainerEngine` infinite recursion call-depth guard (`maxDepth = 64`) preventing JVM `StackOverflowError` on recursive scripts.
515. Add `DualFilesScreen` SAF filename sanitizer preventing OS-illegal characters (`:`, `*`, `?`, `<`, `>`, `|`) on exports.
516. Add `QazGlassQuickShade` swipe-velocity accessibility alternative button (`Close Shade` icon button) for switch-access users.
517. Add `WindowInsets.imePadding()` harmonization across all full-screen & freeform forms so text fields stay visible on small screens.
518. Add modular feature-package README files documenting contracts across `telemetry`, `power`, `companion`, `engines`, and `ui`.
519. Add Phase 6.1 Desktop Horizontal Mode spec blueprint referencing items 436–468 for the upcoming landscape release.
520. Maintain strict verification discipline: every Phase ships with passing `compile_applet`, passing `:app:testDebugUnitTest`, updated `CHANGELOG.md`, and verified debug APK output.
