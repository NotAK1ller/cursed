# Jujutsu Kaisen (Fabric, Minecraft 26.3)

A Jujutsu Kaisen mod built around a cursed energy and levelling system. You start with two basic techniques and unlock
the rest by exorcising curses that spawn around you. Everything is decided server-side (install on the server too).

## Progression

- **Cursed energy (CE)**: the blue bar above the hotbar. Every move costs CE, and it regenerates over time. Maximum is
  100 + 12 per level, and regeneration also grows with level.
- **Six Eyes** (G, unlocks at level 6): a free toggle. Triple CE regeneration and half CE cost on every move. Shows the blue eyes.
- **Curses**: hostile spirits (vanilla mobs with a name, boosted stats and a dark aura) spawn 24 to 40 blocks from survival players.
  Kill them for XP. Higher levels bring stronger grades and a higher cap.
  Grade 4 (Vex, 20 XP), Grade 3 (Husk, 45), Grade 2 (Vindicator, 100), Grade 1 (Ravager, 220), Special Grade (Warden, 600; level 18+).
- **Levels** (max 20): XP to next level is 40 + 25 per level already gained. Levelling refills CE. Level and XP are saved in
  `config/cursedshenanigans-progress.properties`.

| Level | Unlocks | CE cost |
|-------|---------|---------|
| 1 | Lapse Blue (Z), Rapid Punches (C) | 10, 8 |
| 2 | Reversal Red (X) | 15 |
| 3 | Twofold Kick (V) | 12 |
| 4 | Teleport (R) | 10 |
| 6 | Six Eyes (G) | free |
| 8 | Lapse Blue MAX (hold ultimate key + Z) | 40 |
| 10 | Reversal Red MAX (ultimate + X) | 45 (+10 for the R return combo) |
| 13 | Hollow Purple (ultimate + C) | 70 |
| 16 | 0.2 Second Domain (H) | 90 |
| 18 | Infinite Void (ultimate + V) | 100 |
| 20 | Max Purple (Red MAX fired into a lingering Blue orb) | 120 |

Ultimates are part of the base kit: hold the **ultimate key** (default Left Alt, rebindable) and press Z X C or V.
All numbers live in `Move.java` (cost and unlock level) and `Balance.java` (CE, XP and curse tuning).

## Commands (testing; anyone can use them)

`/resetcooldowns`, `/infinitece` (toggle), `/setlevel <1-20>`, `/spawncurse <0-4>` (4 weakest, 0 special grade).

## HUD

Seven slots (Z X C V, Teleport, Six Eyes, 0.2 Second Domain) above the CE bar. Each shows its key, name, CE cost (or the level it
unlocks at, in red), and a cooldown cover. Holding the ultimate key swaps Z X C V to their ultimates. A line under the slots shows level and XP.

The rest of this file describes how each technique works. Anything that mentions "awakening", "Six Eyes needed" or the awakening bar is
out of date: those were replaced by the CE and level system above.

---


Jujutsu Shenanigans style character kits for Minecraft. The Honoured One kit is implemented first. It uses only vanilla
particles, sounds and effects: no character models, skins or textures are included.

Move names, cooldowns and damage come from community guides for the Roblox game (see Sources). Damage is scaled from the
game's 100 HP to Minecraft's 20 HP (x0.2, `Balance.HP_SCALE`), and distances from studs to blocks (x0.33).

## HUD

A bar of six ability slots sits centred above the hotbar, with the awakening bar directly under it and a status line
on top. Each slot shows its key, a short name, and a dark cooldown cover with the seconds left.

- Slots: the four skills, Special, and a sixth that is Awaken (fills as the bar fills, lights up when ready) and
  becomes 0.2 Domain while Six Eyes is active.
- Slot colours: purple = ready, blue = ready while awakened, grey = on cooldown, pink = Hollow Purple Nuke is armed.
- The bar fills as you deal damage and drains while Six Eyes lasts.
- It clears the vanilla hearts, hunger and XP bar. If your status bars stack higher (lots of absorption, for example),
  raise `HUD_BOTTOM_OFFSET` in `client/CursedShenanigansClient.java`.

