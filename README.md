# 🔥 Vaeltrix

🌐 **Official website:** [vaeltrix.wilkcraft.work](https://vaeltrix.wilkcraft.work/)

**Vaeltrix** is a NeoForge mod for Minecraft 1.21.1 that adds an elemental and psychic power system to the game.

You start with a random power (rolled on a roulette, weighted by your biome) and can unlock eight more by collecting essences from specific mobs and fusing them into cores. Each of the nine powers has two active abilities driven by a shared energy pool, a radial selection menu and a configurable HUD. If you can afford a **Void Shackle** and a **Ritual Altar**, you can even rip a power away from another player and make it your own.

---

## 📥 Download

- 🔗 [Download on CurseForge](https://www.curseforge.com/minecraft/mc-mods/vaeltrix)

---

## ✨ Features

### 🔥 Nine Powers, Eighteen Abilities

| Power               | Primary (tap `R`) | Secondary (hold `R`) |
| ------------------- | ----------------- | -------------------- |
| 🔥 Fire             | Flame Breath      | Fire Nova            |
| 💧 Water            | Water Jet         | Healing Tide         |
| 🌪️ Air              | Gust              | Glide                |
| 🪨 Rock             | Stone Spikes      | Stone Skin           |
| 🌿 Plant            | Vine Bind         | Bloom                |
| 🔮 Psychic          | Chaos Blast       | Hex                  |
| 🧊 Ice              | Frozen Ray        | Ice Bridge           |
| ⚡ Lightning        | Chain Lightning   | Blink                |
| 🌑 Shadow and Light | Flash             | Shadow Veil          |

---

### ⚡ Energy System

- Maximum energy: **100**.
- Regeneration: **+1 every 4 ticks** (about 5 per second, full bar in ~20 s).
- Each ability has its own energy cost and cooldown.
- Energy and cooldowns are stored per player and synced to the client.

| Power               | Primary cost / cooldown | Secondary cost / cooldown |
| ------------------- | ----------------------- | ------------------------- |
| 🔥 Fire             | 20 / 1.0 s              | 40 / 8.0 s                |
| 💧 Water            | 15 / 0.75 s             | 35 / 10.0 s               |
| 🌪️ Air              | 15 / 1.0 s              | 30 / 6.0 s                |
| 🪨 Rock             | 25 / 2.0 s              | 35 / 10.0 s               |
| 🌿 Plant            | 20 / 1.5 s              | 40 / 10.0 s               |
| 🔮 Psychic          | 25 / 1.5 s              | 45 / 8.0 s                |
| 🧊 Ice              | 20 / 1.25 s             | 40 / 10.0 s               |
| ⚡ Lightning        | 20 / 1.0 s              | 35 / 7.0 s                |
| 🌑 Shadow and Light | 25 / 1.5 s              | 40 / 11.0 s               |

---

### 🎲 Starting Power Roulette

On first login a full-screen **roulette** spins and lands on your starting power, with sounds, a reveal flash and an unlock animation. You are invulnerable while the roulette is running.

Every power has a base weight of 2, and the biome you are standing in adds **+8** to the matching element:

| Power               | Boosting biomes                                                                                                                                      |
| ------------------- | ---------------------------------------------------------------------------------------------------------------------------------------------------- |
| 🔥 Fire             | Nether, Desert, Savanna                                                                                                                              |
| 💧 Water            | Ocean, River, Beach, Swamp, Mangrove Swamp                                                                                                           |
| 🌪️ Air              | Mountains, Windswept Hills / Gravelly Hills / Forest / Savanna                                                                                       |
| 🪨 Rock             | Badlands, Stony Shore, Stony Peaks, Dripstone Caves                                                                                                  |
| 🌿 Plant            | Forest, Jungle, Taiga, Lush Caves                                                                                                                    |
| 🔮 Psychic          | End, Mushroom Fields, Dark Forest, Deep Dark                                                                                                         |
| 🧊 Ice              | Snowy Plains, Ice Spikes, Frozen Ocean / Deep Frozen Ocean / Frozen River, Snowy Taiga, Snowy Beach, Grove, Snowy Slopes, Frozen Peaks, Jagged Peaks |
| ⚡ Lightning        | Plains, Sunflower Plains, Meadow, or **any biome while it is thundering**                                                                            |
| 🌑 Shadow and Light | Dark Forest, Deep Dark, Soul Sand Valley                                                                                                             |

Dark Forest and Deep Dark boost both Psychic and Shadow and Light.

---

### 💠 Essences & Cores

- Killing certain mobs **as a player** can drop an **Essence** of an element.
- Having **4 essences** of the same element in your inventory automatically merges them into **1 Core** (checked once per second).
- Using a Core (right-click) consumes it and permanently unlocks that power, with a unique animation per element.
- Using a Core for a power you already own **wastes it** (it is consumed with no benefit).
- Unlocking **all nine powers** triggers a special celebration: title screen, big visual show and a server-wide broadcast message.
- Powers, energy and cooldowns are **kept after death**.

| Essence             | Source          | Drop chance |
| ------------------- | --------------- | ----------- |
| 🔥 Fire             | Blaze           | 25%         |
| 💧 Water            | Guardian        | 25%         |
| 🌪️ Air              | Phantom         | 25%         |
| 🪨 Rock             | Iron Golem      | 20%         |
| 🪨 Rock             | Warden          | 100%        |
| 🌿 Plant            | Axolotl         | 20%         |
| 🔮 Psychic          | Evoker          | 35%         |
| 🔮 Psychic          | Shulker         | 25%         |
| 🧊 Ice              | Stray           | 25%         |
| ⚡ Lightning        | Witch           | 25%         |
| ⚡ Lightning        | Charged Creeper | 50%         |
| 🌑 Shadow and Light | Enderman        | 20%         |
| 🌑 Shadow and Light | Wither Skeleton | 25%         |

Essences, cores, the Ritual Altar and the Void Shackle are available in the **Vaeltrix** creative tab.

---

### 🔨 Crafting

Stealing powers is meant to be expensive. Both items require boss and dangerous-zone materials plus a **Psychic Core**, which cannot be crafted: it only comes from fusing 4 Psychic Essences (Evoker / Shulker).

**Ritual Altar**

```text
C N C
E P E
O O O
```

- `C` Crying Obsidian, `N` Nether Star, `E` Echo Shard, `P` Psychic Core, `O` Obsidian

**Void Shackle**

```text
C N C
C P C
  S
```

- `C` Chain, `N` Netherite Ingot, `P` Psychic Core, `S` Wither Skeleton Skull

---

### ⛓️ Void Shackle & Ritual Altar

Powers can be stolen from other players through a ritual.

1. **Capture the victim:** right-click a player with the **Void Shackle**. The shackle remembers who it captured (shown in its tooltip and with an enchant glint).
2. **Prepare the altar:** place a **Ritual Altar** and drop **2 Cores of the same power** and **2 Ender Pearls** right on top of it.
3. **Start the ritual:** right-click the altar with the shackle. The captive must be online, alive and in the same dimension.
4. **5 seconds of ritual:** the victim is pulled onto the altar and immobilized while a visual ritual plays out.

| Outcome    | Condition                                     | Result                                                                                                                                                                      |
| ---------- | --------------------------------------------- | --------------------------------------------------------------------------------------------------------------------------------------------------------------------------- |
| ✅ Success | The victim owns that power and has at least 2 | The victim **loses the power** and the ritualist **gains it** (if they already own it, it is only removed from the victim). All offered items and the shackle are consumed. |
| ❌ Failure | The victim doesn't own it, or it's their last | Nothing is lost by the victim. Half the offered cores and pearls are consumed, and the shackle is kept.                                                                     |

- The power that is removed is the one matching the cores you offer.
- A player can **never lose their last power**.
- If the victim loses their active power, they are switched to another unlocked one.
- A stolen power plays the normal unlock animation for the ritualist, and can trigger the "all powers" celebration.

---

## 🧙 Ability Reference

### 🔥 Fire

- **Flame Breath** – 7-block cone, 4 damage and 5 s of burning on hit. Ignites the targeted block (also lights campfires and candles, and primes TNT).
- **Fire Nova** – 5-block radius burst, 5 damage, 6 s of burning and knockback. Scatters fire around you.
- You are protected from fire you start yourself (30 s grace window after igniting, plus any of your own fire blocks).

### 💧 Water

- **Water Jet** – 9-block cone, 3 damage, knockback and extinguishes targets. Turns lava into obsidian (source) or cobblestone (flowing) and puts out fire, campfires and candles along the stream.
- **Healing Tide** – Heals 8 HP, grants Regeneration II (5 s), clears fire and quenches nearby lava and fire. Also deals 3 damage and knockback to enemies within 4 blocks.

### 🌪️ Air

- **Gust** – 8-block cone, 2 damage and strong knockback.
- **Glide** – Launches you forward and upward, then lets you glide for up to 5 s. Sneak, touch water or land to stop. No fall damage. If the glide runs out while you are still in the air, you get Slow Falling for 2 s.

### 🪨 Rock

- **Stone Spikes** – A line of pillars erupts up to 11 blocks ahead, dealing 5 damage and launching entities upward. Pillars are 2–4 blocks tall, last about 6 s, and cannot be broken or blown up.
- **Stone Skin** – 10 s of Resistance II, Absorption II and Slowness I, plus a temporary 5-wide, 3-high wall in front of you.

### 🌿 Plant

- **Vine Bind** – Requires a target within 10 blocks in front of you. 2 damage, Slowness V (4 s) and Poison (3 s).
- **Bloom** – Heals 6 HP, grants Regeneration I (5 s) and applies bone meal to random blocks within a 4-block radius. Enemies nearby take 2 damage and Slowness III (3 s).

### 🔮 Psychic

- **Chaos Blast** – 9-block cone, 4 damage and heavy knockback.
- **Hex** – Creates a gravity vortex where you aim (up to 10 blocks). For 2.5 s it pulls in every nearby entity within 5 blocks (bosses are immune), then detonates: 5 damage, Weakness II (5 s) and Glowing (5 s) to anything caught at the center. While you hold `R`, a marker shows exactly where the vortex will land.

### 🧊 Ice

- **Frozen Ray** – 9-block ray, 3 damage, extinguishes and freezes targets (Slowness IV for 4 s). Water source blocks along the beam turn into frosted ice.
- **Ice Bridge** – Builds a 10-block-long, 3-wide bridge of packed ice in front of you, block by block. Over water it creates frosted ice instead. Bridge blocks last about 8–10 s and cannot be broken or blown up. While you hold `R`, an outline shows where the bridge will go.

### ⚡ Lightning

- **Chain Lightning** – Requires a target within 14 blocks. Strikes the nearest enemy for 6 damage, then jumps up to 5 times to enemies within 6 blocks of the last one, losing 1 damage per jump (minimum 2). Each hit applies Slowness IV (1.5 s).
- **Blink** – Teleports you up to 12 blocks where you look (it stops before walls, minimum 2 blocks). No fall damage. Deals 4 damage and knockback to enemies within 2.5 blocks of the destination. While you hold `R`, a preview shows where you will land.

### 🌑 Shadow and Light

- **Flash** – 9-block cone, 2 damage, Blindness (5 s) and Glowing (7 s). Deals 6 damage to undead. Your own tamed pets are not affected.
- **Shadow Veil** – Grants you Invisibility and Speed (10 s). Nearby allies (other players and your tamed pets within 6 blocks) are healed for 6 HP and receive Regeneration I (5 s).

---

## 🎮 Controls

| Key                | Action                                                                   |
| ------------------ | ------------------------------------------------------------------------ |
| `V` (hold)         | Open the radial power menu. Release over a power (or click) to select it |
| `R` (tap)          | Primary ability                                                          |
| `R` (hold ~0.75 s) | Secondary ability (a charge bar appears under the crosshair)             |
| `H`                | Cycle the HUD position                                                   |

All bindings can be changed in _Options → Controls → Vaeltrix_. You can still walk around while the radial menu is open.

While you hold `R`, previews are shown for **Hex** (landing marker), **Blink** (destination), **Ice Bridge** (bridge outline) and **Stone Skin** (wall outline). Once fully charged, **Fire Nova, Healing Tide, Bloom and Shadow Veil** show their radius. Your arms also rise while you charge.

---

## 🖥️ Interface

- **Radial menu:** nine sectors, locked powers are greyed out and cannot be selected, your active power is highlighted, and an outer ring shows your energy. The center shows the ability names and keys.
- **HUD:** shows your active power, energy bar and both abilities with live cooldown bars. Four positions are available: **Top Left, Top Right, Hotbar Left, Hotbar Right** (the hotbar ones use a compact layout). Change it with `H` or in the mod's config screen.

---

## ⌨️ Commands

Require permission level 2 (operator). Tab-completion is supported.

| Command                                  | Description                                                                                        |
| ---------------------------------------- | -------------------------------------------------------------------------------------------------- |
| `/vaeltrix add <player> <power\|all>`    | Unlocks a power (or all of them) for a player                                                      |
| `/vaeltrix remove <player> <power\|all>` | Removes a power from a player. A player always keeps at least one (`all` keeps their active power) |

Power ids: `fire`, `water`, `air`, `rock`, `plant`, `psychic`, `ice`, `lightning`, `shadow`.

---

## 🛠️ Technical Details

- Built on **NeoForge 21.1.x** for **Minecraft 1.21.1** (Java 21).
- Player data (active power, unlocked powers, energy, cooldowns, initialization and celebration flags) is stored with a NeoForge **data attachment** using a `Codec`, with `copyOnDeath()`.
- Unlocked powers are saved as a bitmask.
- Client ↔ server communication uses NeoForge **custom payloads**:
  - `ActionPayload` (client → server): ability use and power selection.
  - `SyncPayload` (server → client): active power, energy, remaining cooldowns and unlocked powers.
  - `RollPayload` (server → client): opens the starting-power roulette.
  - `FxPayload` (server → nearby clients, 96-block range): spawns a visual effect.
- All ability logic, damage, block changes, rituals and drops are **server-authoritative**. The client only sends inputs and renders the HUD, menus, previews and effects.
- Visual effects are rendered on the client with a custom geometry renderer (tubes, ribbons, bands, billboards and spheres with additive-blended textures) instead of vanilla particles. The server only sends a small `FxPayload` with the effect type, position, direction and a parameter.
- Previews shown while holding `R` are drawn client-side only.
- Delayed effects (spikes, bridge, wall growth, rituals, Hex) run through a server-tick task scheduler.
- Temporary blocks (stone, packed ice) are tracked and restored, and are protected against player breaking and explosions. They are also persisted in a `SavedData` and cleaned up on server start if the server stopped mid-effect.
- Essence drops are handled through `LivingDropsEvent`.
- A Mixin (`PlayerModelMixin`) raises the player's arms while charging an ability.
- Client config (`hudPosition`) is exposed through NeoForge's configuration screen.

### 📁 Project Structure

```text
com.wilkcraft.vaeltrix
├── Vaeltrix.java            Mod entry point, items, altar block, creative tab, client config
├── ServerEvents.java        Energy regen, login/respawn, drops, damage/explosion hooks
├── ModAttachments.java      Data attachment registration
├── ModCommands.java         /vaeltrix add|remove
├── ability/
│   ├── Abilities.java       Ability logic, starting roll, cores, rituals, animations
│   ├── WorldEffects.java    Fire, water, ice, temp blocks, glide, task scheduler
│   ├── SpellFx.java         Sends FxPayload to nearby players
│   ├── SpellShapes.java     Shared radii and wall shape (server + client previews)
│   ├── BridgeShape.java     Ice Bridge cell layout
│   └── Fx.java              Vanilla particle helpers (legacy)
├── data/                    Power, PlayerPowers, ClientPowerState
├── fx/                      FxType (effect ids shared by server and client)
├── mixin/                   PlayerModelMixin (arm raise while charging)
├── net/                     Payloads (Action, Sync, Roll, Fx) and network registration
└── client/
    ├── ...                  Key mappings, HUD, radial menu, roulette screen
    └── fx/                  FxManager, Gfx, FxRenderTypes, SpellEffects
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

🔥💧🌪️🪨🌿🔮🧊⚡🌑 Master the elements. Unleash the chaos.
