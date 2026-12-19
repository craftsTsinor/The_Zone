# The_Zone: full feature spec

This is the owner's original spec, copied verbatim (2026-12-18). PLAN.md turns it into architecture
and phases. Where PLAN.md records a later decision (versions, casings, package name), PLAN.md wins.
Each feature number maps to a phase in the "Process" list at the bottom.

---

You are building a Minecraft Java Edition mod: a gritty survival experience inspired by the STALKER genre (exclusion zone, anomalies, mutants, scavengers). All names, lore, models, textures, sounds and dialog must be ORIGINAL. Do not copy any assets, names, logos or text from the STALKER games. Real-world weapons may inspire designs, but use original names.

## Tech
- Target the LATEST Minecraft Java release: 26.4.x, with the latest NeoForge 26.4.0.x build (currently beta). Before starting, check the NeoForged maven / neoforged.net for the newest NeoForge 26.4 build and the newest ModDevGradle plugin, and use those exact versions.
- Java 25 (required since Minecraft 26.1). Gradle with ModDevGradle. Mod id: `the_zone`.
- Minecraft 26.x ships unobfuscated; use the official names directly.
- Rendering: Minecraft 26.4 uses Vulkan by default with OpenGL as fallback. All custom rendering (HUD, screen effects, blur, distortion, casings, vehicles, turrets, cutscenes) must go through Minecraft's/NeoForge's render abstraction. No raw OpenGL calls. Must work on both backends.
- Shader compatibility target: Iris for NeoForge 26.4.
- Since NeoForge 26.4 is still beta, pin exact versions in gradle.properties and note in README which build was used. If a NeoForge API breaks, fix it and log it in CHANGELOG.md.
- Modular code: one package per system (world, movement, survival, fitness, hud, weapons, armor, mobs, anomalies, npc, pda, vehicles, events, story, difficulty, cutscenes).
- Data-driven where possible (JSON for weapons, magazines, attachments, armor, plates, workout park stations, strength levels, dialogs, quests, anomalies, zones, spawns, loot, vehicles, vehicle mounts, fuel stations, difficulty profiles, cutscenes).
- One config file to toggle and tune every system.
- Multiplayer-safe: all game logic server-side, client only renders and sends input.

## Languages
- The game ships in three languages: English (en_us), Russian (ru_ru) and Hebrew (he_il).
- No hard-coded player-facing text anywhere: every item, block, mob, HUD label, PDA page, dialog line, quest, message, cutscene line and subtitle uses translation keys, with all three lang files kept complete. Dialog, quest and cutscene JSON reference translation keys, not raw text.
- Hebrew is right-to-left: use Minecraft's built-in bidirectional text support, and make every custom screen (HUD, PDA, dialog, trade, upgrade, training, difficulty and death screens) mirror its alignment correctly for RTL.
- Write natural, original text in each language (not machine-literal). English is the source; keep a script/check that fails the build if a key is missing in any language.

## Difficulty
Chosen when the world is created and stored per world. It can be RAISED or LOWERED at any time from the PDA or the pause menu, and takes effect immediately. It cannot be changed during combat (enemies alerted nearby), and there is a 1 in-game day cooldown between changes. The PDA and death screen show the current difficulty and the lowest difficulty used in this world. Every system reads its numbers from the active difficulty profile (JSON), never from hard-coded values.

Five levels, each with a cool original name and a short description in all three languages:
1. **Tourist** (Easy): you can do whatever you want without trying hard and kill everything. Enemies miss a lot and react slowly, you take little damage, loot is plentiful, prices are low, hunger/thirst/fatigue build slowly, jams are rare and emissions give long warnings.
2. **Drifter** (Normal): you can't walk around without fear anymore. Careless play gets you killed; you need cover, plates, meds and planning.
3. **Veteran** (Hard): three enemies with the same weapon as yours will very likely kill you. Enemies are accurate, flank, use grenades and suppress. Loot is scarce and prices are high.
4. **Zone Walker** (Very Hard): one enemy with the same gear as yours will almost surely kill you in a head-on fight. You survive only with ambushes, stealth, terrain and better gear.
5. **Dead Man** (Impossible): even an enemy with a worse rifle than yours will kill you head-on. Only perfect ambushes, preparation and luck keep you alive.

