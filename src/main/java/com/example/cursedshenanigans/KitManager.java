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

	/** The awakened list last sent to clients, so it is only resent when it changes (and every five seconds regardless). */
	private static String lastAwakened = null;

	public static void clear() {
		lastAwakened = null;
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

			if (!s.loaded) {
				Progress.apply(player.getUUID(), s);
				s.dirty = true;
			}
			if (!player.isAlive()) {
				// Dying ends Six Eyes; level, experience and cursed energy are kept.
				if (!s.dead) {
					s.dead = true;
					s.sixEyes = false;
					s.dirty = true;
				}
			} else {
				if (s.dead) {
					s.dead = false;
				}
				float max = Balance.maxCe(s.level);
				if (s.infiniteCe) {
					s.ce = max;
				} else if (s.ce < max) {
					float regen = Balance.CE_REGEN_BASE + Balance.CE_REGEN_PER_LEVEL * s.level;
					s.ce = Math.min(max, s.ce + (s.sixEyes ? regen * Balance.SIX_EYES_REGEN_MULT : regen));
				}
			}
			blockUpkeep(player, s, now);
			hoverUpkeep(player, s, now);
			sync(player, s, now);
		}
		broadcastAwakened(server, now);
		if (now % 1200 == 0) {
			saveAll(server);
		}
	}

	/** Writes every online player's level and experience to disk. */
	public static void saveAll(MinecraftServer server) {
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			KitState s = STATES.get(player.getUUID());
			if (s != null && s.loaded) {
				Progress.store(player.getUUID(), s);
			}
		}
		Progress.flush();
	}

	public static int levelOf(ServerPlayer player) {
		return state(player).level;
	}

	/** Adds experience, handling level-ups (full cursed energy refill and a message listing new moves). */
	public static void gainXp(ServerPlayer player, int amount) {
		KitState s = state(player);
		if (!s.loaded) {
			Progress.apply(player.getUUID(), s);
		}
		if (s.level >= Balance.MAX_LEVEL) {
			return;
		}
		s.xp += amount;
		boolean leveled = false;
		while (s.level < Balance.MAX_LEVEL && s.xp >= Balance.xpToNext(s.level)) {
			s.xp -= Balance.xpToNext(s.level);
			s.level++;
			leveled = true;
			announceLevel(player, s);
		}
		if (s.level >= Balance.MAX_LEVEL) {
			s.xp = 0;
		}
		Progress.store(player.getUUID(), s);
		if (leveled) {
			s.ce = Balance.maxCe(s.level);
			Progress.flush();
		}
		s.dirty = true;
	}

	private static void announceLevel(ServerPlayer player, KitState s) {
		StringBuilder unlocked = new StringBuilder();
		for (Move move : Move.values()) {
			if (move.unlockLevel == s.level) {
				unlocked.append(unlocked.length() == 0 ? "" : ", ").append(move.displayName);
			}
		}
		Combat.actionBar(player, "LEVEL " + s.level + (unlocked.length() > 0 ? "  -  Unlocked: " + unlocked : ""));
		ServerLevel level = Combat.levelOf(player);
		Fx.sound(level, player.position(), net.minecraft.sounds.SoundEvents.PLAYER_LEVELUP, 1f, 1f);
		Fx.dust(level, player.position().add(0, 1, 0), Fx.PURPLE, 2f, 30, 0.7);
	}

	/** Testing command: sets the level directly. */
	public static void setLevel(ServerPlayer player, int newLevel) {
		KitState s = state(player);
		s.level = Math.max(1, Math.min(Balance.MAX_LEVEL, newLevel));
		s.xp = 0;
		s.ce = Balance.maxCe(s.level);
		s.loaded = true;
		Progress.store(player.getUUID(), s);
		Progress.flush();
		s.dirty = true;
	}

	/** Tells every client which players are awakened, so everyone sees their blue eyes. */
	private static void broadcastAwakened(MinecraftServer server, int now) {
		StringBuilder list = new StringBuilder();
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			KitState s = STATES.get(player.getUUID());
			if (s != null && s.awakened() && player.isAlive()) {
				if (list.length() > 0) {
					list.append(',');
				}
				list.append(player.getUUID());
			}
		}
		String current = list.toString();
		if (current.equals(lastAwakened) && now % 100 != 0) {
			return;
		}
		lastAwakened = current;
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			ServerPlayNetworking.send(player, new com.example.cursedshenanigans.net.AwakenedPayload(current));
		}
	}

	/**
	 * Casting a big move in the air: floats you up a little and holds you there (no gravity) for {@code ticks}.
	 * Does nothing if you are on the ground, so ground casts behave as before.
	 */
	public static void hover(ServerPlayer player, int ticks) {
		if (!Combat.alive(player) || player.onGround()) {
			return;
		}
		KitState s = state(player);
		int now = Combat.levelOf(player).getServer().getTickCount();
		s.hoverUntil = Math.max(s.hoverUntil, now + ticks);
		if (!s.hovering) {
			s.hovering = true;
			s.hoverRise = 4;
			player.setNoGravity(true);
		}
	}

	/** Lets a hovering player fall again right away. */
	public static void endHover(ServerPlayer player) {
		KitState s = STATES.get(player.getUUID());
		if (s != null) {
			s.hoverUntil = 0;
		}
	}

	private static void hoverUpkeep(ServerPlayer player, KitState s, int now) {
		if (s.hovering) {
			if (!player.isAlive() || now >= s.hoverUntil) {
				s.hovering = false;
				s.hoverRise = 0;
				player.setNoGravity(false);
			} else if (s.hoverRise > 0) {
				s.hoverRise--;
				// A short lift (about 0.6 blocks), then the last tick cancels the upward speed so you stay put.
				Combat.push(player, s.hoverRise > 0 ? new Vec3(0, 0.2, 0) : Vec3.ZERO);
			}
		} else if (player.isNoGravity() && !player.isSpectator()) {
			player.setNoGravity(false); // cleans up a hover flag left over from before a restart or disconnect
		}
	}

	/** Testing command: every cooldown, the dash and a broken guard are reset. */
	public static void resetCooldowns(ServerPlayer player) {
		KitState s = state(player);
		java.util.Arrays.fill(s.readyAt, 0);
		s.dashReadyAt = 0;
		s.guardBrokenUntil = 0;
		s.guard = Balance.GUARD_MAX;
		s.busyUntil = 0;
		s.dirty = true;
	}

	/** Testing command: toggles unlimited cursed energy. Returns the new state. */
	public static boolean toggleInfiniteCe(ServerPlayer player) {
		KitState s = state(player);
		s.infiniteCe = !s.infiniteCe;
		s.dirty = true;
		return s.infiniteCe;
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
				new KitSyncPayload(s.ce, Balance.maxCe(s.level), s.level, s.xp, Balance.xpToNext(s.level), s.sixEyes,
						s.comboTicksLeft(now), cooldowns));
	}

	private static int costOf(KitState s, int base) {
		return Math.round(base * (s.sixEyes ? Balance.SIX_EYES_COST_MULT : 1f));
	}

	public static void tryUse(ServerPlayer player, Input input, boolean ultimate) {
		if (!Combat.alive(player) || player.isSpectator()) {
			return;
		}
		KitState s = state(player);
		ServerLevel level = Combat.levelOf(player);
		int now = level.getServer().getTickCount();

		// Reversal Red MAX + Teleport: pressed in time, Teleport sends a Red back along the beam instead of teleporting.
		if (input == Input.SPECIAL && now < s.redMaxWindowUntil && !s.redMaxReturnWanted) {
			int cost = costOf(s, Balance.RED_RETURN_CE_COST);
			if (!s.infiniteCe && s.ce < cost) {
				Combat.actionBar(player, "Not enough cursed energy (" + cost + ")");
				return;
			}
			if (!s.infiniteCe) {
				s.ce -= cost;
			}
			s.redMaxReturnWanted = true;
			HonouredOne.requestRedReturn(player, level, s);
			s.dirty = true;
			return;
		}

		Move move = input.move(ultimate);
		if (move == null) {
			return;
		}
		if (s.level < move.unlockLevel) {
			Combat.actionBar(player, move.displayName + " unlocks at level " + move.unlockLevel);
			return;
		}
		// Red MAX fired while a Blue orb lingers becomes the Hollow Purple Nuke (once that is unlocked).
		if (move == Move.REVERSAL_RED_MAX && s.comboActive(now, level) && s.level >= Move.HOLLOW_PURPLE_NUKE.unlockLevel) {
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
		int cost = costOf(s, move.ceCost);
		if (!s.infiniteCe && s.ce < cost) {
			Combat.actionBar(player, "Not enough cursed energy (" + cost + " needed)");
			return;
		}
		if (!HonouredOne.perform(move, player, level, s)) {
			return;
		}
		if (!s.infiniteCe) {
			s.ce = Math.max(0f, s.ce - cost);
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
}