## Controls

Roblox uses 1 to 4 for skills, but those are the hotbar here, so the defaults are below. All are rebindable under
Options > Controls > Key Binds > Cursed Shenanigans: Honoured One.

| Key | Base kit | While Six Eyes is active |
|-----|----------|--------------------------|
| Z | Lapse Blue | Lapse Blue MAX |
| X | Reversal Red | Reversal Red MAX (Hollow Purple Nuke when armed) |
| C | Rapid Punches | Hollow Purple |
| V | Twofold Kick | Infinite Void |
| R | Teleport | Teleport (airborne kick if the target is in the air) |
| G | Awaken (when the bar is full) | n/a |
| H | n/a | 0.2 Second Domain |
| Q | Dash (in the direction you hold, forward if none; 2.5s cooldown) | same |
| F | Block (hold) | same |

Q and F are the Roblox defaults, but vanilla uses them for Drop Item and Swap Hands. Rebind one side in Key Binds.

Only one move can be cast at a time: starting a move locks out the others until its cast and animation end.

## The kit

Damage is in the original game's units (out of 100 HP).

| Move | Cooldown | What it does here |
|------|----------|-------------------|
| Lapse Blue | 13s | Pulls an aimed target within 35 studs (5 damage), then a kick (7.5). Ends in the debris finisher on a kill, see below |
| Reversal Red | 20s | Orb travels 40 studs, explodes in a 15 stud radius for 12.5 (halved against a shield) |
| Rapid Punches | 15s | Spinning kick, 6 punches, a final blow that launches them; 17.25 total, unblockable; target is held in place |
| Twofold Kick | 18s | Upward kick (6) holds them in the air, second kick (4) slams them down |
| Teleport | 15s | Teleport in front of the aimed target. On an airborne target (e.g. right after Lapse Blue's kick) it becomes the airborne kick, see below |
| Six Eyes (G) | none | Needs a full awakening bar. Heals 25, lasts 60s, swaps the four skills. Bar fills as you deal damage |
| Lapse Blue MAX | 17s | Vortex you steer by aiming, 2 seconds. 2.2 per step to the main victim (44 total), 1.1 to others, pulls everyone in |
| Reversal Red MAX | 10s | Piercing orb, up to 100 studs, 30 damage up close falling to 7 at range. Backfires for 15 only if it flies its whole range through open air and touches nothing. Press Teleport (R) after X for the Red return combo (below) |
| Hollow Purple | 40s | 3 second charge, then rushes forward and hits everything in its path for 100, destroying terrain (range shrinks as it tunnels, see below). Does not end Six Eyes |
| Infinite Void | 120s (shared with 0.2 Second Domain) | Domain for 14 seconds (you get Night Vision): the dome expands for 1s, then everyone inside is stunned, cannot attack and cannot leave until it ends |
| 0.2 Second Domain | 60s* (shared with Infinite Void) | Needs and consumes Six Eyes. A black concrete dome flashes up for 1.5s then breaks; everyone inside stays frozen, disarmed and unable to leave while you rush at Speed XV (FOV effect turned off client-side) hitting whatever you touch: 5 every 4 ticks for 3s, then a 1s slowdown with 40 every 10 ticks, then a 2s burst with a 6 block area hit of 50 every 8 ticks |

### Max Purple (the combo)

Kill someone with Lapse Blue MAX and the Blue orb stays where the vortex ended. While it lingers, the HUD shows
"Hollow Purple Nuke" and the Red MAX key fires into it instead:

1. A Red orb flies from you to the Blue orb.
2. They merge, and 2 seconds later it explodes.
3. Damage is 100 at the centre falling to 1 at the edge of a 24 block radius, unblockable, and it hurts you too.
4. It carves a crater (16 blocks wide, 7 up and down; `Balance.NUKE_CRATER_RADIUS_XZ` / `_Y`) and uses up your whole awakening.

The guides call this the Hollow Purple Nuke (or Omnidirectional Hollow Purple).

### Airborne kick (Lapse Blue, then R)

Lapse Blue's kick now launches the target upward. For 2 seconds afterwards (assumed), pressing R teleports you beside
them (you do not need to aim at them), kicks them (7) and drives them into the ground, where the impact deals 3 more.
R on any target that is off the ground does the same. Costs the normal 15s Limitless cooldown.

### Finishers

Every damaging hit is checked first: if the target's health (plus absorption) is no more than the hit's damage x 1.05,
a finisher plays instead of the hit and the target dies at the end of it. Which one depends on the move:

| Move | Finisher |
|------|----------|
| Lapse Blue (pull and kick) | Held midair in a ball of debris from the block below, blows apart after 1s |
| Rapid Punches (any hit) | The hit becomes a Black Flash that sends them far |
| Twofold Kick (both kicks), Reversal Red, Reversal Red MAX | Held midair, a Red is charged and fired, launching them |
| Everything else (Blue MAX, Purple, Nuke, 0.2 Domain, airborne kick) | Instant finishing blow with a flash. No documented finisher exists, so this is a stand-in |

The kill goes through armor. While a target is inside a finisher, other hits on them are ignored.

### Cast times, block and dash

- Cast times: Lapse Blue 0.3s, Reversal Red 0.5s, Reversal Red MAX 1.2s, Hollow Purple 3s. You are slowed while casting and the orb forms in your hand.
- Block (hold F): stops melee and projectile hits from the front, and Lapse Blue. Attacks from behind or the side go through, and
  unblockable moves (Rapid Punches, Purple, Max Purple, domains, Blue MAX) ignore it. It never wears out from damage. Reversal Red and Reversal Red MAX break through it (stun, then a 4s lockout).
- Caught by Blue (the pull and Blue MAX) or trapped in Infinite Void / 0.2 Domain: enemies cannot deal damage.
- Rapid Punches: after the opening kick you lock on, dash side to side and punch 8 times, ending in the launch. Punches and kicks hit 2.5x harder than the guides' numbers (`Balance.MELEE_MULT`).
- Only one domain can be up at a time (either one blocks the other), and their cooldowns are linked. Domain walls cannot be mined or broken by Purple.
- Move messages ("Launched - press Teleport...") now show above the ability bar instead of the vanilla action bar.
- Normal punches and sword hits add a little to the awakening bar (full-strength swings only).

### Hollow Purple range

Purple has a horizontal and a vertical range budget of 60 blocks. Each block it breaks costs 0.25 from the horizontal budget
and 0.1 from the vertical one, and each budget only limits travel along its own axis. Blocks it breaks have a 25% chance to drop.

## Terrain destruction

Reversal Red (3 block crater) and Reversal Red MAX (5 block crater where it hits a wall) also break terrain (`Balance.RED_BREAKS_BLOCKS`).
Nothing in the kit can break vanilla's blast-resistant blocks (obsidian, crying obsidian, ancient debris, reinforced deepslate,
netherite blocks, respawn anchors, enchanting tables, anvils, ender chests, end portal frames) or bedrock.
Everyone caught in either domain has enchanting-table glyphs rising out of their head.