Tuning levers per profile: enemy accuracy, reaction time, damage dealt and taken (both ways), AI aggression and tactics, mutant density and speed, loot and stash quantity, trader prices, hunger/thirst/fatigue/radiation rates, jam chance, fuel prices and gas-station refill rate, emission warning time, strength gain and decay rates.

Validate with automated duel simulations (GameTests): a standard bot with the player's stats fights AI enemies head-on in open terrain. Target approximate player win rates:
- Tourist: 1 vs 3 equal gear > 80%
- Drifter: 1 vs 1 equal ≈ 65%; 1 vs 3 equal ≈ 25%
- Veteran: 1 vs 1 equal ≈ 45%; 1 vs 3 equal < 10%
- Zone Walker: 1 vs 1 equal < 10%
- Dead Man: 1 vs 1 against a WORSE-armed enemy < 10%
Print a table of measured vs target rates and adjust the profiles until they match.

## Features

### World
1. **New world, "The Zone" dimension**: entered through a checkpoint/portal structure. Custom world generation with distinct zones, each made of custom biomes:
   - Outskirts: overgrown fields, abandoned villages, checkpoints
   - Bog: swamp, heavy fog, rotting boats and huts
   - Rust Fields: industrial ruins, factories, rail yards
   - Ash Forest: dead burned forest, high radiation
   - The Core: final area, strongest anomalies
   Zones must NOT blend like vanilla biomes. Transitions are deliberate: ravines, rivers, walls/fences, fog banks, checkpoints. Each zone has its own fog color, sky tint, ambient sounds, radiation level and spawn table. Add designed structures: bunker hub, camps, labs, ruins, half-ruined outdoor workout parks, abandoned gas stations, military posts, roads connecting zones.
2. **Weather & darkness**: dynamic weather per zone: clear, rain, thunderstorm, dense fog. Affects visibility and sound. Nights and underground areas are truly dark, so a light source is needed.
3. **Underground labs**: dark multi-level dungeons under some zones. Locked doors opened with keycards or codes found in the world, the strongest mutants, the best loot. The deepest lab holds a psy-emitter tied to the story.
4. **Psy fields**: areas that drain a separate psy meter. Effects: screen warping, whispers, hallucinated enemies that vanish when hit. A psy-helmet protects. A full psy meter kills.
5. **Emission**: a random event every 2–4 in-game days. Warning via PDA/radio, rumbling, the sky turns red, and a HUD countdown (length depends on difficulty). Anyone not under solid cover (no sky access) dies, NPCs and mutants included; NPCs run for shelter. Afterwards new artifacts spawn and some anomalies move.
6. **Hidden stashes**: caches hidden in the world. Their location comes from looted bodies, PDAs or quest rewards and is marked on the PDA map.

### Player
7. **Realistic movement**: inertia (gradual acceleration/deceleration), head bob, lower jump, heavier fall damage, footstep sounds per surface, inventory weight slows the player (overloaded above the max carry weight from Strength), leaning (Q/E), no auto-jump.
8. **Stamina & fatigue**: stamina drained by sprinting, jumping and melee, regenerates when resting. Long-term fatigue builds over in-game hours; when high: slower movement, slower stamina regen, vignette and blurred vision. Sleep or energy drinks reset it.
9. **Hunger & thirst**:
   - Separate hunger and thirst meters. Thirst drops faster than hunger, and faster when sprinting, carrying heavy loads, training, in hot zones or near fire anomalies.
   - Drinks: bottled water, canned drinks, energy drinks (also reduce fatigue), vodka-like spirits (lower radiation a little but blur vision).
   - Water from rivers and swamps is contaminated: drinking it raises radiation and can cause sickness, unless purified with tablets or boiled at a campfire with a pot.
   - Dehydration: slower stamina regen, then blurred vision and dizziness, then health damage, then death.
