# Building & Contributing

VoodooCraft is built as a single unified codebase targeting **12 Minecraft version / loader combinations** using **Stonecutter `0.10.1`**, **Gradle `9.9.4`**, and **Java 21 / Java 25**.

---

## Multi-Version Architecture

### Toolchain & Plugins

| Component | Version | Purpose |
| --- | --- | --- |
| **Stonecutter** (`dev.kikugie.stonecutter`) | `0.10.1` | Single-source preprocessor (`//? if fabric`, `//? if >=26.1`, etc.) across all 12 subprojects. Active VCS target: `26.4-fabric`. |
| **Gradle Wrapper** | `9.9.4` | Multi-project build runner (`org.gradle.jvmargs=-Xmx4G`, Adoptium Java 25 daemon JVM). |
| **Fabric Loom (Remap)** | `1.20.2` | Builds obfuscated `1.21.1-fabric` and `1.21.11-fabric` JARs against Mojang mappings (`build.fabric-remap.gradle.kts`). |
| **Fabric Loom (Unobfuscated)** | `1.20.2` | Builds unobfuscated `26.1.2` through `26.4` Fabric JARs (`build.fabric.gradle.kts`). |
| **NeoForge ModDevGradle** | `2.0.150` | Builds all 6 NeoForge targets (`1.21.1` through `26.4`, `build.neoforge.gradle.kts`). |
| **JUnit Jupiter** | `5.11.4` | Runs `VoodooConfigTest` (`6` test methods x `12` targets = **`72` automated tests**). |
| **Java Toolchains** | Java **21** & **25** | Java 21 (bytecode major `65`) for `1.21.1` & `1.21.11`; Java 25 (bytecode major `69`) for `26.1.2` through `26.4`. |

### Project Layout

```text
VoodooCraft/
  build.fabric-remap.gradle.kts  # Fabric 1.21.x build script
  build.fabric.gradle.kts        # Fabric 26.x build script
  build.neoforge.gradle.kts      # NeoForge 1.21.x & 26.x build script
  settings.gradle.kts            # Declares all 12 Stonecutter targets
  stonecutter.gradle.kts         # Active project & chiseledBuild root task
  gradle.properties              # Mod metadata (mod.id, mod.version, shared deps)
  versions/<mc>-<loader>/        # Per-target gradle.properties (MC range, Java, API versions)
  src/main/java/com/voodoocraft/ # Shared Java source with Stonecutter comments
  src/main/resources/            # Shared textures, models, lang, recipes, advancements, mixins
  src/legacy_1211_resources/     # 1.21.1 schema overlay for recipes, advancements, and models
  src/test/java/com/voodoocraft/ # JUnit 5 unit tests (VoodooConfigTest)
  tools/
    generate_textures.py         # Deterministic 32x32 #S1 item + 16x16 block texture generator
    verify_jars.py               # Automated 12-JAR bytecode, metadata & asset verifier
    voodoocraft_final_32x32_sheet.png
  docs/wiki/                     # Source-of-truth Markdown for the GitHub Wiki
```

### Targeted Mixins (`voodoocraft.mixins.json`)

VoodooCraft uses **9 mixins** (`8` common + `1` client):
- `BedSleepMixin` -- records bed sleepers in `BedOwnerSavedData`
- `ItemEntityMixin` -- grants bound doll fire immunity, intercepts damage/void-deletion, tracks fall height & portal cooldowns, and drives world ticks
- `LivingEntityDeathMixin` -- triggers `unbindOnTargetDeath`, dropped doll return, Soul Link death propagation, and Possession exit on living entity death
- `PlayerDropMixin` -- records owner UUID & gentle-drop (`Sneak + Q`) state on drop, applies shared cooldown, and hooks `ServerPlayer#die`
- `PlayerInteractMixin` -- routes Taglock Needle right-clicks on any `EnderDragonPart` hitbox to the parent `EnderDragon`
- `PlayerJoinMixin` -- grants each player one starter `Voodoo Grimoire` on first join (tracked via `voodoocraft:received_grimoire` tag when `giveGrimoireOnFirstJoin = true`)
- `ServerTickMixin` -- drives `SoulLinkManager`, `PossessionManager`, and `OccultRitualEngine` on `MinecraftServer#tickServer`
- `SplashPotionMixin` -- transfers splash potion effects to bound dolls within `3.0` blocks
- `client.MinecraftClientTickMixin` *(client-only)* -- streams Puppet Possession camera attachment and WASD/jump/sneak/look inputs on `Minecraft#tick`

---

## Local Development Commands

