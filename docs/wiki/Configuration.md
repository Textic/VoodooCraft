# Configuration

VoodooCraft generates a single JSON configuration file on first startup at:

```text
config/voodoocraft.json
```

### Config Behavior & Safety

- **Auto-Creation**: If `config/voodoocraft.json` does not exist, it is created automatically with default values.
- **Upgrade-Safe Merging**: If a newer mod version adds new keys (such as `enableNetherStarInfusion` or `enableWardTable`), missing keys are automatically backfilled into your existing JSON without overwriting your custom settings.
- **Input Sanitization**: Invalid values (`NaN`, `Infinity`, `durability < 1`, `voodooWardCharges < 1`, `worldHazardTickInterval < 1`, `voidCurseMaxTicks < 1`, `minFallDamageBlocks < 1.0`, `soulLinkMaxSouls < 2`, `soulLinkDurationTicks < 200`, `soulLinkBossDurationTicks < 200`, `possessionDurationTicks < 40`, `summonWarningTicks < 20`, or negative multipliers/costs/cooldowns) automatically revert to their safe defaults. Malformed JSON falls back to defaults without crashing the server.
- **Applying Changes**: Restart Minecraft / the dedicated server after editing `config/voodoocraft.json`. Existing doll and ward items automatically sync their `MAX_DAMAGE` component when used.

---

## Per-Tier Settings (`straw`, `soul`, `abyssal`)

Each of the three tier objects (`straw`, `soul`, `abyssal`) shares the exact same **13 fields**:

| Key | Type | Straw Default | Soul Default | Abyssal Default | Description |
| --- | --- | --- | --- | --- | --- |
| `durability` | `int` (`>= 1`) | `64` | `160` | `500` | Maximum durability (total wear before shattering). |
| `maxRange` | `double` | `128.0` | `-1.0` | `-1.0` | Maximum same-dimension curse distance in blocks. Any value `< 0` means **unlimited** range. |
| `crossDimensional` | `boolean` | `false` | `false` | `true` | Allows curses to reach bound targets in other dimensions (Overworld, Nether, End, etc.). |
| `damageMultiplier` | `float` (`>= 0.0`) | `1.0` | `1.35` | `2.0` | Scales all curse damage (also scales potion durations up to `min(1.5, damageMultiplier)`). |
| `launchPower` | `float` (`>= 0.0`) | `1.0` | `1.9` | `3.25` | Scales Telekinetic Launch velocity and dropped-doll Velocity Push impulses (`1.0` = ~`1-1.5`b throw / ~`3`b launch; `1.9` = mid-range; `3.25` = heavy skyward launch). |
| `cooldownTicks` | `int` (`>= 0`) | `40` | `25` | `12` | Base in-hand curse cooldown in ticks (`20` ticks = `1.0 s`). Voodoo Pin uses `max(8, cooldownTicks / 2)`. |
| `canBindBosses` | `boolean` | `false` | `false` | `true` | Allows binding and cursing recognized bosses (Ender Dragon, Wither, Warden, Elder Guardian). |
| `returnsFromLavaAndVoid` | `boolean` | `false` | `false` | `true` | Prevents fire/lava durability wear, keeps the doll bobbing in lava, and teleports the dropped doll back to its owner from lava/void (or on target death). |
| `unbindOnVoidReturnKill` | `boolean` | `false` | `false` | `true` | Automatically clears the doll's binding when it returns to its owner after killing the target in lava or the void. |
| `unbindOnVoidTimeout` | `boolean` | `false` | `false` | `false` | Automatically clears the doll's binding if the target survives until `voidCurseMaxTicks` (without shattering a Ward) and the doll returns. |
| `unbindOnTargetDeath` | `boolean` | `true` | `true` | `true` | Automatically unbinds any held or dropped doll of this tier whenever its bound target dies anywhere on the server (or is already gone when used on a non-player target). Enabled on all 3 tiers by default. |
| `ritualXpLevels` | `int` (`>= 0`) | `2` | `5` | `15` | Player XP levels required and consumed to awaken a Raw Effigy of this tier on a Voodoo Altar. |
| `ritualHealthCost` | `float` (`>= 0.0`) | `2.0` | `4.0` | `6.0` | Blood sacrifice magic damage (`2.0` HP = `1` heart) required to awaken a Raw Effigy. Player must have strictly more health than this value. |

---

## Global Settings

