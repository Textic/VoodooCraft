# Binding, Unbinding & Counterplay

Sympathetic magic cuts both ways. This page covers every method for collecting essence and binding dolls, how bindings are severed, what cues victims receive, boss rules, and how to defend yourself with a **Voodoo Ward**.

---

## Collecting Essence: The Taglock Needle

### Taglock Needle Crafting Recipe (`voodoocraft:taglock_needle`)

| Col 1 | Col 2 | Col 3 |
| --- | --- | --- |
| *(empty)* | String | Bone |
| *(empty)* | Glass Bottle | String |
| Iron Nugget | *(empty)* | *(empty)* |

- **Stack Size**: `1` (unstackable).
- **Reusable**: Completing a Binding Ritual on a Voodoo Altar **empties and returns** your Taglock Needle rather than consuming it.
- **Filled Indicator**: Filled needles gain an enchantment glint and display `Essence Collected: <Name>` and `Target: <entity_id>` in their tooltip.

### 1. Direct Mob, Player & Self-Taglock Extraction

- **Self-Taglock**: Hold an empty **Taglock Needle** and **Sneak + Right-Click** in the air to draw your own essence (`0.5` HP non-lethal sting when health `> 1.0`, bee-sting sound, crit particles) -- handy for **Soul Link** or self-targeted **Soul Swap**!
- **Living Entities**: Right-click any living entity with an empty **Taglock Needle**:

- Extracts that entity's UUID, display name, and entity type ID.
- **Ender Dragon Multi-Part Support**: Right-clicking **any part of an Ender Dragon** (`EnderDragonPart` -- head, neck, body, wings, or tail) cleanly extracts the dragon's taglock via `PlayerInteractMixin`!
- Inflicts **`0.5` HP** (`0.25` hearts) of thorns damage, plays a `BEE_STING` sound, and spawns `CRIT` particles -- alerting a player target that someone just pricked them.
- Blocked on dead/removed entities, or on players when `allowPvpPlayers = false`.

### 2. Stealth Rear-Cone Extraction (`120-Degree` Back Cone)

When `enableStealthBackTaglock = true` (default), you can steal a taglock **without your target noticing**:

1. Hold **Sneak (Crouch)**.
2. Position yourself behind the target's horizontal facing direction within a **120-degree rear cone** (mathematically, the normalized horizontal dot product between the target's look vector and the vector from target to attacker is `< -0.5`, i.e., within `+/- 60 degrees` directly behind their back).
3. Right-click the target with an empty Taglock Needle.

**Stealth Result**: **Zero damage**, **zero sound**, and **zero particles**! Only the extractor receives the actionbar confirmation.

### 3. Persistent Bed DNA Extraction (`BedOwnerSavedData`)

When `enableBedTaglocks = true` (default), `BedSleepMixin` records every successful player sleep into per-dimension persistent world storage (`BedOwnerSavedData`):

- **Both halves indexed**: Both the `HEAD` and `FOOT` blocks of the bed store the last sleeper's identity, so clicking either half works.
- **Persistent across restarts**: Bed sleeper records are saved to world data and persist after server restarts.
- **How to extract**: Right-click (or **Sneak + Right-click** so you do not accidentally lie down or set your spawn point) either half of a slept-in bed with an empty Taglock Needle. Soul particles and a soft soul-escape cue confirm extraction.
- **Restrictions**: If no player has slept in that bed since it was placed, the needle reports *"No lingering essence remains on this bed."* Player bed taglocks also respect `allowPvpPlayers`.

---

## Binding a Doll or Ward on the Voodoo Altar

Place an **unbound awakened Voodoo Doll** or an **unbound Voodoo Ward** onto a Voodoo Altar, then right-click it with either:

| Binding Catalyst | Behavior | Consumed? |
| --- | --- | --- |
| **Filled Taglock Needle** | Works for mobs, players, and bosses (dolls require Tier III for bosses; **defensive Voodoo Wards** can bind **any Player or Mob** with no boss restriction!). | **No** -- emptied and returned to your inventory (skipped in Creative). |
| **Player Head** (`minecraft:player_head`) | Binds directly to the player stored in the head's `PROFILE` data component (resolves online player UUID by name if only a username is present). Requires `allowPvpPlayers = true`. | **Yes** (`1` Player Head consumed, skipped in Creative). |

- **Ritual Duration**: `40` ticks (`2.0 seconds`).
- **Already Bound**: You cannot overwrite an active binding directly; cleanse the doll first.
- **Raw Effigy Guard**: Trying to bind a Raw Effigy before awakening it reminds you to consecrate it first.
- **Advancement**: Awards **Sympathetic Link** (`voodoocraft:bind_doll`).