### Prerequisites

- **JDK 21** and **JDK 25** (Eclipse Temurin / Adoptium recommended; Foojay toolchain auto-download is also configured in `settings.gradle.kts`).
- **Python 3** (for running `tools/verify_jars.py` or `tools/generate_textures.py`).

### Build & Test All 12 Targets

```bash
./gradlew chiseledBuild
```

On Windows PowerShell:

```powershell
.\gradlew.bat chiseledBuild
```

This compiles all 12 Fabric and NeoForge subprojects, runs all **72 JUnit tests**, and collects every output JAR into `build/libs/all/`:

```text
build/libs/all/voodoocraft-2.0.0+1.21.1-fabric.jar
build/libs/all/voodoocraft-2.0.0+1.21.1-neoforge.jar
...
build/libs/all/voodoocraft-2.0.0+26.4-fabric.jar
build/libs/all/voodoocraft-2.0.0+26.4-neoforge.jar
```

### Verify All 12 JARs Locally

```bash
python3 tools/verify_jars.py
```

`tools/verify_jars.py` checks every built JAR in `build/libs/all/` for:
- Exact version filename match against `gradle.properties`
- Zero duplicate zip entries
- Exact Java bytecode major version (`65` for `1.21.x`, `69` for `26.x`)
- Exclusive loader metadata (`fabric.mod.json` only on Fabric, `META-INF/neoforge.mods.toml` only on NeoForge) with zero unexpanded `${...}` placeholders
- All 9 Mixin classes (`8` common + `1` client) + `voodoocraft.mixins.json`, `assets/voodoocraft/icon.png` (`512x512` RGBA), `LICENSE`, 14 `32x32` RGBA item PNGs (including `voodoo_grimoire.png`), 7 `16x16` RGBA block PNGs (4 Voodoo Altar + 3 Voodoo Ward Table), 9 recipes (including shapeless `voodoo_grimoire.json`), 9 advancements, and `en_us.json`

### Launch an In-IDE Minecraft Client or Server

Run any of the 12 targets directly:

```bash
# Latest Fabric (26.4)
./gradlew :26.4-fabric:runClient

# Latest NeoForge (26.4)
./gradlew :26.4-neoforge:runClient

# Legacy 1.21.1 Fabric
./gradlew :1.21.1-fabric:runClient

# Run unit tests for a single target
./gradlew :26.4-fabric:test
```

### Switching the Active Stonecutter Version

When editing version-guarded Java code in your IDE, switch the active Stonecutter target as needed, and always switch back to the VCS target (`26.4-fabric`) before committing:

```bash
./gradlew "Set active project to 1.21.1-fabric"
# ...edit & test...
./gradlew "Reset active project"
```

---

## Git & Release Workflow

VoodooCraft enforces a clean two-branch workflow (`dev` -> `main`):

1. **Always work on the `dev` branch** (or a feature branch merged into `dev`). **Never push directly to `main`.**
2. **Use Conventional Commits** (for example: `feat:`, `fix:`, `build:`, `docs:`, `ci:`, `refactor:`, `test:`).
3. **Run local verification** before pushing:
   ```bash
   ./gradlew chiseledBuild
   python3 tools/verify_jars.py
   ```
4. **Open a Pull Request from `dev` into `main`**:
   - GitHub Actions runs **CI -- Build & Verify All 12 Targets** (`.github/workflows/ci.yml`) on `ubuntu-latest` with Temurin 21 and Temurin 25.
   - CI builds all 12 targets, executes all **72 JUnit tests**, runs `python3 tools/verify_jars.py`, and uploads the 12 JARs as a workflow artifact (`voodoocraft-all-12-jars`).
5. **Merge into `main` to Release**:
   - Merging an approved, green PR into `main` automatically triggers **Release -- Auto-Build & Publish on Merge to main** (`.github/workflows/release.yml`).
   - The release workflow reads `mod.version` from `gradle.properties`, computes the tag (`v<mod.version>`, or `v<mod.version>-build.<run_number>` if that tag already exists), builds and verifies all 12 JARs, generates `SHA256SUMS.txt`, and publishes a complete **GitHub Release** with all 12 JARs and a changelog.
   - Changes under `docs/wiki/**` pushed to `main` also trigger **Sync GitHub Wiki** (`.github/workflows/wiki-sync.yml`) to keep the GitHub Wiki tab automatically synchronized.

> **Bumping Versions**: Before opening a release PR for a new version, update `mod.version` in `gradle.properties` on `dev` so the automatic `main` release publishes under the new `v<mod.version>` tag.