10. **Workout parks & Strength**:
   - There are NO gyms and no coach. Instead, outdoor street-workout parks are scattered across the whole map: several per zone, more in the Outskirts and Rust Fields, rare in The Core.
   - The parks are half-ruined: rusty and bent bars, broken benches, overgrown grass, debris around. Some stations are broken and can't be used; each park has a different mix of working ones.
   - Stations: pull-up bars, parallel bars (dips), push-up bars, monkey bars, sit-up benches, hanging rings. Each has its own animation.
   - Parks are outdoors and unsafe: mutants wander in, some parks are near anomalies or bandit hideouts, and there is no cover during an emission. Training there is a real risk.
   - Equipment can't be bought, crafted or moved; training happens only at these parks. Discovered parks are marked on the PDA map.
   - Training: use a working station to start a rhythm mini-game (press the key in time with a moving marker). Every rep costs stamina and adds fatigue, hunger and thirst. A missed rhythm costs extra stamina.
   - A session counts only if the player trains WITHOUT stopping for a set time (default: about 3 real minutes, configurable). Stopping early, running out of stamina or getting hit resets the session.
   - A completed session gives Strength XP. Training on consecutive in-game days builds a streak that multiplies gains (up to x2). A second session on the same day gives little. Training while starving, dehydrated or exhausted gives nothing. Sleep is needed for gains to count.
   - Day after training: mild muscle soreness (slightly slower stamina regen).
   - Not training for several days slowly lowers Strength XP, never below the base level.
   - Strength levels 0–10. Each level raises the max carry weight (default base 30 kg, up to 60 kg at level 10) and slightly reduces the handling penalty of heavy weapons like the light machine gun.
   - The PDA shows Strength level, progress, streak and current max carry weight. Gain and decay rates come from the difficulty profile.
11. **Health**: replace vanilla hearts with a health bar. Bleeding (stopped with bandages), radiation (accumulates, damages over time, treated with anti-rad meds), medkits with use time. No free regen from full hunger.
12. **Armor & suits**: slots for suit and helmet/gas mask. Each piece has protection values (ballistic, radiation, fire, electric, chemical, psy), weight and durability. Tiers from a leather jacket up to a heavy exoskeleton (no sprint). Gas masks use consumable filters and show a mask overlay that cracks when damaged.
13. **Armor plates (battle-royale style)**:
   - A plate carrier vest slot holds up to 3 armor plates (higher-tier vests: more plates or stronger plates).
   - Incoming bullet and melee damage hits the plates first; each plate has its own HP and shatters with a distinct sound and screen crack effect when depleted. Only then does damage reach health. Plates do not stop radiation, anomalies or psy.
   - Inserting a plate takes about 1.5 seconds with an animation, slows you while doing it, and is interrupted by sprinting. A key inserts plates one by one; holding it inserts until full.
   - Plates are bought, looted from bodies and stashes, and dropped by soldiers. Plates stack in the inventory and have weight.
14. **Flashlight & night vision**: head flashlight with a real light cone; night vision device with battery and a green overlay.
15. **HUD**: remove vanilla hotbar/hearts/hunger. Minimal military-style HUD: bottom-left bars (armor plates as a segmented bar, health, stamina, radiation, psy), status icons (bleeding, radiation, hunger, thirst, fatigue, overloaded, sore muscles), bottom-right weapon + rounds left in current magazine/belt + spare count + barrel heat for machine guns, compass strip on top, desaturated palette, screen effects (damage flash, plate-break crack, radiation static, dehydration blur, low-health heartbeat). Fuel gauge and speed when driving; turret ammo and heat when on a mounted gun; rhythm marker and session timer while training.
16. **PDA**: an item that opens a full screen with: map (explored areas, markers, stashes, known gas stations, clean water sources, workout parks, restricted military areas), quest log, messages (radio chatter, emission warnings), faction reputation, Strength stats, current and lowest-used difficulty (with the change option), and an encyclopedia of discovered mutants, anomalies and artifacts.

