# Changelog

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
