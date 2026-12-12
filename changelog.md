# Nenko Client 1.5.0

## New
- **Shulker Tooltip** module – hover a shulker box in any inventory and hold Shift (or enable "Show without Shift") to see its contents as a 9×3 grid tinted with the box colour.
  - **Lock key** (hold or toggle mode) keeps the grid open so you can hover items inside to see their normal tooltips and enchantments.
  - **Item layout**: exactly as in the shulker, or merged totals (4 stacks of 64 → 256).
- **Dynamic FPS** (Settings → Performance) – optional lower FPS limit when the window is inactive or minimized; both values are editable.
- **Settings redesign** – one larger page split into categories (General, Voice chat, Performance) in two columns with compact controls.
- Confirmation dialogs: the confirm button highlights red on hover.

## Performance (always on)
- Particle culling: particles behind walls, behind the camera and inside solid blocks are skipped, plus your own potion particles in first person.
- Optional **Distance limits** (Settings → Performance, off by default): skips far-away block entities, dropped items, item frames and armor stands.
- Cached text in HUD widgets to cut per-frame work.

**Requires Fabric API** (Required dependency)
