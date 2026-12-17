# VoodooCraft

**VoodooCraft** (`modid: voodoocraft`) is a multi-loader, multi-version Minecraft mod of dark ritual sympathetic magic for **Fabric** and **NeoForge** (`1.21.1` through `26.4`) with **zero third-party mod dependencies**.

Craft and consecrate three tiers of hand-pixelled `32x32` voodoo dolls upon an in-world **Voodoo Altar**, extract creature or player essence with a **Taglock Needle**, channel curses both in-hand and through physical world hazards, and defend yourself with passive **Voodoo Wards**.

![VoodooCraft 32x32 Item Suite Showcase](tools/voodoocraft_final_32x32_sheet.png)

---

## Supported Minecraft Versions & Loaders

Every release builds and verifies **12 dedicated JARs** from a single Stonecutter codebase (with **72 JUnit tests** executed across all targets):

| Minecraft Version | Fabric (`fabricloader >=0.20.1`) | NeoForge | Java | Artifact Filenames (`v2.0.0`) |
| --- | --- | --- | --- | --- |
| **1.21.1** | Supported (`1.21.1`) | Supported (`NeoForge 21.1+`) | Java 21 | `voodoocraft-2.0.0+1.21.1-fabric.jar` / `-neoforge.jar` |
| **1.21.11** | Supported (`1.21.11`) | Supported (`NeoForge 21.11+`) | Java 21 | `voodoocraft-2.0.0+1.21.11-fabric.jar` / `-neoforge.jar` |
| **26.1.2** | Supported (`>=26.1 <26.2`) | Supported (`NeoForge 26.1+`) | Java 25 | `voodoocraft-2.0.0+26.1.2-fabric.jar` / `-neoforge.jar` |
| **26.2** | Supported (`>=26.2 <26.3`) | Supported (`NeoForge 26.2+`) | Java 25 | `voodoocraft-2.0.0+26.2-fabric.jar` / `-neoforge.jar` |
| **26.3** | Supported (`>=26.3 <26.4`) | Supported (`NeoForge 26.3+`) | Java 25 | `voodoocraft-2.0.0+26.3-fabric.jar` / `-neoforge.jar` |
| **26.4** | Supported (`>=26.4 <26.5`) | Supported (`NeoForge 26.4+`) | Java 25 | `voodoocraft-2.0.0+26.4-fabric.jar` / `-neoforge.jar` |

- **Fabric requirements**: Fabric Loader `>=0.20.1` and **Fabric API** matching your Minecraft version.
- **NeoForge requirements**: NeoForge matching your Minecraft version.
- **No external library mods required**: Pure vanilla-aligned registries, data components, built-in 3D Grimoire UI, and 9 targeted mixins (8 common + 1 client).

---

## Feature Highlights

- **3-Tier Classic `#S1` `32x32` Voodoo Dolls**:
  - **Tier I - Straw Voodoo Doll**: `64` durability, `128`-block same-dimension range, `1.0x` damage, `1.0x` launch (~`1-1.5`-block `Q`-throw nudge, ~`3`-block charged launch), `2.0 s` cooldown.
  - **Tier II - Soul Voodoo Doll**: `160` durability, unlimited same-dimension range, `1.35x` damage, `1.9x` launch, `1.25 s` cooldown.
  - **Tier III - Abyssal Voodoo Doll**: `500` durability, **cross-dimensional** reach, `2.0x` damage, `3.25x` launch (heavy skyward launch), `0.6 s` cooldown, **Boss binding** (Ender Dragon, Wither, Warden, Elder Guardian), fire-resistance-piercing lava curses, and **automatic Lava & Void Return** to the owner.
  - **Universal Auto-Unbind**: All 3 tiers automatically unbind when their bound target dies (`unbindOnTargetDeath = true`) or when a **Voodoo Ward shatters** deflecting a curse (`unbindOnWardShatter = true`).
