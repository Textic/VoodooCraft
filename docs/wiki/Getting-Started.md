# Getting Started

This guide walks you through opening your **Voodoo Grimoire**, crafting your first **Voodoo Altar**, awakening a **Straw Voodoo Doll**, extracting a **Taglock**, binding your first target, and unlocking all **9 VoodooCraft Advancements**.

---

## Step 0: Open Your Voodoo Grimoire

On your first join, you automatically receive a starter **Voodoo Grimoire** (`voodoocraft:voodoo_grimoire`, configurable via `giveGrimoireOnFirstJoin = true`). You can also craft one anytime using a **shapeless recipe**: **`1x Book + 1x Bone + 1x Redstone Dust`**.

- **Right-click in the air** to open the **7-chapter Interactive 3D Ritual Guide** (drag to orbit 3D multiblock blueprints, slice `Y=-1..+3` layers, hover blocks for `(X, Y, Z)` coordinates, and view exact materials and catalysts with real Minecraft item icons!).
- **Right-click any Voodoo Altar** with the Grimoire to cycle a live **In-World 3D Ghost-Block Hologram** (`Tier I 5x5 -> Tier II 7x7 -> Tier III 9x9 -> Off`) showing every missing block in place!

---

## Step 1: Craft the Voodoo Altar

The **Voodoo Altar** (`voodoocraft:voodoo_altar`) is the centerpiece of all VoodooCraft progression. It operates **100% in-world with no GUI** -- offerings levitate, bob, and spin directly above the pedestal.

### Voodoo Altar Crafting Recipe

| Col 1 | Col 2 | Col 3 |
| --- | --- | --- |
| Candle | Crying Obsidian | Candle |
| Bone Block | Soul Sand | Bone Block |
| Polished Blackstone | Polished Blackstone | Polished Blackstone |

**Ingredients**:
- `2x` Candle (`minecraft:candle`)
- `1x` Crying Obsidian (`minecraft:crying_obsidian`)
- `2x` Bone Block (`minecraft:bone_block`)
- `1x` Soul Sand (`minecraft:soul_sand`)
- `3x` Polished Blackstone (`minecraft:polished_blackstone`)

**Block Properties**:
- Hardness `4.0`, Blast Resistance `1200.0` (explosion-proof like Obsidian).
- Mineable with a **Pickaxe** (`requiresCorrectToolForDrops`).
- Breaking an altar safely drops both the altar and any effigy or doll resting on it.
- Obtaining your first Voodoo Altar unlocks the root advancement **VoodooCraft** (`voodoocraft:root`).

---

## Step 2: Optional -- Speed Up Rituals with Lit Candles

You do **not** need candles to begin an Altar ritual, but placing **lit Candles** (any dye color) around the Voodoo Altar speeds up both **Imbuement** and **Eternal Infusion** rituals:

- **Scan Volume**: `7 x 4 x 7` blocks around the altar (`-3` to `+3` in X and Z, `-1` to `+2` in Y).
- **Base Ritual Time**: `60` ticks (`3.0 seconds`).
- **Speedup**: `-6` ticks (`-0.3 seconds`) per **lit Candle block** (counted per lit candle block position).
- **Minimum Ritual Time**: `30` ticks (`1.5 seconds`), reached with **5 lit Candle blocks**.

---

## Step 3: Craft a Raw Effigy

Awakened Voodoo Dolls cannot be crafted directly in a Crafting Table. First craft a **Raw Effigy** (starting with Tier I, **Raw Straw Effigy**):

### Raw Straw Effigy Crafting Recipe

| Col 1 | Col 2 | Col 3 |
| --- | --- | --- |
| String | Hay Bale | String |
| Phantom Membrane | Nether Wart | Phantom Membrane |
| Bone | Soul Sand | Bone |

**Ingredients**: `2x` String, `1x` Hay Bale, `2x` Phantom Membrane, `1x` Nether Wart, `2x` Bone, `1x` Soul Sand.

*(To upgrade later to Tier II Soul or Tier III Abyssal, see [[Voodoo Dolls & Tiers|Voodoo-Dolls-and-Tiers]].)*

---

## Step 4: Perform the Imbuement Ritual

1. **Place the Raw Effigy**: Right-click the empty Voodoo Altar while holding your **Raw Straw Effigy**. It will float above the pedestal.
   - *(Tip: To take a Raw Effigy back off the altar without starting the ritual, **Sneak + Right-click** with an empty hand.)*
2. **Check Ritual Requirements**: Awakening an effigy consumes **XP levels** and performs a **blood sacrifice** (magic damage). You must have strictly **more health** than the sacrifice cost so the ritual cannot kill you (Creative mode bypasses both costs):
   - **Tier I (Straw)**: `2` XP levels + `2.0` HP (`1` heart)
   - **Tier II (Soul)**: `5` XP levels + `4.0` HP (`2` hearts)
   - **Tier III (Abyssal)**: `15` XP levels + `6.0` HP (`3` hearts) -- also calls down a cosmetic lightning bolt on completion!
