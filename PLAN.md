# THE_ZONE: Plan

A gritty survival mod for Minecraft Java Edition, inspired by the "exclusion zone" survival genre.
Mod id: `the_zone`. Everything (names, lore, models, textures, sounds, dialog) is original.

Status: **approved 2026-12-18; revised 2026-12-19** after the first cold review of this plan (changes approved by Maxim).
Done: steps 1a, 1b, 2 and 3 (built, GameTests green). Step 4a starts only when Maxim says so.

---

## 1. Target versions (checked 2026-12-18)

| Component | Version | Source / note |
|---|---|---|
| Minecraft Java | **26.4.0** "Deep Freeze" (released 2026-12-08) | Chosen over the 26.4.1 hotfix (2026-12-17) |
| NeoForge | **26.4.0.34-beta** (2026-12-15) | Newest build for MC 26.4.0 |
| ModDevGradle | **2.0.151** (2026-12-17) | Gradle plugin portal, `net.neoforged.moddev` |
| Java | **25** (Gradle toolchain) | Required since MC 26.1 |
| Gradle | wrapper, newest version MDG 2.0.151 supports (confirmed at setup) | |
| Iris (shaders) | Iris `1.12.3+26.4` exists for **Fabric only**; no NeoForge 26.4 build yet | See risk R2 |
| Lunar Client | Must run the mod (Maxim, 2026-12-19). Lunar has supported Minecraft 26.4 since 2026-12-12 and has launched NeoForge since January 2025, but it may not let players pick the exact NeoForge build | See section 6.7 and risk R16 |

**Decision (2026-12-18): stay on MC 26.4.0 with NeoForge 26.4.0.34-beta** (newest 26.4.0.x build), not MC 26.4.1. The Lunar step (section 6.7) may replace this with the versions Lunar Client offers. Exact versions are pinned in `gradle.properties` and recorded in README.md and in the install guides (section 6.5). A NeoForge or Minecraft bump happens only in its own maintenance step (section 3), never inside a feature step.

## 2. Architecture

### 2.1 Principles
- **Server-authoritative.** All game state and logic run on the logical server. The client renders, plays sounds and sends input intents (fire, reload, lean, insert plate, rhythm key...). The server validates every intent.
- **Data-driven.** Every tunable number lives in JSON (datapack) or the config. Code holds behavior, never balance values.
- **Difficulty-aware.** Every system reads numbers through one `DifficultyProfile` lookup, never constants.
- **Localized.** No player-facing literal text. Every string is a translation key, present in `en_us`, `ru_ru` and `he_il`. A build check enforces this.
- **Backend-neutral rendering.** Only Minecraft/NeoForge rendering abstractions (`GuiGraphicsExtractor`, `RenderPipeline`s, render types, post-effect chains, NeoForge render events). No OpenGL classes (`GL11`/`GL30`/`GL45`, `org.lwjgl.opengl`, `com.mojang.blaze3d.opengl`) and no direct `RenderSystem`/`GlStateManager` calls anywhere. A build check enforces this too.
- **One package per system,** talking to each other through small service interfaces and NeoForge events, so later phases can be built in parallel.
- **Client code stays client-side.** Client-only code lives in `<system>/client`; common code never imports it. A build check (`checkClientImports`, added in step 4a) enforces this, and from step 4a each step boots a dedicated server once to prove it.

### 2.2 Package layout (`src/main/java/<group>/thezone/...`)

