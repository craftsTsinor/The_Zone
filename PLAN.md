# RIFT: Plan

A gritty survival mod for Minecraft Java Edition, inspired by the "exclusion zone" survival genre.
Mod id: `rift`. Everything (names, lore, models, textures, sounds, dialog) is original.

Status: **draft, waiting for approval.** No code is written until this plan is approved.

---

## 1. Target versions (checked 2026-12-18)

| Component | Version | Source / note |
|---|---|---|
| Minecraft Java | **26.4.1** (released 2026-12-17, hotfix for 26.4 "Deep Freeze", released 2026-12-08) | Latest 26.4.x release |
| NeoForge | **26.4.1.3-beta** (2026-12-18) | Newest build for MC 26.4.1. The newest 26.4.0.x is 26.4.0.34-beta, but that targets MC 26.4.0 |
| ModDevGradle | **2.0.151** (2026-12-17) | Gradle plugin portal, `net.neoforged.moddev` |
| Java | **25** (Gradle toolchain) | Required since MC 26.1 |
| Gradle | wrapper, newest version MDG 2.0.151 supports (confirmed at setup) | |
| Iris (shaders) | Iris `1.12.3+26.4` exists for **Fabric only**; no NeoForge 26.4 build yet | See risk R2 |

The spec says "NeoForge 26.4.0.x". Since Minecraft 26.4.1 is now the latest 26.4 release, NeoForge numbers its builds for it 26.4.1.x. **I plan to use 26.4.1.3-beta on MC 26.4.1** unless you prefer staying on MC 26.4.0 with 26.4.0.34-beta. Exact versions are pinned in `gradle.properties` and recorded in README.md. Before phase 1 starts, I re-check for a newer build and pin that.

## 2. Architecture

### 2.1 Principles
- **Server-authoritative.** All game state and logic run on the logical server. The client renders, plays sounds and sends input intents (fire, reload, lean, insert plate, rhythm key...). The server validates every intent.
- **Data-driven.** Every tunable number lives in JSON (datapack) or the config. Code holds behavior, never balance values.
- **Difficulty-aware.** Every system reads numbers through one `DifficultyProfile` lookup, never constants.
- **Localized.** No player-facing literal text. Every string is a translation key, present in `en_us`, `ru_ru` and `he_il`. A build check enforces this.
- **Backend-neutral rendering.** Only Minecraft/NeoForge rendering abstractions (`GuiGraphics`, `RenderPipeline`s, render types, post-effect chains, NeoForge render events). No `GL11`/`GL30` or LWJGL OpenGL imports anywhere. A build check enforces this too.
- **One package per system,** talking to each other through small service interfaces and NeoForge events, so later phases can be built in parallel.

### 2.2 Package layout (`src/main/java/<group>/rift/...`)

| Package | Owns |
|---|---|
| `core` | Mod entry point, registries, shared utilities, service locator, combat-state tracker |
| `config` | The single config file (`rift-common.toml`) with one section per system (enable toggle + tuning) |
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
| `world` | Rift dimension, chunk generator, zone layout, biomes, structures, weather, darkness, water sources, stashes, gas station tanks, living-world simulation |
| `vehicles` | Vehicle entities, physics, fuel, trunk, autopilot, roof mount and gunner seat, helicopters |
| `events` | Emission, psy fields, mutant migration and other world events |
| `story` | Main quest chain, labs progression, endings |
| `cutscenes` | Cutscene player (camera, subtitles, audio hooks), death cutscenes, death screen |
| `render` | Shared rendering pieces (post effects, overlays, light cone) used by other packages, so backend-sensitive code stays in one place |