3. **Begin Imbuement**: **Right-click** the altar with an **empty hand** (while not sneaking). Soul-fire and enchant particle spirals converge on the effigy.
4. **Retrieve Your Awakened Doll**: Once complete, the Raw Effigy transforms into an awakened **Voodoo Doll** and grants the **Stitched and Woven** advancement. Right-click with an empty hand to pick it up (or leave it on the pedestal for Step 6).

---

## Step 5: Collect Your First Taglock

Craft a **Taglock Needle** (`voodoocraft:taglock_needle`) to collect a target's essence:

### Taglock Needle Crafting Recipe

| Col 1 | Col 2 | Col 3 |
| --- | --- | --- |
| *(empty)* | String | Bone |
| *(empty)* | Glass Bottle | String |
| Iron Nugget | *(empty)* | *(empty)* |

**Ways to fill a Taglock Needle**:
- **Self-Taglock (Your Own Blood)**: Hold an empty Taglock Needle and **Sneak + Right-Click** in the air (`0.5` HP non-lethal sting) to collect your own essence for **Soul Link** or self-targeted **Soul Swap** rituals.
- **Any Mob or Player**: Right-click the living target directly (inflicts a tiny `0.5` HP prick + sting sound). This includes right-clicking **any part of an Ender Dragon** (head, neck, body, wings, or tail)!
- **Stealth Behind a Player**: Hold **Sneak** behind a player's back (within a 120-degree rear cone) and right-click for **silent, zero-damage** extraction.
- **From a Bed**: Right-click (or **Sneak + Right-click** so you do not sleep) either half of a bed that a player has slept in to collect their lingering essence.

Collecting your first taglock unlocks **A Drop of Essence** (`voodoocraft:first_taglock`).

---

## Step 6: Bind the Doll on the Voodoo Altar

1. Place your unbound awakened **Voodoo Doll** on the Voodoo Altar.
2. Right-click the altar while holding your **filled Taglock Needle** (or a **Player Head**).
3. Wait `40` ticks (`2.0 seconds`) as witch and portal particles weave the sympathetic link.
4. Your **Taglock Needle is emptied and returned** to your inventory so you can reuse it indefinitely (Player Heads are consumed).
5. Right-click the altar with an empty hand to retrieve your **Bound Voodoo Doll** (now glowing with an enchantment glint and showing `Bound to: <Target>` in its tooltip). This unlocks **Sympathetic Link** (`voodoocraft:bind_doll`).

---

## Voodoo Altar Rituals Summary

The Voodoo Altar supports **four in-world rituals**:

1. **Ritual 1: Imbuement** -- Place a Raw Effigy and right-click with an empty hand (costs XP + blood sacrifice; `60` ticks, sped up by lit Candles to `30` ticks).
2. **Ritual 2: Binding** -- Place an unbound Voodoo Doll **or Voodoo Ward** and right-click with a filled Taglock Needle or Player Head (`40` ticks).
3. **Ritual 3: Cleansing** -- Place a bound Voodoo Doll **or Voodoo Ward** and right-click with a Milk Bucket or Water Bottle (`40` ticks; returns empty Bucket / Glass Bottle).
4. **Ritual 4: Eternal Infusion** -- Permanently infuse any Voodoo Doll with a **Nether Star** for infinite durability.
5. **Occult Circle Rituals (`5x5` / `7x7` / `9x9`)** -- Build a 3-tier ritual circle around an empty Voodoo Altar (**Sneak + Right-Click** empty-handed to inspect tier & see missing block guide particles), offer `1-4` Taglock Needles or Player Heads, and ignite with a catalyst for **Soul Link**, **Puppet Possession Trance**, **Soul Swap**, **Ritual of Summoning**, or **Hex Transfer**! See [[Occult Circle Rituals|Occult-Circle-Rituals]] for complete blueprints and costs.

### Ritual 4: Eternal Infusion (Nether Star)

1. Place **any** awakened Voodoo Doll (**Straw**, **Soul**, or **Abyssal** -- **unbound or already bound**) onto the Voodoo Altar.
2. Right-click the altar while holding a **Nether Star** (`minecraft:nether_star`). The Nether Star is permanently consumed (skipped in Creative mode).
3. Channel the **`60`-tick (`3.0 s`)** ritual (sped up by nearby lit Candles down to **`30` ticks / `1.5 s`**, identical to Imbuement) as End Rod, Enchant, and Totem particles swirl upward.
4. On completion, a cosmetic lightning bolt strikes the altar and your doll permanently gains **Eternal (Infinite Durability)** -- taking zero durability wear forever!
5. **Permanent & Binding-Safe**:
   - The Nether Star **cannot be recovered**, and Eternal status is **irreversible**.
   - Preserves any active binding during infusion and **survives Cleansing / Unbinding rituals** (as well as automatic unbinding on target death or Voodoo Ward shatter).
   - **Void Warning**: Only **Tier III (Abyssal)** dolls return from Lava and the Void (auto-unbinding on kill or Ward shatter while preserving Eternal status). Eternal Tier I and Tier II dolls are still permanently lost if dropped into the Void!