| Package | Owns |
|---|---|
| `core` | Mod entry point, registries, shared utilities, service locator, combat-state tracker |
| `config` | The single config file (`the_zone.toml`) with one section per system (enable toggle + tuning) |
| `lang` | Translation key helpers, RTL layout helper (`RtlLayout`) used by every custom screen |
| `net` | Payload registration (`CustomPacketPayload`), client intent packets, sync packets |
| `data` | JSON loaders (datapack registries and reload listeners), codecs, validation, sync to clients |
| `difficulty` | Profiles, per-world saved state, raise/lower rules, lowest-used tracking |
| `survival` | Health bar, bleeding, radiation, stamina, fatigue, hunger, thirst, water purity, meds |
| `movement` | Inertia, head bob, jump/fall tuning, lean, footsteps, carry weight and overload |
| `fitness` | Workout park stations, rhythm mini-game, sessions, Strength XP, streaks, soreness, decay |
| `hud` | Custom HUD layers, screen effects, compass, status icons |
| `weapons` | Firearms, magazines and belt pouches, raycast ballistics, recoil, casings and links, jamming, grenades, attachments, LMG bipod and heat |
| `armor` | Suits, helmets, gas masks and filters, plate carrier and plates, protection types |
| `anomalies` | Anomaly blocks/fields, detector, bolts, artifacts and belt slot |
| `mobs` | All mutants, their AI, dynamic spawning, lairs, mutant parts |
| `npc` | Human NPCs, factions, reputation, dialog, trade, technician, quests, military, bandit hideouts |
| `pda` | PDA item and screen: map, markers, quest log, messages, reputation, stats, encyclopedia |
| `world` | Zone dimension, chunk generator, zone layout, biomes, structures, weather, darkness, water sources, stashes, gas station tanks, living-world simulation |
| `vehicles` | Vehicle entities, physics, fuel, trunk, autopilot, roof mount and gunner seat, helicopters |
| `events` | Emission, psy fields, mutant migration and other world events |
| `story` | Main quest chain, labs progression, endings |
| `cutscenes` | Cutscene player (camera, subtitles, audio hooks), death cutscenes, death screen |
| `render` | Shared rendering pieces (post effects, overlays, light cone) used by other packages, so backend-sensitive code stays in one place |

### 2.3 Key building blocks
- **Player state:** NeoForge data attachments (`AttachmentType` with serialization and sync) for survival meters, fitness, plates, artifacts, cutscene history and so on. Attachments are synced server→client only.
- **Networking:** one `PayloadRegistrar` in `net`. Client→server packets are intents only, rate-limited and validated.
- **JSON content:** NeoForge datapack registries for content that clients must know (weapons, magazines, attachments, armor, plates, anomalies, artifacts, vehicles, vehicle mounts, workout park stations, Strength levels, difficulty profiles, cutscenes, dialogs). Zone definitions are a synced datapack registry too, because the client draws each zone's fog colour, sky tint and ambient sounds. Reload listeners for server-only data (spawns, loot, quests, zone spawn tables, fuel stations, simulation). Every loader validates and logs clear errors naming the file and field.
- **Difficulty profiles:** `data/the_zone/difficulty/{tourist,drifter,veteran,zone_walker,dead_man}.json`, each a flat map of named levers (accuracy, reaction ticks, damage in/out, aggression, mutant density/speed, loot, prices, meter rates, jam chance, fuel price/refill, emission warning, strength gain/decay...). The active level and the lowest-used level are stored in world `SavedData`. Changes are allowed from the PDA and the pause menu, blocked during combat (any hostile alerted to a player within a configurable radius) and limited to once per in-game day.
- **Who may change what in multiplayer:** on a server, only operators can change the world's difficulty (a config option can allow everyone). The difficulty for a new server world is chosen by the first operator who joins (a prompt), or set in the config. Gameplay config values the client needs (for example HUD timings, lean settings) are sent to each player when they log in, so the server's values win.
- **Config:** one `ModConfigSpec` file, `config/the_zone.toml`, registered as `ModConfig.Type.LOCAL` (decided in step 1a), with a section per system. Client-only options (HUD scale, cutscene skip/disable, head bob) live in the same file and are read on the client.
- **HUD:** registered HUD layers (`RegisterHudLayersEvent`, `VanillaHudLayers`), vanilla hotbar/hearts/food/armor/XP layers disabled. Everything is drawn with `GuiGraphicsExtractor`. Screen effects (blur, static, cracks, distortion, vignette, night vision) are post-effect chains defined in JSON plus textured overlays, which both Vulkan and OpenGL backends run.
- **RTL:** Hebrew already uses Minecraft's bidirectional text. Every custom screen lays out through `RtlLayout`, which mirrors anchors, alignment, progress bar direction and list columns when the current language is right-to-left. Bars that represent physical things (compass) are not mirrored.
- **Models and textures:** block/item models as vanilla JSON; entity models and animations in the vanilla `LayerDefinition`/`AnimationDefinition` format that Blockbench exports, with the `.bbmodel` sources kept in `art/models/`. No third-party animation library, so we don't depend on one being ported to 26.4. Textures come from a Java generator in `tools/texgen` (noise, rust, dirt, weathering, 32x), run by a Gradle task; output goes to a resource pack bundled in the mod, so hand-made art can replace any file later. Vanilla blocks used in the Zone get **Zone-specific copies** (for example `the_zone:rusty_iron_bars`) with the gritty textures, so the overworld keeps its normal look; an optional extra resource pack can retexture the vanilla blocks everywhere for players who want that.
- **Living world:** an abstract server-side simulation on a graph of points of interest (camps, gas stations, hideouts, lairs). Squads exist as records that move and fight by rules; they become real entities only within a configurable radius of a player, and turn back into records when the player leaves.