Hollow Purple and the Hollow Purple Nuke (Max Purple) destroy blocks. The nuke's crater is 16 blocks wide and 7 up and down. This is on by default, like the original. On a server you do
not want wrecked, set `Balance.PURPLE_BREAKS_BLOCKS = false`: they still hurt, but leave the world alone. Removal is done
one layer per tick so a crater does not stall the server. Bedrock and other unbreakable blocks are skipped. Destroyed
blocks do not drop items and nothing is logged, so be careful on worlds you care about.

## Effects and animations

- Particles: Blue, Red, Purple and the void use custom textured particles (`assets/cursedshenanigans/textures/particle/`, generated
  16x16 glow sprites you can replace with your own art) arranged into rotating rings, helixes and orbits.
- Infinite Void builds a real dome of black concrete (a hollow sphere, 1 block thick, plus a black floor) that replaces whatever is there
  and puts it all back when the domain ends (or when the caster dies / the server stops). Chests and other block-entity blocks are left alone.
  If the server crashes mid-domain the shell stays. Set `Balance.BLOCK_DOMAIN = false` for a particle-only dome. The 0.2 Domain stays particle-only.
- First-person animation: the server sends arm poses (punch, charge, fire, slam), `client/ClientAnim` computes the arm transform, and
  `mixin/client/FirstPersonHandsAndItemsRendererMixin` applies it to the main hand (signature taken from the real 26.3 jar). The mixin is
  set to not crash the game if it fails to apply; the arm just won't animate. Poses are tuned by feel: edit the numbers in `ClientAnim.sample`.