---

## Step 7: Cast Your First Curse

With a bound Voodoo Doll in hand, try any of these right away:

- **Telekinetic Launch**: Hold Right-click for up to `1.0` second and release to hurl your bound target in the direction you are looking.
- **Voodoo Pin Stab**: Craft a **Voodoo Pin**, hold it in one hand and the bound doll in the other, and Right-click to pierce your target from afar.
- **Environmental Curses**: Press `Q` to throw the bound doll (shoving the target!) or `Sneak + Q` to gently place it into fire, water, cactus, powder snow, under a falling anvil, off a tall ledge (**Fall-Distance Sympathy**), or into a **Nether Portal / End Portal** to banish the bound victim across dimensions!

See [[Curses & Mechanics|Curses-and-Mechanics]] for every single in-hand and world-entity curse!

---

## Step 8: Bind Voodoo Wards & Build a Voodoo Ward Table

A **Voodoo Ward** must be **bound to a specific Player or Mob** before it can deflect curses (unbound Wards are inactive and cannot be placed on a Ward Table):

- **Self-Bind Shortcut**: Hold an unbound Voodoo Ward and **Sneak + Right-Click** to instantly bind it to yourself (`Protects: <You>`).
- **Bind to Any Player or Mob**: Place an unbound Voodoo Ward onto a **Voodoo Altar** and right-click with a **filled Taglock Needle** (needle is returned empty!) or a **Player Head** to protect friends, pets, villagers, horses, or any mob.
- **Reassigning**: Place a bound Voodoo Ward on a **Voodoo Altar** and right-click with a **Milk Bucket** or **Water Bottle** to cleanse and unbind it.

To automate remote base defense, craft one or more **Voodoo Ward Tables** (`voodoocraft:ward_table`):

### Voodoo Ward Table Crafting Recipe

| Col 1 | Col 2 | Col 3 |
| --- | --- | --- |
| Gold Ingot | Emerald | Gold Ingot |
| Amethyst Shard | Soul Lantern | Amethyst Shard |
| Polished Blackstone | *(empty)* | Polished Blackstone |

**Ingredients**: `2x` Gold Ingot, `1x` Emerald, `2x` Amethyst Shard, `1x` Soul Lantern, `2x` Polished Blackstone.

- **Place Bound Wards**: Right-click your placed Ward Table with up to **6 bound Voodoo Wards** (displayed hovering in a 3x2 grid above the table). A single table can hold Wards bound to you, your friends, and your favorite mobs simultaneously!
- **Retrieve / Inspect**: **Sneak + Right-click** with an empty hand to retrieve the last stored Ward; **Right-click** with an empty hand to check owner, Ward count, and total charges.
- **Automatic Remote Defense**: Whenever inventory Wards bound to a target run out, incoming curses automatically draw from any Ward Table holding a Ward bound to that target -- even across dimensions or while base chunks are unloaded! Place multiple tables to stack protection.

See [[Binding, Unbinding & Counterplay|Binding-Unbinding-and-Counterplay]] for full Voodoo Ward and Ward Table details.

---

## All 9 Advancements

| Advancement ID | Title | Frame | Parent | How to Unlock |
| --- | --- | --- | --- | --- |
| `voodoocraft:root` | **VoodooCraft** | Task | *(Root)* | Craft or obtain a **Voodoo Altar**. |
| `voodoocraft:first_taglock` | **A Drop of Essence** | Task | `root` | Extract a creature's or player's taglock using a **Taglock Needle** (direct or bed). |
| `voodoocraft:first_doll` | **Stitched and Woven** | Task | `root` | Awaken any Raw Effigy into a **Voodoo Doll** on a Voodoo Altar. |
| `voodoocraft:ward_protection` | **Warded Soul** | Goal | `root` | Deflect an incoming voodoo curse while carrying a **Voodoo Ward**. |
| `voodoocraft:bind_doll` | **Sympathetic Link** | Task | `first_doll` | Complete a Binding Ritual on a Voodoo Altar using a filled Taglock Needle or Player Head. |
| `voodoocraft:cleanse_doll` | **Severed Thread** | Goal | `bind_doll` | Cleanse a bound Voodoo Doll on a Voodoo Altar with a **Milk Bucket** or **Water Bottle**. |
| `voodoocraft:first_curse` | **Pins and Needles** | Task | `bind_doll` | Successfully channel any curse through a bound Voodoo Doll. |
| `voodoocraft:abyssal_doll` | **Effigy of the Abyss** | Challenge | `first_curse` | Awaken a Tier III **Abyssal Voodoo Doll** upon a Voodoo Altar. |
| `voodoocraft:void_return` | **Back from the Brink** | Challenge | `abyssal_doll` | Trigger a Tier III **Abyssal Void Return** (or Lava Return) by killing a bound target while your dropped Abyssal Doll is in lava or the void. |
