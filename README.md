# Grail Trial

A free ability test mod for Minecraft Java (Fabric). Right-click the **Holy Grail**, bind any
**Servant**, then cast their whole kit from an **ability wheel**. Variants are flattened: Artoria has
both *Excalibur* and *Excalibur Morgan* as ordinary abilities, no form switching.

Targets **Minecraft 26.2**, Fabric Loader 0.19+, Fabric API, Java 25. Works with **Essential**
(it is a normal Fabric mod; Essential is a client-side mod and does not conflict). Jar size is
under 3 MB, far below the 1 GB limit.

## Playing

| Action | Default key | Notes |
|---|---|---|
| Choose a Servant | Right-click the Holy Grail (or `G`) | Double-click a card or press Enter to bind |
| Ability wheel | `R` | Click a slice, or press `1`-`8`. `R`/Esc/right-click closes |
| Quick-cast slots 1-6 | `Z X C V B N` | Slots 7-8 unbound by default |
| Commands | `/grail`, `/grail undo`, `/servant <id>` | `/servant` still requires holding the Grail |

**Every key is rebindable** in Options > Controls > Key Binds > *Grail Trial*.

### What abilities look like (v1.1)

Effects are real objects in the world, not particle puffs: giant glowing beams built from stacked
display entities, spinning magic circles, shockwave rings, floating swords, boulders, black holes and
star bursts, plus **real destruction**: beams carve trenches, slams and blasts leave craters, blocks are
thrown as tumbling debris. Everything is vanilla display entities with built-in interpolation, so it renders
for every player with no client-side mod code. Screen shake, white-outs and cinematic bars play for nearby players.

* Safe by design: chests, spawners and anything with a block entity are never destroyed; bedrock and fluids neither.
* `/grail undo` puts back what *your* abilities destroyed (`/grail undo 3` = last 3 destruction events).
* Config (`config/grailtrial.json`): `blockDamage` (false = visuals only), `maxBlocksPerCast`,
  `restoreSeconds` (destroyed terrain regrows after N seconds, 0 = permanent), `debris`, `cameraShake`.
* If effect entities are ever left behind: `/grail clear`.

Roster (14): Artoria, Mordred, Nero, Musashi (Saber) - Gilgamesh, Emiya (Archer) - Cu Chulainn,
Scathach (Lancer) - Medusa (Rider) - Medea, Merlin (Caster) - Hassan (Assassin) - Heracles
(Berserker) - Jeanne (Ruler). 5-7 abilities each, every one with its own generated icon.

## Multiplayer / Essential

* **Everyone who joins must have the mod** (custom packets). Install it on the host and on each guest.
* The server decides everything: Servant, cooldowns, damage. Clients only send "I pressed slot 3",
  so a modified client cannot cheat.
* Effects are server-side display entities, so all players see every cast.
* Host an Essential world as usual: the integrated server runs the mod. Config lives in the host's
  `config/grailtrial.json` (PvP on/off, damage and cooldown multipliers, give-grail-on-join).
* Servant choice lasts for the server session; bind again after a full restart.

## Building

I could not compile this in my sandbox (no access to Minecraft/Fabric repositories), so **the first
build on your machine is the real test**. See "If the build fails" below.

**Option A - no installs (easiest):** push this folder to a GitHub repo. The included workflow
(`.github/workflows/build.yml`) builds it with JDK 25 and uploads the jar as a downloadable artifact.

**Option B - locally:**
1. Install JDK 25 (Temurin) and Gradle 9.6 (or open the folder in IntelliJ IDEA).
2. Confirm versions at <https://fabricmc.net/develop> and edit `gradle.properties` if needed.
3. `gradle wrapper --gradle-version 9.6.0` (creates `gradlew`), then `./gradlew build`.
4. The jar is `build/libs/grail-trial-1.1.0+mc26.2.jar` (NOT the `-sources` one).

**Testing in dev:** `./gradlew runClient`.

## Installing

Put the jar (plus **Fabric API** and, if you like, **Essential**) in a Fabric 26.2 profile's `mods`
folder. With the CurseForge app or the Modrinth app, create a Fabric 26.2 profile, add Fabric API,
Essential, then drag the jar in.

## Publishing to Modrinth and CurseForge

The same jar uploads to both. Required values:

* Loader: **Fabric**. Game version: **26.2** (add 26.3 only after testing and bumping `minecraft` in
  `fabric.mod.json` and `gradle.properties`). Dependency: **Fabric API** (required).
* Environment: client **and** server required.
* License: MIT (included). Set a real author name in `fabric.mod.json`.
* Icon: `src/main/resources/assets/grailtrial/icon.png`.
* Heads up: the Servant and skill names belong to a commercial franchise. The mod uses **no** art,
  audio or text from it, but moderators on either site can still remove fan content, so consider
  stating in the description that it is an unofficial fan project.

## Adding or changing Servants

Edit `src/main/java/com/grailtrial/data/Servants.java`. Copy a block, change the id/name/colours,
and compose abilities from the helpers in `logic/Fx.java`: `beam`, `slash`, `nova`, `dash`,
`leapSlam`, `bolt`, `fan`, `volley`, `sky`, `erupt`, `blink`, `pull`, `stun`, `self`, `team`,
`foes`, `burn`, `heal`, `dome`, `aura`. Up to 8 abilities per Servant. The wheel, HUD and picker
adapt automatically.