## Where this differs from the real game

These were either not documented in anything I could find, or deliberately simplified:

- Assumed values: Limitless range (20 blocks), domain radius (35 studs), 0.2 Domain cooldown (60s*), how fast the awakening bar fills (125 damage), the 0.2 Domain input (it has its own key, H), how long the Blue orb lingers (4 seconds), the nuke's radius and crater size, the airborne kick's 2 second window, damage (7 + 3) and slam, and which finisher each move plays except Lapse Blue, Rapid Punches and Twofold Kick (those match the guides, but their timings are guesses).
- 0.2 Domain hits everyone in range for all three phases instead of tracking a rush path.
- Not implemented: the +20.9 bonus damage when Blue MAX kills, domain barrier HP, Hollow Purple breaking domains, (the airborne kick is now in).
- Dying ends Six Eyes and costs 5% of the awakening bar (the rest is kept). State is in memory only and resets on server restart.
- Moves also hit pets and villagers, and other players when PvP is on.
- Player "stun" is Slowness VII plus a jump lock, since the server cannot freeze a player outright.

## Requirements

- JDK 25 (Minecraft 26.x requires it)
- Gradle 9.6.0 (wrapper properties are included)

## Getting a .jar

The jar must be built against Minecraft, which needs internet, so it could not be built where this was written.
Easiest ways:

1. **GitHub (no installs):** create a repo, upload this folder, open the Actions tab, run "Build mod jar", and download
   `cursed-shenanigans-jar` (the workflow is in `.github/workflows/build.yml`).
2. **Locally:** install JDK 25 and Gradle 9.6.0, then run `./build-jar.sh`. The jar is `build/libs/cursed-shenanigans-*.jar`
   (not the `-sources` one). Put it in your `mods` folder with Fabric Loader and Fabric API.

## Build and run

The Gradle wrapper script and jar could not be generated where this was written, so do one of these once:

1. Run `gradle wrapper --gradle-version 9.6.0` inside this folder (needs any local Gradle), or
2. Generate a template project at https://fabricmc.net/develop/template and copy its `gradlew`, `gradlew.bat`
   and `gradle/wrapper/gradle-wrapper.jar` into this folder.

Then:

```
./gradlew runClient     # launches Minecraft with the mod
./gradlew build         # jar ends up in build/libs/
```

Install the jar together with Fabric Loader and Fabric API for 26.3. For multiplayer it has to be on the server too,
since all gameplay is decided server-side.

