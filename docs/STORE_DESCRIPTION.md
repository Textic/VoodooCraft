# VoodooCraft -- Modrinth & CurseForge Storefront Copy

Use the metadata fields and ready-to-paste Markdown description below when configuring the **VoodooCraft** project pages on **Modrinth** and **CurseForge**.

---

## Listing Metadata

- **Project Name**: `VoodooCraft`
- **Slug**: `voodoocraft`
- **Summary / Tagline** (`127` chars, under `140`-char limit):
  ```text
  Craft tiered voodoo dolls, extract taglocks, cast sympathetic world & hand curses, and defend yourself with bound Voodoo Wards.
  ```
- **License**: `MIT`
- **Environment**: `Client and Server` (required on both)
- **Mod Loaders**: `Fabric`, `NeoForge`
- **Supported Minecraft Versions**: `1.21.1`, `1.21.11`, `26.1` (`26.1.2`), `26.2`, `26.3`, `26.4`
- **Dependencies**:
  - **Fabric**: `Fabric API` (Required)
  - **NeoForge**: None (Standalone)
- **Recommended Categories / Tags**:
  - **Modrinth**: `Magic`, `Utility`, `Adventure` (Optional tags: `PvP`, `Mobs`, `Equipment`)
  - **CurseForge**: Primary: `Magic` | Secondary: `Adventure and RPG`, `Armor, Tools, and Weapons`, `Server Utility`
- **Project Links**:
  - **Modrinth**: `https://modrinth.com/mod/voodoocraft`
  - **CurseForge**: `https://www.curseforge.com/minecraft/mc-mods/voodoocraft-rituals-wards`
  - **Source**: `https://github.com/Textic/VoodooCraft`
  - **Wiki**: `https://github.com/Textic/VoodooCraft/wiki`
  - **Issues**: `https://github.com/Textic/VoodooCraft/issues`
- **Storefront Art Files (in repo)**:
  - Icon (`512x512`): `store/icon_512.png`
  - Banner / Gallery Cover (`1280x640`): `store/banner_1280x640.png`
  - 32x32 Item Suite Sheet: `tools/voodoocraft_final_32x32_sheet.png`

---

## Ready-to-Paste Store Description (Modrinth & CurseForge)

> Copy everything below this line directly into the Modrinth / CurseForge description editor.

# VoodooCraft

**VoodooCraft** brings classic dark-ritual sympathetic magic to modern Minecraft on both **Fabric** and **NeoForge** (`1.21.1` through `26.4`) with **zero third-party mod dependencies**.

Consecrate three progressive tiers of crisp `32x32` hand-pixelled voodoo dolls on an in-world **Voodoo Altar**, collect essence from creatures, players, or slept-in beds with a **Taglock Needle**, channel curses both in-hand and through physical world hazards, and guard yourself, your teammates, and your favorite mobs with **Bound Voodoo Wards** and **Voodoo Ward Tables**.

---

## 3 Progressive Voodoo Doll Tiers

Every Voodoo Doll starts as a crafted **Raw Effigy** and must be awakened on a **Voodoo Altar** before binding:

| Feature | Tier I -- Straw | Tier II -- Soul | Tier III -- Abyssal |
| --- | --- | --- | --- |
| **Durability** | `64` | `160` | `500` |
| **Max Range** | `128` blocks (same dimension) | Unlimited (same dimension) | **Cross-Dimensional** |
| **Damage Multiplier** | `1.0x` | `1.35x` | `2.0x` |
| **Launch / Throw Power** | `1.0x` (~`1-1.5`b throw / ~`3`b launch) | `1.9x` (mid-range) | `3.25x` (heavy skyward launch) |
| **Base Cooldown** | `2.0 s` (`40` ticks) | `1.25 s` (`25` ticks) | `0.6 s` (`12` ticks) |
| **Boss Binding** | No | No | **Yes** (Ender Dragon, Wither, Warden, Elder Guardian; `0.5x` boss dmg) |
| **Lava & Void Return** | No | No | **Yes** (bobbing, `0` fire/lava wear, auto-returns to owner) |
| **Fire-Resistance Pierce** | No | No | **Yes** (Lava deals bonus magic dmg through Fire Resistance / immunity) |

