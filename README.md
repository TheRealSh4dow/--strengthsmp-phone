# Strength SMP Phone 3.0 (Fabric 1.21.11) - by TheRealSh4dow

An iPhone-style phone for Minecraft Java, inspired by the phone from Strength SMP. Works on **any** multiplayer
server, no server install needed. Two ways to use it (all keys rebindable under *Controls > Strength SMP Phone*):

| Mode | Key | What it is |
|---|---|---|
| **Phone only** (full screen) | **K** | Big phone in the middle of the screen, use it with the mouse. The world keeps running. |
| **Held in your off hand** | **H** | The phone rises into your off-hand corner of the screen while you keep walking, fighting and looking. H again (or Backspace at the home screen) puts it away. |

### Keybinds (all in *Controls > Strength SMP Phone*)
| Default | Action |
|---|---|
| K | Open phone (full screen) |
| H | Hold / lower phone in your off hand |
| P | Toggle **offhand cursor mode** (only works while the phone is held). Vanilla also uses P for Social Interactions, so rebind one of them |
| End | Close phone |
| Home | Return to home screen |
| N | Notification center |
| Arrows / Enter / Backspace | Held-phone pointer, tap, back (when not in cursor mode) |

### Offhand cursor mode
With the phone held (H), press **P**: your real mouse cursor appears over the held phone. Click icons and buttons, scroll lists, type in text fields, open/close apps. Your walk/jump/sneak/sprint keys keep working, but the mouse is free, so the camera does not turn and clicks do not hit the world (use the plain held mode for fighting). Press P or Esc again to go back. Cursor mode only exists while the phone is held; optionally require a real item in your offhand (e.g. `minecraft:clock`) under Settings > Held phone.

### 3.0 phone features
Lock screen (auto-locks after being hidden, configurable), notification center (pull down the status bar or press N: FaceTime calls, missed calls, chat mentions/whispers, timer, photos), app switcher (back / home / recents buttons; double-tap the home bar), app folders (installed games group into a "Games" folder), home search, Settings app (8 wallpapers + custom hex gradient, 3 icon styles, lock timing, held-phone size, messaging), purple/black theme.

**Held-mode controls** (your mouse stays on the camera): **Arrow keys** move a pointer, **Enter** taps, **Backspace** goes back / puts the phone away. In games the arrows are the game controls (Enter = start/jump).
The held phone sways while you move, sits on your non-main-hand side, and the app you have open is shared with full-screen mode, so you can switch between the two at any time.
Held mode is a HUD overlay: other players can't see it, and text typing (search boxes, messages) needs full-screen mode.

## Apps
| App | What it does |
|---|---|
| Contacts | Tab-list players with heads, search, add offline friends, favorites, send messages |
| FaceTime | Real two-way calls: live video of each other's POV, voice, mute / camera off / flip (front camera), call timer. Needs the mod on the server (companion) and both players; otherwise it sends a chat ping. **Test call** loops your own camera and mic back so you can check them |
| Clock | Analog + digital world clock, Minecraft world age/weather, stopwatch with laps, timer (keeps running while the phone is closed) |
| Camera | Live viewfinder of your own POV (clean game view), 3s/10s timer, hide HUD, selfie view, in-phone Photos gallery, saves a full-size screenshot |
| Calculator, Notes, Maps, Piano, Settings | Calculator with keyboard; Notes saved to config; Maps (coordinates, compass, biome, waypoints with a live arrow); Piano with note-block instruments + record/playback; Settings |
| App Library | Installed apps grouped by category, with search |
| App Store | Download/remove the games (Pixel Paddle, Ship Wrecked, Rail Runners) |

Extra minigames from the App Store: **Snake**, **2048**, **Flappy Wings**, **Minesweeper**.

Original games, all **3D** (install from the App Store; drawn with a small built-in perspective renderer, no assets needed):
- **Pixel Paddle 3D**: neon 3D pong on a glowing table. Mouse, A/D or arrows.
- **Ship Wrecked 3D**: Battleship on a rolling 3D sea. Tap a cell to fire; ships appear as 3D hulls when sunk, hits burn, misses splash.
- **Rail Runners 3D**: behind-the-runner subway run with 3D trains, barriers and coins. A/D lane, W/Space jump, S slide, or swipe.

Tips: click the big home-screen clock to change wallpaper. Click the home bar (bottom) or press Esc to go home. Click outside the phone to close it. The world keeps running while the phone is open.

## Client-only vs. server support
| Feature | Needs server mod? |
|---|---|
| Phone UI, all apps, games, Clock, Camera, App Store, battery, wallpapers | **No, client only** |
| Contacts list (from the tab list) | No |
| Messages and FaceTime chat ping | No. Uses the server's own `/msg` command (configurable), so server permissions apply. If the server has no `/msg`, it simply won't deliver |
| FaceTime ring / accept / decline / end between two players | **Yes**: the same jar installed on the server **and** both players. Optional |

The companion only relays 4 tiny signals (RING/ACCEPT/DECLINE/END) between two online players, filling in the
sender server-side so it can't be spoofed. It never touches commands, permissions, or world data. Players without the
mod or on servers without the companion are never affected.

**Limitation:** Minecraft client mods cannot stream live voice/video, so FaceTime is ring/answer signalling with player
faces, a call timer and chat, not real video.

## Install
1. Install Fabric Loader (0.18+) for Minecraft 1.21.11 and put **Fabric API** in `mods/`.
2. Drop `strengthsmp-phone-1.0.0.jar` in `mods/`.
3. (Optional) Put the same jar in a server's `mods/` for real FaceTime rings.

## Build
Requires JDK 21.
```
./gradlew build        # Windows: gradlew.bat build
```
The jar is `build/libs/strengthsmp-phone-1.0.0.jar` (use the one without `-sources`). No JDK/Gradle locally? Push to GitHub: the included Actions workflow (`.github/workflows/build.yml`) builds the jar and uploads it as an artifact. Dev client: `./gradlew runClient`.

## Config
`config/strengthphone.json`: `messageCommand` (default `msg`; use `w` or `tell` if your server needs it), `chatPingFallback`, `use24h`, installed apps, favorites, high scores.

## Modrinth
Project type: Mod. Loader: Fabric. Game version: 1.21.11. Environment: **Client required, Server optional**. Dependency: Fabric API (required). License: MIT.


## FaceTime video and voice: how it works (and limits)
- Your POV is grabbed from the game's framebuffer after the 3D world is drawn but before any GUI (so the phone itself is never in the picture), shrunk to 64x96, compressed (RGB565 + deflate, about 3-6 KB) and sent about 5 times per second. Voice is 8 kHz mono from your microphone in 100 ms chunks.
- The server companion only relays video/voice between two players whose call was **actually rung and accepted**, with size and rate limits. Without the companion on the server, calls fall back to a chat ping (no video/voice).
- The microphone is only opened while a call is connected. Mute stops sending. Quality is intentionally low (phone-call style, small pixelated video).
- If colours look wrong (red and blue swapped) set `swapRedBlue` to `true` in `config/strengthphone.json`. `videoFps` (2-8) controls video rate.
