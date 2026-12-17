# Curses & Mechanics

A bound **Voodoo Doll** channels sympathetic magic in two ways:
1. **In-Hand Actions**: Direct active casts and dual-hand tool combos while holding the doll.
2. **World-Entity Sympathy**: Dropping or throwing the doll into the world so physical forces, blocks, fluids, and potions affect the bound target.

All damage formulas scale by the doll's `damageMultiplier` (`1.0x` Straw, `1.35x` Soul, `2.0x` Abyssal), multiply by `bossDamageMultiplier` (`0.5x`) against bosses, and enforce a minimum of `0.5` HP (`0.25` hearts) per damaging hit.

---

## In-Hand Actions & Dual-Hand Combos

Dual-hand combos work **symmetrically**: you can hold the bound Voodoo Doll in your **Mainhand** and the ritual tool in your **Offhand**, OR the Voodoo Doll in your **Offhand** and the tool in your **Mainhand** (right-clicking with either the doll or a **Voodoo Pin** triggers the combo).

### Voodoo Pin Recipe (`voodoocraft:voodoo_pin`)

| Col 1 | Col 2 | Col 3 |
| --- | --- | --- |
| *(empty)* | Bone | Amethyst Shard |
| *(empty)* | Iron Ingot | Nether Wart |
| Iron Ingot | *(empty)* | *(empty)* |

- **Durability**: `64` uses.

### Complete In-Hand Action Table

| Action | Hand Combination | Target Effect & Base Damage | Doll Wear | Tool Cost | Cooldown | Ward Cost |
| --- | --- | --- | --- | --- | --- | --- |
| **Telekinetic Launch** | Bound Doll + *(no combo item in other hand)* -- **Hold Right-Click** (`3` to `20` ticks) and **Release** | Hurls target along caster's look vector. `power = (0.28 + 0.20 * charge) * launchPower`; `minLift = min(0.35, 0.18 + 0.055 * launchPower)`; `vy = max(minLift, look.y * power + minLift)`. Full charge at `20` ticks (`1.0 s`): ~`3` blocks at Tier I (`1.0x`), ~`7-8` blocks at Tier II (`1.9x`), heavy skyward launch at Tier III (`3.25x`). | `2` | None | `max(8, tier.cooldownTicks)` | `1` |
| **Voodoo Pin Stab** | Bound Doll + **Voodoo Pin** | Deals `3.0 * mult` **indirect magic** damage (`3.0` / `4.05` / `6.0` HP). | `1` | `1` Pin durability | `max(8, tier.cooldownTicks / 2)` on both Doll & Pin | `1` |
| **Flint & Steel Burn** | Bound Doll + **Flint & Steel** | Ignites target for `5.0 s` + deals `2.5 * mult` fire damage. | `2` | `1` Flint & Steel durability | `max(8, tier.cooldownTicks)` | `1` |
| **Fire Charge Burn** | Bound Doll + **Fire Charge** | Ignites target for `5.0 s` + deals `2.5 * mult` fire damage. | `2` | Consumes `1` Fire Charge (skipped in Creative) | `max(8, tier.cooldownTicks)` | `1` |
| **Water Bucket Drown** | Bound Doll + **Water Bucket** | Drains `100` air supply (down to `-20`); once air `<= 0`, deals `3.0 * mult` drown damage. | `2` | **None** (bucket remains full!) | `max(8, tier.cooldownTicks)` | `1` |
| **Snowball Freeze** | Bound Doll + **Snowball** | Builds frost (`+70` freeze ticks, capped at `ticksRequiredToFreeze + 80`): applies **Slowness I** (`60` ticks) with **zero instant damage** while warming up; once fully frozen (`ticksRequiredToFreeze`), upgrades to **Slowness II** and deals `2.5 * mult` freeze damage. | `2` | Consumes `1` Snowball (skipped in Creative) | `max(8, tier.cooldownTicks)` | `1` |
| **Powder Snow Freeze** | Bound Doll + **Powder Snow Bucket** | Same frost ramp (`+70` freeze ticks): **Slowness I** (`60` ticks) with **zero instant damage** until fully frozen (`ticksRequiredToFreeze`), then **Slowness II** + `2.5 * mult` freeze damage. | `2` | **None** (bucket remains full!) | `max(8, tier.cooldownTicks)` | `1` |

