# Occult Circle Rituals

Beyond voodoo dolls and wards, constructing a **3-tier Occult Ritual Circle** around an empty **Voodoo Altar** unlocks five high-tier sympathetic rituals: **Soul Link** (shared health pools, including uncapped Boss HP), **Puppet Possession Trance**, **Soul Swap**, **Ritual of Summoning**, and **Hex Transfer**.

---

## 3-Tier Bayou Voodoo Ritual Circles

All block offsets `(dx, dy, dz)` are relative to the **Voodoo Altar** at `(0, 0, 0)`. Each tier expands naturally from the previous swamp shrine using 100% organic vanilla nature & occult blocks:

| Circle Tier | Footprint | New Blocks Added | Cumulative Blocks | Unlocks |
| --- | --- | --- | --- | --- |
| **Tier I -- Bayou Circle** | `5x5` | `1x` Muddy Mangrove Roots, `4x` Moss Blocks, `4x` Mossy Cobblestone, `4x` Mangrove Logs, `4x` Lit Candles | `17` | 2-soul Soul Link, same-dim Soul Swap, Hex Transfer, remote Soul Link Severing |
| **Tier II -- Swamp Coven** | `7x7` | `4x` Moss Blocks, `4x` Water Cauldrons, `4x` Muddy Mangrove Roots, `4x` Mangrove Roots, `4x` Soul Lanterns | `37` | 3-4 soul Soul Link, same-dim Puppet Possession, same-dim Summoning |
| **Tier III -- Abyssal Bayou** | `9x9` | `4x` Mossy Cobblestone, `4x` Lit Soul Campfires, `4x` Mangrove Roots, `4x` Mangrove Logs, `4x` Stripped Mangrove Logs, `4x` Wither Skeleton Skulls, `4x` Swamp Flora | `65` | **Boss Soul Link**, cross-dimensional Possession, cross-dimensional Soul Swap, cross-dimensional Summoning |

### Exact Block Coordinates (Relative to Altar at `(0, 0, 0)`)

- **Tier I -- Bayou Circle (`5x5`)**:
  - `(0, -1, 0)`: `1x` **Muddy Mangrove Roots** *(or Mangrove Roots, directly beneath the Voodoo Altar)*
  - `(+-1, -1, +-1)`: `4x` **Moss Block** *(inner mossy floor pads)*
  - `(+-2, -1, 0)`, `(0, -1, +-2)`: `4x` **Mossy Cobblestone** *(or Mossy Stone Bricks)*
  - `(+-2, 0, +-2)`: `4x` **Mangrove Log** *(also accepts Dark Oak or Oak Log/Wood stumps)*
  - `(+-2, +1, +-2)`: `4x` **Lit Candle** *(any dye color, placed atop each stump and lit!)*
- **Tier II -- Swamp Coven (`7x7`)** *(requires Tier I)*:
  - `(+-3, -1, 0)`, `(0, -1, +-3)`: `4x` **Moss Block** *(beneath the 4 cauldrons)*
  - `(+-3, 0, 0)`, `(0, 0, +-3)`: `4x` **Water Cauldron** *(must contain water!)*
  - `(+-3, -1, +-3)`: `4x` **Muddy Mangrove Roots** *(or Mangrove Roots)*
  - `(+-3, 0, +-3)`: `4x` **Mangrove Roots**
  - `(+-3, +1, +-3)`: `4x` **Soul Lantern** *(perched atop each Mangrove Roots post)*
- **Tier III -- Abyssal Bayou (`9x9`)** *(requires Tier I & Tier II)*:
  - `(+-4, -1, 0)`, `(0, -1, +-4)`: `4x` **Mossy Cobblestone** *(or Mossy Stone Bricks)*
  - `(+-4, 0, 0)`, `(0, 0, +-4)`: `4x` **Lit Soul Campfire** *(must be lit!)*
  - `(+-4, 0, +-4)`: `4x` **Mangrove Roots** *(totem pillar base)*
  - `(+-4, +1, +-4)`: `4x` **Mangrove Log** *(or Dark Oak/Oak Log)*
  - `(+-4, +2, +-4)`: `4x` **Stripped Mangrove Log** *(also accepts Stripped Mangrove Wood or Mangrove Planks)*
  - `(+-4, +3, +-4)`: `4x` **Wither Skeleton Skull** *(crowning each totem pillar)*
  - `(+-1, 0, +-1)`: `4x` **Swamp Flora** *(atop the 4 Tier I Moss Blocks: Fern, Large Fern, Blue Orchid, Wither Rose, Red/Brown Mushroom, Sweet Berry Bush, Mangrove Propagule, or potted variants)*