| Key | Type | Default | Description |
| --- | --- | --- | --- |
| `bossDamageMultiplier` | `float` (`>= 0.0`) | `0.5` | Additional multiplier applied to curse damage against boss entities (`finalDamage = base * tier.damageMultiplier * bossDamageMultiplier`). |
| `allowPvpPlayers` | `boolean` | `true` | Enables or disables extracting player taglocks (direct or bed), binding Player Heads, and cursing other players. Set `false` for pure PvE servers. |
| `enableBedTaglocks` | `boolean` | `true` | Enables recording bed sleepers in `BedOwnerSavedData` and extracting lingering player essence from beds with a Taglock Needle. |
| `enableStealthBackTaglock` | `boolean` | `true` | Enables silent, zero-damage taglock extraction when sneaking inside a target's 120-degree rear cone. |
| `enableVictimFeedback` | `boolean` | `true` | Enables portal/soul particles, ambient `SOUL_ESCAPE` sound, and the *"A sudden, unnatural chill runs down your spine..."* actionbar alert on cursed victims. |
| `enableVoodooWard` | `boolean` | `true` | Enables passive curse deflection via **bound** Voodoo Wards (for both Players and Mobs). |
| `unbindOnWardShatter` | `boolean` | `true` | Immediately unbinds the attacker's Voodoo Doll (all 3 tiers) whenever a bound Voodoo Ward shatters deflecting a curse (from inventory or a Voodoo Ward Table), including every Void Ward save. |
| `enableNetherStarInfusion` | `boolean` | `true` | Enables the Altar **Eternal Infusion** ritual (fusing any tier Voodoo Doll with a Nether Star for permanent infinite durability). |
| `enableWardTable` | `boolean` | `true` | Enables remote curse deflection from **Voodoo Ward Tables** (`voodoocraft:ward_table`) holding bound Wards for a targeted Player or Mob once inventory Wards are depleted. |
| `wardTableCrossDimensional` | `boolean` | `true` | Allows bound Wards stored on **Voodoo Ward Tables** (and in other players' inventories) to protect a bound Player or Mob across different dimensions. |
| `wardTableWorksUnloaded` | `boolean` | `true` | Allows **Voodoo Ward Tables** to absorb curses for bound Players and Mobs even while the table's chunk is unloaded (tracked per-target in `WardTableSavedData` and applied to the real stored Ward items on chunk load). |
| `voodooWardCharges` | `int` (`>= 1`) | `12` | Maximum charge capacity of each Voodoo Ward (`1` charge for light curses, `2` for Fall/Anvil/Explosion/Lightning/Hex Transfer, `3` for Soul Swap, `4` for Lava/Portal/Summon, `12` for Soul Link/Possession, or `1` whole Ward max for Void). |
| `tier3LavaPiercesFireResistance` | `boolean` | `true` | Allows Tier III Abyssal dolls in Lava/Lava Cauldrons to deal `3.5 * damageMultiplier` indirect magic damage against targets that are fire-immune or have Fire Resistance. |
| `worldHazardTickInterval` | `int` (`>= 1`) | `10` | Tick interval between periodic world-hazard applications (fire, lava, water, void, cactus, powder snow). Lingering clouds tick every `max(20, worldHazardTickInterval * 2)`. |
| `voidCurseMaxTicks` | `int` (`>= 1`) | `100` | Maximum ticks (`5.0 s` default; clamped internally to at least `20`) a `returnsFromLavaAndVoid` doll stays suspended in the void before returning to its owner. |
| `enablePortalTeleport` | `boolean` | `true` | Enables teleporting bound targets across dimensions when a dropped Voodoo Doll touches a Nether Portal or End Portal (`4` Ward charges, `3 s` per-target anti-bounce cooldown). |
| `enableFallDamageSympathy` | `boolean` | `true` | Enables height-based fall damage sympathy when a dropped Voodoo Doll lands from a height exceeding `minFallDamageBlocks` (`2` Ward charges, Hay Bale `80%` reduction, fluid/slime/cobweb cushioning). |
| `minFallDamageBlocks` | `float` (`>= 1.0`) | `3.5` | Minimum fall distance in blocks before a dropped Voodoo Doll inflicts sympathetic fall damage on landing (`(fallHeight - 3.0) * fallMult * tierMultiplier`). |
| `enableOccultRituals` | `boolean` | `true` | Master toggle for all 3-tier **Occult Circle Rituals** on the Voodoo Altar (`Soul Link`, `Possession`, `Soul Swap`, `Summoning`, `Hex Transfer`). |
| `enableSoulLink` | `boolean` | `true` | Enables the **Soul Link** shared-health ritual (and Milk Bucket Soul Link severing). |
| `soulLinkMaxSouls` | `int` (`>= 2`) | `4` | Maximum number of souls that can be queued on an Altar and bound into a single Soul Link group. |
| `soulLinkDurationTicks` | `int` (`>= 200`) | `6000` | Duration in ticks (`6000` = `5 minutes`) for timed non-boss Soul Links ignited with a Soul Lantern. |
| `soulLinkBossDurationTicks` | `int` (`>= 200`) | `3600` | Duration in ticks (`3600` = `3 minutes`) for timed Soul Links containing a Boss entity. |
| `maxSoulLinkHealthCap` | `float` | `-1.0` | Optional cap on shared max HP in a Soul Link group. Any value `<= 0` means **no cap** (default `-1.0` transfers full `200` HP Ender Dragon / `300` HP Wither / `500` HP Warden max HP). |
| `soulLinkRequireSourceLoaded` | `boolean` | `true` | Anti-exploit guard: if the highest-HP source contributor is a non-player mob whose chunk unloads, temporarily suspends the bonus max HP on loaded peers until the mob loads again. |
| `allowNetherStarPermanentSoulLink` | `boolean` | `true` | Allows using a **Nether Star** catalyst to forge a permanent Soul Link (lasting until death or Milk Bucket severing). |
| `enablePossessionRitual` | `boolean` | `true` | Enables the **Puppet Possession Trance** ritual (Eye of Ender catalyst). |
| `possessionDurationTicks` | `int` (`>= 40`) | `400` | Maximum trance duration in ticks (`400` = `20 seconds`) before returning the caster to their body. |
| `possessionCooldownTicks` | `int` (`>= 0`) | `2400` | Per-target immunity cooldown in ticks (`2400` = `2 minutes`) after a Puppet Possession Trance ends. |
| `allowBossPossession` | `boolean` | `true` | Allows possessing recognized Boss entities (Ender Dragon, Wither, Warden, Elder Guardian) using a Tier III Abyssal Possession Doll. Enabled by default. |
| `enableSoulSwapRitual` | `boolean` | `true` | Enables the **Soul Swap / Transposition** ritual (Chorus Fruit catalyst). |
| `allowBossSwap` | `boolean` | `false` | Allows swapping or summoning recognized Boss entities. Disabled by default. |
| `enableSummonRitual` | `boolean` | `true` | Enables the **Ritual of Summoning** (Ender Pearl catalyst). |
| `summonWarningTicks` | `int` (`>= 20`) | `100` | Warning countdown in ticks (`100` = `5 seconds`) given to the victim before Summoning pulls them to the Voodoo Altar. |
| `enableHexTransferRitual` | `boolean` | `true` | Enables the **Hex Transfer / Plague Ritual** (Fermented Spider Eye catalyst). |
| `hexTransferDrainDamage` | `float` (`>= 0.0`) | `6.0` | Base magic damage dealt by Hex Transfer to the target (caster heals for `50%` of damage dealt; scaled by `bossDamageMultiplier` against bosses). |
| `giveGrimoireOnFirstJoin` | `boolean` | `true` | Automatically gives each player one starter **Voodoo Grimoire** (`voodoocraft:voodoo_grimoire`) on their first join (tracked via the `voodoocraft:received_grimoire` player tag; can always be crafted from Book + Bone + Redstone Dust). |

---

## Full Default `config/voodoocraft.json`

```json
{
  "straw": {
    "durability": 64,
    "maxRange": 128.0,
    "crossDimensional": false,
    "damageMultiplier": 1.0,
    "launchPower": 1.0,
    "cooldownTicks": 40,
    "canBindBosses": false,
    "returnsFromLavaAndVoid": false,
    "unbindOnVoidReturnKill": false,
    "unbindOnVoidTimeout": false,
    "unbindOnTargetDeath": true,
    "ritualXpLevels": 2,
    "ritualHealthCost": 2.0
  },
  "soul": {
    "durability": 160,
    "maxRange": -1.0,
    "crossDimensional": false,
    "damageMultiplier": 1.35,
    "launchPower": 1.9,
    "cooldownTicks": 25,
    "canBindBosses": false,
    "returnsFromLavaAndVoid": false,
    "unbindOnVoidReturnKill": false,
    "unbindOnVoidTimeout": false,
    "unbindOnTargetDeath": true,
    "ritualXpLevels": 5,
    "ritualHealthCost": 4.0
  },
  "abyssal": {
    "durability": 500,
    "maxRange": -1.0,
    "crossDimensional": true,
    "damageMultiplier": 2.0,
    "launchPower": 3.25,
    "cooldownTicks": 12,
    "canBindBosses": true,
    "returnsFromLavaAndVoid": true,
    "unbindOnVoidReturnKill": true,
    "unbindOnVoidTimeout": false,
    "unbindOnTargetDeath": true,
    "ritualXpLevels": 15,
    "ritualHealthCost": 6.0
  },
  "bossDamageMultiplier": 0.5,
  "allowPvpPlayers": true,
  "enableBedTaglocks": true,
  "enableStealthBackTaglock": true,
  "enableVictimFeedback": true,
  "enableVoodooWard": true,
  "unbindOnWardShatter": true,
  "enableNetherStarInfusion": true,
  "enableWardTable": true,
  "wardTableCrossDimensional": true,
  "wardTableWorksUnloaded": true,
  "voodooWardCharges": 12,
  "tier3LavaPiercesFireResistance": true,
  "worldHazardTickInterval": 10,
  "voidCurseMaxTicks": 100,
  "enablePortalTeleport": true,
  "enableFallDamageSympathy": true,
  "minFallDamageBlocks": 3.5,
  "enableOccultRituals": true,
  "enableSoulLink": true,
  "soulLinkMaxSouls": 4,
  "soulLinkDurationTicks": 6000,
  "soulLinkBossDurationTicks": 3600,
  "maxSoulLinkHealthCap": -1.0,
  "soulLinkRequireSourceLoaded": true,
  "allowNetherStarPermanentSoulLink": true,
  "enablePossessionRitual": true,
  "possessionDurationTicks": 400,
  "possessionCooldownTicks": 2400,
  "allowBossPossession": true,
  "enableSoulSwapRitual": true,
  "allowBossSwap": false,
  "enableSummonRitual": true,
  "summonWarningTicks": 100,
  "enableHexTransferRitual": true,
  "hexTransferDrainDamage": 6.0,
  "giveGrimoireOnFirstJoin": true
}
```

---

## Recommended Server Presets

### Preset 1: Balanced SMP (Fair Survival PvP)

Best for long-running multiplayer servers where PvP voodoo is exciting but fair: disables offline bed sniping, gives victims generous Voodoo Ward capacity (`18` charges), keeps cross-dimensional curses gated behind Tier III, and slightly lengthens cooldowns and hazard intervals so defenders have time to react.

```json
{
  "straw": {
    "durability": 64,
    "maxRange": 96.0,
    "crossDimensional": false,
    "damageMultiplier": 0.9,
    "launchPower": 0.9,
    "cooldownTicks": 50,
    "canBindBosses": false,
    "returnsFromLavaAndVoid": false,
    "unbindOnVoidReturnKill": false,
    "unbindOnVoidTimeout": false,
    "unbindOnTargetDeath": true,
    "ritualXpLevels": 3,
    "ritualHealthCost": 2.0
  },
  "soul": {
    "durability": 140,
    "maxRange": 512.0,
    "crossDimensional": false,
    "damageMultiplier": 1.15,
    "launchPower": 1.6,
    "cooldownTicks": 35,
    "canBindBosses": false,
    "returnsFromLavaAndVoid": false,
    "unbindOnVoidReturnKill": false,
    "unbindOnVoidTimeout": false,
    "unbindOnTargetDeath": true,
    "ritualXpLevels": 8,
    "ritualHealthCost": 4.0
  },
  "abyssal": {
    "durability": 400,
    "maxRange": -1.0,
    "crossDimensional": true,
    "damageMultiplier": 1.5,
    "launchPower": 2.6,
    "cooldownTicks": 20,
    "canBindBosses": true,
    "returnsFromLavaAndVoid": true,
    "unbindOnVoidReturnKill": true,
    "unbindOnVoidTimeout": false,
    "unbindOnTargetDeath": true,
    "ritualXpLevels": 20,
    "ritualHealthCost": 8.0
  },
  "bossDamageMultiplier": 0.5,
  "allowPvpPlayers": true,
  "enableBedTaglocks": false,
  "enableStealthBackTaglock": true,
  "enableVictimFeedback": true,
  "enableVoodooWard": true,
  "unbindOnWardShatter": true,
  "enableNetherStarInfusion": true,
  "enableWardTable": true,
  "wardTableCrossDimensional": true,
  "wardTableWorksUnloaded": true,
  "voodooWardCharges": 18,
  "tier3LavaPiercesFireResistance": false,
  "worldHazardTickInterval": 15,
  "voidCurseMaxTicks": 80,
  "enablePortalTeleport": true,
  "enableFallDamageSympathy": true,
  "minFallDamageBlocks": 4.0,
  "enableOccultRituals": true,
  "enableSoulLink": true,
  "soulLinkMaxSouls": 4,
  "soulLinkDurationTicks": 4800,
  "soulLinkBossDurationTicks": 2400,
  "maxSoulLinkHealthCap": 100.0,
  "soulLinkRequireSourceLoaded": true,
  "allowNetherStarPermanentSoulLink": false,
  "enablePossessionRitual": true,
  "possessionDurationTicks": 300,
  "possessionCooldownTicks": 3600,
  "allowBossPossession": false,
  "enableSoulSwapRitual": true,
  "allowBossSwap": false,
  "enableSummonRitual": true,
  "summonWarningTicks": 120,
  "enableHexTransferRitual": true,
  "hexTransferDrainDamage": 5.0,
  "giveGrimoireOnFirstJoin": true
}
```

### Preset 2: Chaotic PvE / Co-op Boss-Hunting

Best for cooperative survival worlds or modded PvE packs: disables player-vs-player cursing (`allowPvpPlayers: false`), empowers all dolls with high durability, faster ticks, boss-binding on Tier II & III, and automatic unbinding on mob deaths so you can cycle targets rapidly in mob arenas and boss raids.

```json
{
  "straw": {
    "durability": 128,
    "maxRange": 256.0,
    "crossDimensional": false,
    "damageMultiplier": 1.25,
    "launchPower": 1.25,
    "cooldownTicks": 25,
    "canBindBosses": false,
    "returnsFromLavaAndVoid": false,
    "unbindOnVoidReturnKill": false,
    "unbindOnVoidTimeout": false,
    "unbindOnTargetDeath": true,
    "ritualXpLevels": 1,
    "ritualHealthCost": 2.0
  },
  "soul": {
    "durability": 320,
    "maxRange": -1.0,
    "crossDimensional": true,
    "damageMultiplier": 1.75,
    "launchPower": 2.2,
    "cooldownTicks": 15,
    "canBindBosses": true,
    "returnsFromLavaAndVoid": false,
    "unbindOnVoidReturnKill": false,
    "unbindOnVoidTimeout": false,
    "unbindOnTargetDeath": true,
    "ritualXpLevels": 4,
    "ritualHealthCost": 2.0
  },
  "abyssal": {
    "durability": 1000,
    "maxRange": -1.0,
    "crossDimensional": true,
    "damageMultiplier": 2.5,
    "launchPower": 3.75,
    "cooldownTicks": 8,
    "canBindBosses": true,
    "returnsFromLavaAndVoid": true,
    "unbindOnVoidReturnKill": true,
    "unbindOnVoidTimeout": false,
    "unbindOnTargetDeath": true,
    "ritualXpLevels": 10,
    "ritualHealthCost": 4.0
  },
  "bossDamageMultiplier": 0.75,
  "allowPvpPlayers": false,
  "enableBedTaglocks": false,
  "enableStealthBackTaglock": false,
  "enableVictimFeedback": true,
  "enableVoodooWard": true,
  "unbindOnWardShatter": true,
  "enableNetherStarInfusion": true,
  "enableWardTable": true,
  "wardTableCrossDimensional": true,
  "wardTableWorksUnloaded": true,
  "voodooWardCharges": 12,
  "tier3LavaPiercesFireResistance": true,
  "worldHazardTickInterval": 8,
  "voidCurseMaxTicks": 120,
  "enablePortalTeleport": true,
  "enableFallDamageSympathy": true,
  "minFallDamageBlocks": 3.5,
  "enableOccultRituals": true,
  "enableSoulLink": true,
  "soulLinkMaxSouls": 6,
  "soulLinkDurationTicks": 12000,
  "soulLinkBossDurationTicks": 6000,
  "maxSoulLinkHealthCap": -1.0,
  "soulLinkRequireSourceLoaded": true,
  "allowNetherStarPermanentSoulLink": true,
  "enablePossessionRitual": true,
  "possessionDurationTicks": 600,
  "possessionCooldownTicks": 1200,
  "allowBossPossession": true,
  "enableSoulSwapRitual": true,
  "allowBossSwap": true,
  "enableSummonRitual": true,
  "summonWarningTicks": 60,
  "enableHexTransferRitual": true,
  "hexTransferDrainDamage": 8.0,
  "giveGrimoireOnFirstJoin": true
}
```
