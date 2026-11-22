package com.example.cursedshenanigans;

import com.example.cursedshenanigans.net.KitSyncPayload;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

/** Per-player kit state: cooldowns, the awakening bar and Six Eyes timer, input handling and client sync. */
public final class KitManager {
	private static final Map<UUID, KitState> STATES = new HashMap<>();

	private KitManager() {
	}

	private static KitState state(ServerPlayer player) {
		return STATES.computeIfAbsent(player.getUUID(), id -> new KitState());
	}

	public static void clear() {
		STATES.clear();
		HonouredOne.reset();
		Combat.clearDisarmed();
	}

	public static void tick(MinecraftServer server) {
		Scheduler.tick();
		int now = server.getTickCount();

		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			KitState s = state(player);

			// The lingering Blue orb from a Lapse Blue MAX kill: draw it, and drop it on expiry or death.
			if (s.comboCenter != null) {
				if (now >= s.comboExpiry || !player.isAlive()) {
					s.clearCombo();
					s.dirty = true;
				} else if (now % 2 == 0) {
					Fx.dust(s.comboLevel, s.comboCenter, Fx.BLUE, 3.0f, 8, 0.6);
				}
			}

			if (!player.isAlive()) {
				// Dying ends Six Eyes and costs 5% of the awakening bar (once per death); the rest is kept.
				if (!s.dead) {
					s.dead = true;
					// Dying while awakened ends Six Eyes (the bar is already at 0 from activating it).
					// Dying while not awakened leaves the bar untouched.
					s.awakenedTicks = 0;
					s.dirty = true;
				}
			} else if (s.dead) {
				s.dead = false;
			} else if (s.awakenedTicks > 0) {
				s.awakenedTicks--;
				if (s.awakenedTicks == 0) {
					Combat.actionBar(player, "Six Eyes faded");
					s.dirty = true;
				}
			}
			blockUpkeep(player, s, now);
			sync(player, s, now);
		}
	}

	private static void blockUpkeep(ServerPlayer player, KitState s, int now) {
		if (s.blocking && (!player.isAlive() || now < s.guardBrokenUntil)) {
			s.blocking = false;
		}
		if (s.blocking) {
			if (now % 4 == 0) {
				player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, 6, 1, false, false));
				Vec3 look = Combat.horizontal(player.getLookAngle());
				Vec3 shield = player.position().add(0, 1.0, 0).add(look.scale(0.9));
				Fx.ring(Combat.levelOf(player), shield, 0.7, now * 0.3, 1.5707963, 0xCFE6FF, 1.0f, 8);
			}
		} else if (s.guard < Balance.GUARD_MAX && now >= s.guardBrokenUntil) {
			s.guard = Math.min(Balance.GUARD_MAX, s.guard + Balance.GUARD_REGEN_PER_TICK);
		}
	}

	/** Block key held or released. Can't start while casting or while the guard is broken. */
	public static void setBlocking(ServerPlayer player, boolean holding) {
		KitState s = state(player);
		int now = Combat.levelOf(player).getServer().getTickCount();
		if (!holding) {
			s.blocking = false;
			return;
		}
		if (Combat.alive(player) && !player.isSpectator() && now >= s.guardBrokenUntil && now >= s.busyUntil) {
			s.blocking = true;
		}
	}

	/** Dash (Q): a quick burst of movement in the held direction (straight ahead if no movement key is held). */
	public static void dash(ServerPlayer player, int forward, int strafe) {
		if (!Combat.alive(player) || player.isSpectator()) {
			return;
		}
		KitState s = state(player);
		int now = Combat.levelOf(player).getServer().getTickCount();
		if (now < s.dashReadyAt || now < s.busyUntil) {
			return;
		}
		forward = Math.max(-1, Math.min(1, forward));
		strafe = Math.max(-1, Math.min(1, strafe));
		if (forward == 0 && strafe == 0) {
			forward = 1;
		}
		double yaw = Math.toRadians(player.getYRot());
		Vec3 ahead = new Vec3(-Math.sin(yaw), 0, Math.cos(yaw));
		Vec3 right = new Vec3(-Math.cos(yaw), 0, -Math.sin(yaw));
		Vec3 dir = ahead.scale(forward).add(right.scale(strafe)).normalize();
		s.blocking = false;
		s.dashReadyAt = now + Balance.DASH_COOLDOWN_TICKS;
		// In the air the dash is shorter and does not climb, since the momentum would otherwise carry you very far.
		boolean airborne = !player.onGround();
		double speed = airborne ? Balance.DASH_SPEED * Balance.DASH_AIR_MULT : Balance.DASH_SPEED;
		Combat.push(player, dir.scale(speed).add(0, airborne ? 0.0 : 0.1, 0));
		ServerLevel level = Combat.levelOf(player);
		Fx.dust(level, player.position().add(0, 0.5, 0), 0xE6F0FF, 1.5f, 12, 0.3);
		Fx.sound(level, player.position(), net.minecraft.sounds.SoundEvents.PLAYER_ATTACK_SWEEP, 0.7f, 1.4f);
	}

	/** True if the player is holding Block and has guard left. */
	public static boolean isBlocking(Entity entity) {
		if (!(entity instanceof ServerPlayer player)) {
			return false;
		}
		KitState s = STATES.get(player.getUUID());
		return s != null && s.blocking && player.isAlive();
	}

	/**
	 * Damage hook: returns true if Block stops this hit. Melee and projectiles that come from in front are stopped;
	 * attacks from behind or the side, and unblockable moves, go through. The hit drains guard; at zero it breaks.
	 */
	public static boolean tryBlock(ServerPlayer player, DamageSource source, float amount) {
		KitState s = STATES.get(player.getUUID());
		if (s == null || !s.blocking || !player.isAlive()) {
			return false;
		}
		Entity from = source.getDirectEntity() != null ? source.getDirectEntity() : source.getEntity();
		if (from == null || !Combat.inFront(player, from.position())) {
			return false;
		}
		ServerLevel level = Combat.levelOf(player);
		Fx.sound(level, player.position(), net.minecraft.sounds.SoundEvents.SHIELD_BLOCK.value(), 1f, 1.2f);
		Fx.puff(level, 0xCFE6FF, player.getX(), player.getY() + 1.2, player.getZ(), 8, 0.3, 0.3, 0.3, 0.2);
		return true; // Block never wears out from damage; see breakGuard for what does stop it
	}

	/**
	 * Forces a blocking player's guard down (Reversal Red does this): Block ends, they are stunned briefly and cannot
	 * block again for a few seconds. The hit that caused it then goes through.
	 */
	public static void breakGuard(net.minecraft.world.entity.LivingEntity entity) {
		if (!(entity instanceof ServerPlayer player)) {
			return;
		}
		KitState s = STATES.get(player.getUUID());
		if (s == null || !s.blocking) {
			return;
		}
		ServerLevel level = Combat.levelOf(player);
		s.blocking = false;
		s.guardBrokenUntil = level.getServer().getTickCount() + Balance.GUARD_BREAK_TICKS;
		Combat.stun(player, 20);
		Combat.actionBar(player, "Guard broken");
		Fx.sound(level, player.position(), net.minecraft.sounds.SoundEvents.SHIELD_BREAK.value(), 1f, 1f);
	}

	private static void sync(ServerPlayer player, KitState s, int now) {
		if (!s.dirty && now % 5 != 0) {
			return;
		}
		s.dirty = false;
		List<Integer> cooldowns = new ArrayList<>(Move.values().length);
		for (Move move : Move.values()) {
			cooldowns.add(Math.max(0, s.readyAt[move.ordinal()] - now));
		}
		ServerPlayNetworking.send(player,
				new KitSyncPayload(s.awakeningBar, s.awakenedTicks, s.comboTicksLeft(now), cooldowns));
	}

	public static void tryUse(ServerPlayer player, Input input) {
		if (!Combat.alive(player) || player.isSpectator()) {
			return;
		}
		KitState s = state(player);
		ServerLevel level = Combat.levelOf(player);
		int now = level.getServer().getTickCount();

		Move move = input.move(s.awakened());
		if (move == null) {
			if (input == Input.ZERO_POINT_TWO) {
				Combat.actionBar(player, "Requires Six Eyes");
			}
			return;
		}
		// Red MAX fired while a Blue orb lingers becomes the Hollow Purple Nuke.
		if (move == Move.REVERSAL_RED_MAX && s.comboActive(now, level)) {
			move = Move.HOLLOW_PURPLE_NUKE;
		}

		if (now < s.busyUntil) {
			return; // still casting something else: one move at a time
		}
		int readyAt = s.readyAt[move.ordinal()];
		if (move == Move.HOLLOW_PURPLE_NUKE) {
			readyAt = Math.max(readyAt, s.readyAt[Move.REVERSAL_RED_MAX.ordinal()]);
		}
		if (now < readyAt) {
			return; // the HUD already shows the cooldown
		}
		if (!HonouredOne.perform(move, player, level, s)) {
			return;
		}
		s.blocking = false;
		s.busyUntil = now + HonouredOne.lockTicks(move);
		s.readyAt[move.ordinal()] = now + move.cooldownTicks;
		// The two domains share one cooldown: using either puts the other on the same timer.
		if (move == Move.INFINITE_VOID) {
			s.readyAt[Move.ZERO_POINT_TWO.ordinal()] = Math.max(s.readyAt[Move.ZERO_POINT_TWO.ordinal()], now + move.cooldownTicks);
		} else if (move == Move.ZERO_POINT_TWO) {
			s.readyAt[Move.INFINITE_VOID.ordinal()] = Math.max(s.readyAt[Move.INFINITE_VOID.ordinal()], now + move.cooldownTicks);
		}
		if (move == Move.HOLLOW_PURPLE_NUKE) {
			s.readyAt[Move.REVERSAL_RED_MAX.ordinal()] = now + Move.REVERSAL_RED_MAX.cooldownTicks;
		}
		s.dirty = true;
	}

	/** Called whenever a move lands damage. The bar does not fill while Six Eyes is active. */
	public static void addAwakening(ServerPlayer player, float robloxDamage) {
		KitState s = state(player);
		if (s.awakened()) {
			return;
		}
		s.awakeningBar = Math.min(Balance.MAX_AWAKENING, s.awakeningBar + robloxDamage * Balance.AWAKENING_PER_DAMAGE);
	}
}