### 2.4 Build checks (run by `./gradlew build`)
- `checkLang`: every key in `en_us.json` exists in `ru_ru.json` and `he_il.json` (and no extras); every translation key referenced in data JSON exists; values are not empty.
- `checkNoLiterals`: fails if code uses `Component.literal` for player-facing text (an allowlist covers debug commands and numbers).
- `checkNoRawGl`: fails if any source file mentions `org.lwjgl.opengl`, `com.mojang.blaze3d.opengl`, `GlStateManager`, `RenderSystem` or `GL11.`/`GL30.`/`GL45.`.
- `checkClientImports` (from step 4a): fails if a class outside a `client` package imports one inside it.
- Data validation GameTest: every JSON file loads with no errors.
- GameTests per phase where practical. The duel simulation is its own task (`./gradlew runDuelSim`) because it runs hundreds of fights; it prints the measured-vs-target table. The harness is built in step 5 and rerun in steps 6, 8a, 9 and 15a (see section 3).
- Dedicated-server smoke boot (from step 4a): `runServer` starts, loads the Zone dimension and stops cleanly within a time limit.


### 2.5 Save compatibility
- New structures and generation changes only appear in chunks that have never been generated. So **every play-test starts in a new world**, unless its instructions say an existing world is fine.
- **Size:** the Zone is a bounded area, by default about 4096 × 4096 blocks (configurable when the world is created), with the five zones from the edge (Outskirts) to the centre (The Core). The perimeter fence runs around it; beyond the fence is a military no-go strip and then the world border. Step 4a fixes the exact shape.
- Step 4a lays out the whole Zone up front. It fixes the zone layout, the road graph between zones and **reserved structure slots** for everything later steps add: bunker hub, camps, workout parks, gas stations, military posts and bases, bandit hideouts, helicopter crash sites, lab entrances and lab volumes under zones. Each slot gets an empty placeholder structure set. A later step fills its slots and does not move them, so roads, autopilot, the simulation graph and labs all agree on where things are.
- Every attachment and `SavedData` carries a `data_version` number. A step that changes the stored format bumps it and adds a converter, or, before 1.0, says in its play-test instructions that old worlds are not supported.
- Content synced from datapack registries means client and server must run the same mod version. The install guides say so.

### 2.6 Deferred hooks
The spec order makes some steps mention systems that only exist later. Each such case is handled the same way: the earlier step ships a **hook** (a service method, event or data field that does nothing or uses a simple stand-in), and the later step **finishes** it. The finishing step lists these items in its acceptance checklist, so nothing is silently dropped.

