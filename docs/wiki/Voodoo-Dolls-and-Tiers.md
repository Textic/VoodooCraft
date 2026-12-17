# Voodoo Dolls & Tiers

VoodooCraft features **three progressive tiers** of voodoo dolls: **Straw (Tier I)**, **Soul (Tier II)**, and **Abyssal (Tier III)**. Each tier upgrades the previous Raw Effigy in a Crafting Table and must be consecrated upon a **Voodoo Altar** before it can be bound to a target.

---

## Tier Comparison Table

All numbers below are the default values in `config/voodoocraft.json` and can be customized per server (see [[Configuration|Configuration]]).

| Stat / Capability | Tier I -- Straw (`straw_voodoo_doll`) | Tier II -- Soul (`soul_voodoo_doll`) | Tier III -- Abyssal (`abyssal_voodoo_doll`) |
| --- | --- | --- | --- |
| **Tooltip Color** | Gold | Aqua | Dark Purple |
| **Raw Effigy Base** | Crafted from scratch | Upgrades `Raw Straw Effigy` | Upgrades `Raw Soul Effigy` |
| **Altar Imbuement XP Cost** | `2` XP levels | `5` XP levels | `15` XP levels |
| **Altar Blood Sacrifice** | `2.0` HP (`1` heart) | `4.0` HP (`2` hearts) | `6.0` HP (`3` hearts) |
| **Durability** | `64` | `160` | `500` |
| **Eternal Infusion Eligible** | **Yes** (`Nether Star` on Altar) | **Yes** (`Nether Star` on Altar) | **Yes** (`Nether Star` on Altar) |
| **Max Range (Same Dimension)** | `128` blocks | Unlimited (`-1.0`) | Unlimited (`-1.0`) |
| **Cross-Dimensional Reach** | No (`false`) | No (`false`) | **Yes (`true`)** |
| **Damage Multiplier** | `1.0x` | `1.35x` | `2.0x` |
| **Launch / Push Multiplier** | `1.0x` (~`1-1.5`b throw / ~`3`b launch) | `1.9x` (mid-range) | `3.25x` (heavy skyward launch) |
| **Base Curse Cooldown** | `40` ticks (`2.0 s`) | `25` ticks (`1.25 s`) | `12` ticks (`0.6 s`) |
| **Voodoo Pin Cooldown** (`max(8, cd/2)`) | `20` ticks (`1.0 s`) | `12` ticks (`0.6 s`) | `8` ticks (`0.4 s`) |
| **Potion Duration Multiplier** (`min(1.5, dmgMult)`) | `1.0x` | `1.35x` | `1.5x` |
| **Can Bind Bosses** | No (`false`) | No (`false`) | **Yes (`true`)** |
| **Fire-Resistant Item** | No | No | **Yes** (`0` fire/lava wear) |
| **Lava & Void Auto-Return** | No | No | **Yes (`true`)** |
| **Lava Pierces Fire Resistance** | No | No | **Yes (`true`)** |
| **Auto-Unbind on Void Return Kill** | No (`false`) | No (`false`) | **Yes (`true`)** |
| **Auto-Unbind on Void Timeout** | No (`false`) | No (`false`) | No (`false`) |
| **Auto-Unbind on Any Target Death** | **Yes (`true`)** | **Yes (`true`)** | **Yes (`true`)** |

---

## Tier I: Straw Voodoo Doll

An early-to-midgame sympathetic doll ideal for local area control, mob traps, and skirmishes within `128` blocks.

### Raw Straw Effigy Recipe (`voodoocraft:raw_straw_effigy`)

| Col 1 | Col 2 | Col 3 |
| --- | --- | --- |
| String | Hay Bale | String |
| Phantom Membrane | Nether Wart | Phantom Membrane |
| Bone | Soul Sand | Bone |

- **Altar Imbuement Cost**: `2` XP levels and `2.0` HP (`1` heart) magic damage.
- **Target Death Behavior**: Automatically unbinds (`unbindOnTargetDeath = true`) whenever its bound mob or player dies anywhere on the server (whether held in inventory or dropped in the world).
- **Limits**: Same dimension only, max `128`-block radius from the caster (in-hand) or dropped doll (in-world). Cannot bind bosses. Shatters after `60` ticks (`3.0 s`) in the void or when durability hits `0`.

