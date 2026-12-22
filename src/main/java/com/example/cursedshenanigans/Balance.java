package com.example.cursedshenanigans;

/**
 * Tuning knobs. Numbers from Jujutsu Shenanigans are kept in Roblox units everywhere else in the code
 * (100 HP, studs) and converted here, so the original values stay recognisable.
 */
public final class Balance {
	private Balance() {
	}

	/** Roblox characters have 100 HP, Minecraft players 20. Roblox damage is multiplied by this. */
	public static final float HP_SCALE = 0.2f;

	/** Roughly how many blocks one Roblox stud is (a Roblox avatar is about 5 studs tall, a player is 1.8 blocks). */
	public static final double BLOCKS_PER_STUD = 0.33;

	public static double studs(double studs) {
		return studs * BLOCKS_PER_STUD;
	}

	public static final float MAX_AWAKENING = 100f;
	/** Awakening bar points gained per Roblox damage unit dealt (250 damage fills the bar). The real rate is not published. */
	public static final float AWAKENING_PER_DAMAGE = 0.4f;
	public static final int AWAKENED_DURATION_TICKS = 60 * 20;
	/** Six Eyes heals 25 Roblox HP when activated. */
	public static final float AWAKENING_HEAL = 25f * HP_SCALE;

	/**
	 * Hollow Purple and the Hollow Purple Nuke atomize terrain, like the original. This is on by default.
	 * Set it to false on a server you do not want wrecked: they will still hurt, but leave the world alone.
	 */
	public static final boolean PURPLE_BREAKS_BLOCKS = true;

	/** After Lapse Blue MAX kills someone, the Blue orb lingers this long for the Red MAX combo ("a few seconds", assumed). */
	public static final int BLUE_BALL_LINGER_TICKS = 80;
	/** The nuke explodes this long after it forms. The guides say 2 seconds. */
	public static final int NUKE_FUSE_TICKS = 40;
	/** Damage reaches from 100 at the centre down to 1 at this distance. The real radius is not published (assumed). */
	public static final double NUKE_RADIUS = 24.0;
	/** Radius of the crater the nuke carves, in blocks (assumed). */
	public static final int NUKE_CRATER_RADIUS_XZ = 16;
	/** Vertical radius of the crater (blocks up and down). The nuke no longer cuts a tall hole. */
	public static final int NUKE_CRATER_RADIUS_Y = 7;

	/** A finisher triggers when a hit's damage is at least the target's health divided by this (i.e. health may be up to 5% above the damage). */
	public static final float FINISHER_TOLERANCE = 1.05f;

	/** After Lapse Blue's kick launches someone, Limitless (R) performs the airborne kick for this long (assumed, 2 seconds). */
	public static final int AIRBORNE_WINDOW_TICKS = 40;
	/** Airborne kick damage and the extra damage when they hit the ground, Roblox units (both assumed). */
	public static final float AIRBORNE_KICK_DAMAGE = 17.5f;
	public static final float AIRBORNE_SLAM_DAMAGE = 7.5f;

	/** A full-strength vanilla punch or sword hit adds this many Roblox damage units to the awakening bar. */
	public static final float PUNCH_AWAKENING_DAMAGE = 4f;

	/** Reach of Rapid Punches, Twofold Kick and Lapse Blue's kick, in blocks (the old reach was 4.5). */
	public static final double MELEE_RANGE = 3.0;

	/** Hollow Purple damage, Roblox units. */
	public static final float PURPLE_DAMAGE = 100f;
	/**
	 * Hollow Purple travels at most this far along each axis. Every block it breaks takes {@code PURPLE_X_LOSS} off
	 * the horizontal range and {@code PURPLE_Y_LOSS} off the vertical range, and each range only limits travel on its own axis.
	 */
	public static final double PURPLE_BASE_RANGE = 60.0;
	public static final double PURPLE_X_LOSS = 0.25;
	public static final double PURPLE_Y_LOSS = 0.1;
	/** Chance that a block broken by Purple (or the Max Purple blast) drops as an item. */
	public static final float PURPLE_DROP_CHANCE = 0.25f;
	public static final float NUKE_DROP_CHANCE = 0.01f;

	/** Block: how much damage (HP) it soaks before the guard breaks, how fast it regenerates, and the lockout after a break. */
	public static final float GUARD_MAX = 8f;
	public static final float GUARD_REGEN_PER_TICK = 0.02f;
	public static final int GUARD_BREAK_TICKS = 80;