- **Universal Auto-Unbind**: All three tiers automatically unbind whenever their bound target dies (`unbindOnTargetDeath = true`) or whenever a **Voodoo Ward** shatters deflecting a curse (`unbindOnWardShatter = true`).

---

## Pure In-World Voodoo Altar Rituals (Zero GUIs)

The obsidian-and-bone **Voodoo Altar** operates completely in the world -- offerings levitate, bob, and rotate above the pedestal with animated particle spirals:

1. **Imbuement Ritual (Awakening)**: Place a Raw Effigy and right-click with an empty hand (costs XP levels + a non-lethal blood sacrifice). Place up to **5 lit Candles** within 3 blocks to double ritual speed (`3.0 s` down to `1.5 s`).
2. **Binding Ritual**: Place an unbound Voodoo Doll or Voodoo Ward on the altar and right-click with a **filled Taglock Needle** (emptied and returned for infinite reuse!) or a **Player Head**.
   - **4 Ways to Collect a Taglock**: Direct mob/player prick (`0.5` HP sting -- including **any Ender Dragon body part**: head, neck, body, wings, or tail!), **Sneak + Right-Click in the air** to draw your own essence, silent **120-degree rear-cone stealth extraction** while sneaking behind a target (zero damage, zero sound, zero particles), or **persistent Bed DNA** extracted from either half of a bed a player has slept in!
3. **Cleansing / Unbinding Ritual**: Place a bound Voodoo Doll or bound Voodoo Ward on the altar and right-click with a **Milk Bucket** or **Water Bottle** (returns the empty container) to sever the link while preserving durability/charges.
4. **Eternal Nether Star Infusion (All 3 Tiers!)**: Place **any** awakened Voodoo Doll (Straw, Soul, or Abyssal -- bound or unbound) on the altar and right-click with a **Nether Star** to permanently grant **infinite durability**. Irreversible and survives Cleansing/Unbinding (note: Tier I & II dolls are still lost if dropped into the Void; only Tier III returns from Lava and the Void).

---

## Built-In Interactive 3D Voodoo Grimoire & World Holograms

No Patchouli or external guide mod required! Every player automatically receives a starter **Voodoo Grimoire** on first join (`giveGrimoireOnFirstJoin = true`), or can craft one anytime from **`1x Book + 1x Bone + 1x Redstone Dust`**:

