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

### 1. Direct Mob & Frontal Player Extraction

Right-click any living entity with an empty **Taglock Needle**:

- Extracts that entity's UUID, display name, and entity type ID.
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

## Binding a Doll on the Voodoo Altar

Place an **unbound awakened Voodoo Doll** onto a Voodoo Altar, then right-click it with either:

| Binding Catalyst | Behavior | Consumed? |
| --- | --- | --- |
| **Filled Taglock Needle** | Works for mobs, players, and bosses (Tier III only for bosses). | **No** -- emptied and returned to your inventory (skipped in Creative). |
| **Player Head** (`minecraft:player_head`) | Binds directly to the player stored in the head's `PROFILE` data component (resolves online player UUID by name if only a username is present). Requires `allowPvpPlayers = true`. | **Yes** (`1` Player Head consumed, skipped in Creative). |

- **Ritual Duration**: `40` ticks (`2.0 seconds`).
- **Already Bound**: You cannot overwrite an active binding directly; cleanse the doll first.
- **Raw Effigy Guard**: Trying to bind a Raw Effigy before awakening it reminds you to consecrate it first.
- **Advancement**: Awards **Sympathetic Link** (`voodoocraft:bind_doll`).

---

## Unbinding & Cleansing

There are **two ways** to sever a doll's sympathetic link and reuse it (preserving its remaining durability):

### 1. Altar Cleansing Ritual (All Tiers)

1. Place a **bound** Voodoo Doll onto a Voodoo Altar.
2. Right-click the altar with either:
   - **Milk Bucket** -- returns an empty **Bucket** (in Survival).
   - **Water Bottle** (`minecraft:potion` containing `minecraft:water`) -- returns an empty **Glass Bottle** (in Survival).
3. Wait `40` ticks (`2.0 seconds`) as End Rod and Splash particles purify the effigy.
4. Retrieve your freshly unbound doll. Unlocks **Severed Thread** (`voodoocraft:cleanse_doll`).
   - *(Note: Cleansing **only** clears the target binding. If the doll has been infused with a Nether Star for **Eternal** infinite durability, Cleansing never removes Eternal status or refunds the Nether Star.)*

### 2. Automatic Unbinding on Target Death (`unbindOnTargetDeath`)

- Enabled by default on **Tier III Abyssal Voodoo Dolls** (`false` on Straw and Soul, configurable per tier in `config/voodoocraft.json`).
- Whenever a bound mob or player dies **from any cause anywhere on the server** (`LivingEntityDeathMixin` + `PlayerDropMixin`), every matching doll in online players' inventories, offhands, cursor slots, or dropped in the world automatically clears its binding and notifies the owner (*"The soul bond snapped - <Doll> is now unbound."*).
- Dropped Tier III dolls also immediately teleport back to their owner!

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
- All curse damage dealt to a boss is multiplied by `bossDamageMultiplier` (`0.5x` by default).

---

## Counterplay: The Voodoo Ward

The **Voodoo Ward** (`voodoocraft:voodoo_ward`) is a passive defensive poppet that shields players from incoming voodoo curses automatically.

### Voodoo Ward Crafting Recipe

| Col 1 | Col 2 | Col 3 |
| --- | --- | --- |
| Gold Ingot | Soul Lantern | Gold Ingot |
| Phantom Membrane | Emerald | Phantom Membrane |
| Gold Ingot | Amethyst Shard | Gold Ingot |

**Ingredients**: `4x` Gold Ingot, `1x` Soul Lantern, `2x` Phantom Membrane, `1x` Emerald, `1x` Amethyst Shard.

### How the Voodoo Ward Works

- **Passive Inventory Protection**: Simply carry a Voodoo Ward anywhere in your **offhand or main inventory** -- no need to hold or activate it!
- **Slot Priority**: The **offhand** is checked first, then main inventory slots in order.
- **Total Charges**: `12` charges by default (configured via `voodooWardCharges`; globally toggled via `enableVoodooWard`).
- **Complete Negation**: When a curse attempts to strike a warded player, the ward intercepts it **before** any damage, ignition, air drain, velocity push, or potion effect is applied.
- **Feedback & Advancement**:
  - Plays `BELL_RESONATE` (or `TOTEM_USE` if the final charge shatters the ward) and erupts with Totem of Undying & Enchant particles.
  - Notifies the **victim** (*"Your Voodoo Ward flared and deflected an incoming curse!"* or *"Your Voodoo Ward crumbled after absorbing the curse."*) and the **attacker** (*"A Voodoo Ward shattered your curse against <Target>!"*).
  - Awards the **Warded Soul** (`voodoocraft:ward_protection`) goal advancement to the protected player.

### Voodoo Ward Charge Costs by Curse Severity

Not all curses drain the ward equally (`VoodooCurseType`):

| Ward Charges Consumed | Curse Types Deflected |
| --- | --- |
| **`1` charge** | Voodoo Pin Stab (`STAB`), Telekinetic Launch & Velocity Push (`LAUNCH`), Fire/Burn (`BURN`), Water/Drown (`DROWN`), Cactus/Berry/Dripstone (`PRICK`), Freeze (`FREEZE`), Splash & Lingering Potions (`POTION`) |
| **`2` charges** | Falling Anvil (`ANVIL`), Explosions (`EXPLOSION`), Lightning Bolt (`LIGHTNING`) |
| **`4` charges** | Lava / Lava Cauldron (`LAVA`), Void Curse (`VOID`) |

> **Defense Tip**: A fresh `12`-charge Voodoo Ward blocks up to **12** standard curses, **6** heavy world curses (Anvil/Explosion/Lightning), or **3** ticks of Lava/Void -- giving you precious seconds to drink Fire Resistance, escape, or carry a backup ward!
