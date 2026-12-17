# Occult Circle Rituals

Beyond voodoo dolls and wards, constructing a **3-tier Occult Ritual Circle** around an empty **Voodoo Altar** unlocks five high-tier sympathetic rituals: **Soul Link** (shared health pools, including uncapped Boss HP), **Puppet Possession Trance**, **Soul Swap**, **Ritual of Summoning**, and **Hex Transfer**.

---

## 3-Tier Occult Ritual Circles

All block offsets `(dx, dy, dz)` are relative to the **Voodoo Altar** at `(0, 0, 0)`. Each tier builds directly upon the previous tier:

| Circle Tier | Footprint | New Blocks Added | Cumulative Blocks | Unlocks |
| --- | --- | --- | --- | --- |
| **Tier I -- Lesser Circle** | `5x5` | `1x` Crying Obsidian, `8x` Obsidian, `4x` Lit Candles, `4x` Soul Lanterns | `17` | 2-soul Soul Link, same-dim Soul Swap, Hex Transfer, remote Soul Link Severing |
| **Tier II -- Greater Circle** | `7x7` | `8x` Obsidian (`4` 2-block pillars), `4x` Gold Blocks, `8x` Redstone Dust | `37` | 3-4 soul Soul Link, same-dim Puppet Possession, same-dim Summoning |
| **Tier III -- Abyssal Circle** | `9x9` | `4x` Diamond Blocks, `12x` Crying Obsidian (`4` 3-block pillars), `4x` Wither Skeleton Skulls, `4x` Soul Sand/Soil, `4x` Soul Fire | `65` | **Boss Soul Link**, cross-dimensional Possession, cross-dimensional Soul Swap, cross-dimensional Summoning |

### Exact Block Coordinates (Relative to Altar at `(0, 0, 0)`)

- **Tier I -- Lesser Circle (`5x5`)**:
  - `(0, -1, 0)`: `1x` **Crying Obsidian** (directly beneath the Voodoo Altar)
  - `(+-2, -1, 0)`, `(0, -1, +-2)`, `(+-2, -1, +-2)`: `8x` **Obsidian** (floor ring)
  - `(+-2, 0, +-2)`: `4x` **Lit Candle** (any dye color, must be lit!)
  - `(+-2, 0, 0)`, `(0, 0, +-2)`: `4x` **Soul Lantern**
- **Tier II -- Greater Circle (`7x7`)** *(requires Tier I)*:
  - `(+-3, 0, +-3)` and `(+-3, 1, +-3)`: `8x` **Obsidian** (`4` two-block-tall pillars)
  - `(+-3, 0, 0)`, `(0, 0, +-3)`: `4x` **Gold Block**
  - `(+-2, 0, +-1)`, `(+-1, 0, +-2)`: `8x` **Redstone Dust**
- **Tier III -- Abyssal Circle (`9x9`)** *(requires Tier I & Tier II)*:
  - `(+-3, 2, +-3)`: `4x` **Diamond Block** (capping the `4` Tier II Obsidian pillars)
  - `(+-4, 0, +-4)`, `(+-4, 1, +-4)`, `(+-4, 2, +-4)`: `12x` **Crying Obsidian** (`4` three-block-tall outer pillars)
  - `(+-4, 3, +-4)`: `4x` **Wither Skeleton Skull** (topping each outer Crying Obsidian pillar)
  - `(+-4, -1, 0)`, `(0, -1, +-4)`: `4x` **Soul Sand** or **Soul Soil**
  - `(+-4, 0, 0)`, `(0, 0, +-4)`: `4x` **Soul Fire** (lit atop the 4 Soul Sand/Soil braziers)

### Top-Down Blueprint Diagrams

#### Floor Layer (`y = -1`, beneath the Voodoo Altar)

```text
z\x  -4 -3 -2 -1  0 +1 +2 +3 +4
-4    .  .  .  .  U  .  .  .  .
-3    .  .  .  .  .  .  .  .  .
-2    .  .  O  .  O  .  O  .  .
-1    .  .  .  .  .  .  .  .  .
 0    U  .  O  .  C  .  O  .  U
+1    .  .  .  .  .  .  .  .  .
+2    .  .  O  .  O  .  O  .  .
+3    .  .  .  .  .  .  .  .  .
+4    .  .  .  .  U  .  .  .  .
```