---

## Tier II: Soul Voodoo Doll

A Nether-infused upgrade with unlimited range across the entire current dimension, stronger curses, faster cooldowns, and `2.5x` the durability of Straw.

### Raw Soul Effigy Recipe (`voodoocraft:raw_soul_effigy`)

| Col 1 | Col 2 | Col 3 |
| --- | --- | --- |
| Crying Obsidian | Soul Lantern | Crying Obsidian |
| Amethyst Shard | **Raw Straw Effigy** | Amethyst Shard |
| Blaze Powder | Ghast Tear | Blaze Powder |

- **Altar Imbuement Cost**: `5` XP levels and `4.0` HP (`2` hearts) magic damage.
- **Target Death Behavior**: Automatically unbinds (`unbindOnTargetDeath = true`) whenever its bound mob or player dies anywhere on the server (whether held in inventory or dropped in the world).
- **Limits**: Unlimited distance within the **same dimension**. Cannot reach targets in another dimension and cannot bind bosses. Shatters after `60` ticks (`3.0 s`) in the void or when durability hits `0`.

---

## Tier III: Abyssal Voodoo Doll

The endgame boss-tier effigy forged with Deep Dark, End, Wither, and Netherite materials. Awakening a Raw Abyssal Effigy on the Voodoo Altar calls down a cosmetic lightning bolt and unlocks **Effigy of the Abyss** (`voodoocraft:abyssal_doll`).

### Raw Abyssal Effigy Recipe (`voodoocraft:raw_abyssal_effigy`)

| Col 1 | Col 2 | Col 3 |
| --- | --- | --- |
| Echo Shard | Wither Skeleton Skull | Echo Shard |
| Dragon's Breath | **Raw Soul Effigy** | Dragon's Breath |
| Netherite Ingot | Nether Star | Netherite Ingot |

- **Altar Imbuement Cost**: `15` XP levels and `6.0` HP (`3` hearts) magic damage.
- **Cross-Dimensional Link**: Reaches bound targets anywhere across the Overworld, Nether, End, or custom dimensions.

### Boss Binding Rules

Only tiers with `canBindBosses = true` (Tier III Abyssal by default) can bind or curse boss entities:

- **Ender Dragon** (`minecraft:ender_dragon`)
- **Wither** (`minecraft:wither`)
- **Warden** (`minecraft:warden`)
- **Elder Guardian** (`minecraft:elder_guardian`)

Attempting to bind a boss taglock to a Straw or Soul doll on the Voodoo Altar is blocked with an actionbar warning. Against bosses, curse damage is multiplied by `bossDamageMultiplier` (`0.5x` by default), meaning an Abyssal Doll (`2.0x` tier multiplier) deals `2.0 * 0.5 = 1.0x` base curse damage to bosses. For the **Ender Dragon**, right-clicking any body part (`EnderDragonPart` -- head, neck, body, wings, or tail) with a Taglock Needle extracts its essence, and Tier III curses route damage cleanly through the dragon's head hitbox.

### Tier III Exclusive Perks

1. **Lava & Fire Resilience + Fire Resistance Piercing**:
   - The Abyssal Voodoo Doll item has Minecraft's native `fireResistant()` property and takes **0 durability wear** from world fire and lava hazard ticks.
   - When dropped in Lava or a Lava Cauldron, it gently bobs upward (`vy = 0.06`) with extended item lifetime so it never sinks or despawns mid-curse.
   - If the target has **Fire Resistance**, is naturally **fire-immune** (such as Nether mobs or the Wither), or resists lava damage, Tier III deals an additional `3.5 * damageMultiplier` (`7.0` HP, or `3.5` HP vs bosses) **indirect magic damage** accompanied by Soul Fire Flame particles (controlled by `tier3LavaPiercesFireResistance`).