---

## Unbinding & Cleansing

There are **two ways** to sever a doll's sympathetic link and reuse it (preserving its remaining durability):

### 1. Altar Cleansing Ritual (All Doll Tiers & Voodoo Wards)

1. Place a **bound** Voodoo Doll **or bound Voodoo Ward** onto a Voodoo Altar.
2. Right-click the altar with either:
   - **Milk Bucket** -- returns an empty **Bucket** (in Survival).
   - **Water Bottle** (`minecraft:potion` containing `minecraft:water`) -- returns an empty **Glass Bottle** (in Survival).
3. Wait `40` ticks (`2.0 seconds`) as End Rod and Splash particles purify the offering.
4. Retrieve your freshly unbound doll or Ward (preserving remaining durability/charges). Cleansing a bound doll unlocks **Severed Thread** (`voodoocraft:cleanse_doll`).
   - *(Note: Cleansing **only** clears the target binding. If a doll has been infused with a Nether Star for **Eternal** infinite durability, Cleansing never removes Eternal status or refunds the Nether Star.)*

### 2. Automatic Unbinding on Target Death & Ward Shatter

- **Target Death (`unbindOnTargetDeath = true` on all 3 tiers)**: Enabled by default across **Straw (Tier I)**, **Soul (Tier II)**, and **Abyssal (Tier III)** dolls (along with `abyssal.unbindOnVoidReturnKill = true`). Whenever a bound mob or player dies **from any cause anywhere on the server** (`LivingEntityDeathMixin` + `PlayerDropMixin`), every matching doll in online players' inventories, offhands, cursor slots, or dropped in the world automatically clears its binding and notifies the owner (*"The soul bond snapped - <Doll> is now unbound."*). Dropped Tier III dolls also immediately teleport back to their owner's hands!
- **Voodoo Ward Shatter (`unbindOnWardShatter = true`)**: Whenever a victim's **Voodoo Ward shatters** while deflecting a curse (whether carried in inventory or stored on a **Voodoo Ward Table**), the attacker's Voodoo Doll (**all 3 tiers!**) is **immediately unbound** (*"A Voodoo Ward shattered protecting <Target> - <Doll> is now unbound!"*), forcing the caster to acquire a new taglock. If a dropped Tier III doll's bond shatters in lava or the Void, it returns immediately to the owner's hand unbound.

---

## Victim Feedback & Atmospheric Cues

When `enableVictimFeedback = true` (default):

- Every curse spawns **Portal** and **Soul** particles around the victim and plays an eerie `SOUL_ESCAPE` ambient sound.
- Direct and high-impact curses (Pin Stab, Telekinetic Launch, in-hand Burn/Drown/Freeze, Falling Anvil, Explosion, Lightning, and Splash/Lingering Potions) also display an actionbar warning to victim players:
  > *"A sudden, unnatural chill runs down your spine..."*

Server admins can set `enableVictimFeedback: false` for stealthier PvP play.

---

## Boss Binding & Damage Rules

VoodooCraft explicitly recognizes four vanilla bosses (`VoodooDamageHelper.isBoss`):

- **Ender Dragon** (`minecraft:ender_dragon`)
- **Wither** (`minecraft:wither`)
- **Warden** (`minecraft:warden`)
- **Elder Guardian** (`minecraft:elder_guardian`)

Rules:
- Only tiers with `canBindBosses = true` (**Tier III Abyssal** by default) can bind a boss taglock at the altar or execute curses against a boss.
- All curse damage dealt to a boss is multiplied by `bossDamageMultiplier` (`0.5x` by default). For the **Ender Dragon**, curse damage routes through the dragon's head hitbox so boss-scaled damage applies consistently without vanilla's `0.25x` body-part reduction stacking on top.

---

## Counterplay: Bound Voodoo Wards (Players & Mobs)

The **Voodoo Ward** (`voodoocraft:voodoo_ward`) is a passive protective poppet that shields its **bound Player or Mob** from incoming voodoo curses automatically.

### Voodoo Ward Crafting Recipe

| Col 1 | Col 2 | Col 3 |
| --- | --- | --- |
| Gold Ingot | Soul Lantern | Gold Ingot |
| Phantom Membrane | Emerald | Phantom Membrane |
| Gold Ingot | Amethyst Shard | Gold Ingot |

**Ingredients**: `4x` Gold Ingot, `1x` Soul Lantern, `2x` Phantom Membrane, `1x` Emerald, `1x` Amethyst Shard.

