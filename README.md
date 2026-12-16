# Strength SMP Phone (Fabric 1.21.11)

An iPhone-style phone for Minecraft Java, inspired by the phone from Strength SMP. Press **K** (rebindable under
*Controls > Strength SMP Phone*) to open it. Works on **any** multiplayer server, no server install needed.

## Apps
| App | What it does |
|---|---|
| Contacts | Tab-list players with heads, search, add offline friends, favorites, send messages |
| FaceTime | Call players: rings on their phone (companion) or sends a chat ping (any server). Accept/decline, call timer, quick messages |
| Clock | Analog + digital world clock, Minecraft world age/weather, stopwatch with laps, timer (keeps running while the phone is closed) |
| Camera | See-through viewfinder, 3s/10s timer, hide HUD, selfie view, saves a normal screenshot |
| App Library | Installed apps grouped by category, with search |
| App Store | Download/remove the games (Pixel Paddle, Ship Wrecked, Rail Runners) |

Games (install from the App Store): **Pixel Paddle** (neon pong vs CPU), **Ship Wrecked** (Battleship), **Rail Runners** (3-lane subway runner; A/D, W/Space, S or swipe).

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