| Feature | Hook ships in | Finished in | Stand-in until then |
|---|---|---|---|
| Weapon repair at a technician | 5 (repair kits) | 8a | Repair kits only |
| Upgrade trees cost money and parts at a technician | 6 (upgrade data and screen, money cost read from a `PriceService`) | 8a | Upgrades usable from a debug command and creative only |
| LMG handling penalty reduced by Strength | 5 (reads `MovementService` Strength level source) | 8c | Strength level 0 |
| Max carry weight from Strength | 2 (`setStrengthLevelSource`) | 8c | Base 30 kg |
| Mutant parts sold to traders | 7a (parts with a price field) | 8a | Parts exist, no buyer |
| No mutant spawns inside safe camps | 7a (spawn-blocker zones, read from structure slots) | 8a | Bunker hub slot only |
| Mimic imitates NPC voices | 7c (plays sound events by id) | 8a | Generic voice sounds |
| Stomper shockwave damages vehicles | 7b (`ShockwaveEvent`) | 12a | Players and mobs only |
| PDA encyclopedia, stashes, parks, gas stations on the map | 3, 7, 9 (record discoveries in player data) | 8b (PDA screen), 9 and 12b fill their markers | Discoveries stored, not shown |
| Soldiers with armed vehicles and helicopter support; wanted level sends helicopters | 9 (`WantedService` level and reinforcement requests) | 12c | Extra foot patrols only |
| Bandit hideouts at gas stations | 9 (hideout slots include gas-station slots) | 12b | Hideout without working pumps |
| Simulation takes over gas stations | 11 (points of interest include gas-station slots) | 12b | Ownership tracked, no fuel effect |
| Emission speeds up gas-station refill, moves anomalies, spawns artifacts | 10 (`EmissionEvent`) | 10 for anomalies/artifacts, 12b for refill | |
| Spark wraith shorts out flashlights and night vision | 4b (`LightDeviceService.disable(player, ticks)`) | 7c | |
| Death cutscene causes (vehicle crash, psy, emission...) | each cause's step records a death cause id | 14 | Vanilla death screen |
| Thirst rises faster in hot zones, near fire anomalies and while training | 2 (`MovementService.thirstMultiplier`) | 3 (fire anomalies, done), 4a (hot zones), 8c (training) | Sprint and load only |
| Anomalies placed per zone inside the Zone | 3 (anomalies generate in the Overworld) | 4a (placed per zone, stronger towards The Core) | Overworld only |
| PDA markers: clean water, workout parks, restricted military areas | 4b, 8c, 9 (record discoveries) | 8b shows water; 8c and 9 add their own markers to the finished PDA | |
| Death-screen stats: days survived, kills, money earned | 5 (kills), 8a (money), 1b (days) record into player stats | 14 | |
| LMG sold only by high-reputation traders, carried by elite hostile squads | 5 (LMG item and loot tags) | 8a (traders), 9 (elite squads) | Creative and loot only |
| Campfire stories and guitar, radio chatter | 8a (campfires, ambient lines), 8b (PDA radio) | 15b adds the full text set | A few lines per language |

### 2.7 Play-test feedback
When Maxim reports a problem from a play-test, it is fixed in a **play-test fix step**: a small PR stacked on top, before the next feature step starts. It gets its own CHANGELOG entry and, if the fix is visible, a short re-test.

## 3. Steps

The 15 phases of the spec, in the spec's order. Phase 1 was split into 1a/1b, and the four largest phases are split so that each step is small enough to finish, review and test as one unit. Each step is one stacked PR (section 6).

**Every step ends with:** `./gradlew build` passing (lang, literal and raw-GL checks, plus the client-import check from step 4a), `runGameTestServer` passing with new GameTests where practical, a dedicated-server smoke boot (from step 4a), all text in three languages, numbers from difficulty profiles or `the_zone.toml`, README.md and CHANGELOG.md updated, a cold review of the diff, and a PR whose body has:
- an **acceptance checklist** that copies every spec bullet for the step's features (from `docs/SPEC.md`) plus its rows from the deferred-hooks table, each ticked or marked "hook only, finished in step N";
- **Play-test: required / not required**, and if required, play-test instructions in English, Hebrew and Russian (section 6.4).

