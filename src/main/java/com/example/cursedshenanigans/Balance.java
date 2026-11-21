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
	/** Awakening bar points gained per Roblox damage unit dealt (125 damage fills the bar). The real rate is not published. */
	public static final float AWAKENING_PER_DAMAGE = 0.8f;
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
	public static final int NUKE_TERRAIN_RADIUS = 14;

	/** A finisher triggers when a hit's damage is at least the target's health divided by this (i.e. health may be up to 5% above the damage). */
	public static final float FINISHER_TOLERANCE = 1.05f;

	/** After Lapse Blue's kick launches someone, Limitless (R) performs the airborne kick for this long (assumed, 2 seconds). */
	public static final int AIRBORNE_WINDOW_TICKS = 40;
	/** Airborne kick damage and the extra damage when they hit the ground, Roblox units (both assumed). */
	public static final float AIRBORNE_KICK_DAMAGE = 7f;
	public static final float AIRBORNE_SLAM_DAMAGE = 3f;
}
