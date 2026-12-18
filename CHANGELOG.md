# Changelog

## 0.3.0: phase 2, realistic movement and carry weight (2026-12-18)

Built on the same pinned versions as 0.1.0 (Minecraft 26.4, NeoForge 26.4.0.34-beta, ModDevGradle 2.0.151, Java 25).

### Added
- Inertia: the movement keys ramp up over 6 ticks and down over 4 (a full pack doubles the ramp-up). Runs on the
  client on the movement input, with the server's numbers; off while swimming, climbing, riding or flying.
- Lower jump (jump strength x0.9, about 1.05 blocks) and no auto-jump.
- Heavier falls: safe fall distance 2.5 blocks, and fall damage multiplied by the new difficulty lever
  `fall_damage_mult` (1.0 / 1.35 / 1.6 / 1.8 / 2.0) and by a heavy load.
- Head bob on top of vanilla view bobbing, stronger with a heavy pack (`[client] headBob`).
- Rift footsteps: nine surfaces (dirt, grass, gravel, stone, wood, metal, sand, snow, mud), four original
  synthesized variants each (`tools/soundgen/footsteps.py`). Quiet when crouching, loud when sprinting or loaded.
  Block-to-surface mapping is the data map `rift:footstep_surface`; unmapped blocks keep vanilla steps.
- Carry weight: item weights are the data map `rift:weight` (synced to clients, so tooltips show them);
  containers count their contents. Max carry weight 30 kg at Strength 0, 60 kg at 10 (phase 8 plugs Strength in
  through `MovementService.setStrengthLevelSource`). Above half the max: slower, thirstier, louder, harder falls.
  Above the max (overloaded): much slower, no sprinting, low jump.
- Leaning on Z / C: the camera tilts and moves sideways (stopped by walls), slower walking, no sprint. The server
  validates the request and works out the real eye position (`MovementService.eyePosition`, for phase 5 weapons);
  other players see the body tilt.
- Load line above the inventory, weight in item tooltips, and the overloaded status icon on the HUD.
- Config section `[movement]` (toggle and all tuning); the server sends its movement settings to each client.
- GameTests: item weights (data map, defaults, container contents), carry capacity by Strength, the load curve,
  overload effects, lower jump and real fall damage, inertia math, leaning (walls, rate limit, sprint), footstep
  surfaces, heavy-load thirst.

### NeoForge / 26.4 notes
- NeoForge has a camera angle event but no camera position event, so the sideways lean uses a small client mixin
  on `Camera.alignWithEntity` (`require = 0`: if a future build renames it, leaning still tilts the view instead of
  crashing). Footsteps use a mixin at the head of `Player.playStepSound`. First mixins in the mod (`rift.mixins.json`).
- First access transformers (`META-INF/accesstransformer.cfg`): `ClientInput.moveVector` (inertia),
  `LocalPlayer.autoJumpEnabled` (vanilla re-reads the option every tick) and `AbstractContainerScreen`
  `leftPos`/`topPos`/`imageWidth` (load line placement).
- 26.4 key codes are USB HID usages (`InputConstants.KEY_Z` = 29); key categories are `KeyMapping.Category`
  records registered with `RegisterKeyMappingsEvent.registerCategory`.
- `PoseStack.mulPose` takes a matrix now; use `PoseStack.rotate(Quaternionfc)`. Player render states carry the
  entity id (`AvatarRenderState.id`).
- Network protocol version bumped to 2 (new payloads `movement_settings`, `lean`).

### Fixed after cold review
- Lean packets are rate-limited per second (10) instead of by a 2-tick gap, so switching Z to C quickly isn't lost;
  the client also resends a lean the server didn't get after 4 ticks instead of 10.
- The lean camera shift is level and sideways (world space), the same path the server checks for walls, instead of
  following the tilted camera down.
- Double-tap-forward sprint works with inertia (vanilla now sees the real keys from the last tick).
- Head bob fades out in the air instead of snapping off when you leave the ground.

### Choices made without the owner (overnight)
- Lean keys default to Z and C instead of the spec's Q and E, which are vanilla drop and inventory.
- Lean is hold-to-lean (not a toggle). Leaning slows you by 30% and blocks sprinting.
- Overloaded jump is about 0.76 blocks: you can't climb full blocks until you drop weight.
- Default weights: unlisted items 0.1 kg, unlisted block items 0.4 kg; a stack of 64 stone weighs 96 kg on purpose.
- Fall damage scales with difficulty (new lever), the other movement numbers are config tuning.
- Rift footsteps replace vanilla step sounds for the mapped surfaces only, and only for players (mobs keep theirs).
- Head bob respects vanilla's View Bobbing switch (off there means off here, for motion-sick players).

