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
				// Dying drops Six Eyes and the bar, like a fresh life in the original.
				if (s.awakenedTicks > 0 || s.awakeningBar > 0) {
					s.awakenedTicks = 0;
					s.awakeningBar = 0;
					s.dirty = true;
				}
			} else if (s.awakenedTicks > 0) {
				s.awakenedTicks--;
				if (s.awakenedTicks == 0) {
					Combat.actionBar(player, "Six Eyes faded");
					s.dirty = true;
				}
			}
			sync(player, s, now);
		}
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
		s.readyAt[move.ordinal()] = now + move.cooldownTicks;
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
