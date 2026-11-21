package com.example.cursedshenanigans;

/**
 * Every move of the Honoured One kit. Cooldowns are in the original game's seconds; the ones marked
 * "not published" are guesses. {@code shortName} is what fits inside a HUD slot.
 */
public enum Move {
	// Base kit
	LAPSE_BLUE("Lapse Blue", "Blue", 13),
	REVERSAL_RED("Reversal Red", "Red", 20),
	RAPID_PUNCHES("Rapid Punches", "Punches", 15),
	TWOFOLD_KICK("Twofold Kick", "Kick", 18),
	LIMITLESS("Limitless", "Limitless", 15),

	// Awakening
	AWAKEN("Six Eyes", "Awaken", 0),

	// Awakened kit (Six Eyes)
	LAPSE_BLUE_MAX("Lapse Blue MAX", "Blue MAX", 17),
	REVERSAL_RED_MAX("Reversal Red MAX", "Red MAX", 10),
	HOLLOW_PURPLE("Hollow Purple", "Purple", 40),
	INFINITE_VOID("Infinite Void", "Void", 120),
	ZERO_POINT_TWO("0.2 Domain", "0.2 Domain", 60), // cooldown not published

	/**
	 * Red MAX fired into a lingering Blue orb. It has no cooldown of its own: the real price is the whole
	 * awakening, and it shares Reversal Red MAX's cooldown.
	 */
	HOLLOW_PURPLE_NUKE("Hollow Purple Nuke", "Purple Nuke", 0);

	public final String displayName;
	public final String shortName;
	public final int cooldownTicks;

	Move(String displayName, String shortName, int cooldownSeconds) {
		this.displayName = displayName;
		this.shortName = shortName;
		this.cooldownTicks = cooldownSeconds * 20;
	}
}