### 2.3 Key building blocks
- **Player state:** NeoForge data attachments (`AttachmentType` with serialization and sync) for survival meters, fitness, plates, artifacts, cutscene history and so on. Attachments are synced server→client only.
- **Networking:** one `PayloadRegistrar` in `net`. Client→server packets are intents only, rate-limited and validated.
- **JSON content:** NeoForge datapack registries for content that clients must know (weapons, magazines, attachments, armor, plates, anomalies, artifacts, vehicles, mounts, difficulty profiles, cutscenes, dialogs). Reload listeners for server-only data (spawns, loot, quests, zones, simulation). Every loader validates and logs clear errors naming the file and field.
- **Difficulty profiles:** `data/rift/rift/difficulty/{tourist,drifter,veteran,rift_walker,dead_man}.json`, each a flat map of named levers (accuracy, reaction ticks, damage in/out, aggression, mutant density/speed, loot, prices, meter rates, jam chance, fuel price/refill, emission warning, strength gain/decay...). The active level and the lowest-used level are stored in world `SavedData`. Changes are allowed from the PDA and the pause menu, blocked during combat (any hostile alerted to a player within a configurable radius) and limited to once per in-game day.
- **Config:** one `ModConfigSpec` file with a section per system. NeoForge splits configs by side, so client-only options (HUD scale, cutscene skip/disable, head bob) live in the same file under a `[client]` section and are read on the client. I'll confirm at setup that one COMMON config can carry both cleanly; if not, the closest fit is one file per side, and I'll say so.
- **HUD:** registered GUI layers (`RegisterGuiLayersEvent`), vanilla hotbar/hearts/food/armor/XP layers disabled. Everything is drawn with `GuiGraphics`. Screen effects (blur, static, cracks, distortion, vignette, night vision) are post-effect chains defined in JSON plus textured overlays, which both Vulkan and OpenGL backends run.
- **RTL:** Hebrew already uses Minecraft's bidirectional text. Every custom screen lays out through `RtlLayout`, which mirrors anchors, alignment, progress bar direction and list columns when the current language is right-to-left. Bars that represent physical things (compass) are not mirrored.
- **Models and textures:** block/item models as vanilla JSON; entity models and animations in the vanilla `LayerDefinition`/`AnimationDefinition` format that Blockbench exports, with the `.bbmodel` sources kept in `art/models/`. No third-party animation library, so we don't depend on one being ported to 26.4. Textures come from a Java generator in `tools/texgen` (noise, rust, dirt, weathering, 32x), run by a Gradle task; output goes to a resource pack bundled in the mod, so hand-made art can replace any file later.
- **Living world:** an abstract server-side simulation on a graph of points of interest (camps, gas stations, hideouts, lairs). Squads exist as records that move and fight by rules; they become real entities only within a configurable radius of a player, and turn back into records when the player leaves.

### 2.4 Build checks (run by `./gradlew build`)
- `checkLang`: every key in `en_us.json` exists in `ru_ru.json` and `he_il.json` (and no extras); every translation key referenced in data JSON exists; values are not empty.
- `checkNoLiterals`: fails if code uses `Component.literal` for player-facing text (an allowlist covers debug commands and numbers).
- `checkNoRawGl`: fails if any source file imports `org.lwjgl.opengl` or calls `GlStateManager`/`RenderSystem` GL paths directly.
- Data validation GameTest: every JSON file loads with no errors.
- GameTests per phase where practical. The duel simulation is its own task (`./gradlew runDuelSim`) because it runs hundreds of fights; it prints the measured-vs-target table.

## 3. Phases

Each phase ends with: `./gradlew build` passing, GameTests where practical, all text in three languages, numbers from difficulty profiles, README.md and CHANGELOG.md updated, in-game test steps for you, and one commit. After phase 1, independent systems inside a phase may be built in parallel by subagents, but each phase is integrated, built and tested as one.

| # | Phase | Playable result |
|---|---|---|
| 1 | **Setup + localization + difficulty skeleton + HUD + core meters.** Gradle/MDG project, pinned versions, config, lang system with checks, RTL helper, difficulty profiles with raise/lower rules (PDA stub + pause menu button), new HUD replacing vanilla, health bar, stamina, fatigue, hunger, thirst, bleeding, radiation, basic drinks/food/meds | A survival world where the new HUD and meters work and difficulty can be changed |
| 2 | Movement + carry weight | Inertia, lean, head bob, footsteps, overload |
| 3 | Anomalies + detector + bolts + artifacts | Placeable/generated anomalies you can find and avoid |
| 4 | Rift dimension + zones + weather + darkness + flashlight/NVG + water sources | Enter the Rift through the checkpoint and explore five zones |
| 5 | Weapons + magazines + casings + jamming + grenades + LMG | Full gunplay with a test enemy |
| 6 | Armor/suits/gas masks + plates + attachments/upgrades | Protection systems and plate gameplay |
| 7 | Mutants (all 13) + dynamic spawning + mutant parts | Populated Rift |
| 8 | NPCs + dialogs + money + traders + PDA + workout parks & Strength | Camps, trade, quests, PDA map, training |
| 9 | Military perimeter + wanted level + bandit hideouts + stashes | Hostile human factions and raids |
| 10 | Emission + psy fields | World events |
| 11 | Living world simulation | Off-screen squads and territory changes |
| 12 | Vehicles + fuel + gas stations + autopilot + mounted MG + helicopters | Driving, fuel economy, turret gameplay |
| 13 | Underground labs + main story + 3 endings | Full quest chain |
| 14 | Death cutscenes + death screen | Cinematic deaths and stats |
| 15 | Duel-sim difficulty tuning + atmosphere + texture pass + translation review + polish | Balanced, finished mod |