	public static final int DASH_COOLDOWN_TICKS = 50;
	public static final double DASH_SPEED = 1.6;
	/** Dash distance multiplier while airborne. */
	public static final double DASH_AIR_MULT = 0.55;

	/** Dying costs this many points of the awakening bar (5% of the full bar). */
	public static final float DEATH_AWAKENING_LOSS = 5f;

	/** Reversal Red and Reversal Red MAX break terrain: crater radii in blocks and the chance a broken block drops. */
	public static final boolean RED_BREAKS_BLOCKS = true;
	public static final int RED_CRATER_RADIUS = 3;
	public static final int RED_MAX_CRATER_RADIUS = 5;
	public static final float RED_DROP_CHANCE = 0.15f;

	/** Infinite Void builds its dome out of real blocks (restored afterwards). Set to false to use particles only. */
	public static final boolean BLOCK_DOMAIN = true;

	/** Punches and kicks hit this many times harder than the guide's numbers say (they felt far too weak at 20 HP). */
	public static final float MELEE_MULT = 2.5f;

	/** 0.2 Second Domain rush: three phases (ticks), speed amplifier (14 = Speed XV), and damage / cooldown per phase. */
	public static final int RUSH_PHASE1_TICKS = 60;
	public static final int RUSH_PHASE2_TICKS = 20;
	public static final int RUSH_PHASE3_TICKS = 40;
	public static final int RUSH_SPEED_AMPLIFIER = 14;
	public static final float RUSH_PHASE1_DAMAGE = 5f;
	public static final int RUSH_PHASE1_INTERVAL = 4;
	public static final float RUSH_PHASE2_DAMAGE = 40f;
	public static final int RUSH_PHASE2_INTERVAL = 10;
	public static final float RUSH_PHASE3_DAMAGE = 50f;
	public static final int RUSH_PHASE3_INTERVAL = 8;

	/** Lapse Blue MAX damage per step (20 steps over two seconds), Roblox units: main victim and everyone else caught. */
	public static final float BLUE_MAX_PRIMARY_STEP = 8f;
	public static final float BLUE_MAX_OTHER_STEP = 4f;

	/** Reversal Red MAX only backfires when the orb flew its whole range through open air without touching anything. */
	public static final boolean RED_MAX_BACKFIRE = true;
	public static final float RED_MAX_BACKFIRE_DAMAGE = 15f;

	/** Reversal Red MAX + Teleport combo: press Teleport within this many ticks after the cast starts (cast is 24 ticks). */
	public static final int RED_RETURN_WINDOW_TICKS = 40;
	/** The returning orb's speed (blocks per tick), how far sideways your aim can push it per tick, and how long it lives. */
	public static final double RED_RETURN_SPEED = 1.3;
	public static final double RED_RETURN_STEER = 0.5;
	public static final int RED_RETURN_LIFETIME_TICKS = 80;
	/** Black Flash that ends the combo, Roblox units (unblockable). */
	public static final float RED_RETURN_BLACKFLASH_DAMAGE = 35f;

	// ---- Cursed energy and levels
	public static final int MAX_LEVEL = 20;
	public static final float BASE_MAX_CE = 100f;
	public static final float MAX_CE_PER_LEVEL = 12f;
	/** Cursed energy regenerated per tick: base plus a bit per level. */
	public static final float CE_REGEN_BASE = 0.15f;
	public static final float CE_REGEN_PER_LEVEL = 0.01f;
	public static final float SIX_EYES_REGEN_MULT = 3f;
	public static final float SIX_EYES_COST_MULT = 0.5f;
	public static final int RED_RETURN_CE_COST = 10;

	public static float maxCe(int level) {
		return BASE_MAX_CE + MAX_CE_PER_LEVEL * (level - 1);
	}

	/** Experience needed to go from {@code level} to the next one (0 at the level cap). */
	public static int xpToNext(int level) {
		return level >= MAX_LEVEL ? 0 : 40 + 25 * (level - 1);
	}

	// ---- Curses
	public static final int CURSE_SPAWN_INTERVAL_TICKS = 80;
	public static final int CURSE_MIN_DISTANCE = 24;
	public static final int CURSE_MAX_DISTANCE = 40;
	public static final int CURSE_LIFETIME_TICKS = 20 * 60 * 5;
	public static final int CURSE_DESPAWN_DISTANCE = 96;
}