### Binding a Voodoo Ward (Required to Activate!)

An unbound Voodoo Ward displays **`Unbound (Inactive)`** in its tooltip, **never intercepts curses**, and **cannot be placed on a Voodoo Ward Table**. Once bound, it gains an enchantment glint and shows **`Protects: <Target>`**:

1. **Self-Bind Shortcut (Instant)**: Hold an unbound Voodoo Ward in your hand and **Sneak + Right-Click** to immediately bind it to yourself (*"Voodoo Ward bound to protect you!"*, with chime + emerald/End Rod particles).
2. **Altar Binding (Any Player or Mob)**: Place an unbound Voodoo Ward onto a **Voodoo Altar** and right-click with a **filled Taglock Needle** (emptied and returned!) or a **Player Head** (`40`-tick ritual). This lets you bind Wards to **friends, pets, villagers, horses, or any living mob**!
3. **Cleansing / Reassigning**: Place a bound Voodoo Ward onto a **Voodoo Altar** and right-click with a **Milk Bucket** or **Water Bottle** (`40` ticks) to unbind it while keeping its remaining charges.

### How a Bound Voodoo Ward Works

- **Target-Specific Protection (Players & Mobs)**: A bound Voodoo Ward protects **only the specific Player or Mob** it is bound to.
- **Deflection Priority**: Whenever any Player or Mob is targeted by a curse, VoodooCraft checks in order:
  1. The victim player's own **offhand**, then **main inventory** (for a Ward bound to them).
  2. Any online player's **offhand / main inventory** carrying a Ward bound to that victim (so you can carry a Ward bound to your pet wolf or teammate!).
  3. Any **Voodoo Ward Table** holding a Ward bound to that victim!
- **Total Charges**: `12` charges by default (configured via `voodooWardCharges`; globally toggled via `enableVoodooWard`).
- **Complete Negation**: When a curse attempts to strike a protected Player or Mob, the bound Ward intercepts it **before** any damage, ignition, air drain, velocity push, or potion effect is applied.
- **Feedback, Totem Pop-Up Animation & Bond Shatter**:
  - Plays `BELL_RESONATE` / `AMETHYST_BLOCK_CHIME` on normal absorption, or `TOTEM_USE` with a **full-screen Totem-of-Undying style Voodoo Ward pop-up animation** (`WardActivationPayload`) for protected players and Totem of Undying + Enchant particle bursts whenever a Ward **shatters**!
  - Shattering a Ward immediately **unbinds the attacker's doll across all 3 tiers** (`unbindOnWardShatter = true`) and alerts both the victim player and attacker on the actionbar.
  - Awards the **Warded Soul** (`voodoocraft:ward_protection`) goal advancement to a protected player.

### Voodoo Ward Charge Costs by Curse Severity

Not all curses drain the ward equally (`VoodooCurseType`):

| Ward Charges Consumed | Curse Types Deflected |
| --- | --- |
| **`1` charge** | Voodoo Pin Stab (`STAB`), Telekinetic Launch & Velocity Push (`LAUNCH`), Fire/Burn (`BURN`), Water/Drown (`DROWN`), Cactus/Berry/Dripstone (`PRICK`), Freeze (`FREEZE`), Splash & Lingering Potions (`POTION`) |
| **`2` charges** | Fall-Distance Sympathy (`FALL`), Falling Anvil (`ANVIL`), Explosions (`EXPLOSION`), Lightning Bolt (`LIGHTNING`), Hex Transfer (`HEX_TRANSFER`) |
| **`3` charges** | Soul Swap / Transposition (`SOUL_SWAP`) |
| **`4` charges** | Lava / Lava Cauldron (`LAVA`), Nether & End Portal Teleportation (`PORTAL`), Ritual of Summoning (`SUMMON`) |
| **`12` charges** *(full default Ward)* | **Soul Link (`SOUL_LINK`)**, **Puppet Possession Trance (`POSSESSION`)** -- shatters a full `12`-charge Ward with the Totem pop-up animation! |
| **`1` whole Ward (max `1` Ward!)** | **Void Curse (`VOID`)** -- shatters that single Ward (never draining a 2nd Ward!), triggers the full-screen Totem-style pop-up animation, unbinds the attacker's doll (`unbindOnWardShatter = true`), and immediately ends the Void curse (returning Tier III unbound, discarding Tier I & II). |

> **Defense Tip**: A fresh `12`-charge Voodoo Ward blocks up to **12** standard curses, **6** heavy world curses (Anvil/Explosion/Lightning), **3** ticks of Lava, or **1 full Void drop** (capped at 1 Ward!) -- and shattering it severs the caster's bond immediately!