| Step | Version | Scope (SPEC feature numbers) | Play-test | Playable result |
|---|---|---|---|---|
| 1a | 0.1.0 | Project, config, lang system and checks, RTL helper, difficulty profiles with raise/lower, PDA stub, pause-menu button | Not required (its difficulty screen is checked in the 1b play-test) | Mod loads; difficulty can be changed |
| 1b | 0.2.0 | New HUD, health, stamina, fatigue, hunger, thirst, bleeding, radiation, food, drinks, meds (8, 9 without water sources, 11, 15) | Required | Survival meters work |
| 2 | 0.3.0 | Movement and carry weight (7) | Required | Inertia, lean, head bob, footsteps, overload |
| 3 | 0.4.0 | Anomalies, detector, bolts, artifacts and belt (20) | Required | Anomalies to find and avoid |
| 4a | 0.5.0 | Zone dimension and checkpoint, custom generator with five zones and hard borders, the Zone's size and fence (2.5), full layout with road graph and reserved structure slots, anomalies placed by zone (1). Also: choose difficulty when creating a world (create-world screen, op prompt on servers, 2.3); `checkClientImports`; server smoke boot | Required | Walk through the checkpoint and cross all five zones |
| 4b | 0.6.0 | Starts with a time-boxed spike on darkness and the flashlight cone (R5). Then weather per zone, truly dark nights and underground, flashlight and night vision with battery, clean and dirty water sources, purification tablets and boiling (2, 14, water parts of 9) | Required (also on OpenGL) | Explore at night in fog with a flashlight; find clean water |
| 5 | 0.7.0 | Weapons, magazines, casings, jamming, repair kits, grenades, LMG (17 without attachments/upgrades, 18); a simple armed test enemy; duel-sim harness (`runDuelSim`) with a first table for the player's side (damage, recoil, jams) | Required | Full gunplay against a test enemy |
| 6 | 0.8.0 | Armor, suits, gas masks and filters, plate carrier and plates, attachments, upgrade trees (12, 13, attachments/upgrades of 17); duel-sim rerun | Required | Protection and plate gameplay |
| 7a | 0.9.0 | Spawning framework: per-zone JSON tables, packs, night spawns, lairs, migrations, density caps by difficulty, despawn; mutant parts and knife cutting; mutants: blind dog pack with alpha, boar charger, rat swarm, crow flock (19) | Required | First four mutants roam the zones |
| 7b | 0.10.0 | Mutants: zombified scavengers, leaper, bog lurker, stomper, burrower (19) | Required | Five more mutants |
| 7c | 0.11.0 | Mutants: invisible creature, psychic mutant, mimic, spark wraith (19) | Required | All 13 mutants |
| 8a | 0.12.0 | Human NPCs, factions, reputation, dialog GUI from JSON, money, traders, technician (repairs, upgrades), quest giver, campfires and ambient campers, bunker hub and camps in their slots (21, 25, campfires of 26). **Hostile-human combat AI** with the spec's levers (accuracy, reaction time, aggression, cover, flanking, grenades, suppression, same magazine and jam rules); duel-sim rerun with real NPCs | Required | Talk, trade, repair and take quests in camps |
| 8b | 0.13.0 | PDA screen: map with markers, quest log, messages and radio, reputation, Strength page, difficulty page, encyclopedia (16) | Required | Full PDA |
| 8c | 0.14.0 | Workout parks in their slots, stations, rhythm mini-game, sessions, Strength XP, streaks, soreness, decay, Strength levels (10) | Required | Train in parks and get stronger |
| 9 | 0.15.0 | Military perimeter and posts, loudspeaker warning, wanted level, forged pass, bandit hideouts with raids and re-occupation, stashes (6, 22, 23); duel-sim rerun | Required | Hostile factions, raids and stashes |
| 10 | 0.16.0 | Emission with warning, countdown and shelter rules; psy fields, psy meter, psy helmet, hallucinations (4, 5) | Required | World events |
| 11 | 0.17.0 | Living-world simulation over the slot graph (24) | Not required (GameTests and logs) | Off-screen squads and territory changes |
| 12a | 0.18.0 | Vehicles: 4x4, van, motorcycle, physics, damage, repair, trunk, wrecks and buying, fuel and canisters, fuel gauge and speed on the HUD (27 without gas stations, autopilot, mount) | Required | Drive and run out of fuel |
| 12b | 0.19.0 | Gas stations in their slots: tanks, refill, generator and hand pump, PDA fuel levels; autopilot from the PDA map (gas stations and autopilot of 27) | Required | Refuel and use autopilot |
| 12c | 0.20.0 | Roof ring mount and gunner seat, mounted LMG; military helicopters, crash-site wrecks, armed military vehicles (mount of 27, 28) | Required | Turret gameplay and helicopters |
| 13 | 0.21.0 | Underground labs in their slots, keycards and codes, main quest chain, three endings (3, 30) | Required | Full story |
| 14 | 0.22.0 | Death cutscenes for every cause, at least 10 human-killer variants, death screen (29) | Required | Cinematic deaths and stats |
| 15a | 0.23.0 | Final difficulty tuning with duel sims; performance budgets (R12); compatibility check with popular mods (R13) | Required (client FPS and the other mods; the tuning itself is checked by sim tables) | Balanced difficulty levels |
| 15b | 0.24.0 | Atmosphere text set (jokes, stories, radio), procedural 32x texture pass, Blockbench sources (26, 31) | Required | The final look and feel |
| 15c | 1.0.0 | Full translation review, glossary check, polish, release | Required | Finished mod |

**Maintenance steps** (no feature work) can be inserted between any two steps when needed: a NeoForge or Minecraft bump, a play-test fix step (2.7), or an install-guide update. They get the next patch version (for example 0.4.1).

