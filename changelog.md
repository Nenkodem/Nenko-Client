## New
- **Nenko main menu** – the title screen can use Nenko's own menu (Singleplayer, Multiplayer, Options, Quit plus Nenko Client, Settings, Gallery, Friends, Replays). A small button in the top-left corner switches to the regular Minecraft menu and back; the choice is remembered.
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
- Death waypoints now use a skull icon instead of a skeleton skull item.
- Sharper screenshot thumbnails.
- Module settings windows use a compact multi-column layout.
- Confirmation dialogs: the confirm button highlights red on hover.

## Performance (always on)
- Particle culling: particles behind walls, behind the camera and inside solid blocks are skipped, plus your own potion particles in first person.
- Optional **Distance limits** (Settings → Performance, off by default): skips far-away block entities, dropped items, item frames and armor stands.
- Cached text in HUD widgets to cut per-frame work.
- Nenko pause menu (switchable with the vanilla pause menu, like the main menu)
- Windows now return to the screen they were opened from
