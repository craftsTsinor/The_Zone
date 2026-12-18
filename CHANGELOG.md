# Changelog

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