### Combat
17. **Weapons**: raycast firearms with recoil, spread, aim-down-sights zoom, animated reload, durability. Start with pistol, assault rifle, shotgun, light machine gun, plus a knife. New weapons must be addable via JSON only.
   - **Magazines, not loose ammo**: ammo is bought, found and looted only as full magazines (an item per weapon type, storing its round count). Reloading inserts a fresh magazine; the old magazine and ANY rounds left in it are discarded and permanently lost.
   - **Shell casings**: every shot ejects a physical casing entity from the weapon's ejection port. It falls, bounces, makes a sound and stays on the ground. For performance: configurable max casings per area and despawn time (default 5 minutes).
   - **Jamming tied to condition**: jam chance grows as durability drops. Below ~20% it jams often; a broken weapon (0%) jams almost every shot. Clearing a jam takes a key press and an animation. Repair with repair kits or at a technician NPC.
   - **Attachments & upgrades**: scopes, suppressors, grips, extended magazines. Technician upgrade trees (accuracy, recoil, reliability, fire rate) that cost money and parts.
   - **Light machine gun** (original name and model, inspired by a modern belt-fed LMG with a soft ammo pouch, bipod and vertical foregrip):
     - Ammo comes as full belt pouches (e.g. 150 rounds), bought and looted like magazines. Swapping a pouch discards any rounds left in it.
     - Every shot ejects both a casing AND a belt link, which stay on the ground like casings.
     - Bipod: deploy with a key when prone/crouched or resting on a block edge. Deployed = very low recoil and high accuracy, but you can't move. Hip-fire and firing while moving = heavy recoil and wide spread.
     - Barrel overheating: long bursts heat the barrel (shown on the HUD). Too hot = more spread, faster wear, and a forced stop to cool down. A spare barrel item allows a quick barrel swap.
     - Very heavy: big weight penalty (reduced a little by Strength), slow aim-down-sights, long reload animation (open cover, lay the belt, close).
     - High fire rate and high durability wear; condition-based jamming applies.
     - Rare and expensive: sold only by high-reputation traders, carried by elite hostile squads.
18. **Grenades**: frag and smoke, with cooking and a throw arc.

### Creatures & anomalies
19. **Mutants** (all original designs and names), each with its own AI behavior:
   - Blind dog packs with an alpha leader; killing the alpha makes the pack scatter.
   - Armored boar-like charger.
   - Invisible creature, visible only up close as a shimmer; drains health in melee.
   - Psychic mutant that distorts the screen and can make the player stumble.
   - Zombified scavengers that shoot badly and mumble.
   - Leaper: an agile twisted ex-human that crawls on walls and leaps from rooftops.
   - Bog lurker: hides under swamp water and drags victims down.
   - Rat swarms that pour out of ruins and labs; fire and grenades scatter them.
   - Mutant crow flocks that dive at players in open fields.
   - Stomper: a huge slow brute whose ground slam sends a shockwave that knocks players over and damages vehicles.
   - Mimic: imitates NPC voices and calls for help to lure players into ambushes.
   - Spark wraith: an electric entity in labs and ruins that throws loose objects and short-circuits flashlights and night vision.
   - Burrower: moves under the ground, visible only by shaking dirt, and bursts out under its prey.
   - **Dynamic random spawning**: per-zone spawn tables in JSON (which mutants, pack sizes, weights). Random roaming packs, more and stronger spawns at night, lairs that respawn mutants over time, rare random events (e.g. a mutant migration crossing the zone). No spawns inside safe camps, despawn when far from players, configurable density caps scaled by difficulty.
   - **Mutant parts**: killed mutants can be cut with a knife for parts that traders buy, each species with its own part and price.
20. **Anomalies**: gravity (pull/crush), fire, electric, acid. Nearly invisible, revealed by particles, heat distortion and sound. Detector item that beeps faster when close. Throwable bolts to trigger them safely. Anomalies spawn artifacts: worn in a belt slot, each with a buff and a drawback.

