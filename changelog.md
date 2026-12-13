# Nenko Client 1.5.0

## New
- **Container Tooltip** module – hover a shulker box (or any container item that stores items) to see its contents as a vanilla-style grid, tinted with the box colour. Replaces the "Item x64" text list with a "Hold Shift to preview" hint.
  - **Lock key** (hold or toggle mode) keeps the grid open so you can hover items inside to see their normal tooltips and enchantments.
  - **Layout**: original slots or merged totals (4 stacks of 64 → 256).
- **Held food preview** now also pulses the hearts you will regenerate.
- **Screenshot manager** (Settings → General) – instead of the chat line after F2, a thumbnail pops up in the bottom-right corner. Click it in any menu to open the editor: brush, eraser, colours, size, undo, save, copy to clipboard, and send the screenshot to multiple friends at once.
- **Dynamic FPS** (Settings → Performance) – optional lower FPS limit when the window is inactive or minimized; both values are editable.
- **Settings redesign** – one larger page split into categories (General, Voice chat, Performance) in two columns with compact controls.
- Death waypoints now use a skull icon instead of a skeleton skull item.
- Confirmation dialogs: the confirm button highlights red on hover.

## Performance (always on)
- Particle culling: particles behind walls, behind the camera and inside solid blocks are skipped, plus your own potion particles in first person.
- Optional **Distance limits** (Settings → Performance, off by default): skips far-away block entities, dropped items, item frames and armor stands.
- Cached text in HUD widgets to cut per-frame work.

**Requires Fabric API** (Required dependency)