**Lunar step** (maintenance, before step 4a): find out which Minecraft and NeoForge versions Lunar Client offers, move the mod to them if they differ from ours, and play-test in Lunar (section 6.7).

## 4. Risks and how I'll handle them

| # | Risk | Mitigation |
|---|---|---|
| R1 | **NeoForge 26.4 is beta and the renderer just moved to Vulkan.** Render APIs may break between builds. | Pin exact versions; keep backend-sensitive code in `render`; log every API fix in CHANGELOG.md; bump NeoForge only in a maintenance step. |
| R2 | **No Iris build for NeoForge 26.4 was found (checked 2026-12-18),** and Iris works only on the OpenGL backend. | Write HUD/overlays and post effects so they don't depend on the world shader. Shader compatibility stays **unverified** until a NeoForge 26.4 Iris build ships; each step's report says so. Lunar's own shader support is Fabric-based, so for Lunar players a NeoForge Iris build would go into Lunar's mods folder and be tested there. Every maintenance step re-checks, and the first one after Iris ships adds a play-test with it. |
| R3 | **Build environment.** The cloud environment needs Java 25 and the NeoForge and Mojang hosts. Step 3 was first left unbuilt because the Java 25 download was blocked. | Use the cloud environment that installs Java 25 in its setup script. A feature step never stacks on an unbuilt or red step; docs-only PRs may, as drafts, and are rebased if the step below changes. |
| R4 | **No GPU here.** The build, GameTests and a dedicated server run here, but nobody here can look at the client (HUD, shaders, Vulkan vs OpenGL). | Everything visible is checked by Maxim's play-tests, which section 3 lists step by step. Rendering code stays small and is covered by GameTests where possible. |
| R5 | **Truly dark nights and a real flashlight cone.** Minecraft has no dynamic lights, and making nights and underground areas truly dark means changing the Zone dimension's ambient light and lightmap, which differs between Vulkan and OpenGL. | Step 4b starts with a time-boxed spike (about one day) that tries the dimension's ambient light and lightmap settings, plus a depth-buffer post-effect cone, on both backends. If the cone can't light the world convincingly, the fallback is a brightness boost in a cone overlay, and Maxim decides in the step 4b play-test. With shader packs on, a simpler overlay is used. |
| R6 | **Casing and belt-link volume.** An LMG fires two objects per shot; server entities for each would hurt multiplayer performance. | Decided: client-side physics objects that fall, bounce, make a sound and then disappear (see section 5). |
| R7 | **Vehicle physics and sync** (suspension, mud, flipping, turret sway) can jitter in multiplayer. | Server-simulated vehicles with client interpolation; driver input sent as intents; physics in fixed ticks; GameTests for fuel, damage and autopilot pathing. |
| R8 | **Duel-sim targets are statistical.** Bots in GameTests are slow, and win rates vary run to run. | 200+ fights per scenario on a flat arena, fixed seeds, tolerance of ±5 points; tune profile numbers only. The harness is built in step 5 and rerun in steps 6, 8a and 9, so badly-off numbers are caught early; step 15a only fine-tunes. |
| R9 | **Scope.** 31 features is a very large mod; later steps depend on earlier APIs being right. | Smaller steps (section 3), stable service interfaces, the deferred-hooks table (2.6), and a working build at every step. |
| R10 | **Translation quality.** Russian and Hebrew are written naturally, but a native speaker should review before release, especially jokes, dialog and cutscene lines. | Step 15c is a full review pass; a glossary file keeps faction, mutant and item names consistent across languages. |
| R11 | **Originality.** The genre is strongly tied to one game series. | Original names, factions, lore and art from the start; a name glossary in `docs/glossary.md` that new content is checked against. |
| R12 | **Performance.** Stacked post effects, many mobs, NPCs and the simulation can make the game slow. | Budgets checked from the step that adds the load: simulation under 2 ms per server tick on average, mutant and NPC caps per zone and per player, post effects that skip work when inactive. Step 15a measures all of them with a stress GameTest and logs the numbers. |
| R13 | **Other mods.** Mods that change the HUD, movement or camera can clash with ours. | Each system can be turned off in `the_zone.toml`. Step 15a tests with a few popular NeoForge mods (for example a minimap, JEI and a performance mod) and lists known clashes in the README. |
| R14 | **Stacked-PR tooling.** `gh stack` is a `gh` extension that the build environment may not be able to install. | If it can't be installed, the same stack is built with plain `gh api` calls: each PR's base is the branch below it, merges are bottom-up with "rebase", and the next PR is retargeted. Same linear history either way. |
| R15 | **Player animations.** No third-party animation library, but the spec needs player-body animations: reloads, plate insertion, each workout station, kneeling and begging in cutscenes. | Use vanilla `HumanoidModel` pose hooks and first-person item transforms. Spike in step 5 (first-person reload) and in step 8c (third-person station poses). Fallback: simpler poses held for the action's duration, told to Maxim in the play-test. |
| R16 | **Lunar Client.** Lunar runs NeoForge through "Vanilla Launching": a plain modded game started from Lunar's launcher. Lunar chooses the NeoForge build (we don't know yet whether it's for 26.4.0 or 26.4.1, or whether it offers beta builds at all) and may change it without warning. Lunar's own features and bundled mods (zoom, freelook, FPS boosts, shaders, cosmetics) are Fabric-based and are probably not there at all in a NeoForge game. | Section 6.7: the Lunar step finds out what Lunar really offers and what's missing, the mod accepts as wide a NeoForge version range as its APIs allow, every play-test runs in Lunar, and a normal NeoForge install stays as the fallback. A Lunar update that breaks the mod triggers a maintenance step. |