### Top-Down Blueprint Diagrams

#### Floor Layer (`y = -1`, beneath the Voodoo Altar)

```text
z\x  -4 -3 -2 -1  0 +1 +2 +3 +4
-4    .  .  .  .  S  .  .  .  .
-3    .  R  .  .  M  .  .  R  .
-2    .  .  .  .  S  .  .  .  .
-1    .  .  .  M  .  M  .  .  .
 0    S  M  S  .  R  .  S  M  S
+1    .  .  .  M  .  M  .  .  .
+2    .  .  .  .  S  .  .  .  .
+3    .  R  .  .  M  .  .  R  .
+4    .  .  .  .  S  .  .  .  .
```

- `R` = Muddy Mangrove Roots (Tier I center, Tier II mid-corners) | `M` = Moss Block (Tier I inner pads, Tier II cardinals) | `S` = Mossy Cobblestone (Tier I inner cardinals, Tier III outer cardinals)

#### Altar Layer (`y = 0`) & Totem Heights (`y = +1..+3`)

```text
z\x  -4 -3 -2 -1  0 +1 +2 +3 +4
-4    T  .  .  .  F  .  .  .  T
-3    .  L  .  .  W  .  .  L  .
-2    .  .  K  .  .  .  K  .  .
-1    .  .  .  p  .  p  .  .  .
 0    F  W  .  .  A  .  .  W  F
+1    .  .  .  p  .  p  .  .  .
+2    .  .  K  .  .  .  K  .  .
+3    .  L  .  .  W  .  .  L  .
+4    T  .  .  .  F  .  .  .  T
```