- `C` = Crying Obsidian (Tier I) | `O` = Obsidian (Tier I) | `U` = Soul Sand or Soul Soil (Tier III)

#### Altar Layer (`y = 0`) & Pillar Heights (`y = +1..+3`)

```text
z\x  -4 -3 -2 -1  0 +1 +2 +3 +4
-4    P  .  .  .  F  .  .  .  P
-3    .  B  .  .  G  .  .  B  .
-2    .  .  K  r  L  r  K  .  .
-1    .  .  r  .  .  .  r  .  .
 0    F  G  L  .  A  .  L  G  F
+1    .  .  r  .  .  .  r  .  .
+2    .  .  K  r  L  r  K  .  .
+3    .  B  .  .  G  .  .  B  .
+4    P  .  .  .  F  .  .  .  P
```

- `A` = **Voodoo Altar** at `(0, 0, 0)`
- `K` = **Lit Candle** (Tier I) | `L` = **Soul Lantern** (Tier I)
- `r` = **Redstone Dust** (Tier II) | `G` = **Gold Block** (Tier II)
- `B` = **Inner Pillar** -- Tier II: `2x` Obsidian (`y = 0..+1`) | Tier III: add `1x` Diamond Block cap at `y = +2`
- `F` = **Soul Fire** (Tier III, lit atop `U` Soul Sand/Soil)
- `P` = **Outer Pillar** -- Tier III: `3x` Crying Obsidian (`y = 0..+2`) topped with `1x` Wither Skeleton Skull at `y = +3`

---

## Voodoo Grimoire & In-World 3D Circle Hologram

You never need to memorize coordinates or tab out to build a Ritual Circle -- VoodooCraft includes a built-in **Interactive 3D Voodoo Grimoire** (`voodoocraft:voodoo_grimoire`) and **In-World 3D Ghost-Block Hologram Preview** with **zero external guide mod dependencies** (no Patchouli needed!):

- **How to Obtain**: Every player automatically receives one starter **Voodoo Grimoire** on first join (`giveGrimoireOnFirstJoin = true` in `config/voodoocraft.json`), or craft one anytime with a **shapeless recipe**: **`1x Book + 1x Bone + 1x Redstone Dust`**.
- **Interactive 3D Multiblock Book Screen** *(Right-Click in air)*:
  - **7 Chapters**: `1.Altar`, `2.Curses`, `3.Tier I`, `4.Tier II`, `5.Tier III`, `6.Rituals`, and `7.Link/Trance`.
  - **Live 3D Multiblock Viewport** (Chapters `1`, `3`, `4`, `5`): displays the Altar + 5 lit Candles and all three Ritual Circle tiers in live 3D! **Drag with your mouse** to orbit `360 degrees` yaw and `-15` to `+65 degrees` pitch, toggle **Auto-Spin**, slice layers (`All`, `Y=-1`, `Y=0`, `Y=+1`, `Y=+2`, `Y=+3`), and **hover any 3D block** for its exact name and `(X, Y, Z)` offset.
  - **Real Item Icon Checklists**: Right-hand pages list exact block counts and all Occult Ritual catalysts with real Minecraft item icons.