- **Pure In-World Voodoo Altar (Zero GUIs)**:
  - Place Raw Effigies, Voodoo Dolls, and **Voodoo Wards** directly on the 3D obsidian-and-bone pedestal where they levitate, spin, and channel particle rituals.
  - Surround the altar with up to **5 lit Candles** within a 3-block radius to double Imbuement and Eternal Infusion speed (from `3.0 s` down to `1.5 s`).
  - Perform **Imbuement** (XP + blood sacrifice), **Binding** (Taglock Needle or Player Head for dolls and Wards), **Cleansing** (Milk Bucket or Water Bottle for dolls and Wards), and **Eternal Infusion** (Nether Star) right in the world.
- **Eternal Nether Star Infusion (All 3 Tiers)**:
  - Fuse any awakened Voodoo Doll (Straw, Soul, or Abyssal -- bound or unbound) with a **Nether Star** on the Voodoo Altar for permanent **infinite durability**.
  - Irreversible: the Nether Star cannot be recovered, and Eternal status survives Cleansing and Unbinding rituals.
  - **Void safety remains Tier III exclusive**: Eternal Tier I and Tier II dolls are still permanently lost if thrown into the Void; only Tier III (Abyssal) returns to its owner from lava and the Void.
- **Interactive 3D Voodoo Grimoire & In-World 3D Circle Holograms (Zero Patchouli Required)**:
  - Automatically granted once on first world join (`giveGrimoireOnFirstJoin = true`) or crafted shapelessly from **`1x Book + 1x Bone + 1x Redstone Dust`**.
  - Right-click in air to open a **7-chapter interactive 3D multiblock book** -- drag to orbit 360 degrees yaw/pitch, toggle auto-spin, slice layers (`All / Y=-1..+3`), hover any block for exact `(X, Y, Z)` coordinates, and browse item-icon checklists & ritual catalysts.
  - Right-click any **Voodoo Altar** with the Grimoire to project a live pulsing **in-world 3D ghost-block hologram** (`Tier I 5x5 -> Tier II 7x7 -> Tier III 9x9 -> Off`) showing every missing block in-place (blocks auto-hide as you place them and celebrate when complete; empty-hand `Sneak + Right-Click` on an empty altar also activates the next tier's hologram!).
- **3-Tier In-World Occult Ritual Circles (`5x5`, `7x7`, `9x9`)**:
  - Build Lesser (Tier I), Greater (Tier II), and Abyssal (Tier III) multiblock ritual circles around an empty Voodoo Altar (Sneak + Right-Click with empty hand to scan tier & highlight missing blocks with guide particles).
  - **Soul Link**: Link `2-4` souls (`Soul Lantern` timed or `Nether Star` permanent) into a single shared HP pool adopting the **highest base max HP** (uncapped by default -- full `200` HP Ender Dragon, `300` HP Wither, `500` HP Warden!), with shared damage/healing/death (Totem of Undying defies death & severs the link) and Milk Bucket severing.
  - **Puppet Possession Trance** (`Eye of Ender`): Attach your camera to a victim for `20 s` and pilot their movement/look in real time while your body stays vulnerable at the altar.
  - **Soul Swap** (`Chorus Fruit`), **Ritual of Summoning** (`Ender Pearl`, `5 s` dramatic warning countdown), and **Hex Transfer** (`Fermented Spider Eye`, dumps harmful effects + vampiric drain).
- **Taglock Needle, Self-Taglock & Persistent Bed DNA**:
  - Prick any living mob or player directly (including **any Ender Dragon body part** -- head, neck, body, wings, or tail!), **Sneak + Right-Click in the air** to draw your own essence for self-rituals, sneak within a **120-degree rear cone** for silent zero-damage stealth extraction, or right-click either half of a bed to extract lingering essence from the last player who slept in it (`BedOwnerSavedData`).
- **In-Hand Combos & Full World-Entity Sympathy**:
  - **In-Hand**: Hold-and-release Telekinetic Launch, plus dual-hand combos with **Voodoo Pin**, **Flint & Steel**, **Fire Charge**, **Water Bucket**, **Snowball**, and **Powder Snow Bucket**.
  - **In-World**: Throw (`Q`) vs gentle drop (`Sneak + Q`), pistons, fast water, wind charges, explosions, **Height-Based Fall Damage Sympathy** (drops above `3.5` blocks with Hay Bale `80%` reduction & Water/Slime/Cobweb/Powder Snow cushioning), **Nether & End Portal Teleportation** (banish bound victims across dimensions!), water/cauldron drowning, fire/campfires/magma, lava & lava cauldrons, void suspension, cactus/sweet berry bushes/pointed dripstone, powder snow gradual freezing, falling anvils, lightning bolts, and splash & lingering potions.
- **Counterplay, Bound Voodoo Wards & Ward Table**:
  - **Bound Voodoo Wards (Players & Mobs)**: A **Voodoo Ward** (`12` charges by default) must be **bound to a specific Player or Mob** to activate (unbound Wards are inactive). **Sneak + Right-Click** in hand to self-bind instantly, or bind on a **Voodoo Altar** with a **filled Taglock Needle / Player Head** to protect friends, pets, villagers, or any mob (cleanse with Milk/Water on the Altar to reassign).
  - Build one or more **Voodoo Ward Tables** (`voodoocraft:ward_table`) at your base: each table holds and displays up to **6 bound Voodoo Wards in 3D**, protecting **every bound Player or Mob** (you, teammates, and favorite mobs simultaneously!) once inventory Wards run out -- **remotely across dimensions and even while base chunks are unloaded**!
  - Whenever a bound Voodoo Ward **shatters** (from inventory or a Ward Table), a protected player sees a full-screen **Totem-of-Undying style Voodoo Ward pop-up animation** with Totem sound & particles, and the attacker's doll immediately unbinds (**Void throws shatter at most 1 Ward**, returning Tier III unbound while Tier I & II are lost in the Void).
  - Atmospheric particle, sound, and actionbar alerts let victims sense active curses.
- **Zero-Boilerplate Server Configuration**:
  - Clean auto-generated `config/voodoocraft.json` controlling every per-tier stat (`unbindOnTargetDeath`, `unbindOnVoidReturnKill`), Ward shatter unbinding (`unbindOnWardShatter`), starter Grimoire delivery (`giveGrimoireOnFirstJoin`), Eternal Infusion (`enableNetherStarInfusion`), Voodoo Ward Table settings (`enableWardTable`, `wardTableCrossDimensional`, `wardTableWorksUnloaded`), Portal Teleportation (`enablePortalTeleport`), Fall Damage Sympathy (`enableFallDamageSympathy`, `minFallDamageBlocks`), all **Occult Circle Rituals** (`enableOccultRituals`, `enableSoulLink`, `maxSoulLinkHealthCap`, `enablePossessionRitual`, `enableSoulSwapRitual`, `enableSummonRitual`, `enableHexTransferRitual`), PvP toggles, boss scaling, ward charges, and hazard tick intervals.
- **9 Progression Advancements**:
  - Full English advancement tree from crafting the Voodoo Altar (`VoodooCraft`) to triggering an Abyssal Void Return (`Back from the Brink`).

---

## Quick Start

1. **Open your starter Voodoo Grimoire** (granted on first join, or shapeless craft `Book + Bone + Redstone Dust`) to browse interactive 3D altar blueprints, and **craft a Voodoo Altar** using Candles, Crying Obsidian, Bone Blocks, Soul Sand, and Polished Blackstone.
2. **Craft a Raw Straw Effigy** and right-click it onto the Voodoo Altar.
3. **Awaken the Doll**: Right-click the altar with an empty hand (requires `2` XP levels and more than `1` heart of health for Tier I; lit Candles nearby speed up the ritual).
4. **Collect a Taglock**: Craft a **Taglock Needle** and right-click a mob, sneak behind a player, or right-click a slept-in bed.
5. **Bind the Doll**: Right-click the awakened doll on the altar with your filled Taglock Needle (the needle is emptied and returned) or a Player Head.
6. **Channel Curses**: Retrieve your bound doll! Hold right-click to launch your target, pair it with a **Voodoo Pin** / **Flint & Steel** / **Water Bucket** / **Snowball** in your other hand, or drop it (`Q` to throw, `Sneak + Q` to place gently) into world hazards.

See the [Getting Started Guide](docs/wiki/Getting-Started.md) for all crafting grids and step-by-step instructions.

---

## Installation

1. Download the JAR matching your **Minecraft version** and **mod loader** (Fabric or NeoForge) from [Modrinth](https://modrinth.com/mod/voodoocraft), [CurseForge](https://www.curseforge.com/minecraft/mc-mods/voodoocraft-rituals-wards), or [GitHub Releases](https://github.com/Textic/VoodooCraft/releases).
2. If using **Fabric**, ensure **Fabric Loader `>=0.20.1`** and **Fabric API** are installed.
3. If using **NeoForge**, ensure the matching **NeoForge** version is installed.
4. Drop `voodoocraft-<version>+<mc>-<loader>.jar` into your `.minecraft/mods/` (or server `mods/`) folder.
5. Launch Minecraft. `config/voodoocraft.json` is automatically generated on first startup.

---

## Documentation & Wiki

Full documentation is maintained both in the repository under [`docs/wiki/`](docs/wiki/Home.md) and on the [GitHub Wiki](https://github.com/Textic/VoodooCraft/wiki):

- [Wiki Home](docs/wiki/Home.md) -- Overview, version matrix, and quick links
- [Getting Started](docs/wiki/Getting-Started.md) -- Altar crafting, candle speedup, first ritual, and all 9 advancements
- [Voodoo Dolls & Tiers](docs/wiki/Voodoo-Dolls-and-Tiers.md) -- Complete Straw, Soul, and Abyssal recipes, stats, and Tier III perks
- [Curses & Mechanics](docs/wiki/Curses-and-Mechanics.md) -- Every in-hand combo and dropped world-entity sympathy hazard
- [Occult Circle Rituals](docs/wiki/Occult-Circle-Rituals.md) -- 3-tier multiblock circles (`5x5`/`7x7`/`9x9`), Soul Link, Puppet Possession, Soul Swap, Summoning, and Hex Transfer
- [Binding, Unbinding & Counterplay](docs/wiki/Binding-Unbinding-and-Counterplay.md) -- Taglock Needle, stealth cone, bed DNA, cleansing, bosses, Voodoo Ward, and Voodoo Ward Table
- [Configuration](docs/wiki/Configuration.md) -- Every `config/voodoocraft.json` key, defaults, and SMP/PvE presets
- [Building & Contributing](docs/wiki/Building-and-Contributing.md) -- Stonecutter build setup, Gradle commands, and Git workflow

---

## Branching & Release Workflow

VoodooCraft uses a strict two-branch delivery pipeline:

1. **Always develop on `dev`** -- never push changes directly to `main`.
2. **Open a Pull Request (`dev` -> `main`)** -- GitHub Actions (`CI -- Build & Verify All 12 Targets`) automatically compiles all 12 Fabric/NeoForge JARs, runs all **72 JUnit tests**, and validates bytecode versions, exclusive loader metadata, mixins, recipes, advancements, and textures via `tools/verify_jars.py`.
3. **Merge to `main`** -- merging an approved PR into `main` automatically triggers the Release workflow to build all 12 verified JARs, compute `SHA256SUMS.txt`, and publish a tagged **GitHub Release** (and syncs `docs/wiki/` to the GitHub Wiki).

---

## License

VoodooCraft is released under the **MIT License**.