### Known limits
- While leaning, the crosshair, block outline and block use still work from your upright eyes; only the view moves.
  Phase 5 weapons will shoot from the leaned eye position (`MovementService.eyePosition`).
- Inertia and no auto-jump run on the client, like all vanilla player movement; a modified client could skip them.
- Other players' lean tilt eases once per tick, so it can look slightly steppy.

### Not verified here
- Client visuals (lean camera and tilt direction, head bob, inventory line, footstep sound quality) can't run in
  this headless environment; see the in-game test steps.

## 0.2.0: phase 1b, HUD and survival meters (2026-12-18)

Built on the same pinned versions as 0.1.0 (Minecraft 26.4, NeoForge 26.4.0.34-beta, ModDevGradle 2.0.151, Java 25).

### Added
- Survival meters stored as a synced player attachment (`rift:survival`): stamina, fatigue, hunger, thirst,
  radiation and bleeding (levels 0 to 3). Everything runs on the server; the client only draws.
- Vanilla food is replaced: the vanilla food level is held at 17, so there is no free health regeneration
  from a full stomach, and vanilla food feeds the Rift hunger meter instead (5 hunger per food point).
- Stamina: sprinting, jumping and melee cost stamina. At 0 you can't sprint until it is back to 30
  (blocked the vanilla way, by dropping the vanilla food level to 6, so the client itself refuses to sprint).
- Fatigue builds while awake and faster when sprinting. High fatigue slows you, slows stamina refill,
  darkens the screen edges and, near full, blurs your vision. Sleeping through the night or energy drinks reset it.
- Thirst drains faster than hunger and much faster when sprinting. Dehydration: slower stamina refill,
  then blurred vision and dizziness, then damage until death.
- Bleeding from creature and projectile hits; light bleeding stops by itself after a minute, heavier bleeding
  needs a bandage or medkit. Radiation hurts from 25, faster as it rises; no natural decay.
- New damage types `rift:dehydration`, `rift:bleeding`, `rift:radiation` with death messages (for the death
  cutscenes in phase 14). They bypass armor and shields.
- Nine items: Bottled Water, Canned Lemonade, Voltline Energy Drink, Grey Birch Spirit, Canned Stew, Army Crackers,
  Bandage, Field Medkit (4 s use time), Rad-Purge Tablets. Their effects are data:
  `data/rift/rift_consumable/*.json`, which also gives vanilla milk, honey and water bottles thirst values.
  A vanilla water bottle counts as raw water: it adds radiation and can make you sick.
- Rift HUD replacing vanilla hearts, food, armor and hotbar: bars bottom-left (health, stamina, radiation, armor),
  status icons (bleeding, radiation, hunger, thirst, fatigue), compact hotbar, held item bottom-right, compass strip
  on top (boss bars move below it). Mirrors left/right in Hebrew; the compass is not mirrored.