- **In-World 3D Ghost-Block Hologram** *(Right-Click any Voodoo Altar with the Grimoire)*:
  - Cycles a live pulsing full-bright **3D ghost-block hologram** directly in the world around the altar: **`Tier I (5x5)` -> `Tier II (7x7)` -> `Tier III (9x9)` -> `Off`** (works even if the altar already holds an effigy, doll, or ward while no ritual is active).
  - Shows **only the missing blocks** at their exact coordinates -- each ghost block vanishes as you place the real block, and completing the circle triggers an XP chime + `END_ROD` burst and automatically clears the hologram!
  - *(No Grimoire on hand? **Sneak + Right-Click** an empty Voodoo Altar with an empty hand to inspect your tier and automatically project the next tier's 3D hologram!)*

---

## In-World Circle Inspector, Self-Taglock & Offering Souls

Occult Circle Rituals use the same pure in-world, zero-GUI workflow as standard Altar crafting:

1. **Inspect Your Circle & Project 3D Hologram**: **Sneak + Right-Click** an empty Voodoo Altar (with no queued souls and an empty hand) to scan your structure. The altar displays your current Circle Tier, activates the **3D ghost-block hologram** for the next tier, and spawns glowing `END_ROD` and `FLAME` guide particles at every missing block coordinate (along with a compact missing-blocks count!).
2. **Self-Taglock Shortcut**: Hold an empty **Taglock Needle** and **Sneak + Right-Click** in the air to draw your own blood (`0.5` HP non-lethal sting if health `> 1.0`, bee-sting sound, crit particles). This lets you easily include yourself in a **Soul Link** or self-targeted **Soul Swap**!
3. **Offer Souls (`1..4`)**: Right-click an **empty** Voodoo Altar (no Raw Effigy, Doll, or Ward on the pedestal) with a **filled Taglock Needle** (emptied and returned for reuse!) or a **Player Head** (consumed). Queued souls orbit visibly as glowing Taglock Needles in a ring above the altar (up to `soulLinkMaxSouls`, default `4`, no duplicates).
4. **Clear Queued Souls**: **Sneak + Right-Click** the altar with an empty hand while souls are queued to clear the queue.
5. **Ignite the Ritual**: Right-click the altar with the **Catalyst item** for the ritual you want to invoke (must meet the required Circle Tier, XP levels, and strictly `health > bloodCost`; Creative bypasses catalyst, XP, and health costs).

---

## Complete Occult Ritual Reference Table

| Ritual | Offered Souls | Catalyst | Required Circle Tier | XP / Blood Cost | Channel Time | Voodoo Ward Cost |
| --- | --- | --- | --- | --- | --- | --- |
| **Soul Link (Timed)** | `2` normal / `3-4` normal / any Boss (`2-4`) | **Soul Lantern** | Tier I / Tier II / Tier III | `4 XP, 2 HP` / `8 XP, 4 HP` / `15 XP, 6 HP` | `80` ticks (`4.0 s`) | `12` (`SOUL_LINK`, full Ward shatter) |
| **Soul Link (Permanent)** | `2` normal / `3-4` normal / any Boss (`2-4`) | **Nether Star** | Tier I / Tier II / Tier III | `4 XP, 2 HP` / `8 XP, 4 HP` / `15 XP, 6 HP` | `100` ticks (`5.0 s`) | `12` (`SOUL_LINK`, full Ward shatter) |
| **Sever Soul Link** | `0` (self) / `1` (target) | **Milk Bucket** *(returns Bucket)* | None (`0` souls) / Tier I (`1` soul) | Free | `40` ticks (`2.0 s`) | None |
| **Puppet Possession Trance** | `1` soul | **Eye of Ender** | Tier II (same-dim) / Tier III (cross-dim) | `8 XP, 4 HP` / `12 XP, 6 HP` | `80` ticks (`4.0 s`) | `12` (`POSSESSION`, full Ward shatter) |
| **Soul Swap / Transposition** | `1` (`self <-> target`) or `2` (`A <-> B`) | **Chorus Fruit** | Tier I (same-dim) / Tier III (cross-dim) | `4 XP, 2 HP` / `10 XP, 4 HP` | `60` ticks (`3.0 s`) | `3` (`SOUL_SWAP`) |
| **Ritual of Summoning** | `1` soul | **Ender Pearl** | Tier II (same-dim) / Tier III (cross-dim) | `6 XP, 4 HP` / `12 XP, 6 HP` | `40` ticks (`2.0 s`) + `5 s` warning | `4` (`SUMMON`) |
| **Hex Transfer (Plague)** | `1` soul | **Fermented Spider Eye** | Tier I | `3 XP, 2 HP` | `60` ticks (`3.0 s`) | `2` (`HEX_TRANSFER`) |

---

## Ritual Walkthroughs

### 1. Soul Link (Shared Health Pools)

Bind `2` to `4` living creatures or players (`soulLinkMaxSouls`) into a single shared life force stored persistently in `SoulLinkSavedData`:

- **Catalysts & Duration**:
  - **Soul Lantern**: Timed Soul Link -- `6000` ticks (`5 minutes`) for non-boss groups (`soulLinkDurationTicks`), or `3600` ticks (`3 minutes`) if any member is a Boss (`soulLinkBossDurationTicks`).
  - **Nether Star**: **Permanent** Soul Link until death or explicit severing (`allowNetherStarPermanentSoulLink = true`).
- **Uncapped Highest Max HP Sharing**: Every linked member adopts the **highest natural base max HP** in the group via a permanent `Attributes.MAX_HEALTH` modifier (`voodoocraft:soul_link_health`). By default `maxSoulLinkHealthCap = -1.0` (**no cap!**) -- meaning linking yourself to an Iron Golem grants `100` HP, an Ender Dragon grants `200` HP, a Wither grants `300` HP, and a Warden grants `500` HP!
- **Shared Damage, Healing & Death**:
  - Any damage taken or healing received by one member synchronizes across all loaded members via zero-recursion delta HP syncing.
  - If **any** linked member dies, **every** linked member dies with them -- **unless** a linked player holds a **Totem of Undying**, which defies the shared death and severs the Soul Link!
- **Anti-Exploit Unloaded Source Suspension**: When `soulLinkRequireSourceLoaded = true` (default) and the highest-HP source contributor is a non-player mob whose chunk becomes unloaded, linked peers temporarily revert to their natural max HP (without deleting the link) until the source mob is loaded again.
- **Counterplay & Severing**:
  - Any non-initiator target protected by a **bound Voodoo Ward** blocks Soul Link creation (consuming `12` charges -- shattering a full Ward with the Totem pop-up animation!).
  - **Severing**: Right-click an empty Voodoo Altar with a **Milk Bucket** (returns empty Bucket) to sever your own active Soul Link (`0` souls queued, no circle required), or offer `1` soul in a Tier I+ circle + **Milk Bucket** to sever another entity's active Soul Link!

### 2. Puppet Possession Trance

Offer `1` soul and ignite with an **Eye of Ender** (Tier II same-dimension, Tier III cross-dimension; `enablePossessionRitual = true`):

- **Real-Time Piloting**: For `400` ticks (`20 seconds`, `possessionDurationTicks`), your client camera attaches directly to the victim (`mc.setCameraEntity`), letting you steer their **WASD movement, Jump, Sneak, and Look direction** in real time (mobs have vanilla AI navigation paused; player victims' camera follows smoothly).
- **Early Release**: Press your **Drop key (`Q`)** at any time to leave the trance early and snap back to your body.
- **Vulnerability & Counterplay**:
  - While channeling the trance, your real body remains pinned and vulnerable at the Voodoo Altar surrounded by dark purple spirals. Taking **any damage** immediately breaks the trance with a brief **Nausea** backlash!
  - Enforces a `2400`-tick (`2 minute`, `possessionCooldownTicks`) per-target cooldown.
  - Blocked by a **bound Voodoo Ward** (`12` charges / full Ward shatter). Bosses cannot be possessed by default (`allowBossPossession = false`).

### 3. Soul Swap (Transposition)

Offer `1` soul (swaps **you** with the target) or `2` souls (swaps **Target A** with **Target B**) and ignite with a **Chorus Fruit** (Tier I same-dimension, Tier III cross-dimension; `enableSoulSwapRitual = true`):

- Instantly dismounts passengers and swaps exact dimension, coordinates, and look rotation between both entities with `ENDERMAN_TELEPORT` and `PORTAL` bursts.
- Blocked by a bound Voodoo Ward on any non-initiator target (`3` charges). Bosses cannot be swapped by default (`allowBossSwap = false`).

### 4. Ritual of Summoning

Offer `1` soul and ignite with an **Ender Pearl** (Tier II same-dimension, Tier III cross-dimension; `enableSummonRitual = true`):

- After a `40`-tick (`2.0 s`) altar channel, begins a dramatic **`100`-tick (`5.0 s`, `summonWarningTicks`) warning countdown**: the victim receives an urgent actionbar warning as rising `PORTAL` and `REVERSE_PORTAL` spirals lock onto them and the altar.
- When the countdown reaches zero, checks for a **bound Voodoo Ward** (`4` charges) -- giving players 5 seconds to equip a Ward or break line! If unblocked, teleports the target directly atop the Voodoo Altar (`altarPos.above()`) with a cosmetic lightning strike.

### 5. Hex Transfer (Plague Ritual)

Offer `1` soul and ignite with a **Fermented Spider Eye** in a Tier I+ circle (`enableHexTransferRitual = true`):

- Strips **every harmful status effect** (`!isBeneficial()`, such as Poison, Wither, Mining Fatigue, Blindness, Darkness, Weakness, or Slowness) off the caster and transfers them directly onto the bound target!
- Deals `6.0` HP (`hexTransferDrainDamage`, scaled by `bossDamageMultiplier` against bosses) of vampiric magic damage to the target and heals the caster for **`50%`** of the damage dealt.
- Deflected by a bound Voodoo Ward (`2` charges).