- **Interactive 3D Multiblock Book**: Right-click in the air to open a 7-chapter occult tome with a **live rotating 3D multiblock viewport** (drag with mouse to orbit 360 degrees yaw & pitch, toggle auto-spin, slice layers `All / Y=-1..+3`, and hover any block for its exact name & `(X, Y, Z)` coordinates) alongside item-icon materials checklists and all ritual catalysts.
- **In-World 3D Ghost-Block Hologram**: Right-click any **Voodoo Altar** with the **Voodoo Grimoire** to cycle a pulsing 3D hologram (`Tier I 5x5 -> Tier II 7x7 -> Tier III 9x9 -> Off`) showing every missing block in-place (auto-hides blocks as you place them and celebrates when complete; `Sneak + Right-Click` an empty altar empty-handed also activates the next tier's 3D hologram!).

---

## 3-Tier Occult Ritual Circles & Grand Rituals

Construct a **Lesser (`5x5`)**, **Greater (`7x7`)**, or **Abyssal (`9x9`)** multiblock circle around an empty **Voodoo Altar** (**Sneak + Right-Click** empty-handed to inspect your tier and highlight missing blocks with glowing guide particles), offer `1-4` filled Taglock Needles or Player Heads, and ignite with a catalyst:

- **Soul Link** (`Soul Lantern` timed `5m`/`3m` Boss, or `Nether Star` permanent): Links `2-4` souls into one shared health pool adopting the **highest base max HP** (uncapped by default -- full `200` HP Ender Dragon / `300` HP Wither / `500` HP Warden!), with shared damage, healing, and death (a **Totem of Undying** defies shared death and severs the link; right-click an empty altar with a **Milk Bucket** to sever voluntarily).
- **Puppet Possession Trance** (`Eye of Ender`, `1` soul): Attaches your camera directly to the victim for `20 s` and pilots their WASD, Jump, Sneak, and Look in real time (press `Q` to release early) while your real body stays vulnerable at the altar.
- **Soul Swap / Transposition** (`Chorus Fruit`, `1` or `2` souls): Instantly swaps positions and dimensions between `self <-> target` or `A <-> B` (`3` Ward charges).
- **Ritual of Summoning** (`Ender Pearl`, `1` soul): Warns the victim for `5 s` with dramatic portal spirals, then pulls them straight onto the Voodoo Altar with cosmetic lightning (`4` Ward charges).
- **Hex Transfer / Plague Ritual** (`Fermented Spider Eye`, `1` soul): Strips all harmful status effects off the caster onto the target + `6.0` HP vampiric magic drain healing the caster `50%` (`2` Ward charges).

---

## World & In-Hand Sympathetic Curses

### In-Hand Actions & Dual-Hand Combos
- **Telekinetic Launch**: Hold Right-Click on a bound doll and release to launch your target along your sightline (shares a visible cooldown across all 3 doll tiers to prevent multi-doll spam).
- **Voodoo Pin Stab**: Hold a bound doll alongside a **Voodoo Pin** to pierce your target with indirect magic damage on a halved cooldown.
- **Elemental Offhand Combos**: Pair a bound doll in either hand with **Flint & Steel**, **Fire Charge**, **Water Bucket** (bucket stays full!), **Snowball**, or **Powder Snow Bucket** (bucket stays full!) for instant burn, drown, or frostbite curses.

### Dropped World-Entity Sympathy
Press **`Q`** to throw a bound doll (shoving the target with a shared visible cooldown & anti-juggle guard) or **`Sneak + Q`** to place it gently into world hazards:
- **Fall-Distance Sympathy**: Drop a bound doll from heights above `3.5` blocks to deal proportional vanilla-style fall damage (`(fallHeight - 3.0) * tierMultiplier`) when it lands, with Hay Bale `80%` damage reduction and cushioning on Water, Slime Blocks, Cobwebs, and Powder Snow (`2` Ward charges).
- **Nether & End Portal Teleportation**: Toss a bound doll into a **Nether Portal** or **End Portal** to teleport the bound Player or Mob across dimensions to the linked destination (respecting `canUsePortal`, `4` Ward charges, and a `3 s` anti-bounce cooldown).
- **Water & Water Cauldrons**: Smooth per-tick oxygen suppression draining all 10 bubbles over ~`7.5 s` with visible bubble-pop, splash, and water drip particles before drowning.
- **Fire, Campfires & Magma Blocks**: Continuous scorching ticks.
- **Lava & Lava Cauldrons**: Heavy fire & lava damage (Tier III pierces Fire Resistance / fire immunity with magic damage and returns to your hands on kill!).
- **The Void**: Suspends the doll safely above void deletion, pulls the victim downward, and channels void damage (Tier III returns safely on kill or timeout).
- **Powder Snow & Cauldrons**: Gradual vanilla-style frost buildup (zero instant damage while freezing up, then steady freezing damage once fully frozen!).
- **Cactus, Sweet Berry Bushes & Pointed Dripstone**: Sympathetic pricking ticks.
- **Falling Anvils**: Heavy crushing damage with Slowness II and Nausea.
- **Lightning Bolts & Explosions (TNT / Creepers / Crystals)**: Transfers strikes, blasts, and knockback directly to the bound target.
- **Splash & Lingering Potions**: Transfers **all** potion effects (harmful curses *or* long-range teammate buffs like Regeneration and Speed!) within 3 blocks or inside lingering clouds.

---

## Counterplay: Bound Voodoo Wards & Voodoo Ward Table

Sympathetic magic has crisp, fair counterplay for SMP and PvE worlds:

- **Bound Voodoo Wards (Players & Mobs)**:
  - Unbound Wards are inactive until bound to a specific **Player or Mob**.
  - **Sneak + Right-Click** an unbound Ward in hand to instantly self-bind, or bind it on a **Voodoo Altar** with a **Taglock Needle / Player Head** to protect **friends, pets, villagers, horses, or any mob** (cleanse with Milk/Water on the altar to reassign).
  - Default `12` charges (`1` charge for light curses, `2` for Fall/Anvil/Explosion/Lightning/Hex Transfer, `3` for Soul Swap, `4` for Lava/Portal/Summon, `12` for Soul Link/Possession).
- **Voodoo Ward Table (6-Slot 3D Remote Protection)**:
  - Holds and displays up to **6 bound Voodoo Wards** hovering in a 3x2 grid above the gilded obsidian-and-emerald table.
  - A **single Ward Table** can protect you, your teammates, and your favorite mobs simultaneously -- stack multiple tables for even deeper defense!
  - Automatically kicks in once inventory Wards bound to that target run out, working **remotely across dimensions and even while your base chunks are unloaded**!
- **Totem-of-Undying Pop-Up FX & 1-Ward Void Cap**:
  - Whenever any bound Voodoo Ward **shatters** (from inventory or a Ward Table), the protected player sees a dramatic full-screen **Totem-of-Undying style Voodoo Ward pop-up animation** with Totem sound & particles, and the attacker's doll **immediately unbinds** across all 3 tiers!
  - Dropping a doll into the **Void** consumes **at most 1 Voodoo Ward** (never draining multiple Wards in a row), triggers the Totem animation, severs the bond, and immediately returns Tier III unbound (while Tier I & II are lost in the Void).

---

## Configuration & Compatibility

- **Full JSON Server Config (`config/voodoocraft.json`)**: Auto-generated on first launch with upgrade-safe key merging. Tune every per-tier durability, range, damage/launch multiplier, cooldown, ritual cost, boss scaling, PvP toggle (`allowPvpPlayers`), starter Grimoire (`giveGrimoireOnFirstJoin`), Eternal Infusion (`enableNetherStarInfusion`), Portal Teleportation (`enablePortalTeleport`), Fall Damage Sympathy (`enableFallDamageSympathy`, `minFallDamageBlocks`), Occult Circle Rituals (`enableOccultRituals`, `enableSoulLink`, `maxSoulLinkHealthCap`, `enablePossessionRitual`, `enableSoulSwapRitual`, `enableSummonRitual`, `enableHexTransferRitual`), Ward Table rules (`enableWardTable`, `wardTableCrossDimensional`, `wardTableWorksUnloaded`), and `unbindOnWardShatter`.
- **9 Built-In Advancements**: Full English progression tree from crafting your first Voodoo Altar to invoking an Abyssal Void Return.
- **Zero Third-Party Dependencies**:
  - **Fabric**: Requires only **Fabric Loader `>=0.20.1`** and **Fabric API**.
  - **NeoForge**: Completely standalone.

---

## Links & Support

- **Modrinth**: [VoodooCraft on Modrinth](https://modrinth.com/mod/voodoocraft)
- **CurseForge**: [VoodooCraft on CurseForge](https://www.curseforge.com/minecraft/mc-mods/voodoocraft-rituals-wards)
- **Full Documentation & Recipes**: [VoodooCraft GitHub Wiki](https://github.com/Textic/VoodooCraft/wiki)
- **Source Code**: [GitHub Repository](https://github.com/Textic/VoodooCraft)
- **Bug Reports & Feature Requests**: [GitHub Issue Tracker](https://github.com/Textic/VoodooCraft/issues)
- **All Releases & Checksums**: [GitHub Releases](https://github.com/Textic/VoodooCraft/releases)
