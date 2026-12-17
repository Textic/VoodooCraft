# Welcome to the VoodooCraft Wiki

**VoodooCraft** (`voodoocraft`) brings classic sympathetic magic to modern Minecraft across both **Fabric** and **NeoForge**. Consecrate three tiers of voodoo dolls on an in-world **Voodoo Altar**, collect essence with a **Taglock Needle**, channel curses from afar through tools or world hazards, and guard yourself with passive **Voodoo Wards**.

---

## Zero-Dependency Design

VoodooCraft is built directly on vanilla Minecraft registries, data components, `SavedData`, and 9 lightweight mixins (8 common + 1 client). It requires **no third-party library mods**:

- **Fabric**: Fabric Loader `>=0.20.1` + **Fabric API**
- **NeoForge**: Matching **NeoForge** version

All mod configuration lives in a single human-readable JSON file (`config/voodoocraft.json`) that automatically fills in missing keys after updates and recovers safely from invalid values.

---

## Supported Versions Matrix

| Minecraft Version | Fabric Target Range | Fabric API Target | NeoForge Target Range | NeoForge Target | Java Runtime |
| --- | --- | --- | --- | --- | --- |
| **1.21.1** | `1.21.1` | `0.116.19+1.21.1` | `[1.21.1]` | `21.1.268` (`[21.1,)`) | Java 21 |
| **1.21.11** | `1.21.11` | `0.141.7+1.21.11` | `[1.21.11]` | `21.11.48` (`[21.11,)`) | Java 21 |
| **26.1.2** | `>=26.1 <26.2` | `0.155.5+26.1.2` | `[26.1,26.2)` | `26.1.2.130` (`[26.1,)`) | Java 25 |
| **26.2** | `>=26.2 <26.3` | `0.161.2+26.2` | `[26.2,26.3)` | `26.2.0.95` (`[26.2,)`) | Java 25 |
| **26.3** | `>=26.3 <26.4` | `0.169.4+26.3` | `[26.3,26.4)` | `26.3.0.119` (`[26.3,)`) | Java 25 |
| **26.4** | `>=26.4 <26.5` | `0.169.4+26.4` | `[26.4,26.5)` | `26.4.0.34-beta` (`[26.4.0.0-alpha,)`) | Java 25 |

---

## Wiki Pages

| Page | What You Will Find |
| --- | --- |
| [[Getting Started|Getting-Started]] | Voodoo Altar recipe, candle ritual speedup, Imbuement walkthrough, and all 9 Advancements. |
| [[Voodoo Dolls & Tiers|Voodoo-Dolls-and-Tiers]] | Exact recipes and full stats comparison for **Straw (Tier I)**, **Soul (Tier II)**, and **Abyssal (Tier III)** dolls. |
| [[Curses & Mechanics|Curses-and-Mechanics]] | Every in-hand combo (launch, pin, fire, water, freeze) and every dropped world-entity sympathy hazard. |
| [[Occult Circle Rituals|Occult-Circle-Rituals]] | Built-in **Interactive 3D Voodoo Grimoire**, live in-world **3D Circle Holograms**, 3-tier multiblock circles (`5x5`/`7x7`/`9x9`), **Soul Link**, **Puppet Possession**, **Soul Swap**, **Summoning**, and **Hex Transfer**. |
| [[Binding, Unbinding & Counterplay|Binding-Unbinding-and-Counterplay]] | Taglock Needle extraction, self-taglock, stealth 120-degree rear cone, persistent bed DNA, Player Heads, cleansing, bosses, Voodoo Wards, and the **Voodoo Ward Table**. |
| [[Configuration|Configuration]] | Complete schema reference for `config/voodoocraft.json`, defaults, and Balanced SMP vs Chaotic/PvE presets. |
| [[Building & Contributing|Building-and-Contributing]] | Stonecutter `0.10.1` + Gradle `9.9.4` multi-version architecture, local commands, and `dev` -> `main` release workflow. |

---

## Mod Items & Blocks Overview

All items appear under the **VoodooCraft** creative tab (`itemGroup.voodoocraft.main`):

- **Blocks**: `voodoocraft:voodoo_altar` (Voodoo Altar), `voodoocraft:ward_table` (Voodoo Ward Table)
- **Raw Effigies**: `raw_straw_effigy`, `raw_soul_effigy`, `raw_abyssal_effigy`
- **Awakened Voodoo Dolls**: `straw_voodoo_doll`, `soul_voodoo_doll`, `abyssal_voodoo_doll`
- **Guide, Ritual Tools & Defense**: `voodoo_grimoire`, `taglock_needle`, `voodoo_pin`, `voodoo_ward`

---

## Downloads & Links

- **Modrinth**: [modrinth.com/mod/voodoocraft](https://modrinth.com/mod/voodoocraft)
- **CurseForge**: [curseforge.com/minecraft/mc-mods/voodoocraft-rituals-wards](https://www.curseforge.com/minecraft/mc-mods/voodoocraft-rituals-wards)
- **GitHub Releases**: [github.com/Textic/VoodooCraft/releases](https://github.com/Textic/VoodooCraft/releases)
- **Issue Tracker**: [github.com/Textic/VoodooCraft/issues](https://github.com/Textic/VoodooCraft/issues)
