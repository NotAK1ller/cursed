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
	/** Blue and Red that vanish after about four ticks, for the Hollow Purple charge (so none linger once purple forms). */
	public static final SimpleParticleType BLUE_SHORT = FabricParticleTypes.simple();
	public static final SimpleParticleType RED_SHORT = FabricParticleTypes.simple();
	/** Tiny blue sparks around an awakened player's eyes (drawn small and short-lived by a wrapper provider). */
	public static final SimpleParticleType EYE_SPARK = FabricParticleTypes.simple();
	/**
	 * Big white paint splotches for the domains, six different shapes (drawn extra large by a wrapper provider on the
	 * client). Ids: white_splotch, white_splotch_1 ... white_splotch_5.
	 */
	public static final SimpleParticleType[] SPLOTCHES = new SimpleParticleType[6];

	static {
		for (int i = 0; i < SPLOTCHES.length; i++) {
			SPLOTCHES[i] = FabricParticleTypes.simple();
		}
	}

	private ModParticles() {
	}

	public static void register() {
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("blue_glow"), BLUE_GLOW);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("red_glow"), RED_GLOW);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("purple_glow"), PURPLE_GLOW);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("void_wisp"), VOID_WISP);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("black_spark"), BLACK_SPARK);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("blue_short"), BLUE_SHORT);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("red_short"), RED_SHORT);
		Registry.register(BuiltInRegistries.PARTICLE_TYPE, CursedShenanigans.id("eye_spark"), EYE_SPARK);
		for (int i = 0; i < SPLOTCHES.length; i++) {
			Registry.register(BuiltInRegistries.PARTICLE_TYPE,
					CursedShenanigans.id(i == 0 ? "white_splotch" : "white_splotch_" + i), SPLOTCHES[i]);
		}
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
