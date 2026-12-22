package com.example.cursedshenanigans.client;

import com.example.cursedshenanigans.Move;
import com.example.cursedshenanigans.net.KitSyncPayload;
import java.util.List;

/**
 * The client's copy of the kit state. The server sends the real values a few times a second;
 * between updates the client counts cooldowns and timers down itself so the HUD moves smoothly.
 */
public final class ClientKitState {
	public static float ce = 100f;
	public static float maxCe = 100f;
	public static int level = 1;
	public static int xp = 0;
	public static int xpToNext = 40;
	public static boolean sixEyes = false;
	/** Ticks left to fire Red MAX into the lingering Blue orb for the Hollow Purple Nuke. */
	public static int comboTicks = 0;
	/** Hint line drawn above the ability bar, and how many ticks it stays. */
	public static String hint = "";
	public static int hintTicks = 0;
	public static final int[] COOLDOWNS = new int[Move.values().length];

	private ClientKitState() {
	}

	public static boolean awakened() {
		return sixEyes;
	}

	public static boolean comboActive() {
		return comboTicks > 0;
	}

	public static void apply(KitSyncPayload payload) {
		ce = payload.ce();
		maxCe = payload.maxCe();
		level = payload.level();
		xp = payload.xp();
		xpToNext = payload.xpToNext();
		sixEyes = payload.sixEyes();
		comboTicks = payload.comboTicks();
		List<Integer> cooldowns = payload.cooldowns();
		for (int i = 0; i < COOLDOWNS.length && i < cooldowns.size(); i++) {
			COOLDOWNS[i] = cooldowns.get(i);
		}
	}

	public static void showHint(String message) {
		hint = message;
		hintTicks = 70;
	}

	public static void tick() {
		if (hintTicks > 0) {
			hintTicks--;
		}
		if (comboTicks > 0) {
			comboTicks--;
		}
		for (int i = 0; i < COOLDOWNS.length; i++) {
			if (COOLDOWNS[i] > 0) {
				COOLDOWNS[i]--;
			}
		}
	}
}