> **Note on Durability, Eternal Infusion & Shattering**: In Survival mode, if a non-Eternal doll's damage reaches its `durability` cap, it unravels into ash with a `SOUL_ESCAPE` sound and is destroyed. Creative mode players and **Eternal** dolls (infused with a Nether Star on a Voodoo Altar) take **zero** durability wear and never shatter -- though Eternal Tier I and II dolls are still permanently lost if dropped into the Void.

---

## World-Entity Sympathy Effects (Dropped Bound Dolls)

When a **bound** Voodoo Doll is dropped as an item entity in the world, `ItemEntityMixin` and `VoodooWorldEngine` keep it alive to channel environmental curses:

- **Bound Doll Protection**: Dropped bound dolls are **fire-immune** (`fireImmune() = true`) and intercept incoming item damage so fire, lava, cactus, explosions, lightning, anvils, and the void translate into curses and controlled durability wear instead of deleting the item in 1 tick. Arbitrary non-curse damage sources deal `1` durability wear.
- **Owner Tracking**: `PlayerDropMixin` records the dropping player's UUID on the item entity and stamps `BoundTarget.ownerUuid` if missing, so kills, advancements, and Tier III returns always credit the right player.
- **Hazard Tick Interval**: Periodic block and fluid hazards tick every `worldHazardTickInterval` ticks (default `10` ticks = `0.5 s`).

### Throwing (`Q`) vs Gentle Drop (`Sneak + Q`)

| Drop Method | Behavior |
| --- | --- |
| **Normal Drop (`Q`)** | Treated as a **Throw**. After `2` ticks in the world, if airborne (`!onGround`) with horizontal throw speed `> 0.12` (so dropping straight down at your feet never flings the target!), it fires a sympathetic **Velocity Push** (`impulse = (vx * 0.95, max(0.14, vy * 0.65 + 0.06), vz * 0.95)` scaled by `launchPower`: ~`1-1.5`-block nudge at Tier I, ~`3.5-4` blocks at Tier II, scaling further at Tier III), enforces a per-target anti-juggle cooldown (`max(25, tier.cooldownTicks)` ticks across all dolls), and costs `1` doll durability (`1` Ward charge). |
| **Gentle Drop (`Sneak + Q`)** | Stamped as a **Gentle Drop** (`gentleDrop = true`). Skips the initial throw impulse so you can safely set a doll into a water pool, cauldron, cactus pit, or piston contraption without shoving the target first. |

### Environmental Movement Impulses

Even after a doll settles in the world, any true external **acceleration** away from zero (from **Pistons**, **Slime Blocks**, **Fast Water Currents**, **Wind Charges**, **Explosions**, or entity knockback -- never from ground landings or wall braking!) with horizontal acceleration `currHoriz > lastHoriz + 0.20` (and `currHoriz > 0.24`) or airborne upward acceleration `vy > 0.22` and `vy - lastVy > 0.24` triggers a sympathetic **Velocity Push**:

- **Impulse**: `(vx * 0.95, max(0.14, vy * 0.85), vz * 0.95)` scaled by `tier.launchPower` (clamped to `[-1.65, 1.65]` horizontal and `[-1.4, 1.4]` vertical; target final speed clamped to `[-1.9, 1.9]` horizontal and `min(1.1, max(currentY, vy))` vertical so repeated pushes cannot juggle a victim infinitely into orbit).
- **Anti-Juggle Cooldown**: Per-target velocity cooldown of `max(25, tier.cooldownTicks)` ticks across all dolls (`max(12, tier.cooldownTicks)` for Right-Click Telekinetic Launch), plus a `12`-tick per-entity push cooldown.
- **Doll Wear**: `1` durability | **Ward Cost**: `1` charge (`LAUNCH`).

### Complete World Hazard Reference

