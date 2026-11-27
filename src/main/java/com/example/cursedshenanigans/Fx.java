package com.example.cursedshenanigans;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/**
 * Particle and sound helpers. Coloured dust goes through {@link #dust} and block debris through {@link #debris},
 * so a version change touches one line each.
 */
public final class Fx {
	public static final int BLUE = 0x3A7BFF;
	public static final int RED = 0xFF2A2A;
	public static final int PURPLE = 0xB040FF;
	public static final int VOID = 0x14101E;
	/** Black Flash black (rendered with the black_spark particle: a black core with a red rim). */
	public static final int BLACK = 0x050505;

	private Fx() {
	}

	/** A burst of the kit's coloured glow particles (replaces white vanilla puffs and crit sparks). */
	public static void puff(ServerLevel level, int color, double x, double y, double z, int count, double dx, double dy, double dz, double speed) {
		level.sendParticles(opts(color, 1.5f), x, y, z, count, dx, dy, dz, speed);
	}

	/** The glowing custom particle for the kit colours, plain coloured dust for anything else. */
	private static ParticleOptions opts(int color, float size) {
		ParticleOptions custom = ModParticles.forColor(color);
		return custom != null ? custom : new DustParticleOptions(color, size);
	}

	/** Like {@link #opts} but Blue and Red are the four-tick versions, so they are gone the moment the charge ends. */
	private static ParticleOptions chargeOpts(int color, float size) {
		if (color == BLUE) {
			return ModParticles.BLUE_SHORT;
		}
		if (color == RED) {
			return ModParticles.RED_SHORT;
		}
		return opts(color, size);
	}

	/** Coloured dust cloud. {@code spread} is the radius of the cloud in blocks. */
	public static void dust(ServerLevel level, Vec3 pos, int color, float size, int count, double spread) {
		level.sendParticles(opts(color, size), pos.x, pos.y, pos.z, count, spread, spread, spread, 0.0);
	}