- `A` = **Voodoo Altar** at `(0, 0, 0)`
- `K` = **Candle Stump** (Tier I): Mangrove Log (`y = 0`) + **Lit Candle** (`y = +1`)
- `W` = **Water Cauldron** (Tier II, `y = 0`, filled with water!)
- `L` = **Rooted Lantern Post** (Tier II): Mangrove Roots (`y = 0`) + **Soul Lantern** (`y = +1`)
- `F` = **Lit Soul Campfire** (Tier III, `y = 0`)
- `p` = **Swamp Flora** (Tier III, `y = 0`, Fern / Blue Orchid / Mushroom / etc. on Tier I Moss Blocks)
- `T` = **Bayou Totem Pillar** (Tier III): Mangrove Roots (`y = 0`) + Mangrove Log (`y = +1`) + Stripped Mangrove Log (`y = +2`) + **Wither Skeleton Skull** (`y = +3`)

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
  - Shows **only the missing blocks** at their exact coordinates (and renders a floating **Flint & Steel** above unlit Candles / unlit Soul Campfires, or a floating **Water Bucket** above empty Cauldrons) -- each ghost block vanishes as you place and activate the real block, and completing the circle triggers an XP chime + `END_ROD` burst and automatically clears the hologram!
  - **Creative Mode Auto-Build**: While in Creative mode, cycle the Grimoire hologram to your desired tier (`Tier I`, `II`, or `III`), then **Sneak + Right-Click** the Voodoo Altar with the Grimoire to instantly construct the entire Bayou Ritual Circle (with lit Candles, filled Water Cauldrons, lit Soul Campfires, Swamp Flora, and Totem Pillars)!
  - *(No Grimoire on hand? **Sneak + Right-Click** an empty Voodoo Altar with an empty hand to inspect your tier and automatically project the next tier's 3D hologram!)*

---

## Blood-First Ritual-Infused Voodoo Dolls & Direct Altar Rituals

Occult Circle Rituals follow a strict **Blood FIRST -> Unbound Voodoo Doll SECOND -> Catalyst THIRD** crafting order to forge portable **Ritual Voodoo Dolls** (while **Summoning** and **Milk Sever** run directly on an empty pedestal):

1. **Draw Self-Blood Cleanly**: Right-click an **empty Voodoo Altar** with an empty **Taglock Needle** (or Sneak + Right-Click your own Bed) to draw your own essence (`0.5` HP non-lethal sting) -- accidental Sneak-air self-pricks during rear stealth taglocks have been removed!
2. **Offer Blood FIRST (`1..4`)**: Right-click an **empty** Voodoo Altar (no Doll or Effigy on the pedestal yet) with `1..4` **filled Taglock Needles** (physically offered onto the Altar; empty-hand Right-Click pops the last filled needle back, `Sneak + Right-Click` returns all filled needles, and completing a ritual returns empty needles for reuse) or **Player Heads**.
3. **Place an Unbound Voodoo Doll SECOND**: For **Soul Link**, **Puppet Possession**, **Soul Swap**, and **Hex Transfer**, place ANY unbound **Voodoo Doll** (`Tier I Straw` = `64` dur, `Tier II Soul` = `160` dur, `Tier III Abyssal` = `500` dur) onto the Altar alongside the orbiting blood needles! Higher-tier Dolls last longer; **Tier III Abyssal** is required for **Bosses** and **Cross-Dimensional** rituals. *(Skip this step for direct **Ender Pearl Summoning** or **Milk Bucket Severing**.)*
4. **Ignite with Catalyst THIRD**: Right-click the Altar with the **Catalyst** (`Soul Lantern` or `Nether Star` for Soul Link; `Eye of Ender` for Possession; `Chorus Fruit` for Soul Swap; `Fermented Spider Eye` for Hex Transfer). The Altar forges the bound **Ritual Voodoo Doll** and returns empty Taglock Needles!

---

## Complete Occult Ritual Reference Table

| Ritual | Offered Blood | Pedestal Vessel | Catalyst | Required Circle Tier | Doll Durability Cost / Sustenance | Voodoo Ward Cost |
| --- | --- | --- | --- | --- | --- | --- |
| **Soul Link Doll (Sustained)** | `2` normal / `3-4` normal / any Boss (`2-4`) | Unbound Doll *(Tier III for Boss)* | **Soul Lantern** | Tier I / Tier II / Tier III | `-1` dur / `5s` in **Inventory** or **Ward Table** | `12` (`SOUL_LINK`, full Ward shatter) |
| **Soul Link Doll (Eternal)** | `2` normal / `3-4` normal / any Boss (`2-4`) | Unbound Doll *(Tier III for Boss)* | **Nether Star** | Tier I / Tier II / Tier III | **Eternal** (permanent until death, Totem, or Milk) | `12` (`SOUL_LINK`, full Ward shatter) |
| **Puppet Possession Doll** | `1` soul | Unbound Doll *(Tier III for Cross-Dim)* | **Eye of Ender** | Tier II (same-dim) / Tier III (cross-dim) | Right-click Doll to possess `30s` (`-20` dur; single-use per forge) | `12` (`POSSESSION`, full Ward shatter) |
| **Soul Swap Doll** | `1` (`self <-> target`) or `2` (`A <-> B`) | Unbound Doll *(Tier III for Cross-Dim)* | **Chorus Fruit** | Tier I (same-dim) / Tier III (cross-dim) | Right-click Doll to swap (`-16` dur; Eternal = infinite) | `3` (`SOUL_SWAP`) |
| **Hex Transfer Doll** | `1` soul | Unbound Doll | **Fermented Spider Eye** | Tier I | Right-click Doll to dump hexes + drain `6` HP (`-12` dur) | `2` (`HEX_TRANSFER`) |
| **Ritual of Summoning** *(Direct)* | `1` soul | **Empty** | **Ender Pearl** | Tier II (same-dim) / Tier III (cross-dim) | Direct Altar cast (`5 s` warning -> teleports onto Altar) | `4` (`SUMMON`) |
| **Sever Soul Link** *(Direct)* | `0` (self) / `1` (target) | **Empty** | **Milk Bucket** *(returns Bucket)* | None (`0` souls) / Tier I (`1` soul) | Direct Altar cast (also cleanses any Ritual Doll on pedestal) | None |

---

## Ritual Walkthroughs

### 1. Soul Link (Shared Health Pools)

Bind `2` to `4` living creatures or players (`soulLinkMaxSouls`) into a single shared life force stored persistently in `SoulLinkSavedData`:

- **Catalysts & Duration**:
  - **Soul Lantern**: Timed Soul Link -- `6000` ticks (`5 minutes`) for non-boss groups (`soulLinkDurationTicks`), or `3600` ticks (`3 minutes`) if any member is a Boss (`soulLinkBossDurationTicks`).
  - **Nether Star**: **Permanent** Soul Link until death or explicit severing (`allowNetherStarPermanentSoulLink = true`).
- **Uncapped Highest Max HP Sharing**: Every linked member adopts the **highest natural base max HP** in the group via a permanent `Attributes.MAX_HEALTH` modifier (`voodoocraft:soul_link_health`). By default `maxSoulLinkHealthCap = -1.0` (**no cap!**) -- meaning linking yourself to an Iron Golem grants `100` HP, an Ender Dragon grants `200` HP, a Wither grants `300` HP, and a Warden grants `500` HP!
- **Shared Damage, Absorption, Hurt Effects & Death**:
  - Any damage taken, healing received, OR **golden Absorption hearts** (`Attributes.MAX_ABSORPTION`) synchronize across all loaded linked players AND mobs!
  - Mirrored damage triggers real vanilla red hurt flashes, camera hurt-tilt, and hurt sounds on every linked peer.
  - **Full Voodoo Doll Sympathy & Ward Table Support**: A forged **Soul Link Voodoo Doll** works as a **full Voodoo Doll targeting ALL linked souls simultaneously** (Pin, Fire, Lava, Water, Powder Snow, Throws, Fall Damage, Portals, Lightning, etc.)! Keep it in your **Inventory** OR on a **Voodoo Ward Table** to sustain the link (`-1` durability every `5 s`, or **infinite/permanent** with a **Nether Star**). When the Soul Link ends (death, Totem, Milk, or shatter), the enchantment cleanly clears from the Doll across inventories, Ward Tables, Altars, and dropped items.
  - If **any** linked member dies, **every** linked member dies with them (including the **Ender Dragon**!) -- **unless** a linked player holds a **Totem of Undying**, which defies the shared death and severs the Soul Link!
- **Anti-Exploit Unloaded Source Suspension**: When `soulLinkRequireSourceLoaded = true` (default) and the highest-HP source contributor is a non-player mob whose chunk becomes unloaded, linked peers temporarily revert to their natural max HP (without deleting the link) until the source mob is loaded again.
- **Counterplay & Severing**:
  - Any non-initiator target protected by a **bound Voodoo Ward** blocks Soul Link creation (consuming `12` charges -- shattering a full Ward with the Totem pop-up animation!).
  - **Severing**: Right-click an empty Voodoo Altar with a **Milk Bucket** (returns empty Bucket) to sever your own active Soul Link (`0` souls queued, no circle required), or offer `1` soul in a Tier I+ circle + **Milk Bucket** to sever another entity's active Soul Link!

### 2. Puppet Possession Trance

Forge a **Possession Voodoo Doll** (`1` Blood -> Unbound Doll -> **Eye of Ender**, Tier II same-dimension / Tier III cross-dimension; `enablePossessionRitual = true`), then Right-Click the Doll anytime (`-20` durability; **single-use per forge**, stripping the Possession spell so you must re-forge it on the Altar):

- **Zero-Lag Real-Time Piloting (`30 s`)**: For `600` ticks (`30 seconds`, `possessionDurationTicks`), your client camera attaches directly to the victim with zero server-lag rotation. Controlled players move smoothly on their own client with a hidden HUD (showing only the possession vignette & countdown), while controlled mobs have their vanilla AI completely suppressed!
- **Full Player Inventory, Hotbar & Mining Control**:
  - When possessing another **Player**, you see and scroll their **real 9-slot Hotbar & Offhand**, press **`E`** to open and organize their **real Inventory** (main, hotbar, armor & offhand), **hold Left-Click** to mine/break blocks right at the victim's position using their tools, and **Right-Click** to place blocks, flip levers, or use their held items!
- **Combat & Mob Special Abilities**:
  - **WASD / Jump / Sneak / Mouse Look** move and steer (flying mobs like Ender Dragon, Wither, Blaze, Ghast, Phantom, Bee, Bat, Parrot, Allay, and Vex support full 3D flight via Jump/Sneak!).
  - **Left-Click** performs a melee attack as the possessed mob or player.
  - **Right-Click** triggers signature mob abilities: **Skeleton/Stray/Bogged/Pillager/Piglin** fire their Bow/Crossbow, **Enderman** teleports, **Creeper** ignites, **Blaze/Ghast/Ender Dragon** launch fireballs, **Wither** shoots Wither Skulls, **Warden** unleashes Sonic Boom, **Snow Golem** throws snowballs, **Spider** leaps, **Evoker** summons Fangs, and **Witch** throws harmful splash potions!
- **Early Release**: Press your **Drop key (`Q`)** at any time to leave the trance early and snap back to your body.
- **Vulnerability & Counterplay**:
  - While channeling the trance, your real body stays visible and vulnerable where you cast surrounded by dark purple spirals. Taking **any damage** immediately breaks the trance with a brief **Nausea** backlash!
  - Enforces a `2400`-tick (`2 minute`, `possessionCooldownTicks`) per-target cooldown.
  - Blocked by a **bound Voodoo Ward** (`12` charges / full Ward shatter). **Bosses are enabled by default** (`allowBossPossession = true`, requires a Tier III Abyssal Doll).

### 3. Soul Swap (Transposition)

Offer `1` soul (swaps **you** with the target) or `2` souls (swaps **Target A** with **Target B**) and ignite with a **Chorus Fruit** (Tier I same-dimension, Tier III cross-dimension; `enableSoulSwapRitual = true`):

- Instantly dismounts passengers and swaps exact dimension, coordinates, and look rotation between both entities with `ENDERMAN_TELEPORT` and `PORTAL` bursts.
- Blocked by a bound Voodoo Ward on any non-initiator target (`3` charges). Bosses are enabled by default (`allowBossSwap = true`).

### 4. Ritual of Summoning

Offer `1` soul and ignite with an **Ender Pearl** (Tier II same-dimension, Tier III cross-dimension; `enableSummonRitual = true`):

- After a `40`-tick (`2.0 s`) altar channel, begins a dramatic **`100`-tick (`5.0 s`, `summonWarningTicks`) warning countdown**: the victim receives an urgent actionbar warning as rising `PORTAL` and `REVERSE_PORTAL` spirals lock onto them and the altar.
- When the countdown reaches zero, checks for a **bound Voodoo Ward** (`4` charges) -- giving players 5 seconds to equip a Ward or break line! If unblocked, teleports the target directly atop the Voodoo Altar (`altarPos.above()`) with a cosmetic lightning strike.

### 5. Hex Transfer (Plague Ritual)

Offer `1` soul and ignite with a **Fermented Spider Eye** in a Tier I+ circle (`enableHexTransferRitual = true`):

- Strips **every harmful status effect** (`!isBeneficial()`, such as Poison, Wither, Mining Fatigue, Blindness, Darkness, Weakness, or Slowness) off the caster and transfers them directly onto the bound target!
- Deals `6.0` HP (`hexTransferDrainDamage`, scaled by `bossDamageMultiplier` against bosses) of vampiric magic damage to the target and heals the caster for **`50%`** of the damage dealt.
- Deflected by a bound Voodoo Ward (`2` charges).