| World Hazard | Detection / Trigger | Target Effect & Base Damage | Tick / Cooldown | Doll Wear | Ward Cost |
| --- | --- | --- | --- | --- | --- |
| **Fall-Distance Sympathy** (Height Drops) | Airborne bound doll lands on solid ground after falling more than `minFallDamageBlocks` (`3.5` blocks default). Resets fall tracking when touching cushioning blocks/fluids (`Water`, `Water Cauldron`, `Lava`, `Lava Cauldron`, `Powder Snow`, `Powder Snow Cauldron`, `Cobweb`, `Slime Block`, `Nether Portal`, `End Portal`). Controlled by `enableFallDamageSympathy`. | Deals vanilla-style height-proportional fall damage: `max(1.0, (fallHeight - 3.0) * fallMult) * tierMultiplier` (landing on a **Hay Bale** applies vanilla `0.2x` / **80% reduction**!). Plays `PLAYER_BIG_FALL` (`>= 8` blocks) or `PLAYER_SMALL_FALL` + `CLOUD` & `DAMAGE_INDICATOR` particles, and alerts caster & victim. | Immediate on landing | `1` (`< 10`b), `2` (`10-19.9`b), `3` (`>= 20`b) | `2` (`FALL`) |
| **Nether & End Portal Teleportation** | Dropped bound doll touches a `nether_portal` or `end_portal` block (intercepted pre-tick before vanilla removes the item entity). Controlled by `enablePortalTeleport`. | Teleports the bound Player or Mob to the linked destination dimension (Nether, End obsidian platform, or Overworld), dismounting passengers, playing `PORTAL_TRAVEL` + `PORTAL`/`REVERSE_PORTAL` particles at departure & arrival, and setting vanilla portal cooldown to prevent bounce-back. Respects `canUsePortal` (immune entities/bosses cannot be forced through) and skips same-dimension destinations. | `40`-tick (`2.0 s`) per-doll cooldown + `60`-tick (`3.0 s`) per-target anti-bounce cooldown | `4` | `4` (`PORTAL`) |
| **Water / Water Cauldron** | Doll inside water or `water_cauldron` | Smoothly suppresses oxygen every tick (`-6` air/tick, net `-2`/tick on dry land -- draining all 10 HUD bubbles over ~`7.5 s` with `BUBBLE_POP`, `SPLASH`, and `FALLING_WATER` particles). When air reaches `-20`, resets air to `0` and deals `2.0 * mult` drown damage (if deflected by a Voodoo Ward, restores `150` air for a breath!). | Smooth per-tick drain; damage & wear per drown cycle | `1` per drown hit | `1` (`DROWN`) per drown hit |
| **Fire / Soul Fire / Campfire / Magma Block** | Doll inside fire/campfire/magma, standing on campfire/magma, or hit by fire damage | Ignites target for `3.0 s` + deals `1.5 * mult` fire damage. | Every `worldHazardTickInterval` (`10` ticks) | `2` (tick) / `1` (hurt) on T1-T2; **`0` on Tier III** | `1` (`BURN`) |
| **Lava / Lava Cauldron** | Doll inside lava, `lava_cauldron`, or hit by lava damage | Ignites target for `6.0 s` + deals `4.0 * mult` lava damage. **Tier III Bonus**: If `tier3LavaPiercesFireResistance` is enabled and target is fire-immune, has Fire Resistance, or ignores lava damage, deals extra `3.5 * mult` **indirect magic** damage with Soul Fire flames! Tier III bobs on lava and auto-returns on kill. | Every `worldHazardTickInterval` (`10` ticks) | `4` (tick) / `3` (hurt) on T1-T2; **`0` on Tier III** | `4` (`LAVA`) |
| **The Void** | Doll falls below `minY - 2` or triggers `onBelowWorld` / `FELL_OUT_OF_WORLD` | Doll suspends at `minY - 58` (no gravity). Pulls target downward (`vy = min(vy - 0.35, -0.45)`, halves horizontal velocity) + deals `6.0 * mult` void damage (`fellOutOfWorld`). **Ward Deflect (1-Ward Cap)**: shatters **at most 1 Voodoo Ward** with a full-screen Totem pop-up animation, unbinds the doll (`unbindOnWardShatter = true`), and immediately returns **Tier III** unbound (while **T1-T2** are lost in the Void). **On Kill**: **T1-T2 (even if Eternal)** lost in Void; **Tier III** returns unbound + awards `void_return` (preserving Eternal). **On Timeout** (`voidCurseMaxTicks`, `100` ticks / `5.0 s` without Ward shatter): **Tier III** returns still bound. | Tick `1`, then every `worldHazardTickInterval` (`10` ticks) | Lost in Void (T1-T2) / **`0` wear + Auto-Return (T3)** | **`1` whole Ward (max `1` Ward!)** (`VOID`) |
| **Cactus / Sweet Berry Bush / Pointed Dripstone** | Doll inside or resting on Cactus, Sweet Berry Bush, or Pointed Dripstone, or cactus damage | Deals `1.5 * mult` cactus damage + crit particles. | Every `worldHazardTickInterval` (`10` ticks) | `1` | `1` (`PRICK`) |
| **Powder Snow / Powder Snow Cauldron** | Doll inside `powder_snow` or `powder_snow_cauldron` | Gradually builds up the freezing frost effect with **zero instant damage** when first dropped (applying **Slowness I** while frost ramps for ~`6` seconds up to `getTicksRequiredToFreeze()`, `140` vanilla ticks). Once fully frozen, upgrades to **Slowness II** and deals steady `1.5 * mult` freeze damage (~every `1.0 s`). | Every `worldHazardTickInterval` (`10` ticks); damage every `2nd` tick once frozen | `1` (gentle freeze wear) | `1` (`FREEZE`) |
| **Falling Anvil** | Checked **every single tick** for overhead `FallingBlockEntity` (`#minecraft:anvil` within `0.35 x 0.75 x 0.35` inflated box) OR `FALLING_ANVIL` damage | Deals `6.0 * mult` anvil damage + **Slowness II** (`100` ticks / `5.0 s`) + **Nausea I** (`100` ticks / `5.0 s`) + anvil land sound + victim alert. | `max(10, worldHazardTickInterval)` | `3` | `2` (`ANVIL`) |
| **Explosions** (TNT, Creeper, End Crystal, Bed, Respawn Anchor) | `IS_EXPLOSION` damage on dropped doll | Deals `clamp(sourceDamage, 4.0, 12.0) * mult` explosion damage + randomized upward knockback (`vy += 0.55`) + victim alert. | Immediate per blast | `4` | `2` (`EXPLOSION`) |
| **Lightning Bolt** (Storm or Channeling Trident) | `IS_LIGHTNING` / `LIGHTNING_BOLT` damage on dropped doll | Summons a visual lightning bolt at target, ignites target for `4.0 s`, deals `6.0 * mult` lightning damage + electric sparks + victim alert. | Immediate per strike | `4` | `2` (`LIGHTNING`) |
| **Splash Potions** | Any Splash Potion impacting within **`3.0` blocks** of a dropped bound doll (`SplashPotionMixin`) | Transfers **all** effects (both harmful curses like Poison/Harming/Weakness and beneficial buffs like Regeneration/Speed/Fire Resistance!). Instant effects trigger at full `1.0` strength; duration effects scale by `min(1.5, tier.damageMultiplier)` (`1.0x` / `1.35x` / `1.5x`, minimum `20` ticks). Sends victim alert. | Immediate per splash | `1` | `1` (`POTION`) |
| **Lingering Potions** (`AreaEffectCloud`) | Dropped bound doll sitting inside an active non-waiting lingering cloud radius | Transfers all cloud potion effects using the same duration scaling (`min(1.5, tier.damageMultiplier)`, minimum `20` ticks) + victim alert. | `max(20, worldHazardTickInterval * 2)` (`20` ticks default) | `1` | `1` (`POTION`) |

> **Creative Utility Tip**: Because Splash and Lingering Potions transfer *any* `MobEffectInstance`, you can also use a bound Voodoo Doll as a **long-range support tether** to splash teammates with Regeneration, Strength, Speed, or Night Vision from across the map -- or across dimensions with an Abyssal Doll!