## 5. Decisions and open questions

1. **Version:** decided, MC 26.4.0 + NeoForge 26.4.0.34-beta (may be replaced by decision 8).
2. **Casings and links:** decided, client-side physics objects. They fall, bounce, make a sound and disappear after the configured time (default 5 minutes, with a per-area cap). Each player's game simulates its own; the server only reports that a shot happened.
3. **Java package / group:** decided, `dev.craftstsinor.thezone`.
4. **Phase 1 split:** decided, 1a and 1b, one PR each.
5. **Plan revision 2026-12-19:** decided by Maxim. Phases 4, 7, 8, 12 and 15 split into smaller steps; deferred hooks; reserved structure slots; play-test list; stacked PRs with linear history.
6. **Lean keys:** open. The spec says Q/E, but Q and E are already Minecraft's drop and inventory keys, so step 2 uses Z (left) and C (right). Any key can be rebound in Controls. Waiting for Maxim's answer.
7. **Size of the Zone:** default about 4096 × 4096 blocks inside the fence (section 2.5). Maxim can ask for bigger or smaller before step 4a.
8. **Lunar Client:** decided, Maxim and his friends play through Lunar Client, so Lunar is the main way to play (section 6.7). This replaces decision 1 if Lunar can't run 26.4.0 + NeoForge 26.4.0.34-beta.
9. **Lunar's own features with the mod:** open. The plan supports starting the mod from Lunar. Lunar's cosmetics and built-in mods with it would need a Fabric version of the whole mod. Waiting for Maxim's answer.

## 6. Process

### 6.1 One step at a time
- A step starts only when Maxim says so. Steps run one after another; the next starts only when the previous one's PR is green (build, GameTests, server boot, cold review).
- Each step is built in its own thread, which may use subagents for independent parts, but integrates and tests the step itself.
- Every deliverable, code or plan, is reviewed by a fresh cold agent before it is handed over.

### 6.2 Stacked PRs, linear history
- The repository keeps a **linear history: no merge commits.** Steps are a stack of PRs made with `gh stack` (fallback in R14): each step's branch starts from the step below it, and each PR's base is the branch below it, so each PR shows only its own step.
- Merging is bottom-up with **rebase** only (squash would break the restacking of the PRs above), with `gh stack merge` or `gh stack sync` restacking the rest onto the updated `main`.
- **Every commit on `main` names its PR** in GitHub's `#N` format (Maxim, 2026-12-19). Rebase merges keep commit messages as they are, so once a PR has its number, every commit in it gets ` (#N)` at the end of its subject line (reworded on the PR's own branch, then pushed with `--force-with-lease` and the PRs above restacked) before it is merged. Check the subjects just before merging.
- **Who merges:** Claude merges a PR once it is green and either needs no play-test, or Maxim has said its play-test passed. Maxim does not review code and does not merge.
- A PR can only merge after every PR below it. A PR waiting for a play-test holds the ones above it; work continues on top meanwhile.

