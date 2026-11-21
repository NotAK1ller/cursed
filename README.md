# Cursed Shenanigans (Fabric, Minecraft 26.3)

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
| R | Limitless | Limitless (airborne kick if the target is in the air) |
| G | Awaken (when the bar is full) | n/a |
| H | n/a | 0.2 Domain |

## The kit

Damage is in the original game's units (out of 100 HP).

| Move | Cooldown | What it does here |
|------|----------|-------------------|
| Lapse Blue | 13s | Pulls an aimed target within 35 studs (5 damage), then a kick (7.5). Ends in the debris finisher on a kill, see below |
| Reversal Red | 20s | Orb travels 40 studs, explodes in a 15 stud radius for 12.5 (halved against a shield) |
| Rapid Punches | 15s | Spinning kick, 6 punches, a final blow that launches them; 17.25 total, unblockable; target is held in place |
| Twofold Kick | 18s | Upward kick (6) holds them in the air, second kick (4) slams them down |
| Limitless | 15s | Teleport in front of the aimed target. On an airborne target (e.g. right after Lapse Blue's kick) it becomes the airborne kick, see below |
| Six Eyes (G) | none | Needs a full awakening bar. Heals 25, lasts 60s, swaps the four skills. Bar fills as you deal damage |
| Lapse Blue MAX | 17s | Vortex you steer by aiming, 2 seconds. 2.2 per step to the main victim (44 total), 1.1 to others, pulls everyone in |
| Reversal Red MAX | 10s | Piercing orb, up to 100 studs, 30 damage up close falling to 7 at range. Backfires for 15 if it hits nothing |
| Hollow Purple | 40s | 3 second charge, then rushes forward and hits everything in its path for 70, destroying terrain. Ends Six Eyes |
| Infinite Void | 120s | Domain for 14 seconds: everyone caught inside is stunned until it ends |
| 0.2 Domain | 60s* | Needs and consumes Six Eyes. Stuns everyone in range, then three hits of 35, 120 and 65 (220 total) |

### Hollow Purple Nuke (the combo)

Kill someone with Lapse Blue MAX and the Blue orb stays where the vortex ended. While it lingers, the HUD shows
"Hollow Purple Nuke" and the Red MAX key fires into it instead:

1. A Red orb flies from you to the Blue orb.
2. They merge, and 2 seconds later it explodes.
3. Damage is 100 at the centre falling to 1 at the edge of a 24 block radius, unblockable, and it hurts you too.
4. It carves a crater (14 block radius) and uses up your whole awakening.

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

## Terrain destruction

Hollow Purple and the Hollow Purple Nuke destroy blocks. This is on by default, like the original. On a server you do
not want wrecked, set `Balance.PURPLE_BREAKS_BLOCKS = false`: they still hurt, but leave the world alone. Removal is done
one layer per tick so a crater does not stall the server. Bedrock and other unbreakable blocks are skipped. Destroyed
blocks do not drop items and nothing is logged, so be careful on worlds you care about.

## Where this differs from the real game

These were either not documented in anything I could find, or deliberately simplified:

- Assumed values: Limitless range (20 blocks), domain radius (35 studs), 0.2 Domain cooldown (60s*), how fast the awakening bar fills (125 damage), the 0.2 Domain input (it has its own key, H), how long the Blue orb lingers (4 seconds), the nuke's radius and crater size, the airborne kick's 2 second window, damage (7 + 3) and slam, and which finisher each move plays except Lapse Blue, Rapid Punches and Twofold Kick (those match the guides, but their timings are guesses).
- 0.2 Domain hits everyone in range for all three phases instead of tracking a rush path.
- Reversal Red MAX fires immediately instead of being charged.
- Not implemented: the +20.9 bonus damage when Blue MAX kills, domain barrier HP, Hollow Purple breaking domains, (the airborne kick is now in).
- Dying drops Six Eyes and resets the awakening bar. State is in memory only and resets on server restart.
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
- `Combat.push`: the `hurtMarked` field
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
