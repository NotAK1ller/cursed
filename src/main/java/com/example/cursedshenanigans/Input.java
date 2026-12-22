package com.example.cursedshenanigans;

/**
 * The buttons a player presses. Z X C V trigger a basic move, or an ultimate while the ultimate key is held.
 */
public enum Input {
	SLOT_1("slot_1", Move.LAPSE_BLUE, Move.LAPSE_BLUE_MAX),
	SLOT_2("slot_2", Move.REVERSAL_RED, Move.REVERSAL_RED_MAX),
	SLOT_3("slot_3", Move.RAPID_PUNCHES, Move.HOLLOW_PURPLE),
	SLOT_4("slot_4", Move.TWOFOLD_KICK, Move.INFINITE_VOID),
	SPECIAL("special", Move.LIMITLESS, Move.LIMITLESS),
	AWAKEN("awaken", Move.AWAKEN, Move.AWAKEN),
	ZERO_POINT_TWO("zero_point_two", Move.ZERO_POINT_TWO, Move.ZERO_POINT_TWO);

	public static final Input[] ALL = values();

	public final String key;
	private final Move base;
	private final Move ultimate;

	Input(String key, Move base, Move ultimate) {
		this.key = key;
		this.base = base;
		this.ultimate = ultimate;
	}

	/** The move this button performs: the ultimate variant while the ultimate key is held, otherwise the base move. */
	public Move move(boolean ultimateHeld) {
		return ultimateHeld ? ultimate : base;
	}

	public int id() {
		return ordinal();
	}

	public static Input byId(int id) {
		return id >= 0 && id < ALL.length ? ALL[id] : null;
	}
}
