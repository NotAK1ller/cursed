package com.example.cursedshenanigans;

/**
 * Every move. Each has a cursed energy cost and a level it unlocks at. Cooldowns are in the original game's seconds; the ones marked
 * "not published" are guesses. {@code shortName} is what fits inside a HUD slot.
 */
public enum Move {
	// Cooldown (seconds), cursed energy cost, level at which the move unlocks.
	LAPSE_BLUE("Lapse Blue", "Lapse Blue", 13, 10, 1),
	RAPID_PUNCHES("Rapid Punches", "Rapid Punches", 15, 8, 1),
	REVERSAL_RED("Reversal Red", "Reversal Red", 20, 15, 2),
	TWOFOLD_KICK("Twofold Kick", "Twofold Kick", 18, 12, 3),
	LIMITLESS("Teleport", "Teleport", 15, 10, 4),

	/** Toggles Six Eyes: triple cursed energy regeneration and half cost on every move. Free to use. */
	AWAKEN("Six Eyes", "Six Eyes", 0, 0, 6),

	// Ultimates (hold the ultimate key with Z X C V)
	LAPSE_BLUE_MAX("Lapse Blue MAX", "Lapse Blue MAX", 17, 40, 8),
	REVERSAL_RED_MAX("Reversal Red MAX", "Reversal Red MAX", 10, 45, 10),
	HOLLOW_PURPLE("Hollow Purple", "Hollow Purple", 40, 70, 13),
	ZERO_POINT_TWO("0.2 Second Domain", "0.2 Second Domain", 60, 90, 16), // cooldown not published
	INFINITE_VOID("Infinite Void", "Infinite Void", 120, 100, 18),

	/**
	 * Red MAX fired into a lingering Blue orb. It has no cooldown of its own: it shares Reversal Red MAX's
	 * cooldown and costs a huge amount of cursed energy.
	 */
	HOLLOW_PURPLE_NUKE("Max Purple", "Max Purple", 0, 120, 20);

	public final String displayName;
	public final String shortName;
	public final int cooldownTicks;
	public final int ceCost;
	public final int unlockLevel;

	Move(String displayName, String shortName, int cooldownSeconds, int ceCost, int unlockLevel) {
		this.displayName = displayName;
		this.shortName = shortName;
		this.cooldownTicks = cooldownSeconds * 20;
		this.ceCost = ceCost;
		this.unlockLevel = unlockLevel;
	}
}
