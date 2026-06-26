# ☁ Fog Is Coming — Minecraft Forge Mod

> *"The fog approaches. You have three days."*

A Minecraft 1.20.1 Forge mod that adds a slow, creeping horror: a deadly fog that arrives exactly **3 in-game days** after you create a new world.

---

## Features

| Feature | Details |
|---|---|
| **HUD Countdown** | Top-centre of screen shows `☁ FOG IS COMING ☁` with live timer |
| **Chat Milestones** | Automatic warnings at 2 days, 1 day, 12h, 6h, 1h, 30m, 10m, 5m, 1m |
| **Pre-arrival haze** | Subtle grey haze grows as the deadline nears |
| **Fog Arrival** | Full-screen dark grey fog closes in — visibility drops to ~4 blocks at peak |
| **Eerie Colour** | Sky and atmosphere shift to a cold, dead grey |
| **Player Effects** | Slowness and random Blindness pulses once fog arrives |
| **Ominous Sound** | Cave ambience plays for all players at the moment of arrival |
| **Persistent** | Timer saved to world — surviving a relog won't reset it |
| **Multiplayer** | Server-authoritative; syncs to all clients via custom networking |

---

## Timer Breakdown

| In-game time | Real time (at default speed) | What happens |
|---|---|---|
| Day 0 → Day 3 | 0 → ~54 real minutes | Haze slowly builds; countdown visible on HUD |
| Day 3 (T=72000 ticks) | ~54 minutes | **FOG ARRIVES** — banner, sound, full grey |
| Day 3 → Day 5 | +~36 minutes | Fog intensifies to maximum density |
| Day 5+ | — | Fog stays at full density permanently |

---

## Installation

1. Install **Minecraft Forge 1.20.1** (build `47.2.0` or later)
2. Drop `fogcoming-1.20.1-1.0.0.jar` into your `mods/` folder
3. Launch — start a **new world** for the timer to begin from zero

> **Note:** The timer is per-world, stored in `saves/<world>/data/fogcoming_fog_data.dat`

---

## Building from Source

### Requirements
- Java 17 JDK
- Gradle (wrapper included)

### Steps

```bash
# 1. Clone / unzip the source
cd fogcoming

# 2. Set up Forge MDK (first run only — downloads Minecraft assets)
./gradlew --refresh-dependencies

# 3. Build the mod JAR
./gradlew build

# Output: build/libs/fogcoming-1.20.1-1.0.0.jar
```

### Run in dev environment

```bash
# Client
./gradlew runClient

# Server
./gradlew runServer
```

---

## File Structure

```
src/main/java/com/fogmod/fogcoming/
├── FogComingMod.java                  ← Mod entry point, registers handlers
├── common/
│   └── FogWorldData.java              ← SavedData: persists tick counter
├── events/
│   ├── FogEventHandler.java           ← Server tick: advances timer, effects, chat
│   └── FogNetworking.java             ← Packet: syncs ticks + arrived flag to clients
└── client/
    └── FogOverlayRenderer.java        ← HUD countdown + fog colour/distance override
```

---

## Customisation

All timing constants are in `FogWorldData.java`:

```java
// 3 Minecraft days (72000 ticks). Change to 24000 for 1-day fog.
public static final long FOG_ARRIVAL_TICKS = 72000L;

// How long the fog takes to reach peak density after arrival
public static final long FOG_DURATION_TICKS = 48000L;
```

Warning milestones (in ticks remaining) are the `WARNING_MILESTONES` array in `FogEventHandler.java`.

---

## Compatibility

- Minecraft 1.20.1
- Forge 47.2.0+
- Should be compatible with most content mods
- May conflict with mods that aggressively override fog rendering (e.g. Complementary Shaders' fog API)

---

## Licence
MIT — do whatever you like.
