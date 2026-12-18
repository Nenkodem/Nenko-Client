# Nenko Client

**A clean, green, all-in-one client mod for Minecraft (Fabric).** HUD widgets, zoom, freelook, replay, waypoints, a screenshot gallery, friends with chat and voice/video calls, and a fully redesigned menu – in one lightweight mod. Almost everything is **off by default**, so you turn on only what you want.

> **Supported versions:** Minecraft **1.21.4, 1.21.5, 1.21.8, 1.21.10, 1.21.11** · **Fabric Loader** + **Fabric API** · **Java 21**
> **Client-side only** – install it on your own game, nothing is needed on the server.

---

## ✨ Features

### 🎨 Nenko menus
- Redesigned **title screen** and **pause menu** with rounded buttons and a fixed size that does not depend on your GUI scale.
- A row of icons in the corner opens **Settings, Gallery, Friends, Replays**, and switches to the regular Minecraft menu and back (remembered separately for the main and pause menu).
- Click the logo or press the **menu key** (Right Shift by default) to open the **Nenko Client menu** with all modules, a **search field** and a **HUD editor**.
- Clean **Poppins** menu font (switchable back to the Minecraft font in Settings), smooth icons, animations, **17 languages** picked automatically from your game language.

### 📊 HUD
- **FPS, CPS, Ping, Combo** – plain text widgets, optional **border** and **fixed or dynamic width**.
- **Ping colour** from green to red above a threshold you choose, and **ping of every player in the Tab list**.
- **Keystrokes** – WASD, mouse buttons and space.
- **Armor HUD** – horizontal or vertical, optional **durability** numbers, colour turns red below a durability you choose.
- **Effect Timer** – the vanilla potion icons with a timer on each one.
- **TNT timer** – countdown above lit TNT that shifts from green to red.
- **HUD editor** – drag, resize, snap to guide lines, toggle widgets, with vanilla elements shown as a reference. Everything has its own scale and colours (colour wheel).

### 🎮 Gameplay helpers
- **Zoom** – smooth animation, mouse-wheel adjustment, hold or toggle.
- **Freelook** – look around without turning your character, optional Invert Y.
- **Fullbright**.
- **Saturation** – hunger and saturation preview like AppleSkin, including **food info** on held and inventory food.
- **Nametag** – your own nametag in third person; merges nicely with server-made nametags.
- **Waypoints** – icon waypoints with distance (m / km), death waypoints, hide when near, **one-click import from all Xaero worlds**, a waypoint editor in the style of the HUD editor.
- **Chat** – message **search**, longer history (you choose the size), **player heads** before nicknames, stacking of repeated messages, persistent local chat history.
- **Container Tooltip** – peek into shulker boxes and other containers from the tooltip, with real shulker colours and rounded slots.
- **Crosshair** – a clean, customisable crosshair.
- **Borderless Fullscreen**, **Dynamic FPS** (lower FPS when the window is inactive or minimized) and **Reconnect** (a Reconnect button on the disconnect screen and optional auto reconnect).

### 🎬 Replay
- Record gameplay and watch it later from any angle, with **on-screen controls and a scrub bar**.
- Start, pause, stop and delete a recording straight from the pause menu.

### 📷 Screenshots
- **Screenshot manager** with a built-in **editor**.
- **Gallery** – every screenshot from your screenshots folder as a thumbnail grid.

### 👥 Friends and calls
- Add **friends**, **chat** with them and share **images**.
- **Voice calls** and **FaceTime-style video calls** between friends, with a floating call window, push to talk, do-not-disturb and distance limits.
- **Server preview in Direct Connection** – type an address and see the server exactly like in the server list.

### 🛡️ Fair play
- **Server-controlled modules** – a server can switch off a few advantage-giving modules (Zoom, Fullbright, Freelook, Saturation, TNT timer, Container Tooltip) by putting something like `[nenko:freelook,saturation]` in its MOTD. Disabled modules are dimmed, a notification lists them when you join, and everything returns to normal when you leave. Stats and cosmetic modules can never be disabled.

---

## 📥 Installation
1. Install [Fabric Loader](https://fabricmc.net/use/) and [Fabric API](https://modrinth.com/mod/fabric-api) for your Minecraft version.
2. Download the matching `nenko-client-<version>+<minecraft>.jar` and put it in your `mods` folder.
3. Launch the game and press **Right Shift** (or click the Nenko logo in the menu).

## 🔒 Privacy
Online features (friends, chat, image sharing, calls, online players) talk to the Nenko server. It stores your Minecraft **UUID and username**, your friend list and requests, and the messages and images you send to friends (messages are deleted after 30 days, images after 7 days). Your account is verified with a cryptographic proof – **no password and no Mojang session token ever leaves your game.** The mod works fully without the online features; if you do not use them, nothing more than the login is exchanged.

## ⚖️ License
This repository is **source-available, not open source – all rights reserved.** You may read the code, but you may **not** copy, modify, redistribute or reuse it without written permission. See [LICENSE](LICENSE).
Nenko Client is **not affiliated with Mojang or Microsoft.** Minecraft is a trademark of Mojang Studios. The Poppins font is licensed under the SIL Open Font License 1.1.

## 🗂️ Repository layout
`nenko-client/` – the mod · `backend/` – Cloudflare Worker for online features · `verify-proxy/` – small session verification proxy · `changelog.md` – changes since the last release
