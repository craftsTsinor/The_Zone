# Working on The_Zone

Rules for every step. Read PLAN.md (sections 2, 3 for your step, and 6) before starting.

## Code layout
- Package per system under `dev.craftstsinor.thezone.<system>` (see PLAN.md 2.2). Client-only code goes in a
  `client` subpackage (`<system>/client`), and common code must never import client classes.
- Register a system's items/blocks/entities in its own `<System>Registries` class and call its `register(modBus)`
  from `core/TheZone.java` (one line). `core/ZoneRegistries` holds only shared entries (PDA, creative tab).
- Talk to other systems through small static service classes (like `DifficultyService`), not their internals.

## Rules that the build enforces (`./gradlew build`)
- Every player-facing text is a translation key in `assets/the_zone/lang/{en_us,ru_ru,he_il}.json`. Add the key to
  all three files in the same commit. Data JSON fields holding a key end in `_key`.
- No `Component.literal` for player-facing text.
- No OpenGL or `RenderSystem` calls: use `GuiGraphicsExtractor`, render pipelines, post-effect chains and
  NeoForge render events, so both Vulkan and OpenGL work.

## Rules the build can't enforce
- **Numbers come from the difficulty profile** (`DifficultyService.value(server, DifficultyLever.X)`) when they
  change with difficulty, or from `config/the_zone.toml` when they're a toggle or technical tuning. Never hard-code.
  New levers: add to `DifficultyLever` and to all five `data/the_zone/difficulty/*.json`, keeping harder levels
  harder (the `difficulty_profiles_ordered` GameTest checks the main ones).
- **Server-authoritative.** The client sends intents through payloads in `net/`; the server validates and rate-limits.
  Use `ZoneSend.toPlayer` for server-to-client packets.
- **RTL.** Custom screens position everything through `lang/client/RtlLayout`.
- **In 26.4, draw order is layer order:** draw panel backgrounds before `super.extractRenderState(g)` so widgets stay on top.
- Write natural text in each language; keep names consistent with existing keys.
- All names, lore and art are original. Nothing from the STALKER games.

## Finishing a step
1. `./gradlew build` and `./gradlew runGameTestServer` pass. Add GameTests for new logic. From step 4a on, a
   dedicated server also boots and stops cleanly (`runServer` with a time limit).
2. Update README.md (your system's section) and add a CHANGELOG.md entry at the top, including any NeoForge
   API change you had to work around. Set `mod_version` to the step's version in PLAN.md section 3.
3. A fresh (cold) agent reviews the diff and the PR body (checklist and the three-language play-test
   instructions) against docs/SPEC.md; fix what it confirms.
4. Commit with a clear message and open the step's PR on the stack (PLAN.md 6.2): no merge commits, ever.
   Once the PR has its number N, end every commit subject in it with ` (#N)` (PLAN.md 6.2), so each commit on
   `main` links to its PR.
5. The PR body has the acceptance checklist (every SPEC bullet of the step plus its rows from PLAN.md 2.6) and
   says "Play-test: required" or "not required" as PLAN.md section 3 marks it. If required, it has play-test
   instructions in English, Hebrew and Russian (PLAN.md 6.4), starting with whether a new world is needed.
6. If the step changes a stored format, bump that data's `data_version` (PLAN.md 2.5).
7. If the step needs a system built later, ship the hook from PLAN.md 2.6, never drop the feature silently.

## 26.4 API notes
- Screens: `extractRenderState(GuiGraphicsExtractor)`, open with `Minecraft.getInstance().gui.setScreen(...)`.
- HUD: `RegisterHudLayersEvent`, `VanillaHudLayers`. Entity types: `EntityTypes.*`. Saved data: `SavedDataType` with a codec.
- GameTests: add a function in `core/test/ZoneGameTests` (or a per-system test class registered the same way).
  Fake players start invulnerable, so turn that off before using them as mob targets.
