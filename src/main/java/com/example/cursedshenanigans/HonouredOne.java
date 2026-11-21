package com.example.cursedshenanigans;

import java.util.Collections;
import java.util.HashSet;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * The Honoured One kit from Jujutsu Shenanigans. Damage is written in the original game's units
 * (100 HP scale) and converted by {@link Combat#hit}; distances are converted with {@link Balance#studs}.
 *
 * Numbers marked "assumed" are not published anywhere I could find.
 */
public final class HonouredOne {
	private HonouredOne() {
	}

	// ------------------------------------------------------------------ finishers

	/** Which finisher a move plays when its hit would kill. */
	private enum Kind {
		/** Lapse Blue: held in a ball of debris that blows apart. */
		DEBRIS,
		/** Rapid Punches: the blow becomes a Black Flash that sends them far. */
		BLACK_FLASH,
		/** Twofold Kick and Reversal Red: held in the air, a Red is charged and fired, launching them. */
		RED_LAUNCH,
		/** Everything else: an instant finishing blow (no documented finisher, so this is a stand-in). */
		FLASH
	}

	/** Targets currently inside a finisher. Hits against them are swallowed so the finisher cannot start twice. */
	private static final Set<LivingEntity> FINISHING = Collections.newSetFromMap(new IdentityHashMap<>());

	static void reset() {
		FINISHING.clear();
	}

	private static boolean isFinishing(LivingEntity target) {
		return FINISHING.contains(target);
	}

	/**
	 * Call instead of {@link Combat#hit} for damaging hits. If the hit would kill (health within 5% above its damage),
	 * plays the finisher and returns true: the caller must not apply the damage itself. Returns false when the hit
	 * should be applied normally.
	 */
	private static boolean tryFinisher(ServerPlayer p, ServerLevel level, LivingEntity target, float damage,
			boolean unblockable, Kind kind) {
		if (FINISHING.contains(target)) {
			return true;
		}
		if (!target.isAlive() || !Combat.wouldKill(target, damage, unblockable)) {
			return false;
		}
		FINISHING.add(target);
		Combat.actionBar(p, "FINISHER");
		switch (kind) {
			case DEBRIS -> lapseBlueFinisher(p, level, target);
			case BLACK_FLASH -> blackFlashFinisher(p, level, target);
			case RED_LAUNCH -> redLaunchFinisher(p, level, target);
			case FLASH -> {
				level.sendParticles(ParticleTypes.END_ROD, target.getX(), target.getY() + 1, target.getZ(), 25, 0.4, 0.6, 0.4, 0.2);
				Fx.sound(level, target.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1f, 0.6f);
				endFinisher(p, target);
			}
		}
		return true;
	}

	/** Releases the target and delivers the lethal blow if the caster is still around. */
	private static void endFinisher(ServerPlayer p, LivingEntity target) {
		FINISHING.remove(target);
		if (Combat.alive(p) && target.isAlive()) {
			Combat.kill(p, target);
		}
	}

	/** Holds the target in place every tick for {@code ticks}. */
	private static void hold(LivingEntity target, int ticks) {
		Combat.stun(target, ticks + 5);
		Scheduler.repeat(0, 1, ticks, i -> {
			if (target.isAlive()) {
				Combat.push(target, Vec3.ZERO);
			}
		});
	}

	/** Rapid Punches finisher: a brief wind-up, then a Black Flash that launches them far. */
	private static void blackFlashFinisher(ServerPlayer p, ServerLevel level, LivingEntity target) {
		hold(target, 6);
		Fx.sound(level, target.position(), SoundEvents.ENDERMAN_TELEPORT, 1f, 0.4f);
		Scheduler.repeat(0, 2, 3, i -> {
			Vec3 c = Combat.center(target);
			Fx.dust(level, c, Fx.VOID, 2.5f, 10, 0.5);
			Fx.dust(level, c, Fx.RED, 2.0f, 6, 0.6);
		});
		Scheduler.later(6, () -> {
			Vec3 c = Combat.center(target);
			Vec3 away = Combat.horizontal(target.position().subtract(p.position()));
			endFinisher(p, target);
			Combat.push(target, away.scale(3.0).add(0, 0.6, 0));
			Fx.dust(level, c, Fx.VOID, 4.0f, 40, 0.8);
			Fx.dust(level, c, Fx.RED, 3.0f, 30, 0.8);
			level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 2, 0.3, 0.3, 0.3, 0.0);
			Fx.sound(level, c, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.8f, 1.8f);
		});
	}

	/** Twofold Kick finisher: float them, charge a Red in front of them, then fire it and launch them. */
	private static void redLaunchFinisher(ServerPlayer p, ServerLevel level, LivingEntity target) {
		hold(target, 16);
		Fx.sound(level, target.position(), SoundEvents.BEACON_ACTIVATE, 1f, 1.8f);
		Scheduler.repeat(0, 2, 8, i -> {
			Vec3 orb = Combat.center(target).add(Combat.horizontal(p.position().subtract(target.position())).scale(0.8));
			Fx.dust(level, orb, Fx.RED, 1.5f + i * 0.3f, 8, 0.2 + i * 0.05);
		});
		Scheduler.later(16, () -> {
			Vec3 c = Combat.center(target);
			Vec3 dir = Combat.horizontal(target.position().subtract(p.position()));
			endFinisher(p, target);
			Combat.push(target, dir.scale(2.5).add(0, 0.4, 0));
			Fx.dust(level, c, Fx.RED, 3.5f, 50, 0.8);
			level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 2, 0.3, 0.3, 0.3, 0.0);
			Fx.sound(level, c, SoundEvents.WARDEN_SONIC_BOOM, 0.8f, 1.4f);
		});
	}

	/** How long (ticks) a move keeps you from starting another one: wind-up plus the animation. */
	static int lockTicks(Move move) {
		return switch (move) {
			case LAPSE_BLUE -> 20;
			case REVERSAL_RED -> 16;
			case RAPID_PUNCHES -> 32;
			case TWOFOLD_KICK -> 16;
			case LIMITLESS -> 6;
			case AWAKEN -> 10;
			case LAPSE_BLUE_MAX -> 40;
			case REVERSAL_RED_MAX -> 30;
			case HOLLOW_PURPLE -> 70;
			case INFINITE_VOID -> 30;
			case ZERO_POINT_TWO -> 56;
			case HOLLOW_PURPLE_NUKE -> 60;
		};
	}

	/** Runs a move. Returns false if it fizzled (no target, requirement missing), in which case no cooldown starts. */
	public static boolean perform(Move move, ServerPlayer p, ServerLevel level, KitState s) {
		return switch (move) {
			case LAPSE_BLUE -> lapseBlue(p, level, s);
			case REVERSAL_RED -> reversalRed(p, level);
			case RAPID_PUNCHES -> rapidPunches(p, level);
			case TWOFOLD_KICK -> twofoldKick(p, level);
			case LIMITLESS -> limitless(p, level, s);
			case AWAKEN -> awaken(p, level, s);
			case LAPSE_BLUE_MAX -> lapseBlueMax(p, level, s);
			case REVERSAL_RED_MAX -> reversalRedMax(p, level);
			case HOLLOW_PURPLE -> hollowPurple(p, level, s);
			case INFINITE_VOID -> infiniteVoid(p, level, s);
			case ZERO_POINT_TWO -> zeroPointTwo(p, level, s);
			case HOLLOW_PURPLE_NUKE -> hollowPurpleNuke(p, level, s);
		};
	}

	// ------------------------------------------------------------------ base kit

	/**
	 * Pulls an aimed opponent within 35 studs (5 damage), then kicks them (7.5). If the move kills them, or the kick
	 * leaves them nearly dead, it ends in the debris finisher.
	 */
	private static boolean lapseBlue(ServerPlayer p, ServerLevel level, KitState s) {
		LivingEntity target = Combat.findTarget(p, level, Balance.studs(35));
		if (target == null) {
			Combat.actionBar(p, "No target in range");
			return false;
		}

		// Cast time: raise the hand and charge the orb for 6 ticks, then it releases.
		Combat.castSlow(p, CAST_BLUE + 4);
		Combat.anim(p, AnimPose.CHARGE, CAST_BLUE);
		Combat.swing(p);
		Fx.sound(level, p.position(), SoundEvents.BEACON_POWER_SELECT, 0.7f, 1.6f);
		Scheduler.repeat(0, 1, CAST_BLUE, i -> {
			if (Combat.alive(p)) {
				Fx.blueOrb(level, Combat.handPos(p), 0.15 + i * 0.05, i);
			}
		});
		Scheduler.later(CAST_BLUE, () -> releaseBlue(p, level, s, target));
		return true;
	}

	private static final int CAST_BLUE = 6;
	private static final int CAST_RED = 10;
	private static final int CAST_RED_MAX = 24;

	private static void releaseBlue(ServerPlayer p, ServerLevel level, KitState s, LivingEntity target) {
		if (!Combat.alive(p) || !target.isAlive() || target.distanceToSqr(p) > Balance.studs(40) * Balance.studs(40)) {
			return;
		}
		// Block stops Lapse Blue entirely when it faces the caster.
		if (KitManager.isBlocking(target) && Combat.inFront(target, p.position())) {
			Combat.actionBar(p, "Blocked");
			Fx.sound(level, target.position(), SoundEvents.SHIELD_BLOCK.value(), 1f, 0.8f);
			Fx.blueOrb(level, Combat.center(target), 0.8, 0);
			return;
		}
		if (tryFinisher(p, level, target, 5f, false, Kind.DEBRIS)) {
			return; // the pull alone would be lethal
		}
		Combat.hit(p, target, 5f, false);
		Fx.sound(level, target.position(), SoundEvents.ENDERMAN_TELEPORT, 0.8f, 0.6f);
		Combat.disarm(target, 14); // caught by Blue: they cannot hit back until it is over

		Scheduler.repeat(0, 1, 8, i -> {
			if (!Combat.alive(p) || !target.isAlive()) {
				return;
			}
			Combat.disarm(target, 3);
			Vec3 goal = p.position().add(p.getLookAngle().scale(1.5));
			Vec3 toGoal = goal.subtract(target.position());
			if (toGoal.lengthSqr() > 1.0) {
				Combat.push(target, toGoal.normalize().scale(1.1));
			}
			Fx.blueOrb(level, Combat.center(target), 0.7, i);
		});

		Scheduler.later(9, () -> {
			if (!Combat.alive(p) || !target.isAlive() || target.distanceToSqr(p) > 12.25) {
				return;
			}
			Combat.swing(p);
			if (tryFinisher(p, level, target, 7.5f, false, Kind.DEBRIS)) {
				return;
			}
			Combat.hit(p, target, 7.5f, false);
			if (!target.isAlive()) {
				return;
			}
			// The kick launches them upward so Limitless (R) can follow up with the airborne kick.
			Vec3 away = Combat.horizontal(target.position().subtract(p.position()));
			Combat.push(target, away.scale(0.5).add(0, 0.9, 0));
			s.airborneTarget = target;
			s.airborneUntil = level.getServer().getTickCount() + Balance.AIRBORNE_WINDOW_TICKS;
			Combat.actionBar(p, "Launched - press Limitless for the airborne kick");
			level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1, target.getZ(), 15, 0.3, 0.4, 0.3, 0.3);
			Fx.sound(level, target.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.9f);
		});
	}

	/** Fires an orb 40 studs that explodes in a 15 stud radius for 12.5 damage (halved against a block). */
	private static boolean reversalRed(ServerPlayer p, ServerLevel level) {
		// Cast time: the arm comes up and a Red forms in the hand.
		Combat.castSlow(p, CAST_RED + 4);
		Combat.anim(p, AnimPose.CHARGE, CAST_RED);
		Combat.swing(p);
		Fx.sound(level, p.position(), SoundEvents.BEACON_ACTIVATE, 0.8f, 1.8f);
		Scheduler.repeat(0, 1, CAST_RED, i -> {
			if (Combat.alive(p)) {
				Fx.redOrb(level, Combat.handPos(p), 0.12 + i * 0.04, i);
			}
		});
		Scheduler.later(CAST_RED, () -> {
			if (Combat.alive(p)) {
				Combat.anim(p, AnimPose.FIRE, 8);
				Combat.swing(p);
				fireRed(p, level);
			}
		});
		return true;
	}

	private static void fireRed(ServerPlayer p, ServerLevel level) {
		Vec3 dir = p.getLookAngle();
		Vec3 start = p.getEyePosition().add(dir);
		int steps = (int) Balance.studs(40);
		boolean[] done = {false};

		Scheduler.repeat(0, 1, steps + 1, i -> {
			if (done[0]) {
				return;
			}
			Vec3 pos = start.add(dir.scale(i));
			if (i == steps || Combat.solidAt(level, pos) || Combat.anyNear(level, pos, 0.8, p)) {
				done[0] = true;
				redExplosion(p, level, pos);
				return;
			}
			Fx.redOrb(level, pos, 0.45, i);
		});
	}

	private static void redExplosion(ServerPlayer p, ServerLevel level, Vec3 center) {
		double radius = Balance.studs(15);
		for (LivingEntity victim : Combat.inRadius(level, center, radius, p)) {
			if (tryFinisher(p, level, victim, 12.5f, false, Kind.RED_LAUNCH)) {
				continue;
			}
			Combat.hit(p, victim, 12.5f, false);
			Vec3 away = Combat.horizontal(victim.position().subtract(center));
			Combat.push(victim, away.scale(1.3).add(0, 0.45, 0));
		}
		Fx.dust(level, center, Fx.RED, 3.0f, 60, radius * 0.5);
		level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 3, 0.8, 0.8, 0.8, 0.0);
		Fx.sound(level, center, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f, 1.5f);
	}

	/** Spinning kick, a barrage of punches, then a final blow that sends them flying. 17.25 unblockable in total. */
	private static boolean rapidPunches(ServerPlayer p, ServerLevel level) {
		LivingEntity target = Combat.findTarget(p, level, Balance.MELEE_RANGE);
		if (target == null) {
			Combat.actionBar(p, "No target in range");
			return false;
		}
		Combat.stun(target, 34);
		Combat.castSlow(p, 34);

		boolean[] ended = {false}; // set once a finisher takes over, so the remaining hits stop
		Scheduler.later(0, () -> strike(p, level, target, 2.0f, ended)); // spinning kick
		Scheduler.repeat(5, 3, 6, i -> strike(p, level, target, 1.5f, ended)); // 6 punches
		Scheduler.later(26, () -> {
			if (!strike(p, level, target, 6.25f, ended)) {
				return;
			}
			Vec3 away = Combat.horizontal(target.position().subtract(p.position()));
			Combat.push(target, away.scale(1.6).add(0, 0.5, 0));
			level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1, target.getZ(), 30, 0.4, 0.5, 0.4, 0.5);
		});
		return true;
	}

	private static boolean strike(ServerPlayer p, ServerLevel level, LivingEntity target, float damage, boolean[] ended) {
		if (ended[0] || !Combat.alive(p) || !target.isAlive()) {
			return false;
		}
		if (tryFinisher(p, level, target, damage, true, Kind.BLACK_FLASH)) {
			ended[0] = true;
			return false;
		}
		Combat.anim(p, AnimPose.PUNCH, 4);
		Combat.swing(p); // first-person arm swing for every punch
		Combat.hit(p, target, damage, true);
		level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1, target.getZ(), 8, 0.3, 0.4, 0.3, 0.2);
		Fx.sound(level, target.position(), SoundEvents.PLAYER_ATTACK_STRONG, 0.8f, 1.1f);
		return true;
	}

	/** Upward kick that holds the enemy in the air (6), then a second kick that slams them down (4). */
	private static boolean twofoldKick(ServerPlayer p, ServerLevel level) {
		LivingEntity target = Combat.findTarget(p, level, Balance.MELEE_RANGE);
		if (target == null) {
			Combat.actionBar(p, "No target in range");
			return false;
		}

		if (tryFinisher(p, level, target, 6f, false, Kind.RED_LAUNCH)) {
			return true;
		}
		Combat.anim(p, AnimPose.SLAM, 6);
		Combat.swing(p);
		Combat.hit(p, target, 6f, false);
		Combat.stun(target, 16);
		Combat.push(target, new Vec3(0, 1.0, 0));
		Fx.sound(level, target.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.8f);

		Scheduler.later(12, () -> {
			if (!Combat.alive(p) || !target.isAlive()) {
				return;
			}
			if (tryFinisher(p, level, target, 4f, false, Kind.RED_LAUNCH)) {
				return;
			}
			Combat.swing(p);
			Combat.hit(p, target, 4f, false);
			Vec3 forward = Combat.horizontal(p.getLookAngle());
			Combat.push(target, forward.scale(1.3).add(0, -0.5, 0));
			level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1, target.getZ(), 20, 0.3, 0.4, 0.3, 0.4);
			Fx.sound(level, target.position(), SoundEvents.PLAYER_ATTACK_CRIT, 1f, 0.8f);
		});
		return true;
	}

	/** Teleports in front of the aimed target. The 20 block range is assumed. */
	private static boolean limitless(ServerPlayer p, ServerLevel level, KitState s) {
		int now = level.getServer().getTickCount();
		LivingEntity target = Combat.findTarget(p, level, 20.0);
		LivingEntity launched = s.airborneTarget;
		boolean launchedValid = launched != null && launched.isAlive() && now < s.airborneUntil
				&& launched.level() == level && launched.distanceToSqr(p) < 30.0 * 30.0;
		// Right after Lapse Blue's kick you do not have to aim at the launched target.
		if (launchedValid && (target == null || !target.onGround() || target == launched)) {
			target = launched;
		}
		if (target == null) {
			Combat.actionBar(p, "No target in range");
			return false;
		}
		if (!target.onGround()) {
			return airborneKick(p, level, s, target);
		}

		Vec3 fromTarget = Combat.horizontal(p.position().subtract(target.position()));
		if (fromTarget.lengthSqr() < 1.0e-6) {
			fromTarget = Combat.horizontal(p.getLookAngle().scale(-1));
		}
		Vec3 dest = target.position().add(fromTarget.scale(1.6));
		if (Combat.solidAt(level, dest.add(0, 0.5, 0)) || Combat.solidAt(level, dest.add(0, 1.5, 0))) {
			Combat.actionBar(p, "No room to appear there");
			return false;
		}

		Fx.dust(level, p.position().add(0, 1, 0), Fx.BLUE, 2.0f, 25, 0.5);
		float yaw = (float) (Math.toDegrees(Math.atan2(target.getZ() - dest.z, target.getX() - dest.x)) - 90.0);
		p.connection.teleport(dest.x, dest.y, dest.z, yaw, 0f);
		Fx.dust(level, dest.add(0, 1, 0), Fx.BLUE, 2.0f, 25, 0.5);
		Fx.sound(level, dest, SoundEvents.ENDERMAN_TELEPORT, 1f, 1.4f);
		return true;
	}

	/**
	 * Limitless on an airborne target (usually right after Lapse Blue's kick): teleport beside them, kick them
	 * (7, assumed), and drive them into the ground, where the impact deals a bit more (3, assumed).
	 */
	private static boolean airborneKick(ServerPlayer p, ServerLevel level, KitState s, LivingEntity target) {
		Vec3 side = Combat.horizontal(p.position().subtract(target.position()));
		if (side.lengthSqr() < 1.0e-6 || Double.isNaN(side.x)) {
			side = Combat.horizontal(p.getLookAngle().scale(-1));
		}
		Vec3 dest = target.position().add(side.scale(1.4));
		if (Combat.solidAt(level, dest.add(0, 0.5, 0)) || Combat.solidAt(level, dest.add(0, 1.5, 0))) {
			Combat.actionBar(p, "No room to appear there");
			return false;
		}
		s.airborneTarget = null;

		Fx.dust(level, p.position().add(0, 1, 0), Fx.BLUE, 2.0f, 25, 0.5);
		float yaw = (float) (Math.toDegrees(Math.atan2(target.getZ() - dest.z, target.getX() - dest.x)) - 90.0);
		p.connection.teleport(dest.x, dest.y, dest.z, yaw, 0f);
		Fx.dust(level, dest.add(0, 1, 0), Fx.BLUE, 2.0f, 25, 0.5);
		Fx.sound(level, dest, SoundEvents.ENDERMAN_TELEPORT, 1f, 1.4f);
		Combat.stun(target, 30);

		Scheduler.later(2, () -> {
			if (!Combat.alive(p) || !target.isAlive()) {
				return;
			}
			if (tryFinisher(p, level, target, Balance.AIRBORNE_KICK_DAMAGE, false, Kind.FLASH)) {
				return;
			}
			Combat.hit(p, target, Balance.AIRBORNE_KICK_DAMAGE, false);
			Combat.push(target, new Vec3(0, -2.2, 0));
			level.sendParticles(ParticleTypes.CRIT, target.getX(), target.getY() + 1, target.getZ(), 20, 0.3, 0.4, 0.3, 0.4);
			Fx.sound(level, target.position(), SoundEvents.PLAYER_ATTACK_KNOCKBACK, 1f, 0.7f);

			// Wait for the impact (up to a second).
			boolean[] landed = {false};
			Scheduler.repeat(2, 1, 20, i -> {
				if (landed[0] || !target.isAlive()) {
					return;
				}
				if (i < 2 && !target.onGround()) {
					Combat.push(target, new Vec3(0, -2.2, 0)); // keep driving them down
				}
				if (target.onGround() || i == 19) {
					landed[0] = true;
					Vec3 at = target.position();
					BlockState below = level.getBlockState(BlockPos.containing(at).below());
					Fx.debris(level, at.add(0, 0.2, 0), below.isAir() ? Blocks.STONE.defaultBlockState() : below, 30, 0.8);
					Fx.sound(level, at, SoundEvents.PLAYER_ATTACK_STRONG, 1f, 0.5f);
					if (Combat.alive(p) && !tryFinisher(p, level, target, Balance.AIRBORNE_SLAM_DAMAGE, false, Kind.FLASH)) {
						Combat.hit(p, target, Balance.AIRBORNE_SLAM_DAMAGE, false);
					}
				}
			});
		});
		return true;
	}

	// ------------------------------------------------------------------ awakening

	/** Activates Six Eyes: heals 25 HP (scaled) and swaps the four skill slots for 60 seconds. */
	private static boolean awaken(ServerPlayer p, ServerLevel level, KitState s) {
		if (s.awakened()) {
			Combat.actionBar(p, "Six Eyes already active");
			return false;
		}
		if (s.awakeningBar < Balance.MAX_AWAKENING) {
			Combat.actionBar(p, "Awakening bar not full (" + (int) s.awakeningBar + "%)");
			return false;
		}
		s.awakeningBar = 0f;
		s.awakenedTicks = Balance.AWAKENED_DURATION_TICKS;
		p.heal(Balance.AWAKENING_HEAL);

		Fx.dust(level, p.position().add(0, 1, 0), Fx.BLUE, 2.5f, 80, 1.0);
		level.sendParticles(ParticleTypes.END_ROD, p.getX(), p.getY() + 1, p.getZ(), 40, 0.6, 0.9, 0.6, 0.1);
		Fx.sound(level, p.position(), SoundEvents.BEACON_POWER_SELECT, 1f, 1.2f);
		Combat.actionBar(p, "SIX EYES");
		return true;
	}

	// ------------------------------------------------------------------ awakened kit

	/**
	 * A vortex you steer by aiming. 20 damage steps over two seconds: 2.2 each to the main victim, 1.1 to others.
	 * If it kills someone, the Blue orb lingers so Reversal Red MAX can be fired into it (Hollow Purple Nuke).
	 */
	private static boolean lapseBlueMax(ServerPlayer p, ServerLevel level, KitState s) {
		double radius = Balance.studs(20);
		LivingEntity[] primary = {null};
		boolean[] killed = {false};

		Fx.sound(level, p.position(), SoundEvents.BEACON_ACTIVATE, 1f, 0.5f);
		Scheduler.repeat(0, 2, 20, i -> {
			if (!Combat.alive(p)) {
				return;
			}
			Vec3 center = Combat.aimPoint(p, 8.0);
			List<LivingEntity> caught = Combat.inRadius(level, center, radius, p);
			if (primary[0] == null || !primary[0].isAlive()) {
				primary[0] = Combat.nearest(caught, center);
			}
			for (LivingEntity victim : caught) {
				Combat.disarm(victim, 6); // caught by Blue: they cannot hit back
				float stepDamage = victim == primary[0] ? 2.2f : 1.1f;
				if (!tryFinisher(p, level, victim, stepDamage, true, Kind.FLASH)) {
					Combat.hit(p, victim, stepDamage, true);
				}
				if (isFinishing(victim)) {
					continue;
				}
				Vec3 toCenter = center.subtract(Combat.center(victim));
				Combat.push(victim, toCenter.lengthSqr() < 0.25 ? Vec3.ZERO : toCenter.normalize().scale(0.5));
				if (!victim.isAlive()) {
					killed[0] = true;
				}
			}
			if (killed[0]) {
				// The orb stays where the vortex ends, for the rest of the vortex plus a short linger.
				int now = level.getServer().getTickCount();
				s.comboCenter = center;
				s.comboLevel = level;
				s.comboExpiry = now + (19 - i) * 2 + Balance.BLUE_BALL_LINGER_TICKS;
				s.dirty = true;
			}
			Fx.blueOrb(level, center, 1.2, i * 2);
			Fx.ring(level, center, radius * 0.8, i * 0.6, 0.9, Fx.BLUE, 1.4f, 20);
			Fx.ring(level, center, radius * 0.5, -i * 0.8, -0.5, 0x9CC4FF, 1.2f, 14);
			level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, center.x, center.y, center.z, 8, radius * 0.5, radius * 0.5, radius * 0.5, 0.05);
		});
		return true;
	}

	/**
	 * A piercing orb that travels up to 100 studs, dealing 30 damage up close falling to 7 at range.
	 * If it hits nothing, it backfires for 15. The real move is charged; this fires immediately.
	 */
	private static boolean reversalRedMax(ServerPlayer p, ServerLevel level) {
		// Cast time: a larger Red is charged in the hand before it fires.
		Combat.castSlow(p, CAST_RED_MAX + 4);
		Combat.anim(p, AnimPose.CHARGE, CAST_RED_MAX);
		Combat.swing(p);
		Fx.sound(level, p.position(), SoundEvents.BEACON_ACTIVATE, 1f, 1.2f);
		Scheduler.repeat(0, 1, CAST_RED_MAX, i -> {
			if (Combat.alive(p)) {
				Fx.redOrb(level, Combat.handPos(p), 0.2 + i * 0.03, i);
			}
		});
		Scheduler.later(CAST_RED_MAX, () -> {
			if (Combat.alive(p)) {
				Combat.anim(p, AnimPose.FIRE, 10);
				Combat.swing(p);
				fireRedMax(p, level);
			}
		});
		return true;
	}

	private static void fireRedMax(ServerPlayer p, ServerLevel level) {
		Vec3 dir = p.getLookAngle();
		Vec3 start = p.getEyePosition().add(dir);
		double maxDistance = Balance.studs(100);
		int steps = (int) Math.ceil(maxDistance / 2.0);
		Set<LivingEntity> hit = new HashSet<>();
		boolean[] finished = {false};

		Fx.sound(level, p.position(), SoundEvents.WARDEN_SONIC_BOOM, 0.8f, 1.2f);
		Scheduler.repeat(0, 1, steps, i -> {
			if (finished[0]) {
				return;
			}
			boolean blocked = false;
			for (int k = 0; k < 2 && !blocked; k++) {
				double distance = i * 2.0 + k;
				Vec3 pos = start.add(dir.scale(distance));
				if (Combat.solidAt(level, pos)) {
					blocked = true;
					break;
				}
				Fx.redOrb(level, pos, 0.6, i * 2 + k);
				for (LivingEntity victim : Combat.inRadius(level, pos, 1.3, p)) {
					if (hit.add(victim)) {
						float damage = (float) Math.max(7.0, 30.0 - 23.0 * (distance / maxDistance));
						if (tryFinisher(p, level, victim, damage, false, Kind.RED_LAUNCH)) {
							continue;
						}
						Combat.hit(p, victim, damage, false);
						Combat.push(victim, dir.scale(1.2).add(0, 0.3, 0));
						level.sendParticles(ParticleTypes.EXPLOSION, victim.getX(), victim.getY() + 1, victim.getZ(), 1, 0, 0, 0, 0);
					}
				}
			}
			if (blocked || i == steps - 1) {
				finished[0] = true;
				if (hit.isEmpty() && Combat.alive(p)) {
					p.hurtServer(level, level.damageSources().generic(), 15f * Balance.HP_SCALE);
					Combat.actionBar(p, "Reversal Red backfired");
				}
			}
		});
	}

	/**
	 * Merges Blue and Red. After a 3 second charge it rushes forward and atomizes everything in its path for 100.
	 * It does not end Six Eyes (only the 0.2 Domain does). Its range shrinks as it tunnels, see {@link #fireHollowPurple}.
	 */
	private static boolean hollowPurple(ServerPlayer p, ServerLevel level, KitState s) {
		int chargeTicks = 60;
		p.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, chargeTicks, 3, false, false));
		Combat.anim(p, AnimPose.CHARGE, chargeTicks);
		Combat.swing(p);
		Fx.sound(level, p.position(), SoundEvents.BEACON_ACTIVATE, 1f, 0.5f);

		Scheduler.repeat(0, 2, chargeTicks / 2, i -> {
			if (!Combat.alive(p)) {
				return;
			}
			Vec3 center = Combat.aimPoint(p, 3.0);
			Fx.purpleOrb(level, center, 0.3 + 1.0 * i / (chargeTicks / 2.0), i);
		});

		Scheduler.later(chargeTicks, () -> {
			if (Combat.alive(p)) {
				Combat.anim(p, AnimPose.FIRE, 12);
				Combat.swing(p);
				fireHollowPurple(p, level);
			}
		});
		return true;
	}

	/**
	 * Hollow Purple's flight. It has a horizontal and a vertical range budget (60 blocks each). Every block it
	 * breaks takes 0.25 off the horizontal budget and 0.1 off the vertical one, and each budget only limits travel
	 * along its own axis, so tunnelling sideways dies out faster than tunnelling up or down.
	 */
	private static void fireHollowPurple(ServerPlayer p, ServerLevel level) {
		Vec3 dir = p.getLookAngle();
		Vec3 start = p.getEyePosition().add(dir.scale(3.0));
		double speed = 2.5;
		int steps = (int) (Balance.PURPLE_BASE_RANGE / speed) + 2;
		double horizontalShare = Math.sqrt(dir.x * dir.x + dir.z * dir.z);
		double verticalShare = Math.abs(dir.y);
		double[] budget = {Balance.PURPLE_BASE_RANGE, Balance.PURPLE_BASE_RANGE}; // horizontal, vertical
		Set<LivingEntity> hit = new HashSet<>();
		boolean[] done = {false};

		Fx.sound(level, p.position(), SoundEvents.WARDEN_SONIC_BOOM, 1f, 0.6f);
		Scheduler.repeat(0, 1, steps, i -> {
			if (done[0]) {
				return;
			}
			double travelled = i * speed;
			if (travelled * horizontalShare > budget[0] || travelled * verticalShare > budget[1]) {
				done[0] = true; // ran out of range on one of the axes
				Fx.purpleOrb(level, start.add(dir.scale(travelled)), 1.6, i);
				Fx.dust(level, start.add(dir.scale(travelled)), Fx.PURPLE, 4.0f, 40, 1.5);
				return;
			}
			Vec3 pos = start.add(dir.scale(travelled));
			if (!Balance.PURPLE_BREAKS_BLOCKS && Combat.solidAt(level, pos)) {
				done[0] = true;
				Fx.dust(level, pos, Fx.PURPLE, 4.0f, 40, 1.5);
				return;
			}
			Fx.purpleOrb(level, pos, 1.6, i);
			Fx.dust(level, pos, Fx.PURPLE, 4.0f, 10, 1.2);
			for (LivingEntity victim : Combat.inRadius(level, pos, 3.0, p)) {
				if (hit.add(victim)) {
					if (!tryFinisher(p, level, victim, Balance.PURPLE_DAMAGE, true, Kind.FLASH)) {
						Combat.hit(p, victim, Balance.PURPLE_DAMAGE, true);
					}
				}
			}
			if (Balance.PURPLE_BREAKS_BLOCKS) {
				int broken = atomizeBlocks(level, pos, 2, Balance.PURPLE_DROP_CHANCE);
				budget[0] -= broken * Balance.PURPLE_X_LOSS;
				budget[1] -= broken * Balance.PURPLE_Y_LOSS;
			}
		});
	}

	/** Removes blocks in a sphere; each one has {@code dropChance} to drop as an item. Returns how many were removed. */
	private static int atomizeBlocks(ServerLevel level, Vec3 center, int radius, float dropChance) {
		BlockPos origin = BlockPos.containing(center);
		int removed = 0;
		for (int dx = -radius; dx <= radius; dx++) {
			for (int dy = -radius; dy <= radius; dy++) {
				for (int dz = -radius; dz <= radius; dz++) {
					if (dx * dx + dy * dy + dz * dz > radius * radius) {
						continue;
					}
					BlockPos pos = origin.offset(dx, dy, dz);
					if (breakBlock(level, pos, dropChance)) {
						removed++;
					}
				}
			}
		}
		return removed;
	}

	private static boolean breakBlock(ServerLevel level, BlockPos pos, float dropChance) {
		BlockState state = level.getBlockState(pos);
		if (state.isAir() || state.getDestroySpeed(level, pos) < 0) {
			return false;
		}
		if (dropChance > 0f && level.getRandom().nextFloat() < dropChance) {
			level.destroyBlock(pos, true);
		} else {
			level.removeBlock(pos, false);
		}
		return true;
	}

	/**
	 * Lapse Blue finisher. Holds the target midair inside a ball of debris (taken from the block below them) for a
	 * second, then it blows apart and delivers the kill. Only the debris orb and its one second delay are documented;
	 * everything else here is a guess.
	 */
	private static void lapseBlueFinisher(ServerPlayer p, ServerLevel level, LivingEntity target) {
		BlockState below = level.getBlockState(BlockPos.containing(target.position()).below());
		final BlockState debris = below.isAir() ? Blocks.STONE.defaultBlockState() : below;

		hold(target, 20);
		Fx.sound(level, target.position(), SoundEvents.ENDERMAN_TELEPORT, 1f, 0.5f);
		Scheduler.repeat(0, 2, 10, i -> {
			Vec3 c = Combat.center(target);
			Fx.debris(level, c, debris, 10, 0.6);
			Fx.dust(level, c, Fx.BLUE, 2.0f, 4, 0.5);
		});

		Scheduler.later(20, () -> {
			Vec3 c = Combat.center(target);
			endFinisher(p, target);
			for (LivingEntity other : Combat.inRadius(level, c, 3.0, p)) {
				if (other != target) {
					Combat.push(other, Combat.horizontal(other.position().subtract(c)).scale(0.9).add(0, 0.4, 0));
				}
			}
			Fx.dust(level, c, Fx.BLUE, 3.0f, 40, 1.0);
			Fx.debris(level, c, debris, 40, 1.2);
			level.sendParticles(ParticleTypes.EXPLOSION, c.x, c.y, c.z, 2, 0.4, 0.4, 0.4, 0.0);
			Fx.sound(level, c, SoundEvents.LIGHTNING_BOLT_THUNDER, 0.6f, 1.4f);
		});
	}

	/**
	 * Hollow Purple Nuke: Red MAX fired into the Blue orb left by a Lapse Blue MAX kill. The Red orb flies to the
	 * Blue orb, they merge, and two seconds later the result explodes. Damage runs from 100 at the centre down to 1
	 * at the edge, is unblockable, hurts you too, and carves a crater. It consumes the whole awakening.
	 */
	private static boolean hollowPurpleNuke(ServerPlayer p, ServerLevel level, KitState s) {
		Vec3 ball = s.comboCenter;
		if (ball == null) {
			return false;
		}
		s.clearCombo();
		s.awakenedTicks = 0; // costs the whole awakening bar
		s.dirty = true;

		Vec3 start = p.getEyePosition();
		Vec3 delta = ball.subtract(start);
		double distance = delta.length();
		Vec3 dir = distance < 1.0e-6 ? p.getLookAngle() : delta.scale(1.0 / distance);
		int flightTicks = Math.max(1, (int) Math.ceil(distance / 2.0));

		Fx.sound(level, p.position(), SoundEvents.WARDEN_SONIC_BOOM, 0.8f, 1.2f);
		Scheduler.repeat(0, 1, flightTicks, i -> {
			if (!Combat.alive(p)) {
				return;
			}
			Vec3 pos = start.add(dir.scale(Math.min(distance, (i + 1) * 2.0)));
			Fx.dust(level, pos, Fx.RED, 2.5f, 8, 0.25);
		});
		Scheduler.later(flightTicks, () -> startNuke(p, level, ball));
		return true;
	}

	private static void startNuke(ServerPlayer p, ServerLevel level, Vec3 center) {
		if (!Combat.alive(p)) {
			return; // dying while casting interrupts it
		}
		int fuse = Balance.NUKE_FUSE_TICKS;
		Fx.sound(level, center, SoundEvents.BEACON_ACTIVATE, 1.5f, 0.4f);

		Scheduler.repeat(0, 2, fuse / 2, i -> {
			double size = 0.6 + 2.4 * i / (fuse / 2.0);
			Fx.purpleOrb(level, center, size, i);
			Fx.ring(level, center, size * 2.0, i * 0.5, 0.8, Fx.PURPLE, 2.0f, 24);
		});
		Scheduler.later(fuse, () -> explodeNuke(p, level, center));
	}

	private static void explodeNuke(ServerPlayer p, ServerLevel level, Vec3 center) {
		double radius = Balance.NUKE_RADIUS;

		for (LivingEntity victim : Combat.inRadius(level, center, radius, p)) {
			float damage = nukeDamage(victim.position().distanceTo(center), radius);
			if (tryFinisher(p, level, victim, damage, true, Kind.FLASH)) {
				continue;
			}
			Combat.hit(p, victim, damage, true);
			Vec3 away = Combat.horizontal(victim.position().subtract(center));
			Combat.push(victim, away.scale(1.8).add(0, 0.7, 0));
		}
		// It damages the caster too.
		double selfDistance = p.position().distanceTo(center);
		if (p.isAlive() && selfDistance <= radius) {
			p.hurtServer(level, level.damageSources().generic(), nukeDamage(selfDistance, radius) * Balance.HP_SCALE);
		}

		Fx.dust(level, center, Fx.PURPLE, 5.0f, 200, radius * 0.4);
		Fx.dust(level, center, Fx.BLUE, 3.0f, 60, radius * 0.4);
		Fx.dust(level, center, Fx.RED, 3.0f, 60, radius * 0.4);
		level.sendParticles(ParticleTypes.EXPLOSION, center.x, center.y, center.z, 12, radius * 0.25, radius * 0.25, radius * 0.25, 0.0);
		Fx.sound(level, center, SoundEvents.WARDEN_SONIC_BOOM, 2.0f, 0.5f);
		Fx.sound(level, center, SoundEvents.LIGHTNING_BOLT_THUNDER, 2.0f, 0.6f);

		if (Balance.PURPLE_BREAKS_BLOCKS) {
			destroySphere(level, center, Balance.NUKE_TERRAIN_RADIUS);
		}
	}

	/** 100 at the centre, falling to 1 at {@code radius}, in Roblox units. */
	private static float nukeDamage(double distance, double radius) {
		double falloff = Math.max(0.0, 1.0 - distance / radius);
		return (float) Math.max(1.0, 100.0 * falloff);
	}

	/** Removes a sphere of blocks one horizontal layer per tick, so a big crater does not stall the server in one tick. */
	private static void destroySphere(ServerLevel level, Vec3 center, int radius) {
		BlockPos origin = BlockPos.containing(center);
		Scheduler.repeat(0, 1, radius * 2 + 1, layer -> {
			int dy = layer - radius;
			for (int dx = -radius; dx <= radius; dx++) {
				for (int dz = -radius; dz <= radius; dz++) {
					if (dx * dx + dy * dy + dz * dz > radius * radius) {
						continue;
					}
					breakBlock(level, origin.offset(dx, dy, dz), Balance.NUKE_DROP_CHANCE);
				}
			}
		});
	}

	/** The Max Purple blast: the big purple explosion with its crater (damage is dealt by the move that calls it). */
	private static void maxPurpleBlast(ServerLevel level, Vec3 center) {
		double radius = Balance.NUKE_RADIUS;
		Fx.dust(level, center, Fx.PURPLE, 5.0f, 200, radius * 0.4);
		Fx.dust(level, center, Fx.BLUE, 3.0f, 60, radius * 0.4);
		Fx.dust(level, center, Fx.RED, 3.0f, 60, radius * 0.4);
		for (int k = 0; k < 4; k++) {
			Fx.ring(level, center, radius * (0.2 + 0.2 * k), k, 0.4 * k, Fx.PURPLE, 2.0f, 30);
		}
		level.sendParticles(ParticleTypes.EXPLOSION_EMITTER, center.x, center.y, center.z, 3, 2.0, 2.0, 2.0, 0.0);
		Fx.sound(level, center, SoundEvents.WARDEN_SONIC_BOOM, 2.0f, 0.5f);
		Fx.sound(level, center, SoundEvents.LIGHTNING_BOLT_THUNDER, 2.0f, 0.6f);
		if (Balance.PURPLE_BREAKS_BLOCKS) {
			destroySphere(level, center, Balance.NUKE_TERRAIN_RADIUS);
		}
	}

	/**
	 * Expands a domain around you for 14 seconds. Everything caught inside is stunned until it ends,
	 * so your other moves can finish them. The 35 stud radius is assumed.
	 */
	private static boolean infiniteVoid(ServerPlayer p, ServerLevel level, KitState s) {
		if (s.domainActive) {
			Combat.actionBar(p, "Domain already active");
			return false;
		}
		s.domainActive = true;
		int token = ++s.domainToken;
		Vec3 center = p.position();
		double radius = Balance.studs(35);
		int duration = 14 * 20;
		int expand = 20; // the domain grows outward for one second, then closes on everyone inside
		Set<LivingEntity> caught = Collections.newSetFromMap(new IdentityHashMap<>());

		Combat.swing(p);
		Fx.sound(level, center, SoundEvents.ELDER_GUARDIAN_CURSE, 1f, 0.6f);
		Combat.actionBar(p, "DOMAIN EXPANSION: INFINITE VOID");
		BlockDomain[] dome = {null};
		if (Balance.BLOCK_DOMAIN) {
			dome[0] = BlockDomain.build(level, center.add(0, 1.0, 0), radius, expand);
		}

		Scheduler.repeat(0, 1, duration, i -> {
			if (!s.domainActive || s.domainToken != token) {
				return;
			}
			if (!Combat.alive(p) || Combat.levelOf(p) != level) {
				s.domainActive = false;
				caught.clear();
				if (dome[0] != null) {
					dome[0].restore(20);
				}
				return;
			}
			double shown = radius * Math.min(1.0, (i + 1) / (double) expand);
			if (i % 3 == 0) {
				if (dome[0] == null) {
					Fx.domainShell(level, center, shown, i, Fx.VOID, 0x8A5CFF);
				} else {
					Fx.domainInterior(level, center, radius, i);
				}
			}
			if (i < expand) {
				return;
			}
			// Everyone inside is trapped: stunned, unable to attack, and unable to leave the dome.
			for (LivingEntity victim : Combat.inRadius(level, center, radius, p)) {
				if (caught.add(victim) && victim instanceof ServerPlayer trapped) {
					Combat.actionBar(trapped, "Trapped in Infinite Void");
				}
			}
			caught.removeIf(e -> !e.isAlive());
			for (LivingEntity victim : caught) {
				Combat.disarm(victim, 3);
				if (i % 5 == 0) {
					Combat.stun(victim, 15);
					victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 40, 0, false, false));
				}
				Vec3 offset = victim.position().subtract(center);
				double distance = offset.length();
				if (distance > radius - 0.8) {
					Combat.moveTo(victim, center.add(offset.scale((radius - 1.2) / distance)));
					Combat.push(victim, Vec3.ZERO);
				}
			}
		});
		Scheduler.later(duration, () -> {
			if (s.domainToken == token) {
				s.domainActive = false;
				caught.clear();
			}
			if (dome[0] != null) {
				dome[0].restore(30); // the dome comes down over 1.5 seconds
			}
		});
		return true;
	}

	/**
	 * Brief domain followed by a three-phase rush: 35, 120 and 65 damage, 220 per person if every phase lands.
	 * Needs Six Eyes and consumes it. The real input is not documented, so it has its own key. The radius is
	 * assumed, and every phase is applied to everyone caught instead of tracking a rush path.
	 */
	private static boolean zeroPointTwo(ServerPlayer p, ServerLevel level, KitState s) {
		if (!s.awakened()) {
			Combat.actionBar(p, "Requires Six Eyes");
			return false;
		}
		double radius = Balance.studs(35);
		List<LivingEntity> caught = Combat.inRadius(level, p.position(), radius, p);
		if (caught.isEmpty()) {
			Combat.actionBar(p, "No targets in range");
			return false;
		}
		s.awakenedTicks = 0;
		s.dirty = true;

		for (LivingEntity victim : caught) {
			Combat.stun(victim, 50);
			Combat.disarm(victim, 50);
			victim.addEffect(new MobEffectInstance(MobEffects.DARKNESS, 50, 0, false, false));
		}
		Vec3 domainCenter = p.position();
		Scheduler.repeat(0, 3, 24, i -> {
			double shown = radius * Math.min(1.0, (i + 1) / 6.0);
			Fx.domainShell(level, domainCenter, shown, i * 3, Fx.PURPLE, Fx.RED);
		});
		Combat.swing(p);
		Fx.sound(level, p.position(), SoundEvents.ELDER_GUARDIAN_CURSE, 1f, 1.2f);
		Combat.actionBar(p, "0.2 DOMAIN");

		float[] phaseDamage = {35f, 120f, 65f};
		for (int phase = 0; phase < phaseDamage.length; phase++) {
			float damage = phaseDamage[phase];
			final boolean last = phase == phaseDamage.length - 1;
			Scheduler.later(10 + phase * 12, () -> {
				if (!Combat.alive(p)) {
					return;
				}
				for (LivingEntity victim : caught) {
					if (victim.isAlive()) {
						if (!tryFinisher(p, level, victim, damage, true, Kind.FLASH)) {
							Combat.hit(p, victim, damage, true);
						}
						Fx.dust(level, Combat.center(victim), Fx.PURPLE, 3.0f, 25, 0.5);
					}
				}
				Fx.sound(level, p.position(), SoundEvents.WARDEN_SONIC_BOOM, 0.7f, 1.0f + 0.2f);
				if (last) {
					// The final blow is Max Purple: the big blast and crater over the caught targets.
					Vec3 sum = Vec3.ZERO;
					for (LivingEntity victim : caught) {
						sum = sum.add(victim.position());
					}
					maxPurpleBlast(level, sum.scale(1.0 / caught.size()));
				}
			});
		}
		return true;
	}
}