### People
21. **NPCs you can talk to**: human NPCs in camps, with factions and reputation. Dialog GUI with branching options defined in JSON. Roles: trader (buy/sell, sells magazines, armor plates, food and water), technician (repairs and upgrades weapons, armor and vehicles, installs vehicle gun mounts), quest giver (fetch/kill/escort quests), ambient campers. Hostile faction NPCs use guns with the same magazine and jamming rules.
22. **Military (perimeter soldiers)**:
   - To the military, every person inside the Zone is a criminal trespasser.
   - Soldiers guard the outer perimeter fence, checkpoints and restricted military areas (posts, bases, crash sites).
   - Entering their area: a loudspeaker warning and a few seconds to leave, then they shoot to kill. Inside restricted areas there is no warning.
   - They are well-armed: rifles, machine guns, armor plates, grenades, sometimes armed vehicles and helicopter support. They patrol, flank and call reinforcements.
   - Killing soldiers raises a "wanted" level: more patrols and helicopters hunting the player for a while.
   - The only way to pass peacefully: a rare forged pass from a smuggler quest, which works for a limited time and only at checkpoints.
   - Soldier bodies are a good source of magazines and armor plates, at high risk.
23. **Bandit gangs**: hostile bandit groups that hold specific locations (hideouts in ruins, bridges, farms, tunnels, gas stations). Each hideout has guards with patrols and a leader. The player can raid them: loot bodies (magazines, money, plates, gear) and a hideout stash with richer loot (money, magazines, meds, sometimes an artifact). Hideouts get re-occupied after some in-game days. Raiding bandits raises reputation with friendly factions.
24. **Living world simulation**: NPC squads, soldiers and mutant packs exist in an off-screen simulation. They travel between points of interest, fight each other, take over and lose camps and gas stations, all without the player. They become real entities when a player comes near.
25. **Money**: an in-game currency used by traders, dropped by NPCs and found in stashes.
26. **Atmosphere**: campfires where NPCs tell original jokes and stories, play guitar/harmonica, ambient radio chatter on the PDA. All text written originally, in all three languages.

### Vehicles & air
27. **Vehicles** (an addition not in STALKER): off-road 4x4, old van/truck, motorcycle.
   - Hard to get: found wrecked in a few fixed locations and must be repaired with rare parts at a technician, or bought for a huge price.
   - Fuel: every vehicle burns fuel per distance. Fuel canisters from traders are rare and VERY expensive. Fuel gauge on the HUD.
   - **Gas stations**: abandoned gas stations along the roads are the other fuel source. Each has a limited underground tank that refills slowly over in-game days (faster after an emission). Pumps work only after restoring power with a generator or by using a slow hand pump. Stations are dangerous: often held by bandits, sometimes by soldiers or mutant lairs, and some have anomalies nearby. Known stations and their approximate fuel level appear on the PDA.
   - Physics: inertia, suspension, getting stuck in mud and swamps, flipping over. Damage from bullets, mutants and anomalies (electric kills the engine, gravity can flip the car). Repairable. Trunk storage.
   - **Autopilot mode**: pick a destination on the PDA map; the vehicle drives itself along roads at moderate speed, avoids anomalies the player has already detected, and stops on obstacles or threats. Any driving input cancels it. While on autopilot the player can shoot from the window or man the mounted gun.
   - **Mounted machine gun** (4x4 and van/truck only):
     - A technician installs a roof ring mount for money + rare parts; then the player places their own light machine gun on it. The gun can be removed and carried again.
     - A separate gunner seat: 360° rotation with limited elevation, third-person-style turret camera with first-person sights option.
     - Uses the same belt pouches, taken from the player's inventory or the vehicle trunk; same discard-on-swap rule, casings and links fly off the vehicle.
     - Mounted = no bipod needed and low base recoil, but the vehicle's movement adds sway; barrel overheating and jamming still apply.
     - The gunner is exposed: enemies prioritize them, armor plates matter, and the gun can be damaged.
     - Multiplayer: one player drives, another shoots. Single player: switch seats while stopped or while on autopilot.
     - Hostile elite squads and soldiers may also drive armed vehicles.
