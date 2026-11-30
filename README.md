# 🔥 Vaeltrix

🌐 **Official website:** [vaeltrix.wilkcraft.work](https://vaeltrix.wilkcraft.work/)

**Vaeltrix** is a NeoForge mod for Minecraft 1.21.1 that adds an elemental and psychic power system to the game.

Players are given a random starting power and can unlock five more by collecting essences from specific mobs and fusing them into cores. Each power provides two active abilities driven by a shared energy pool, a radial selection menu and a lightweight HUD.

---

## 📥 Download

- 🔗 [Download on CurseForge](https://www.curseforge.com/minecraft/mc-mods/vaeltrix)

---

## ✨ Features

### 🔥 Six Powers, Twelve Abilities

| Power      | Primary (default `R`) | Secondary (default `G`) |
| ---------- | --------------------- | ----------------------- |
| 🔥 Fire    | Flame Breath          | Fire Nova               |
| 💧 Water   | Water Jet             | Healing Tide            |
| 🌪️ Air     | Gust                  | Glide                   |
| 🪨 Rock    | Stone Spikes          | Stone Skin              |
| 🌿 Plant   | Vine Bind             | Bloom                   |
| 🔮 Psychic | Chaos Blast           | Hex                     |

---

### ⚡ Energy System

- Maximum energy: **100**.
- Regeneration: **+1 every 4 ticks** (about 5 per second, full bar in ~20 s).
- Each ability has its own energy cost and cooldown.
- Cooldowns and energy are stored per player and synced to the client.

| Power      | Primary cost / cooldown | Secondary cost / cooldown |
| ---------- | ----------------------- | ------------------------- |
| 🔥 Fire    | 20 / 1.0 s              | 40 / 8.0 s                |
| 💧 Water   | 15 / 0.75 s             | 35 / 10.0 s               |
| 🌪️ Air     | 15 / 1.0 s              | 30 / 6.0 s                |
| 🪨 Rock    | 25 / 2.0 s              | 35 / 10.0 s               |
| 🌿 Plant   | 20 / 1.5 s              | 40 / 10.0 s               |
| 🔮 Psychic | 25 / 1.5 s              | 45 / 8.0 s                |

---

### 💠 Essences & Cores

- Killing certain mobs as a player can drop an **Essence** of an element.
- Having **4 essences** of the same element in your inventory automatically merges them into **1 Core** (checked once per second).
- Using a Core (right-click) consumes it and permanently unlocks that power. Using a Core for a power you already own does nothing.

| Essence    | Source     | Drop chance |
| ---------- | ---------- | ----------- |
| 🔥 Fire    | Blaze      | 25%         |
| 💧 Water   | Guardian   | 25%         |
| 🌪️ Air     | Phantom    | 25%         |
| 🪨 Rock    | Iron Golem | 20%         |
| 🪨 Rock    | Warden     | 100%        |
| 🌿 Plant   | Axolotl    | 20%         |
| 🔮 Psychic | Evoker     | 35%         |
| 🔮 Psychic | Shulker    | 25%         |

All essences and cores are available in the **Ingredients** creative tab.

---

### 🌍 Biome-Weighted Starting Power

On first login, a power is rolled at random. Every power has a base weight of 2, and the biome you are standing in adds **+8** to the matching element:

| Power      | Boosting biomes                                                |
| ---------- | -------------------------------------------------------------- |
| 🔥 Fire    | Nether, Desert, Savanna                                        |
| 💧 Water   | Ocean, River, Beach, Swamp, Mangrove Swamp                     |
| 🌪️ Air     | Mountains, Windswept Hills / Gravelly Hills / Forest / Savanna |
| 🪨 Rock    | Badlands, Stony Shore, Stony Peaks, Dripstone Caves            |
| 🌿 Plant   | Forest, Jungle, Taiga, Lush Caves                              |
| 🔮 Psychic | End, Mushroom Fields, Dark Forest, Deep Dark                   |

---

## 🧙 Ability Reference

### 🔥 Fire

- **Flame Breath** – 7-block cone, 4 damage and 5 s of burning on hit. Ignites the targeted block.
- **Fire Nova** – 5-block radius burst, 5 damage, 6 s of burning and knockback. Scatters fire around you.
- You are protected from fire you start yourself (30 s grace window after igniting, plus any of your own fire blocks).

### 💧 Water

- **Water Jet** – 9-block cone, 3 damage, knockback and extinguishes targets. Turns lava into obsidian (source) or cobblestone (flowing) and puts out fire, campfires and candles along the stream.
- **Healing Tide** – Heals 8 HP, grants Regeneration II (5 s), clears fire and quenches nearby lava and fire.

### 🌪️ Air

- **Gust** – 8-block cone, 2 damage and strong knockback.
- **Glide** – Launches you forward and upward, then lets you glide for 5 s.

### 🪨 Rock

- **Stone Spikes** – A line of pillars erupts up to 11 blocks ahead, dealing 5 damage and launching entities upward. Pillars are temporary and cannot be broken or blown up.
- **Stone Skin** – 10 s of Resistance II, Absorption II and Slowness I, plus a temporary 5-wide wall in front of you.

### 🌿 Plant

- **Vine Bind** – Requires a target within 10 blocks in front of you. 2 damage, Slowness V (4 s) and Poison (3 s).
- **Bloom** – Heals 6 HP, grants Regeneration I (5 s) and applies bone meal to random blocks within a 4-block radius.

### 🔮 Psychic

- **Chaos Blast** – 9-block cone, 4 damage and heavy knockback.
- **Hex** – Single target within 16 blocks. 2 damage, Levitation (3 s), Weakness II (5 s) and Glowing (5 s).

---

## 🎮 Controls

| Key | Action                     |
| --- | -------------------------- |
| `V` | Open the radial power menu |
| `R` | Primary ability            |
| `G` | Secondary ability          |

All bindings can be changed in _Options → Controls → Vaeltrix_.

---

## 🛠️ Technical Details

- Built on **NeoForge 21.1.x** for **Minecraft 1.21.1** (Java 21).
- Player data (active power, unlocked powers, energy, cooldowns) is stored with a NeoForge **data attachment** using a `Codec`.
- Unlocked powers are saved as a bitmask.
- Client ↔ server communication uses NeoForge **custom payloads**:
  - `ActionPayload` (client → server): ability use and power selection.
  - `SyncPayload` (server → client): active power, energy, remaining cooldowns and unlocked powers.
- All ability logic, damage, block changes and drops are **server-authoritative**. The client only sends inputs and renders the HUD and menu.
- Delayed effects (spikes, spirals, wall growth) run through a server-tick task scheduler.
- Temporary stone blocks are tracked and restored, and are protected against player breaking and explosions.
- Essence drops are handled through `LivingDropsEvent`.

### 📁 Project Structure

```text
com.wilkcraft.vaeltrix
├── Vaeltrix.java            Mod entry point, item registration
├── ServerEvents.java        Energy regen, login, drops, damage/explosion hooks
├── ModAttachments.java      Data attachment registration
├── ability/
│   ├── Abilities.java       Ability logic, starting power roll, core usage
│   ├── WorldEffects.java    Fire, water, temp blocks, glide, task scheduler
│   └── Fx.java              Particle helpers
├── data/
│   ├── Power.java           Power definitions (costs, cooldowns, colors)
│   ├── PlayerPowers.java    Per-player persistent data
│   └── ClientPowerState.java Client-side synced state
├── net/                     Payloads and network registration
└── client/                  Key mappings, HUD and radial menu
```

---

## 🧱 Building

```bash
git clone https://github.com/wilkcraft/Vaeltrix.git
cd Vaeltrix
./gradlew build
```

The compiled jar will be located in `build/libs/`.

To run a development client or server:

```bash
./gradlew runClient
./gradlew runServer
```

---

## 🛑 Compatibility

- Requires **NeoForge 1.21.1**
- Compatible with:
  - Singleplayer
  - Multiplayer / dedicated servers (the mod must be installed on both sides)

---

## 🐛 Issues

Report bugs and suggestions on the [issue tracker](https://github.com/wilkcraft/Vaeltrix/issues).

---

## 👤 Author

Developed by **[Wilkcraft](https://github.com/wilkcraft)**

---

## 📄 License

This project is licensed under the **MIT License** - see the [LICENSE](LICENSE) file for details.

---

🔥💧🌪️🪨🌿🔮 Master the elements. Unleash the chaos.
