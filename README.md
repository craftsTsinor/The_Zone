# The_Zone

A gritty survival mod for Minecraft Java Edition: an exclusion zone full of anomalies, mutants,
scavengers and soldiers. Everything in it (names, lore, art, sounds and text) is original.

Status: **early development, phases 1 (1a + 1b), 2 and 3 of 15.** See [PLAN.md](PLAN.md) for the roadmap and
[CHANGELOG.md](CHANGELOG.md) for what changed.

## Versions used

| | Version |
|---|---|
| Minecraft Java | 26.4 |
| NeoForge | 26.4.0.34-beta (beta) |
| ModDevGradle | 2.0.151 |
| Java | 25 |

Exact versions are pinned in `gradle.properties` and `build.gradle`.

## Building

```
./gradlew build              # compile, and run the translation / no-literal-text / no-raw-OpenGL checks
./gradlew runGameTestServer  # run all GameTests headless
./gradlew runClient          # start the game with the mod
```

## Languages

English (`en_us`), Russian (`ru_ru`) and Hebrew (`he_il`). Every player-facing string is a
translation key in `src/main/resources/assets/the_zone/lang/`. The build fails if a key is missing or
empty in any language, or if a data JSON field ending in `_key` points to a key that doesn't exist.
Hebrew is right-to-left: every Zone screen mirrors its layout in Hebrew.

## Difficulty

Chosen for each world. The first time the world owner joins a new world, a screen asks them to
pick a level (until then the config default applies). It can be raised or lowered later from the
PDA or from the button in the pause menu, and the change takes effect at once, with two limits:

