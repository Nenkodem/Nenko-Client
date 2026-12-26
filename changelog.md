## Version numbering
The version numbers were reset: this release is **1.0.0** and replaces all earlier test builds, which have been removed. The lists below describe what changed compared to those test builds.

## New

* Support for Minecraft 1.20 – 1.20.6.
* NeoForge support for Minecraft 1.20.2 – 26.4.
* Forge support for Minecraft 1.20 – 26.4.

### Menus
* **Nenko menus** – the title screen and the pause menu can use Nenko's own redesigned menus with custom animated buttons. Click the logo (or press the menu key) to open the Nenko Client menu. A row of icons in the top-right corner opens Settings, Gallery, Friends and Replays, and switches to the regular Minecraft menu and back; the choice is remembered separately for the main and pause menu. Windows return to the screen they were opened from.
* **New logo and mod icon** – a green crystal.
* New menu font (Poppins) with a setting to go back to the Minecraft font.

### Gallery
* **Screenshot gallery** – a new button in the Nenko menu bar opens every screenshot from your screenshots folder as a thumbnail grid; click one to open it in the editor.

### Multiplayer
* **Server preview in Direct Connection** (Settings → General) – type a server address and the server appears below it exactly like in the server list: icon, description, players and ping bars. With a large GUI scale it moves above the address box so it never covers the buttons.
* Nenko notifications and messages are drawn above chat, subtitles and other game text.
* The saturation outline, food preview, armor HUD default position and the HUD editor hotbar line up with the hunger bar and hotbar at every GUI scale.
* Waypoint labels stay on their blocks while using freelook.
* **Server-controlled modules** – a server can switch off a few advantage-giving modules (Zoom, Fullbright, Freelook, Saturation, TNT timer, Container Tooltip) by adding e.g. `[nenko:freelook,saturation]` to its MOTD. Disabled modules are dimmed in the menu, a notification lists them when you join, and everything returns to normal when you leave. Stats and cosmetic modules (FPS, CPS, Combo, Chat, Nametag, Keystrokes, Replay, Waypoints…) can never be disabled.
* **Reconnect** module – a Reconnect button on the disconnect screen and optional auto reconnect.
* Drag a server in the server list with the left mouse button to reorder it, no arrows needed.

### HUD
* HUD text widgets (FPS, CPS, Ping, Combo): optional border, and the box can keep a fixed width or resize dynamically with the text.
* Ping can change colour from green to red above a ping you choose, and can show the ping of every player in the Tab list.
* Armor HUD: horizontal or vertical layout, optional durability numbers, and colouring that turns red below a durability you choose.

### Container Tooltip
* Options for real shulker colours and rounded slots.
* The contents no longer stay on screen after you move the mouse off the container, and locking them no longer lags.

### Borderless Fullscreen
* Fullscreen (F11 or the Fullscreen option) becomes a borderless window like in the newest versions of the game. It is a client setting (Settings → General) and is not shown in versions that already have it built in.

### Performance
* **No texture rotation** (Settings → Performance, off by default) – blocks with random texture variants, such as grass blocks, always use the same one.

## Changed

### Menus
* Menu bar buttons (Friends, Profiles, Edit HUD) are now icons with a name on hover.
* Module settings windows use a compact multi-column layout.

### Controls
* Feature key binds (zoom, freelook, waypoints, replay, calls, friends, container lock…) no longer clutter Minecraft's Controls screen. Only the key that opens the Nenko menu stays there; the others are set in the module and client settings and saved in the Nenko config (previously assigned keys reset to their defaults once).

### Screenshots
* Screenshot editor toolbar has new smooth icons; screenshot thumbnails are sharper; the thumbnail always shows the screenshot you just took.

### HUD
* CPS shows left | right mouse button clicks, and right clicks are counted correctly.
* Nametags merge with server-made nametags instead of showing two at once.
* Death waypoints show a redrawn symmetric skull and no name label.

### Chat
* Chat message search is a field under the chat that looks like the chat input. Enter jumps to the message with the searched text and highlights it, and every next Enter goes to the next match. Closing the chat resets the search.

### Replay
* Recordings now include mobs, items and other entities that the server sends in groups.
* The recording player's held items, armor, hand swings, item use and block breaking are replayed.
* Windows opened by the recorded player (chests, books, signs) no longer open during playback, and items can't be moved in the inventory.
* Recording writes to disk in the background, so it costs fewer FPS.
* Sprinting, swimming, gliding and other poses are replayed, and only the held item stays in the inventory.
* Playback speed is set with a slider (0.05x–4x) that opens from the speed button.
* The replay controls are always clickable; in free camera hold the left mouse button to look around. The free camera hides the level bar.
* Right-click a chest (or other container) the recorded player opened to see what was inside.
* Playback starts again on 1.20.2 – 1.20.4, 26.3 and 26.4.
* A recording made on another game version now shows a message instead of playing back broken.

### Online
* Online features send far fewer background requests (friends, online players).