Versions used (November 2026): Minecraft 26.3, Fabric Loader 0.19.5, Loom 1.17, Fabric API 0.166.2+26.3. If newer ones
exist, bump them in `gradle.properties` (current values are at https://fabricmc.net/develop/).

## This has not been compiled

It was written without network access, so it has never been built or run. It follows the Fabric 26.x docs, but these
calls are from memory and are the likeliest to need a small fix:

- `Fx.dust`: the `DustParticleOptions(int color, float size)` constructor (every coloured particle goes through this one method)
- `Fx.debris`: the `BlockParticleOption(ParticleTypes.BLOCK, state)` constructor
- `Combat.hit`: the `invulnerableTime` field, plus `hurtServer(...)`
- `Combat.push`: `setInvulnerableTime` and the motion packet in `Combat.push`
- `HonouredOne.limitless`: `p.connection.teleport(x, y, z, yaw, pitch)`
- `SoundEvents`, `ParticleTypes` and `MobEffects` constant names
- `StreamCodec.composite` with `ByteBufCodecs.list()` in `KitSyncPayload`
- The HUD's `graphics.fill(...)` and `graphics.text(...)` calls and `mc.font.width(...)`

If the compiler flags something, paste the error and it is usually a one-line rename.

## Where to change things

- Cooldowns and HUD short names: `Move.java`. Damage, ranges and timings: `HonouredOne.java`
- HP and stud scaling, awakening rate, terrain flag, nuke, finisher and airborne kick numbers: `Balance.java`
- Keys and HUD layout: `client/CursedShenanigansClient.java`
- Adding another character: add moves to `Move`, map them in `Input`, and write a class like `HonouredOne`

## Sources

- Moves, cooldowns and damage: https://bloxguidesgg.com/games/jujutsu-shenanigans/characters/honored-one
- Awakening bar, G key, 60s duration, 25 HP heal, Infinite Void duration: https://games.gg/roblox/guides/jujutsu-shenanigans-characters-roster-guide/
- Awakened move descriptions: https://sportskeeda.com/roblox-news/jujutsu-shenanigans-honored-one-beginner-guide
- Key slots and HP: https://jjsdle.net/characters/honored-one
- Hollow Purple Nuke and Lapse Blue finisher: https://www.gamesteed.org/guide/roblox-full-gojo-guide-jujutsu-shenanigans
- Hollow Purple combo description: https://www.gamezebo.com/walkthroughs/jujutsu-shenanigans-gojo/


## Added later

- **Reversal Red MAX + Teleport (R):** press R after X (while it charges or flies). When the beam ends a small Red flies back to you. It homes in on you,
  but where you look pulls it sideways, so you can steer it into enemies. The first enemy it touches is thrown to hover in front of you and takes a
  Black Flash (35, unblockable). If that would kill, it is a much bigger Black Flash finisher instead. `Balance.RED_RETURN_*`.
- **Cast in the air:** Lapse Blue MAX, Reversal Red MAX (and its return orb) and Hollow Purple lift you a little and hold you in the air while they cast or run.
- **Lapse Blue MAX** hits much harder (`Balance.BLUE_MAX_*_STEP`) and, if the main victim ends up airborne, Teleport (R) does the airborne kick.
- **Rapid Punches:** you cannot be hurt while the combo plays out.
- **Domains:** black concrete dome and floor, red and blue streaks, huge white paint splotches (`white_splotch` particle). From inside there is no visible wall.
- **Commands (for testing):** `/resetcooldowns` and `/infiniteawakening` (toggle). Anyone can use them; remove `ModCommands.register()` to disable.
- **Deaths:** whatever dies is thrown away from the killer. A true ragdoll is not possible from a server-side mod.

## Visual pass

- Splotches: six different white paint shapes (`white_splotch`, `white_splotch_1` to `_5`), each drawn at a random size.
- `blue_glow` is light blue and cycles through three shades (`blue_glow`, `_2`, `_3`) over each particle's life.
- Hollow Purple charge: two tidy orbs glide together, join with a droplet-style neck, then the purple forms. Purple, its flight and the Max Purple blast use no blue or red.
- Small attacks (Lapse Blue, Reversal Red, Teleport) use far fewer particles. Melee (Rapid Punches, Twofold Kick, kicks) has no particles. Black Flash finishers use `black_spark` only.

## Blue eyes (Six Eyes)

While a player is awakened, black pixels inside their face (the 6 by 6 centre of the 8 by 8 face, both the base and hat layers) become Lapse Blue. Everyone sees it:
the server sends the list of awakened players (`AwakenedPayload`), and `AvatarRendererMixin` swaps in a recoloured copy of the skin built by `EyeSkins`.
"Black" means every colour channel at or below 38/255 (`BLACK_LIMIT`). Old 64x32 skins are left alone. The copy is made in the background the first time, so the
eyes can take a moment to change on first use.

## Bandana and eye sparks

Everyone wears a black bandana across the eyes (two pixel rows, `EYE_ROW` in `EyeSkins.java`, wrapped round the whole head on both layers). When awakened it drops to the top of the
torso (`NECK_ROW`) and the eyes glow blue, with tiny blue sparks (`eye_spark` particle, `EyeParticles`) drifting up from them. The sparks are hidden in your own first-person view.