---

## Remote Protection: The Voodoo Ward Table

Instead of filling your inventory with backup wards, you can craft one or more **Voodoo Ward Tables** (`voodoocraft:ward_table`) to store Wards at your base and protect you automatically from anywhere in the world.

### Voodoo Ward Table Crafting Recipe (`voodoocraft:ward_table`)

| Col 1 | Col 2 | Col 3 |
| --- | --- | --- |
| Gold Ingot | Emerald | Gold Ingot |
| Amethyst Shard | Soul Lantern | Amethyst Shard |
| Polished Blackstone | *(empty)* | Polished Blackstone |

**Ingredients**: `2x` Gold Ingot (`minecraft:gold_ingot`), `1x` Emerald (`minecraft:emerald`), `2x` Amethyst Shard (`minecraft:amethyst_shard`), `1x` Soul Lantern (`minecraft:soul_lantern`), `2x` Polished Blackstone (`minecraft:polished_blackstone`).

**Block Properties**:
- Hardness `3.0`, Blast Resistance `600.0`, mineable with a **Pickaxe** (`requiresCorrectToolForDrops`).
- Breaking a Ward Table safely drops both the table and all stored Voodoo Wards, and unregisters the table from `WardTableSavedData`.

### How the Voodoo Ward Table Works

- **6 Bound Wards & 3D Display**: Each Ward Table holds up to **6 bound Voodoo Wards** (`72` total charges per table at the default `12` charges per Ward), rendered hovering and gently spinning in a **3x2 protective grid** above the tabletop with emerald and End Rod sparkles. Attempting to place an **unbound** Ward is rejected (*"Bind this Voodoo Ward to a player or mob before placing it on the table."*).
- **Protect Players, Friends & Mobs Simultaneously**: Each slot tracks its own bound target (`WardTableSavedData`), so a **single Voodoo Ward Table** can hold mixed Wards protecting **you, your teammates, and your favorite pets/villagers/mobs at the same time**!
- **Stack Multiple Tables**: Place **multiple Ward Tables** to stack as much backup protection as you want.
- **Deflection Priority**: Incoming curses always check inventory/offhand Wards bound to the target **first**, and then draw from any **Voodoo Ward Table** holding a Ward bound to that target.
- **Cross-Dimensional & Unloaded Chunk Protection**:
  - Enabled globally via `enableWardTable = true`.
  - Works across dimensions by default (`wardTableCrossDimensional = true`).
  - Works even while your base chunks are **unloaded** (`wardTableWorksUnloaded = true`)! Persistent overworld storage (`WardTableSavedData`) tracks per-target bound Ward charges and exact offline drains, automatically applying the wear (and shattering depleted Wards) to the real item stacks the moment the chunk loads again.
- **Feedback, Totem Animation & 1-Ward Void Safety**:
  - Plays `AMETHYST_BLOCK_CHIME` on normal absorption, or `TOTEM_USE` + the **full-screen Totem-of-Undying style Voodoo Ward pop-up animation** (for protected players) whenever a stored Ward on the table shatters (bursting `HAPPY_VILLAGER`, `END_ROD`, and `TOTEM_OF_UNDYING` particles around the victim and on the loaded table).
  - Shattering a table Ward immediately **unbinds the attacker's doll** (`unbindOnWardShatter = true`), and a **Void throw shatters at most 1 stored Ward** bound to that target without ever spilling over into other Wards on the table!
  - Displays an actionbar alert to a protected player (*"A Ward on your Voodoo Ward Table absorbed a dark curse! (X charges left)"* or *"A Ward on your Voodoo Ward Table shattered deflecting a curse! (X Wards left)"*), alerts the attacker, and awards **Warded Soul** (`voodoocraft:ward_protection`).

### Voodoo Ward Table Controls (Pure In-World, No GUI)

| Action | Result |
| --- | --- |
| **Place the Block** | Automatically binds ownership of the Ward Table to the player who placed it and registers it in `WardTableSavedData`. |
| **Right-Click with a Bound Voodoo Ward** | Places `1` bound Voodoo Ward into the next open slot (up to `6/6`). Rejects unbound Wards and players who do not own the table; claims an unowned table. |
| **Sneak + Right-Click (Empty Hand)** | Retrieves the last stored Voodoo Ward back into the owner's inventory (owner only). |
| **Right-Click (Empty Hand)** | Displays table status on the actionbar: owner name, stored Wards (`X/6`), and total remaining charges. |