2. **Automatic Lava & Void Return (`returnsFromLavaAndVoid = true`)**:
   - **In Lava / Lava Cauldron**: The moment the bound target dies, the dropped Abyssal Doll teleports straight back into the owner's inventory (or drops at their feet with zero pickup delay if the inventory is full) with Trident Return + Enderman Teleport cues, **auto-unbinds** (`unbindOnVoidReturnKill = true`, `unbindOnTargetDeath = true`), and awards the **Back from the Brink** (`voodoocraft:void_return`) challenge advancement! If a victim's Voodoo Ward shatters and unbinds the doll while in lava, Tier III also immediately returns to the owner's hand unbound.
   - **In the Void**: When dropped below `minY - 2` (for example in the End), the doll suspends itself at `minY - 58` (above Minecraft's `minY - 64` automatic void deletion) and channels void pull + void damage every `worldHazardTickInterval` (`10` ticks).
     - If the target **dies**, the doll immediately returns to the owner, **auto-unbinds** (`unbindOnVoidReturnKill = true`), and awards **Back from the Brink**.
     - If a **Voodoo Ward** deflects the Void curse, it shatters **at most 1 Voodoo Ward** (never draining multiple Wards in a row), triggers the full-screen Totem-style Voodoo Ward pop-up animation, severs the bond (`unbindOnWardShatter = true`), and **immediately returns Tier III to the owner's hand unbound** (while Tier I & II dolls are immediately lost in the Void).
     - If the target **survives** for `voidCurseMaxTicks` (`100` ticks / `5.0 seconds`) without shattering a Ward, the doll safely returns to the owner and **keeps its binding** (`unbindOnVoidTimeout = false`) so you never lose your endgame doll to the void.
3. **Universal Auto-Unbind on Target Death & Ward Shatter**:
   - **All 3 tiers** (`Straw`, `Soul`, and `Abyssal`) automatically unbind whenever their bound entity or player dies anywhere on the server (`unbindOnTargetDeath = true`) **or** whenever a **bound Voodoo Ward** protecting that player or mob shatters deflecting a curse (`unbindOnWardShatter = true`).
   - This applies to dolls in **online players' inventories, offhand, or cursor slots** as well as **tracked dropped dolls** in the world -- and dropped Tier III dolls also teleport straight back to their owner's hands!
   - If you try to activate a held doll bound to a non-player mob that has already died or despawned, it cleanly auto-unbinds on use instead of staying stuck.

---

## Eternal Infusion (Nether Star)

Any awakened Voodoo Doll across **all three tiers** (**Straw**, **Soul**, or **Abyssal**) can be permanently upgraded to **infinite durability** on a **Voodoo Altar** (controlled by `enableNetherStarInfusion`, enabled by default):

- **How to Perform**: Place any Straw, Soul, or Abyssal Voodoo Doll (whether **unbound** or **already bound**) onto a Voodoo Altar and right-click it with a **Nether Star** (`minecraft:nether_star`). The ritual takes `60` ticks (`3.0 s`), or as fast as `30` ticks (`1.5 s`) with `5` nearby lit Candles, finishing with a cosmetic lightning strike and Beacon/Totem chime.
- **Zero Durability Loss Forever**: Applies the `voodoocraft:eternal` data component, strips `DAMAGE` and `MAX_DAMAGE`, hides the durability bar, adds an enchantment glint, and replaces the numeric durability tooltip with **`Eternal (Infinite Durability)`** in bold gold. Neither in-hand curses nor dropped world hazards ever wear down or shatter an Eternal doll.
- **Irreversible & Survives Cleansing**:
  - Consumes the Nether Star permanently; there is no way to strip Eternal status or reclaim the Nether Star.
  - Infusing an already-bound doll keeps its current target intact, and running an Altar **Cleansing Ritual** (Milk Bucket / Water Bottle) or triggering **Auto-Unbind on Target Death** ONLY clears the binding while keeping Eternal status forever.
- **Void Rule (Tier III Exclusivity)**:
  - **Only Tier III (Abyssal)** returns to the owner's hands from Lava and the Void (`returnsFromLavaAndVoid = true`).
  - **Eternal Tier I (Straw)** and **Eternal Tier II (Soul)** dolls are **still permanently lost** (`discard()`) if thrown into the Void once their `60`-tick void curse finishes!
  - When an Eternal **Tier III (Abyssal)** doll returns to its owner from Lava or the Void (on target death or Ward shatter), its **Eternal** status is fully preserved while its target binding is cleared!