- not while enemies are hunting you (combat), and
- at most once per in-game day (counted in world time, so sleeping through the night doesn't shorten it).

On a server, "combat" means you or any player within the alert radius is being hunted. If the
first-choice screen is closed with "Decide later", the default level stays and the screen comes
back on the next join.

The PDA shows the current level and the lowest level ever used in this world.

| Level | In short |
|---|---|
| **Tourist** | The Zone barely bites. You can do anything and win. |
| **Drifter** | Careless play gets you killed: use cover, plates, meds and a plan. |
| **Veteran** | Three enemies with your weapon will most likely kill you. |
| **Zone Walker** | One equal enemy will almost surely win a straight fight. |
| **Dead Man** | Even a worse-armed enemy kills you head-on. |

All numbers for each level live in `data/the_zone/difficulty/<level>.json` (24 levers: enemy accuracy
and reaction, damage both ways, AI aggression and tactics, mutant density and speed, loot, stashes,
prices, fuel, hunger, thirst, fatigue, radiation, fall damage, anomaly damage, artifact growth, jam chance, emission warning, Strength
gain and decay). Every system reads its numbers from the active profile. A datapack can override any file.

## Config

One file: `config/the_zone.toml`, with a section per system.

| Section | Option | Default | Meaning |
|---|---|---|---|
| difficulty | `default` | `DRIFTER` | Level for new worlds until someone chooses |
| difficulty | `askOnFirstJoin` | `true` | Ask the world owner to choose on first join |
| difficulty | `changeCooldownTicks` | `24000` | Time between changes (24000 = one in-game day) |
| difficulty | `opsOnlyOnServers` | `true` | On servers, only operators may change difficulty |
| combat | `alertRadius` | `48` | Hostiles this close and hunting you put you in combat |
| combat | `memoryTicks` | `200` | You stay in combat this long after being hit |
| survival | `enabled` | `true` | Zone meters on (off = vanilla food and regeneration) |
| survival | `hungerEmptyDays` / `thirstEmptyDays` | `2.0` / `1.25` | In-game days for a full meter to empty at Drifter |
| survival | `fatigueFullDays` | `2.0` | In-game days awake until full fatigue at Drifter |
| survival | `sprintThirstMult` / `sprintFatigueMult` | `2.5` / `2.0` | How much faster sprinting drains thirst / builds fatigue |
| survival | `fatigueHigh`, `fatigueSlowdown`, `fatigueStaminaRegenMult` | `70`, `0.2`, `0.6` | High-fatigue mark and its effects |
| survival | `fatigueBlur` | `90` | Fatigue from which your vision blurs |
| survival | `dizzinessTicks` | `40` | Severe dehydration renews dizziness this often (0 = never) |
| survival | `sicknessTicks`, `sicknessHunger`, `sicknessStamina` | `200`, `10`, `30` | Sickness from dirty water |
| survival | `staminaSprintDrain`, `staminaJumpCost`, `staminaMeleeCost` | `0.4`, `5`, `4` | Stamina costs (per tick of sprinting, per jump, per hit) |
| survival | `staminaRegenMoving`, `staminaRegenStill`, `staminaRecoverAt` | `0.35`, `0.7`, `30` | Stamina recovery |
| survival | `thirstStage1`, `thirstStage2`, `dehydrationStaminaRegenMult` | `25`, `10`, `0.5` | Dehydration stages |
| survival | `starveDamageInterval`, `dehydrationDamageInterval` | `80`, `60` | Ticks between damage at empty hunger / thirst |
| survival | `bleedChance`, `bleedMinDamage`, `bleedInterval`, `bleedDamage`, `bleedClotTicks` | `0.35`, `2`, `100`, `1`, `1200` | Bleeding |
| survival | `radiationDamageStart`, `radiationSlowInterval`, `radiationFastInterval` | `25`, `200`, `20` | Radiation damage |
| survival | `hungerPerVanillaNutrition` | `5` | Hunger restored per food point of vanilla food |
| movement | `enabled` | `true` | Realistic movement on (off = vanilla movement, no carry weight) |
| movement | `inertiaAccelTicks`, `inertiaDecelTicks` | `6`, `4` | Ticks to reach full speed / to stop (0 = instant) |
| movement | `inertiaLoadFactor` | `1.0` | A full pack makes speeding up take 1 + this times longer |
| movement | `jumpStrengthMult`, `overloadJumpMult` | `0.9`, `0.84` | Lower jump (about 1.05 blocks); overloaded about 0.76 blocks |
| movement | `safeFallDistance`, `loadFallDamageExtra` | `2.5`, `0.5` | Blocks you can fall without damage; extra fall damage from load |
| movement | `disableAutoJump` | `true` | Auto-jump off for everyone on the server |
| movement | `carryBaseKg`, `carryMaxStrengthKg` | `30`, `60` | Max carry weight at Strength 0 and 10 |
| movement | `defaultItemKg`, `defaultBlockKg` | `0.1`, `0.4` | Weight of items and blocks with no entry in the weight data map |
| movement | `loadComfort`, `heavySlowdown` | `0.5`, `0.15` | Load carried with no penalty; speed lost at max carry weight |
| movement | `overloadSlowdown`, `overloadMaxSlowdown`, `overloadLimit` | `0.35`, `0.8`, `1.5` | Overload slowdown, its maximum, and the load where it peaks |
| movement | `heavyThirstMult` | `1.5` | Thirst multiplier above the comfortable load |
| movement | `lean`, `leanDistance`, `leanAngle`, `leanTicks`, `leanSlowdown` | `true`, `0.55`, `12`, `5`, `0.3` | Leaning |
| movement | `footsteps`, `footstepVolume` | `true`, `0.3` | Zone footsteps and their volume |
| movement | `footstepCrouchMult`, `footstepSprintMult`, `footstepLoadNoise` | `0.3`, `1.6`, `0.5` | Footsteps get quiet crouching, loud sprinting, louder with load |
| hud | `enabled` | `true` | Zone HUD (off = vanilla HUD) |
| hud | `compass`, `showNumbers` | `true`, `false` | Compass strip; numbers next to bars |
| hud | `screenEffects`, `blur` | `true`, `true` | Screen effects; blurred vision |
| hud | `lowHealth` | `0.3` | Health fraction where the heartbeat starts |
| anomalies | `enabled`, `generate` | `true`, `true` | Anomalies work at all; new anomaly fields generate in new chunks (Overworld until the Zone dimension in phase 4) |
| anomalies | `detectorRange`, `detectorUpdateTicks` | `20`, `5` | Blocks the detector reaches; how often the server updates it |
| anomalies | `detectorFastestBeep`, `detectorSlowestBeep` | `2`, `30` | Ticks between beeps right next to an anomaly / at the edge of range |
| anomalies | `beltSlots` | `3` | Artifact belt slots that work (1 to 5) |
| anomalies | `artifactRateMult` | `1.0` | Extra multiplier on how fast anomalies grow artifacts (the difficulty profile multiplies it too) |
| client | `pauseMenuDifficultyButton` | `true` | Show the difficulty button in the pause menu |
| client | `headBob` | `1.0` | Strength of the Zone head bob (0 = off; also off when vanilla View Bobbing is off) |
| client | `anomalyHaze` | `true` | Shimmering haze on screen when you stand close to an anomaly |

## Survival

Vanilla hunger and its free health regeneration are gone. Health only comes back from meds.
Every meter runs from 0 to 100.

| Meter | What drains or raises it | What happens when it's bad | What fixes it |
|---|---|---|---|
| **Health** | Damage | Below 30% your heart pounds and the screen pulses red | Field Medkit (slowly, takes 4 s to use) |
| **Stamina** | Sprinting, jumping, melee hits | At 0 you can't sprint until it is back to 30 | Rest: walking refills it, standing still refills it faster |
| **Fatigue** | Builds while awake (full in about 2 in-game days), faster when sprinting | From 70: slower walking, slower stamina refill, dark vignette; from 90 blurred vision | Sleep in a bed through the night, energy drinks |
| **Food** (hunger) | Empties in about 2 in-game days | At 0 you take damage over time | Canned Stew, Army Crackers, any vanilla food |
| **Water** (thirst) | Empties faster than hunger (about 1.25 days), much faster when sprinting | Below 25 slower stamina refill; below 10 blurred vision and dizziness; at 0 damage until death | Bottled Water, Canned Lemonade, energy drinks, milk |
| **Bleeding** (level 0 to 3) | Hits from creatures and projectiles can start or worsen it | Loses health over time; higher levels bleed faster. Light bleeding (level 1) stops on its own after a minute | Bandage or Field Medkit |
| **Radiation** | Raw water (a water bottle), and later the Zone's areas and their anomalies | From 25 it hurts, faster as it rises; static on the screen | Rad-Purge Tablets; Grey Birch Spirit lowers it a little but blurs your vision |

Hunger, thirst, fatigue and radiation rates come from the difficulty level (Tourist drains at half
speed, Dead Man at up to 1.7x). Raw water from a vanilla water bottle quenches thirst but adds
radiation and can make you sick. Clean water sources, purification tablets and boiling arrive in phase 4.
Sleep resets fatigue only after a full night (leaving the bed early doesn't count). Dying resets all
meters. Armor, Protection and Resistance don't reduce bleeding, radiation or dehydration damage.

Until traders and loot arrive (phases 8 and 9), four items can be crafted (shapeless):

| Result | Ingredients |
|---|---|
| 3 Bottled Water | 3 glass bottles, a water bucket, charcoal (the filter) |
| Bandage | paper, 2 string |
| Field Medkit | 2 bandages, honey bottle, leather |
| Rad-Purge Tablets | 3 dried kelp, sugar |

Items: Bottled Water, Canned Lemonade, Voltline Energy Drink, Grey Birch Spirit, Canned Stew,
Army Crackers, Bandage, Field Medkit, Rad-Purge Tablets. They are in the creative tab The_Zone. What
each one does lives in `data/the_zone/zone_consumable/*.json`, so a datapack can change it (vanilla
milk, honey and water bottles are defined there too).

Operators can test with `/zone survival <stamina|fatigue|hunger|thirst|radiation|bleeding> [value]`
and `/zone survival reset`.

## Movement and carry weight

Moving feels heavier, and what you carry matters. All of this applies in survival and adventure
mode; creative and spectator players move the vanilla way.

- **Inertia:** you speed up over a few ticks and slide to a stop when you let go of the keys. A full
  pack makes speeding up slower still. No inertia while swimming, climbing, riding or flying.
- **Lower jump:** about 1.05 blocks instead of 1.25, so you can still climb one block. **No auto-jump.**
- **Heavier falls:** you take damage from 2.5 blocks (vanilla 3), and fall damage is multiplied by
  the difficulty (Tourist 1x, Drifter 1.35x, Veteran 1.6x, Zone Walker 1.8x, Dead Man 2x) and by a
  heavy load.
- **Head bob:** a heavier dip on each step and a small sway, stronger with a heavy pack. It works on
  top of vanilla View Bobbing and is off when that is off (`headBob` in the `[client]` config).
- **Footsteps:** players make original Zone footstep sounds for dirt, grass, gravel, stone, wood,
  metal, sand, snow and mud. Crouching is quiet, sprinting and heavy loads are loud. Which block
  sounds like what lives in `data/the_zone/data_maps/block/footstep_surface.json`; blocks that aren't
  listed keep their vanilla step sound.
- **Leaning:** hold **Z** (left) or **C** (right) to lean around a corner: the camera tilts and moves
  sideways (walls stop it), you move slower and can't sprint. Other players see you lean.
  Can't lean while swimming, climbing, riding, crawling or gliding.

**Carry weight.** Every item has a weight in kilograms (shown in its tooltip). Shulker boxes and
bundles weigh what they hold. Your max carry weight is 30 kg; Strength (phase 8) raises it up to
60 kg. The inventory screen shows your load above the inventory.

| Load | Effect |
|---|---|
| Up to half your max | None |
| Half to max | Up to 15% slower, louder steps, thirst drops 1.5x faster, harder falls; amber weight icon on the HUD |
| Above max (**overloaded**) | 35% slower, rising to 80% at 1.5x max; no sprinting; jump about 0.76 blocks (slabs yes, full blocks no); red blinking icon |

Weights live in the data map `data/the_zone/data_maps/item/weight.json` (items or item tags, a number in
kg or `{"kg": 1.2}`); a datapack can add or change any of them. Items with no entry weigh 0.1 kg,
block items 0.4 kg (`defaultItemKg` / `defaultBlockKg` in the config).

## Anomalies and artifacts

Anomalies are nearly invisible patches of broken physics. You spot them by their particles, a
shimmering haze when you get close, and their hum. Each one charges up for a moment when something
steps in, then discharges.

| Anomaly | Tell | What it does |
|---|---|---|
| **Undertow** (gravity) | Swirling grey dust, bits of ground | Pulls you in from a few blocks away, then crushes and throws everything near it |
| **Kiln** (fire) | Ash and small flames, heat | Dries you out (thirst) when you stand near; burns and sets you on fire |
| **Static Nest** (electric) | Sparks and blue dust, crackle | Big shock that goes through shields, leaves you slowed |
| **Caustic Pool** (acid) | Green bubbles | Burns and poisons you and wears down your armor |

Damage is multiplied by the difficulty (Tourist 0.6x up to Dead Man 1.8x). Players in creative or
spectator mode don't set anomalies off. Mobs do, and so do bolts.

- **Anomaly detector:** hold it in either hand. It beeps faster the closer the nearest anomaly
  is (range 20 blocks) and stays quiet when nothing is near. Crafted from iron, redstone and copper.
- **Bolts:** throw one (use) to set an anomaly off from a safe distance, then walk through while it
  recharges. The bolt falls to the ground and can be picked up again. 8 bolts from one iron ingot.
- **Artifacts:** anomalies slowly grow artifacts inside their field (about one every half hour of play
  at Drifter, faster on easy levels, slower on hard ones; at most one waiting per anomaly). Some anomalies
  already hold one when you find them. Every artifact has a buff and a drawback:

| Artifact | Grows in | Buff | Drawback |
|---|---|---|---|
| Lodestone Knot | Undertow | +8 kg carry weight | 5% slower |
| Feather Husk | Undertow | Half fall damage, safe fall +1.5 blocks | -4 max health |
| Ember Heart | Kiln | Half damage from Kiln, burning ends sooner | Thirst drains faster |
| Cinder Glass | Kiln | Stamina refills faster | Radiation slowly rises |
| Spark Coil | Static Nest | 8% faster | Static Nests hurt more; fatigue builds faster |
| Quiet Cell | Static Nest | Fatigue drops while worn | -2 max health |
| Mire Pearl | Caustic Pool | Removes radiation | Hunger drains faster |
| Bile Stone | Caustic Pool | Slow healing | Radiation slowly rises |

**Artifact belt.** Press **B** to open it (or use an artifact to put it straight on). Three slots work
by default (`beltSlots`, up to five); only artifacts fit. Artifacts work while they are on the belt,
not in your pack. The belt drops when you die, unless `keepInventory` is on.

All anomaly numbers are data: `data/the_zone/data_maps/block/anomaly.json` (radii, damage, timing, throw
speed and effect levels, which artifacts grow) and `data/the_zone/data_maps/item/artifact.json` (effects). A datapack can change them
or add new artifacts. Where fields generate is `data/the_zone/neoforge/biome_modifier/anomaly_field.json`.

## HUD

The Zone HUD replaces vanilla hearts, hunger, armor and the hotbar:

- **Bottom left:** health (green when poisoned, dark when withering, pale blue when frozen; extra hearts
  show as a gold strip), stamina, radiation (when above 0) and armor (when you wear any) bars.
- **Above the bars:** status icons for bleeding (dots show the level), radiation, hunger, thirst,
  fatigue and carry weight (a kettlebell: amber when heavy, red when overloaded). They turn yellow, then orange, then blinking red as things get worse.
- **Bottom centre:** a compact hotbar (with the attack-charge indicator beside it if you chose "Hotbar" for it). **Bottom right:** the item in your hand (the weapon panel arrives in phase 5).
- **Top:** a compass strip. Boss bars move down below it.
- **Screen effects:** red flash when hit, heartbeat and red pulse at low health, radiation static,
  dark vignette when tired, dry tint and blur when dehydrated, blur after spirits.

In Hebrew the bars and the held item swap sides. The compass is never mirrored. Everything is
drawn through Minecraft's own GUI layer system, so it works on Vulkan and OpenGL; the blur is
the game's menu blur, so its strength follows the "Menu Background Blur" video setting.

## Controls

| Action | Key |
|---|---|
| Open the PDA | Use (right-click) while holding the PDA |
| Eat, drink, use meds | Hold use (right-click) with the item |
| Lean left / right | Hold **Z** / **C** (Options > Controls > The_Zone) |
| Open the artifact belt | **B** |
| Throw a bolt | Use (right-click) while holding bolts |

The spec asked for Q and E, but those are vanilla's drop and inventory keys, so leaning defaults to
Z and C. Rebind them in Controls if you prefer. More controls arrive with later phases (plates,
reload, bipod and so on).

## Training (Strength)

Arrives in phase 8: outdoor workout parks, a rhythm mini-game and Strength levels 0 to 10.
