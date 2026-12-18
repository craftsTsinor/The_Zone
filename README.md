# Rift

A gritty survival mod for Minecraft Java Edition: an exclusion zone full of anomalies, mutants,
scavengers and soldiers. Everything in it (names, lore, art, sounds and text) is original.

Status: **early development, phase 1a of 15.** See [PLAN.md](PLAN.md) for the roadmap and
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
| client | `pauseMenuDifficultyButton` | `true` | Show the difficulty button in the pause menu |

## Controls

| Action | Key |
|---|---|
| Open the PDA | Use (right-click) while holding the PDA |

More controls arrive with later phases (leaning, plates, reload, bipod and so on).

## Training (Strength)

Arrives in phase 8: outdoor workout parks, a rhythm mini-game and Strength levels 0 to 10.
