package com.example.cursedshenanigans;

import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;

/** Server-side per-player state. Held in memory only, so it resets when the server restarts. */
final class KitState {
	/** Cursed energy, 0 to the level's maximum. */
	float ce = 100f;
	int level = 1;
	int xp = 0;
	/** Six Eyes is on: triple regeneration, half cost. */
	boolean sixEyes = false;
	/** Whether the player's saved progress has been loaded yet. */
	boolean loaded = false;

	/** Server tick at which each move becomes usable again, indexed by Move ordinal. */
	final int[] readyAt = new int[Move.values().length];

	/** Infinite Void bookkeeping. The token stops an old domain's scheduled steps from touching a new one. */
	boolean domainActive = false;
	int domainToken = 0;

	/**
	 * The lingering Blue orb left behind when Lapse Blue MAX kills someone. While it exists, Reversal Red MAX
	 * turns into the Hollow Purple Nuke.
	 */
	Vec3 comboCenter = null;
	ServerLevel comboLevel = null;
	int comboExpiry = 0;

	/** Target launched by Lapse Blue's kick; Limitless can kick them back down until {@code airborneUntil}. */
	net.minecraft.world.entity.LivingEntity airborneTarget = null;
	int airborneUntil = 0;

	/**
	 * Reversal Red MAX + Teleport combo. Pressing Teleport before {@code redMaxWindowUntil} marks the beam to send a
	 * Red back toward you once it ends; {@code redMaxEnd} is where the beam stopped (null while it is still flying).
	 */
	int redMaxWindowUntil = 0;
	boolean redMaxReturnWanted = false;
	Vec3 redMaxEnd = null;
	ServerLevel redMaxLevel = null;

	/** Hovering: moves cast in the air hold you up (no gravity) until {@code hoverUntil}; {@code hoverRise} ticks of lift remain. */
	boolean hovering = false;
	int hoverUntil = 0;
	int hoverRise = 0;

	/** Testing command: cursed energy never runs out. */
	boolean infiniteCe = false;

	/** Server tick until which another move cannot be started (the current one is still casting). */
	int busyUntil = 0;

	/** Block: held state, remaining guard (HP of damage it can still soak) and the tick it works again after breaking. */
	/** True while the player is dead, so the death penalty is only applied once per death. */
	boolean dead = false;
	boolean blocking = false;
	float guard = Balance.GUARD_MAX;
	int guardBrokenUntil = 0;
	int dashReadyAt = 0;

	/** Set when the client should hear about a change right away instead of at the next periodic sync. */
	boolean dirty = true;

	boolean awakened() {
		return sixEyes;
	}

	boolean comboActive(int now, ServerLevel level) {
		return comboCenter != null && comboLevel == level && now < comboExpiry;
	}

	int comboTicksLeft(int now) {
		return comboCenter == null ? 0 : Math.max(0, comboExpiry - now);
	}

	void clearCombo() {
		comboCenter = null;
		comboLevel = null;
		comboExpiry = 0;
	}
}