28. **Military helicopters**: helicopters patrol over restricted areas and attack players they spot, more often when the wanted level is high. Crashed helicopter wrecks are loot points.

### Death
29. **Death cutscenes**: every death plays a short cinematic (5–10 seconds) before the death screen.
   - **Killed by a human** (bandit, soldier, hostile faction): third-person camera. The wounded player is on the ground or on their knees and begs for their life; the killer answers in character, raises the weapon and fires anyway. Bandits mock, soldiers are cold and official, fanatics speak like a cult. Make at least 10 different variants, each with its own begging lines (e.g. offering money, saying they have a family, promising to leave the Zone) and its own killer reply. Cut to black exactly on the gunshot: sound only, no gore, no visible impact.
   - **Other causes** get their own short cutscenes, 1–2 variants each: mutants, anomalies, emission, radiation, thirst/hunger, psy field, falling, vehicle crash. All non-graphic.
   - The variant is picked by the killer's faction and the cause, never the same one twice in a row.
   - Subtitles in all three languages; voice lines optional (leave hooks for audio files).
   - Skippable with a key after the first time each variant is seen; can be fully disabled in the config.
   - Multiplayer: only the dying player sees it; respawn waits until it ends or is skipped.
   - Death screen afterwards: cause of death, killer, days survived, kills, money earned, Strength level, current and lowest-used difficulty.

### Story & look
30. **Main story**: a quest chain that leads to The Core and reveals what created the Zone, with 3 endings based on the player's choices and faction.
31. **Realistic look**: 32x gritty, desaturated resource pack for all custom blocks and the vanilla blocks used in the Zone. Generate textures procedurally with a script (noise, rust, dirt, weathering) so hand-made art can replace them later. Models in Blockbench-compatible format so they can be replaced by better ones. Stay compatible with shader packs.

## Process
- First explore, then write PLAN.md (architecture, phases, risks). Wait for my approval before coding.
- Build in phases, smallest playable thing first:
  (1) setup + localization system (en/ru/he) + difficulty profiles skeleton with raise/lower + HUD + health/stamina/fatigue/hunger/thirst
  (2) movement + carry weight
  (3) anomalies + detector + artifacts
  (4) Zone dimension + zones + weather + darkness + flashlight/night vision + water sources
  (5) weapons + magazines + casings + jamming + grenades + light machine gun
  (6) armor/suits/gas masks + armor plates + attachments/upgrades
  (7) mutants (all types) + dynamic spawning + mutant parts
  (8) NPCs + dialogs + money + traders + PDA + workout parks & Strength
  (9) military perimeter + wanted level + bandit hideouts + stashes
  (10) emission + psy fields
  (11) living world simulation
  (12) vehicles + fuel + gas stations + autopilot + mounted machine gun + helicopters
  (13) underground labs + main story + endings
  (14) death cutscenes + death screen
  (15) difficulty tuning with duel simulations + atmosphere + textures + full translation review + polish
- Every phase must ship its text in all three languages and read its numbers from the difficulty profiles.
- After phase 1, you may use subagents for independent systems in parallel, but integrate, build and test one phase at a time.
- After each phase: `./gradlew build` must pass, add GameTests where practical, give me in-game test steps, and commit with a clear message.
- Keep README.md (controls, config, languages, difficulty levels, training) and CHANGELOG.md updated.

## Decisions made after the spec (see PLAN.md section 5)
- Minecraft 26.4.0 with NeoForge 26.4.0.34-beta (not 26.4.1).
- Casings and belt links are client-side physics objects: they fall, bounce, make a sound and disappear after the configured time.
- Java package `dev.craftstsinor.thezone`.
- Phase 1 is split into 1a (done) and 1b (HUD and meters).
- Every deliverable (code or plan) is reviewed by a fresh cold agent before hand-over.
- Plan revised 2026-12-19 (PLAN.md section 5, item 5): phases 4, 7, 8, 12 and 15 are split into smaller steps, PRs are stacked with linear history, and play-tests come with instructions in three languages.