Phase 1 is the largest foundation. If it's useful, I can split it into 1a (project, config, lang, difficulty, PDA stub) and 1b (HUD and meters) with a commit each.

## 4. Risks and how I'll handle them

| # | Risk | Mitigation |
|---|---|---|
| R1 | **NeoForge 26.4 is beta and the renderer just moved to Vulkan.** Render APIs may break between builds. | Pin exact versions; keep backend-sensitive code in `render`; log every API fix in CHANGELOG.md; only bump NeoForge between phases. |
| R2 | **Iris for NeoForge 26.4 doesn't exist yet,** and Iris works only on the OpenGL backend. | Write HUD/overlays and post effects so they don't depend on the world shader; test with Iris on the OpenGL backend once a NeoForge 26.4 build ships. Until then, shader compatibility can't be verified, and I'll say so in each phase report. |
| R3 | **This cloud environment can't build yet.** `maven.neoforged.net`, `libraries.minecraft.net` and `piston-meta.mojang.com` are blocked, and only Java 21 is installed (Java 25 must be downloaded by the Gradle toolchain). | You'll get a card to allow those hosts before phase 1. Without them I can't run `./gradlew build` here. |
| R4 | **No GPU here.** I can run the build, GameTests and a headless dedicated server, but can't look at the client (HUD, shaders, Vulkan vs OpenGL). | Client visuals are verified by you with the in-game test steps after each phase. I'll keep rendering code small and testable through GameTests where possible. |
| R5 | **Real flashlight light cone.** Minecraft has no dynamic lights. | Draw the cone as a post-effect using the depth buffer (works on both backends, no world light change, multiplayer-safe). Shader packs may override post effects, so with Iris on, fall back to a simpler overlay. |
| R6 | **Casing and belt-link volume.** An LMG fires two objects per shot; server entities for each would hurt multiplayer performance. | See open question Q2. |
| R7 | **Vehicle physics and sync** (suspension, mud, flipping, turret sway) inside Minecraft's entity system can jitter in multiplayer. | Server-simulated vehicles with client interpolation; driver input sent as intents; physics in fixed ticks; GameTests for fuel, damage and autopilot pathing. |
| R8 | **Duel-sim targets are statistical.** Bots in GameTests are slow, and win rates vary run to run. | 200+ fights per scenario on a flat arena, fixed seeds, tolerance of ±5 points; tune profile numbers only. |
| R9 | **Scope.** 31 features across 15 phases is a very large mod; later phases depend on earlier APIs being right. | Smallest playable thing first, stable service interfaces, and a working build at every commit. |
| R10 | **Translation quality.** I'll write natural Russian and Hebrew, but a native speaker should review before release, especially jokes, dialog and cutscene lines. | Phase 15 includes a full review pass; a glossary file keeps faction, mutant and item names consistent across languages. |
| R11 | **Originality.** The genre is strongly tied to one game series. | Original names, factions, lore and art from the start; a name glossary in `docs/glossary.md` that I check new content against. |

## 5. Open questions (defaults in bold; I'll proceed with these unless you say otherwise)

1. **Version:** MC **26.4.1 + NeoForge 26.4.1.3-beta** (newest), or MC 26.4.0 + NeoForge 26.4.0.34-beta?
2. **Casings and links:** **client-side physical objects** (they fall, bounce, make sound and stay for 5 minutes, but each client simulates its own; the server only says "a shot happened here"), or true server entities that every player sees in exactly the same spot (much heavier with LMGs and turrets)?
3. **Java package / group:** **`dev.craftstsinor.rift`**, or another name?
4. **Phase 1 split** into 1a and 1b with a commit each: **yes**.