## If the build fails

Minecraft 26.x renamed many things, and I wrote this from the current Fabric docs without being able
to compile. Mistakes will be small and concentrated in a few files:

* `logic/Compat.java` - all gameplay API calls (damage, particles, sounds, teleport).
* `client/Inp.java` - input event accessors. `client/Keys.java` - key mapping imports.
* `client/ui/*Screen.java` - the `mouseClicked` / `keyPressed` / `mouseScrolled` signatures.
* `client/GrailTrialClient.java` - the HUD and networking imports.

Paste the compiler errors to Claude and they can be fixed in minutes.


## Servant skins (v1.2)

Picking a Servant also changes your avatar: every player on the server sees you wearing that Servant's outfit (14 original pixel-art skins, `tools/gen_skins.py`). It is a client-side visual override, so your real Minecraft skin is never touched and comes back if you leave the server. Turn it off for everyone with `"servantSkins": false` in `config/grailtrial.json`.

## Forms / variants (v1.3)

Most characters now have extra forms with their own skin and their own kit (14 new forms, 70 new abilities): Artoria (Alter, Lancer, Lily), Nero (Bride, Caster), Gilgamesh (Caster, Child), Emiya (Assassin, Alter), Cu Chulainn (Alter, Caster), Scathach (Skadi), Medusa (Lancer) and Jeanne (Alter, an Avenger).

- **Y**: cycle to the next form.
- **Hold H**: form wheel. Point at a form and let go to transform (clicking a slice also works).
- Both keys are rebindable under Options > Controls > Grail Trial.
- Changing form plays a transformation cinematic (rune circles, a pillar of light, a white-out, a shockwave) and swaps your skin and abilities at the flash. There is a short cooldown so it cannot be spammed.
- The Servant picker lists the base characters; their forms are shown in the detail pane.
- Skins are regenerated with `python3 tools/gen_skins.py`, icons with `python3 tools/gen_assets.py`.

## 3D servant models (v1.4)

Each form now wears real 3D geometry on top of its skin: hair volume, capes, skirts, armour plates, crowns, horns, wings, banners, and floating or orbiting pieces (Gilgamesh's golden gates, Merlin's flowers, Skadi's ice). The pieces follow the vanilla player animation. Glowing parts render fullbright.

- Data: `assets/grailtrial/kits/<form>.json` plus an atlas in `textures/entity/kit/`. Regenerate with `tools/gen_models.py`.
- Client config: `servantModels` (default true) turns the models off; `servantSkins` controls the skins.
- Extra commands, same as the keybinds: `/grail cast <slot>` and `/grail form`.

## Finisher cutscenes (v1.5)

The last ability of every form now plays a short cutscene: letterbox bars, a title card with the ability name and a chant, a scored sound build-up, and a scripted camera that cuts between close-up, orbit, crane or low-angle shots (the rig is chosen per Servant) and finishes on a wide shot of the impact. The finisher ends with a huge hit: a deep crater, a shock trench ring and hundreds of flying block chunks. `/grail undo` puts the terrain back.

- The camera is a hidden armor stand that the player's view is attached to with the vanilla set-camera packet, so it works on dedicated servers, LAN and Essential with no client code. The camera is always handed back at the end.
- Chants are on-screen text. Sounds are synthesised by `tools/gen_sounds.py` (no recorded voice acting, no sampled audio).
- Config: `cutscenes` (default true), `finisherCraterRadius` (15), `finisherDebris` (260). `/grail ult` casts your finisher.

## Cutscene camera and attack animations (v1.6)

- The cutscene camera is now client side: it forces third person, flies a camera around your character (blended in and out so nothing jumps) and gives it back at the end. Your body is never moved or teleported. A server without the mod on the client simply skips the camera.
- Every ability cast plays an attack animation on the player model (raise-and-slam, lunge, sweeping slash, cast, bow draw, crouch-and-burst, arms wide, whirl); finishers play a longer one. Other players see it too, and the Servant's 3D model follows it.
- Every Servant form has its own physical finisher built from display entities and the world's own blocks, not particles or beams: meteors, a plunging colossal blade, a vortex that rips the ground into a spiral, tornadoes, erupting spire fields, sky-falling blade storms, thrown lances, rotating pillars, crossing canyon cuts and a giant blossoming tree. Several forms share a type but differ in material, scale, timing and camera.
- `/grail undo` still restores the terrain.

- v1.6.1: Excalibur Morgan is now a proper set-piece: a black greatsword raised overhead, dark mana and red lightning gathering at its tip, then a colossal black wave and a canyon carved across the land.

## v1.7.0 – anime screen effects
Finishers now use impact frames (black/white strobe), radial speed lines and expanding shockwave rings, driven by the server (`FX_IMPACT/STREAKS/RING`) and drawn as HUD overlays, plus the existing physical set-pieces.

## v1.8.0 – client-rendered glow (Excalibur Morgan)
`GlowFx` draws its own translucent geometry (layered column, climbing halo rings, forward beam, dome) inside the level render via `LevelRenderEvents.COLLECT_SUBMITS`, triggered by `GlowS2C`. Saber Alter's finisher raises the column 55 blocks ahead of the caster with a dedicated camera.
