package com.example.cursedshenanigans;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

/**
 * Custom particle types. Their textures live in {@code assets/cursedshenanigans/textures/particle/} and are wired up by
 * the matching JSON files in {@code assets/cursedshenanigans/particles/}; the client side is registered in
 * {@code CursedShenanigansClient}.
 */
public final class ModParticles {
	public static final SimpleParticleType BLUE_GLOW = FabricParticleTypes.simple();
	public static final SimpleParticleType RED_GLOW = FabricParticleTypes.simple();
	public static final SimpleParticleType PURPLE_GLOW = FabricParticleTypes.simple();
	public static final SimpleParticleType VOID_WISP = FabricParticleTypes.simple();
	public static final SimpleParticleType BLACK_SPARK = FabricParticleTypes.simple();
	/** Big white paint splotch for the domains (drawn extra large by a wrapper provider on the client). */
	public static final SimpleParticleType WHITE_SPLOTCH = FabricParticleTypes.simple();

	private ModParticles() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("blue_glow"), BLUE_GLOW);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("red_glow"), RED_GLOW);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("purple_glow"), PURPLE_GLOW);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("void_wisp"), VOID_WISP);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("black_spark"), BLACK_SPARK);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("white_splotch"), WHITE_SPLOTCH);
	}

	/** The custom particle for one of the kit's colours, or null for any other colour. */
	public static ParticleOptions forColor(int color) {
		return switch (color) {
			case Fx.BLUE -> BLUE_GLOW;
			case Fx.RED -> RED_GLOW;
			case Fx.PURPLE -> PURPLE_GLOW;
			case Fx.VOID -> VOID_WISP;
			case Fx.BLACK -> BLACK_SPARK;
			default -> null;
		};
	}
}
