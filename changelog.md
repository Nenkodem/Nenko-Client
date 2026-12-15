## New
- **Nenko menus** – the title screen and the pause menu can use Nenko's own redesigned menus with custom animated buttons. Click the logo (or press the menu key) to open the Nenko Client menu. A row of icons in the top-right corner opens Settings, Gallery, Friends and Replays, and switches to the regular Minecraft menu and back; the choice is remembered separately for the main and pause menu. Windows return to the screen they were opened from.
- **New logo and mod icon** – a green crystal.
- **Screenshot gallery** – a new button in the Nenko menu bar opens every screenshot from your screenshots folder as a thumbnail grid; click one to open it in the editor.
- **Server preview in Direct Connection** (Settings → General, on by default) – type a server address and the server appears below it exactly like in the server list: icon, description, players and ping bars.
- **Server-controlled modules** – a server can switch off a few advantage-giving modules (Zoom, Fullbright, Freelook, Saturation, TNT timer, Container Tooltip) by adding e.g. `[nenko:freelook,saturation]` to its MOTD. Disabled modules are dimmed in the menu, a notification lists them when you join, and everything returns to normal when you leave. Stats and cosmetic modules (FPS, CPS, Combo, Chat, Nametag, Keystrokes, Replay, Waypoints…) can never be disabled.
- Menu bar buttons (Friends, Profiles, Edit HUD, Gallery) are now icons with a name on hover.
- **Container Tooltip** module – hover a shulker box (or any container item that stores items) to see its contents as a vanilla-style grid, tinted with the box colour. Replaces the "Item x64" text list with a "Hold Shift to preview" hint.
  - **Lock key** (hold or toggle mode) keeps the grid open so you can hover items inside to see their normal tooltips and enchantments.
  - **Layout**: original slots or merged totals (4 stacks of 64 → 256).
  - Options for real shulker colours and rounded slots.
- **Held food preview** now also pulses the hearts you will regenerate.
- **Screenshot manager** (Settings → General) – instead of the chat line after F2, a thumbnail pops up in the bottom-right corner. Click it in any menu to open the editor: brush, eraser, colours, size, undo, save, copy to clipboard, and send the screenshot to multiple friends at once.
- **Dynamic FPS** (Settings → Performance) – optional lower FPS limit when the window is inactive or minimized; both values are editable.
- **Settings redesign** – one larger page split into categories (General, Voice chat, Performance) in two columns with compact controls.
- Death waypoints now use a symmetric pixel skull icon instead of a skeleton skull item, and show no name label.
- Sharper screenshot thumbnails.
- Module settings windows use a compact multi-column layout.
- Confirmation dialogs: the confirm button highlights red on hover.

## Performance (always on)
- Particle culling: particles behind walls, behind the camera and inside solid blocks are skipped, plus your own potion particles in first person.
- Optional **Distance limits** (Settings → Performance, off by default): skips far-away block entities, dropped items, item frames and armor stands.
- Cached text in HUD widgets to cut per-frame work.

## Changes
- Feature key binds (zoom, freelook, waypoints, replay, calls, friends, container lock…) no longer clutter Minecraft's Controls screen. Only the key that opens the Nenko menu stays there; the others are set in the module and client settings and saved in the Nenko config (previously assigned keys reset to their defaults once).
- Screenshot editor toolbar has new smooth icons.
- **Reconnect** module (on by default): a Reconnect button on the disconnect screen plus optional auto reconnect (off by default) after 3, 5, 10, 20, 30 and 60 s, then it stops until you click it or leave.
- CPS now shows left | right mouse button clicks.
- Nametags merge with server-made nametags instead of showing two at once.
- Chat message search is now a field under the chat that looks like the chat input; its length follows the chat width.
- Main and pause menus: Options / Quit are placed slightly apart from the other buttons; the "Minecraft menu" icon is a house.