- Screen effects: damage flash, low-health heartbeat (an original synthesized sound) with a red pulse, radiation
  static, fatigue vignette, dehydration tint, blurred vision (the game's own menu blur, only when no screen is open).
- Config sections `[survival]` (toggle and all base rates) and `[hud]` (toggle, compass, numbers, effects, blur,
  low-health mark). Hunger, thirst, fatigue and radiation rates are multiplied by the difficulty profile.
- `/rift survival <meter> [value]` and `/rift survival reset` for operators, to test meters and the HUD.
- Placeholder textures drawn by `tools/texgen/phase1b_placeholders.py` and the heartbeat by
  `tools/soundgen/heartbeat.py`; phase 15's texture pass can replace them.
- GameTests: rates follow difficulty, hunger and thirst drain (thirst faster, sprint costs more), stamina
  exhaustion and recovery, radiation damage, bleeding and bandages, every consumable, no free regeneration,
  dehydration damage, fatigue slowdown.

### Fixed after cold review
- Water and meds can now be crafted (bottled water, bandage, field medkit, Rad-Purge), so raw water and radiation
  aren't a one-way trap before traders and loot exist; raw water now adds less radiation (2) and sickens less often.
- Bleeding, radiation and dehydration damage ignore Protection, Resistance and damage cooldown, and leave no
  invulnerability window behind (so they neither eat nor get eaten by real hits).
- Sleep resets fatigue on any full night's sleep (also with the daylight cycle off), not only when time skips.
- Crouch-walking no longer refills stamina at the resting rate.
- Fatigue blur mark, dizziness and dirty-water sickness numbers moved to `[survival]` config; the server tells the
  client when fatigue blur applies.
- The HUD keeps vanilla food and hides Rift meters when the server runs with survival off.
- Health bar shows poison, wither, freezing and absorption; the hotbar attack indicator is back.
- Meds no longer replay their sound every few ticks while in use.
- Translation fixes (Hebrew compass points, medkit name, gender-neutral command text; "Water"/"Food" meter names).

### Choices made without the owner (overnight)
- Dying resets all meters (radiation included).
- Screen effects are textured overlays plus the game's menu blur instead of JSON post-effect chains (PLAN 2.3):
  simpler, and safe on both backends. Post chains can come later where an effect needs one (psy distortion, phase 10).
- Psy and armor-plate bars are not drawn yet: the psy meter arrives in phase 10, plates in phase 6. The overloaded and
  sore-muscle icons arrive with carry weight (phase 2) and training (phase 8).
- Vanilla's XP bar, air bubbles and mount health are kept (they have no Rift replacement yet).
- The bottom-right panel shows the held item until weapons (phase 5) turn it into the ammo panel.
- Clean water sources, purification tablets and boiling are left to phase 4 (water sources); until then the only
  raw water is the vanilla water bottle.
- Peaceful mode keeps vanilla's own peaceful regeneration (the Rift is not meant for Peaceful).

### NeoForge / Minecraft API notes
- `Mth.clamp` is gone in 26.4; use `Math.clamp`.
- Brigadier argument types must be Minecraft's wrappers (`net.minecraft.commands.arguments.IntegerArgument`);
  raw `IntegerArgumentType`/`FloatArgumentType` crash command tree building.
- HUD layers are `HudLayer.render(GuiGraphicsExtractor)`; vanilla layers are hidden with `wrapLayer`.
  `GuiGraphicsExtractor.blurBeforeThisStratum()` allows one blur per frame, so the HUD blurs only with no screen open.
- `LivingDamageEvent.Post` has `getHealthDamage()` (no `getNewDamage()`).
- Players count as invulnerable until their client reports "loaded"; GameTests call `connection.markClientLoaded()`
  on fake players.

## 0.1.0: phase 1a (2026-12-18)

Built on Minecraft 26.4, NeoForge 26.4.0.34-beta, ModDevGradle 2.0.151, Java 25.

### Added
- Project setup from the official NeoForge 26.4 ModDevGradle template, mod id `rift`, package `dev.craftstsinor.rift`.
- Single config file `config/rift.toml` (sections: difficulty, combat, client).
- Languages: English, Russian and Hebrew, all complete.
- Build checks run by `./gradlew build`: `checkLang` (missing or empty keys, keys referenced from data JSON),
  `checkNoLiterals` (no `Component.literal` text) and `checkNoRawGl` (no direct OpenGL calls).
- `RtlLayout` helper so custom screens mirror in right-to-left languages.
- Five difficulty levels (Tourist, Drifter, Veteran, Rift Walker, Dead Man) with JSON profiles of 21 levers.
- Per-world difficulty state: current level, lowest level used, last change time.
- Difficulty rules: change blocked in combat and limited to once per in-game day; operators only on servers.
- Difficulty choice screen on the world owner's first join; change screen from the PDA and the pause menu.
- PDA item with a first page (difficulty); other pages come in phase 8.
- Combat tracker (hostile targeting you nearby, or hit by a living attacker recently).
- GameTests: profiles complete, profiles ordered by difficulty, change rules, lowest-used tracking, combat detection.

### Fixed after cold review
- PDA panel no longer covers its own button (26.4 layers later draws above earlier widgets).
- First difficulty choice keeps an already-played default level as "lowest used", and is blocked in combat.
- Permission changes (`/op`) and config reloads re-sync the client, so PDA and pause buttons update.
- Pause-menu button refreshes its label right after a change.
- Combat now also counts nearby players being hunted; difficulty requests are rate-limited.
- First-choice screen has "Decide later"; a second operator choosing gets a clear message.
- `checkLang` also checks keys written in Java and the name/description keys of every difficulty profile;
  `checkNoRawGl` also bans `RenderSystem`. `RtlLayout` moved to `lang/client`.
- Added CONTRIBUTING.md with the rules every phase follows.

### NeoForge / Minecraft API notes
- 26.4 renamed screen rendering to `extractRenderState(GuiGraphicsExtractor)`; screens are opened with
  `Minecraft.gui.setScreen(...)`; entity types moved to `EntityTypes`.
- Config type `ModConfig.Type.LOCAL` is used for the single config file.
- Fake players in GameTests start invulnerable and are ignored as mob targets; tests turn that off.
