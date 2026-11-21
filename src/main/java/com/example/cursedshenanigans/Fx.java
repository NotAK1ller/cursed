package com.example.cursedshenanigans;

import net.minecraft.core.particles.BlockParticleOption;
import net.minecraft.core.particles.DustParticleOptions;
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

	private Fx() {
	}

	/** Coloured dust cloud. {@code spread} is the radius of the cloud in blocks. */
	public static void dust(ServerLevel level, Vec3 pos, int color, float size, int count, double spread) {
		level.sendParticles(new DustParticleOptions(color, size), pos.x, pos.y, pos.z, count, spread, spread, spread, 0.0);
	}

	/** Flying chunks of the given block, used for the Lapse Blue finisher's debris orb. */
	public static void debris(ServerLevel level, Vec3 pos, BlockState state, int count, double spread) {
		level.sendParticles(new BlockParticleOption(ParticleTypes.BLOCK, state), pos.x, pos.y, pos.z, count, spread, spread, spread, 0.05);
	}

	public static void sound(ServerLevel level, Vec3 pos, SoundEvent sound, float volume, float pitch) {
		level.playSound(null, pos.x, pos.y, pos.z, sound, SoundSource.PLAYERS, volume, pitch);
	}
}
