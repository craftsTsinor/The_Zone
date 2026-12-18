# Rift

A gritty survival mod for Minecraft Java Edition: an exclusion zone full of anomalies, mutants,
scavengers and soldiers. Everything in it (names, lore, art, sounds and text) is original.

Status: **early development, phase 1 (1a + 1b) of 15.** See [PLAN.md](PLAN.md) for the roadmap and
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
translation key in `src/main/resources/assets/rift/lang/`. The build fails if a key is missing or
empty in any language, or if a data JSON field ending in `_key` points to a key that doesn't exist.
Hebrew is right-to-left: every Rift screen mirrors its layout in Hebrew.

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
| **Tourist** | The Rift barely bites. You can do anything and win. |
| **Drifter** | Careless play gets you killed: use cover, plates, meds and a plan. |
| **Veteran** | Three enemies with your weapon will most likely kill you. |
| **Rift Walker** | One equal enemy will almost surely win a straight fight. |
| **Dead Man** | Even a worse-armed enemy kills you head-on. |

All numbers for each level live in `data/rift/difficulty/<level>.json` (21 levers: enemy accuracy
and reaction, damage both ways, AI aggression and tactics, mutant density and speed, loot, stashes,
prices, fuel, hunger, thirst, fatigue, radiation, jam chance, emission warning, Strength gain and
decay). Every system reads its numbers from the active profile. A datapack can override any file.

## Config

One file: `config/rift.toml`, with a section per system.

| Section | Option | Default | Meaning |
|---|---|---|---|
| difficulty | `default` | `DRIFTER` | Level for new worlds until someone chooses |
| difficulty | `askOnFirstJoin` | `true` | Ask the world owner to choose on first join |
| difficulty | `changeCooldownTicks` | `24000` | Time between changes (24000 = one in-game day) |
| difficulty | `opsOnlyOnServers` | `true` | On servers, only operators may change difficulty |
| combat | `alertRadius` | `48` | Hostiles this close and hunting you put you in combat |
| combat | `memoryTicks` | `200` | You stay in combat this long after being hit |
| survival | `enabled` | `true` | Rift meters on (off = vanilla food and regeneration) |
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
| hud | `enabled` | `true` | Rift HUD (off = vanilla HUD) |
| hud | `compass`, `showNumbers` | `true`, `false` | Compass strip; numbers next to bars |
| hud | `screenEffects`, `blur` | `true`, `true` | Screen effects; blurred vision |
| hud | `lowHealth` | `0.3` | Health fraction where the heartbeat starts |
| client | `pauseMenuDifficultyButton` | `true` | Show the difficulty button in the pause menu |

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
| **Radiation** | Raw water (a water bottle), and later the Rift's zones and anomalies | From 25 it hurts, faster as it rises; static on the screen | Rad-Purge Tablets; Grey Birch Spirit lowers it a little but blurs your vision |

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
Army Crackers, Bandage, Field Medkit, Rad-Purge Tablets. They are in the Rift creative tab. What
each one does lives in `data/rift/rift_consumable/*.json`, so a datapack can change it (vanilla
milk, honey and water bottles are defined there too).

Operators can test with `/rift survival <stamina|fatigue|hunger|thirst|radiation|bleeding> [value]`
and `/rift survival reset`.

## HUD

The Rift HUD replaces vanilla hearts, hunger, armor and the hotbar:

- **Bottom left:** health (green when poisoned, dark when withering, pale blue when frozen; extra hearts
  show as a gold strip), stamina, radiation (when above 0) and armor (when you wear any) bars.
- **Above the bars:** status icons for bleeding (dots show the level), radiation, hunger, thirst and
  fatigue. They turn yellow, then orange, then blinking red as things get worse.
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

More controls arrive with later phases (leaning, plates, reload, bipod and so on).

## Training (Strength)

Arrives in phase 8: outdoor workout parks, a rhythm mini-game and Strength levels 0 to 10.
