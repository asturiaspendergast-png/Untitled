# QAZ GEMSTONE — Phase 7 Desktop Mode Implementation Brief

Use this brief together with `QAZ_GEMSTONE_v17_1_STABILIZATION_AI_MASTER_ROADMAP_PHASE7.md`. This is P2 work and must not delay core P0/P1 stabilization, device validation or native AI runtime tasks.

## Product boundary
QAZ Desktop Mode is an in-app desktop-style workspace inside the Android QAZ application. It is not Android's system launcher and does not independently make Android a Linux desktop.

## Strict mode behavior
- **Mobile Mode (default):** touch-first navigation; ordinary application icons remain fixed in the existing grid/list. No free desktop shortcuts, no desktop taskbar forced into mobile screens.
- **Desktop Mode:** wallpaper canvas, movable/snap-to-grid app shortcuts, optional left launcher rail, one bottom QAZ Workspace Bar, optional right device/rescue panel.
- **Only exception:** the QAZ bubble/mascot can be dragged and gently bounce inside the QAZ app content area in Mobile Mode. Never request Android system overlay permission.

## Layout presets (choose one at a time)
1. **Neon Canvas:** open wallpaper, thin neon-outline circular glyphs, compact left rail, bottom Workspace Bar.
2. **Glass Medallion:** glossy coin/orb app badges, stronger category rail, bottom Workspace Bar, optional theme preview.
3. **Rescue Status:** larger icon grid on left, prominent QAZ wallpaper, optional right-side device status/rescue panel, bottom Workspace Bar.

## Independent icon packs
- Neon Outline Glyph Pack: clean high-contrast line glyphs in circular neon rims.
- Nebula Glass Medallion Pack: original convex glass/metal badges with controlled reflections.
- Rescue Utility Pack: function-first high-contrast system/tool icons.
- QAZ Signature Pack: original QAZ marks and mascot identity.
All packs share semantic icon IDs and accessibility labels. Changing a pack never changes launch targets or layout positions.

## QAZ bubble physics
Drag follows the finger. Release adds brief inertia. The bubble reflects from safe content edges with damping and settles; no perpetual idle animation. It cannot cover critical controls, cross Android insets or escape the QAZ app view. Tap opens the QAZ quick panel, long-press opens options, and optional double-tap flourish must not double-trigger tap. Sound/haptics obey mute and user settings. Respect Reduce Motion and Battery Saver. Persist a safe position and clamp after rotation/resizing. Provide keyboard/TalkBack access.

## Original naming / IP hygiene
Use QAZ Orb Folders, QAZ Workspace Bar, QAZ Media Hub, QAZ Desktop Mode, QAZ Glass Medallion Pack and Nebula Orb Launcher as QAZ-facing names. Third-party platform/product names are planning references only, not QAZ features or branding. Do not copy third-party logos, assets, sound effects, code, character art or distinctive branded screens. Preserve all third-party license notices. Add asset provenance records and a trademark clearance review before public distribution. A rename alone does not guarantee legal clearance.

## Acceptance checklist
- [ ] Mobile Mode has no free-moving ordinary shortcuts.
- [ ] QAZ bubble is the only movable mobile-mode widget and stays inside the app.
- [ ] Desktop Mode has canvas, Workspace Bar and optional rails/panels.
- [ ] Three presets can be selected independently.
- [ ] Three icon packs use the same semantic mapping.
- [ ] Layout/icon positions persist on restart and rotation.
- [ ] Bounce physics settles, respects safe bounds and accessibility settings.
- [ ] Source string/asset lint passes; required notices remain.
- [ ] UI, accessibility, battery and screenshot tests pass on supported layouts.