	/** Flying chunks of the given block, used for the Lapse Blue finisher's debris orb. */
	public static void debris(ServerLevel level, Vec3 pos, BlockState state, int count, double spread) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.x, pos.y, pos.z, count, spread, spread, spread, 0.05);
	}

	public static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
	}

	// ---------------------------------------------------------------- composed effects
	// Vanilla has no custom-texture particles without a resource pack, so these are built from geometry: rings,
	// helixes and orbits of coloured dust that rotate with {@code t} (a tick counter), plus a few vanilla sparks.

	/** A ring of {@code points} dust particles around {@code c}, tilted by {@code tilt} radians about the X axis. */
	public static void ring(ServerLevel level, Vec3 c, double radius, double phase, double tilt, int color, float size, int points) {
		double cosTilt = Math.cos(tilt);
		double sinTilt = Math.sin(tilt);
		for (int k = 0; k < points; k++) {
			double a = phase + Math.PI * 2 * k / points;
			double x = Math.cos(a) * radius;
			double z = Math.sin(a) * radius;
			level.sendParticles(opts(color, size), c.x + x, c.y - sinTilt * z, c.z + cosTilt * z, 1, 0, 0, 0, 0.0);
		}
	}

	/** Lapse Blue: a dense core with two counter-rotating orbit rings and blue flame sparks. */
	public static void blueOrb(ServerLevel level, Vec3 c, double size, int t) {
		dust(level, c, BLUE, 2.4f, 3, size * 0.25);
		ring(level, c, size, t * 0.4, 0.0, BLUE, 1.0f, 8);
		ring(level, c, size * 1.3, -t * 0.55, 1.1, 0x9CC4FF, 0.9f, 6);
		if (t % 6 == 0) {
			level.sendParticles(ParticleTypes.SOUL_FIRE_FLAME, c.x, c.y, c.z, 1, size * 0.3, size * 0.3, size * 0.3, 0.02);
		}
	}

	/** A much lighter Blue for the small, non-MAX moves: a core and one thin ring every other tick. */
	public static void blueLite(ServerLevel level, Vec3 c, double size, int t) {
		dust(level, c, BLUE, 2.0f, 2, size * 0.2);
		if (t % 2 == 0) {
			ring(level, c, size, t * 0.4, 0.0, BLUE, 0.9f, 6);
		}
	}

	/** A much lighter Red for the small, non-MAX moves. */
	public static void redLite(ServerLevel level, Vec3 c, double size, int t) {
		dust(level, c, RED, 2.0f, 2, size * 0.2);
		if (t % 2 == 0) {
			ring(level, c, size, t * 0.7, 0.0, RED, 0.9f, 6);
		}
	}

	/** Reversal Red: a hot core with a double helix spiralling around it and embers thrown off. */
	public static void redOrb(ServerLevel level, Vec3 c, double size, int t) {
		dust(level, c, RED, 2.6f, 3, size * 0.25);
		for (int k = 0; k < 2; k++) {
			double a = t * 0.7 + k * Math.PI;
			double lift = Math.sin(t * 0.35 + k * Math.PI) * size;
			level.sendParticles(opts(0xFF7A3A, 1.1f), c.x + Math.cos(a) * size, c.y + lift, c.z + Math.sin(a) * size, 1, 0, 0, 0, 0.0);
			level.sendParticles(opts(RED, 1.1f), c.x + Math.cos(a + 0.5) * size * 1.3, c.y - lift, c.z + Math.sin(a + 0.5) * size * 1.3, 1, 0, 0, 0, 0.0);
		}
		if (t % 4 == 0) {
			level.sendParticles(ParticleTypes.FLAME, c.x, c.y, c.z, 1, size * 0.4, size * 0.4, size * 0.4, 0.02);
		}
	}

	/** Hollow Purple, once formed: purple only (no blue or red left), a bright core, a ring and a violet haze. */
	public static void purpleOrb(ServerLevel level, Vec3 c, double size, int t) {
		double a = t * 0.5;
		dust(level, c, PURPLE, 3.2f, 8, size * 0.35);
		ring(level, c, size * 1.1, -a, 0.6, PURPLE, 1.2f, 12);
		ring(level, c, size * 0.7, a, -0.6, PURPLE, 1.0f, 8);
		level.sendParticles(ParticleTypes.REVERSE_PORTAL, c.x, c.y, c.z, 4, size * 0.5, size * 0.5, size * 0.5, 0.05);
	}

	/**
	 * A tidy ball for the Hollow Purple charge: a small solid core plus a few points on a slowly turning shell, all in
	 * one colour. Much sparser and cleaner than {@link #blueOrb} and {@link #redOrb}.
	 */
	public static void neatOrb(ServerLevel level, Vec3 c, int color, double radius, int t) {
		level.sendParticles(chargeOpts(color, 2.0f), c.x, c.y, c.z, 2, radius * 0.15, radius * 0.15, radius * 0.15, 0.0);
		int points = 6;
		for (int k = 0; k < points; k++) {
			double y = 1.0 - 2.0 * (k + 0.5) / points; // fibonacci sphere
			double r = Math.sqrt(1.0 - y * y);
			double phi = k * 2.399963 + t * 0.25;
			level.sendParticles(chargeOpts(color, 1.0f), c.x + Math.cos(phi) * r * radius, c.y + y * radius, c.z + Math.sin(phi) * r * radius,
					1, 0, 0, 0, 0.0);
		}
	}

	/**
	 * Two orbs touching and pulling into each other like water droplets: a neck of particles joins them, thinning
	 * towards the middle. {@code tightness} runs 0 (just touching) to 1 (fully merged).
	 */
	public static void droplet(ServerLevel level, Vec3 left, Vec3 right, double tightness, int t) {
		int samples = 7;
		for (int k = 1; k < samples; k++) {
			double u = k / (double) samples;
			Vec3 p = left.add(right.subtract(left).scale(u));
			double neck = Math.sin(Math.PI * u); // widest at the middle of the bridge
			double spread = 0.12 * neck * (1.0 - tightness * 0.6);
			int color = u < 0.4 ? BLUE : (u > 0.6 ? RED : PURPLE);
			level.sendParticles(chargeOpts(color, 1.0f), p.x, p.y, p.z, 1, spread, spread, spread, 0.0);
		}
	}

	/**
	 * A domain: a rotating wireframe dome (latitude rings and meridians), a glyph on the ground (rings with spiral
	 * arms) and drifting stars. Call every few ticks; {@code t} drives the rotation.
	 */
	public static void domainShell(ServerLevel level, Vec3 c, double radius, int t, int color, int accent) {
		double spin = t * 0.02;
		for (int lat = -2; lat <= 2; lat++) {
			double phi = lat * Math.PI / 6.0;
			double r = radius * Math.cos(phi);
			int points = Math.max(12, (int) (r * 2.2));
			ring(level, new Vec3(c.x, c.y + 1.0 + Math.sin(phi) * radius * 0.8, c.z), r, spin * (lat % 2 == 0 ? 1 : -1), 0.0, color, 1.6f, points);
		}
		for (int m = 0; m < 6; m++) {
			double theta = spin + Math.PI * m / 3.0;
			for (int k = 0; k <= 10; k++) {
				double phi = -Math.PI / 2.4 + Math.PI / 1.2 * k / 10.0;
				double r = radius * Math.cos(phi);
				level.sendParticles(opts(accent, 1.4f),
						c.x + Math.cos(theta) * r, c.y + 1.0 + Math.sin(phi) * radius * 0.8, c.z + Math.sin(theta) * r, 1, 0, 0, 0, 0.0);
			}
		}
		// Ground glyph: two rings and three spiral arms
		ring(level, new Vec3(c.x, c.y + 0.1, c.z), radius, -spin * 2, 0.0, accent, 1.6f, Math.max(24, (int) (radius * 3)));
		ring(level, new Vec3(c.x, c.y + 0.1, c.z), radius * 0.55, spin * 3, 0.0, color, 1.6f, Math.max(16, (int) (radius * 2)));
		for (int arm = 0; arm < 3; arm++) {
			for (int k = 1; k <= 8; k++) {
				double a = spin * 2 + arm * Math.PI * 2 / 3 + k * 0.35;
				double r = radius * k / 8.0;
				level.sendParticles(opts(accent, 1.2f), c.x + Math.cos(a) * r, c.y + 0.1, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0.0);
			}
		}
		for (int k = 0; k < 6; k++) {
			double a = level.getRandom().nextDouble() * Math.PI * 2;
			double r = radius * Math.sqrt(level.getRandom().nextDouble());
			level.sendParticles(opts(accent, 1.4f), c.x + Math.cos(a) * r, c.y + 0.5 + level.getRandom().nextDouble() * radius * 0.7, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0.0);
		}
	}

	/**
	 * Inside a block-built dome: purple glyph rings on the black floor, drifting stars, red and blue lines streaking
	 * through the dark, and the occasional huge white paint splotch. There is deliberately nothing drawn at the wall,
	 * so from inside the dome has no visible edge. Call every few ticks; {@code t} drives the animation.
	 */
	public static void domainInterior(ServerLevel level, Vec3 c, double radius, int t) {
		double spin = t * 0.02;
		double inner = radius - 3.0;
		ring(level, new Vec3(c.x, c.y + 0.1, c.z), inner * 0.55, spin * 3, 0.0, VOID, 1.6f, Math.max(16, (int) (radius * 2)));
		ring(level, new Vec3(c.x, c.y + 0.1, c.z), inner * 0.25, -spin * 4, 0.0, 0x8A5CFF, 1.4f, 12);
		for (int arm = 0; arm < 3; arm++) {
			for (int k = 1; k <= 6; k++) {
				double a = spin * 2 + arm * Math.PI * 2 / 3 + k * 0.35;
				double r = inner * 0.55 * k / 6.0;
				level.sendParticles(opts(0x8A5CFF, 1.2f), c.x + Math.cos(a) * r, c.y + 0.1, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0.0);
			}
		}
		for (int k = 0; k < 8; k++) {
			double a = level.getRandom().nextDouble() * Math.PI * 2;
			double r = inner * Math.sqrt(level.getRandom().nextDouble());
			double y = c.y + 0.5 + level.getRandom().nextDouble() * radius * 0.7;
			level.sendParticles(opts(k % 2 == 0 ? 0x8A5CFF : VOID, 1.5f), c.x + Math.cos(a) * r, y, c.z + Math.sin(a) * r, 1, 0, 0, 0, 0.0);
		}
		streaks(level, c, radius - 0.8, 4);
		if (t % 12 == 0) {
			splotches(level, c, radius - 0.8, 3);
		}
	}

	/** A random point on the upper part of a sphere around {@code c}, as a unit vector (the walls, not the floor). */
	private static Vec3 wallDirection(ServerLevel level) {
		double y = -0.15 + level.getRandom().nextDouble() * 1.15; // from just under eye level up to the top of the dome
		double a = level.getRandom().nextDouble() * Math.PI * 2;
		double r = Math.sqrt(Math.max(0.0, 1.0 - y * y));
		return new Vec3(Math.cos(a) * r, y, Math.sin(a) * r);
	}

	/**
	 * Red and blue lines that streak along the domain's walls: short trails of glow particles that start on the wall
	 * and fly along its surface. {@code radius} is the distance from the centre to the wall.
	 */
	public static void streaks(ServerLevel level, Vec3 c, double radius, int count) {
		for (int k = 0; k < count; k++) {
			int color = level.getRandom().nextBoolean() ? BLUE : RED;
			Vec3 normal = wallDirection(level);
			Vec3 start = c.add(normal.scale(radius));
			Vec3 random = new Vec3(level.getRandom().nextDouble() - 0.5, level.getRandom().nextDouble() - 0.5,
					level.getRandom().nextDouble() - 0.5);
			Vec3 tangent = random.subtract(normal.scale(random.dot(normal)));
			if (tangent.lengthSqr() < 1.0e-6) {
				continue;
			}
			tangent = tangent.normalize();
			for (int j = 0; j < 7; j++) {
				Vec3 at = start.add(tangent.scale(j * 0.7));
				level.sendParticles(opts(color, 1.0f), at.x, at.y, at.z, 0, tangent.x, tangent.y, tangent.z, 0.9);
			}
		}
	}

	/**
	 * Huge white paint splotches on the domain's walls, like the anime's domain. They sit still and fade by themselves.
	 * {@code radius} is the distance from the centre to the wall.
	 */
	public static void splotches(ServerLevel level, Vec3 c, double radius, int count) {
		for (int k = 0; k < count; k++) {
			Vec3 at = c.add(wallDirection(level).scale(radius));
			var type = ModParticles.SPLOTCHES[level.getRandom().nextInt(ModParticles.SPLOTCHES.length)];
			level.sendParticles(type, at.x, at.y, at.z, 1, 0, 0, 0, 0.0);
		}
	}

	/** Enchanting-table glyphs that shoot out of the top of an entity's head (used on everyone caught in a domain). */
	public static void glyphs(ServerLevel level, net.minecraft.world.entity.LivingEntity entity) {
		for (int k = 0; k < 2; k++) {
			double ox = (level.getRandom().nextDouble() - 0.5) * 0.4;
			double oz = (level.getRandom().nextDouble() - 0.5) * 0.4;
			// Enchant particles fly from (spawn + velocity) back to the spawn point, so spawn above the head and aim down:
			// they start at the head and rise out of it.
			level.sendParticles(ParticleTypes.ENCHANT, entity.getX() + ox, entity.getY() + entity.getBbHeight() + 1.0, entity.getZ() + oz,
					0, ox, -1.0, oz, 1.0);
		}
	}
}
