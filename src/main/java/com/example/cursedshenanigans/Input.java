package com.example.cursedshenanigans;

/**
 * The buttons a player presses. Which move a button triggers depends on whether Six Eyes is active,
 * exactly like the four skill slots changing in the Roblox game.
 */
public enum Input {
	SLOT_1("slot_1", Move.LAPSE_BLUE, Move.LAPSE_BLUE_MAX),
	SLOT_2("slot_2", Move.REVERSAL_RED, Move.REVERSAL_RED_MAX),
	SLOT_3("slot_3", Move.RAPID_PUNCHES, Move.HOLLOW_PURPLE),
	SLOT_4("slot_4", Move.TWOFOLD_KICK, Move.INFINITE_VOID),
	SPECIAL("special", Move.LIMITLESS, Move.LIMITLESS),
	AWAKEN("awaken", Move.AWAKEN, null),
	ZERO_POINT_TWO("zero_point_two", null, Move.ZERO_POINT_TWO);

	public static final Input[] ALL = values();

	public final String key;
	private final Move base;
	private final Move awakened;

	Input(String key, Move base, Move awakened) {
		this.key = key;
		this.base = base;
		this.awakened = awakened;
	}

	/** The move this button performs right now, or null if it does nothing in this state. */
	public Move move(boolean isAwakened) {
		return isAwakened ? awakened : base;
	}

	public int id() {
		return ordinal();
	}

	public static Input byId(int id) {
		return id >= 0 && id < ALL.length ? ALL[id] : null;
	}
}