### 6.3 Which steps need a play-test
- Section 3 marks each step. A step needs a play-test when it adds something you see, hear or feel in the game, which GameTests here can't check (no GPU).
- Every reply that finishes a step says plainly: "Play-test this PR" or "No play-test needed, I'll merge it".
- To save Maxim's time, several waiting steps can be play-tested together with the newest jar, when the instructions say which part belongs to which step.

### 6.4 Play-test instructions
Every play-test request has instructions in **English, Hebrew and Russian**, in plain words (no code terms), with:
- which jar to download and where it is;
- **start a new world** (or "your old world is fine");
- what to do, step by step, with the keys to press;
- for steps that change how things are drawn: repeat the check with the OpenGL backend, with the steps to switch;
- the play-test is done in **Lunar Client** (section 6.7), including how to switch to OpenGL inside Lunar; a normal NeoForge install is used only if Lunar can't start the game;
- what you should see or hear, and what counts as a problem;
- how to report a problem (what to write back).

### 6.5 Install guide
`docs/INSTALL.md` (English), `docs/INSTALL.he.md` (right-to-left) and `docs/INSTALL.ru.md`, linked from the top of README.md, written for a non-developer. **Lunar Client comes first** (section 6.7): the NeoForge profile for the right Minecraft version, where its mods folder is (the version's Settings), adding and removing the jar, and switching between Vulkan and OpenGL. Then the fallback: a normal install with Java 25, the Minecraft launcher with the pinned Minecraft version, the NeoForge installer for the pinned build and the mods folder. Last: how to run a server for friends with the same NeoForge build, and that friends not on Lunar must install exactly the pinned build. The guides are copied to the project files next to the jars (`rift/docs/INSTALL.*.md`), linked from every play-test message, and updated in the Lunar step and in any step that changes versions. The Hebrew file is wrapped in `<div dir="rtl">` so it reads right-to-left on GitHub.

### 6.6 Builds for play-testing
Every PR is built on GitHub by the "Playtest build" workflow (`.github/workflows/playtest-build.yml`), which runs the GameTests and publishes the jar as the pre-release `build-pr-<N>`, linked from a comment on the PR. That is the one place to get a play-test jar. A PR whose branch doesn't contain the workflow yet is built by starting it by hand with the PR number. Each finished step's jar is also copied to the project files (`rift/builds/the_zone-step-<step>.jar`).

### 6.7 Lunar Client
Maxim and his friends play through Lunar Client, so the mod must work there.
- **What "supported" means:** the mod runs when started from Lunar's launcher in a NeoForge profile, in single player and on a server that Lunar players join. Lunar starts NeoForge games through "Vanilla Launching", a plain modded game, so Lunar's own features and bundled mods (zoom, freelook, FPS boosts, its shaders, cosmetics) are probably **not available** in that game at all. Having them together with this mod would need a separate Fabric version of the whole mod, which is not planned unless Maxim asks for it (decision 9).
- **The Lunar step** (section 3, a maintenance step before step 4a):
  1. Maxim gets instructions in English, Hebrew and Russian to create a NeoForge profile in Lunar on his PC and report which Minecraft and NeoForge versions it uses: where Lunar shows them, or, if it doesn't, from the F3 screen or the game's log file.
  2. If they differ from what the mod is pinned to, the mod moves to Lunar's versions: pin them in `gradle.properties`, rebuild, rerun all GameTests and fix any API breaks (CHANGELOG.md). From then on the pinned versions follow Lunar's.
  3. The mod's accepted version range in `neoforge.mods.toml` is widened as far as the APIs allow (for example every 26.4.0.x build), so a small Lunar update doesn't need a new jar.
  4. It records what Lunar features do and don't work in a NeoForge game, in the README.
  5. It updates the install guides (6.5) and ends with a play-test in Lunar.
- **Play-tests already waiting** (steps 1b, 2 and 3): they are done now, in Lunar if Lunar can start our current versions, otherwise with the normal NeoForge install. They are not repeated after the Lunar step unless the versions change; then the Lunar step's own play-test covers them.
- **Later Lunar updates:** if Lunar changes its NeoForge build and the mod stops loading, a maintenance step follows it before the next feature step.
- **Servers:** a dedicated server for friends runs the same NeoForge build as Lunar. Friends who don't use Lunar install exactly that build (install guide).
- **Testing:** every play-test is done in Lunar. A problem found only in Lunar is a bug, fixed in a play-test fix step. Step 15c play-tests a server with several Lunar players before 1.0.
