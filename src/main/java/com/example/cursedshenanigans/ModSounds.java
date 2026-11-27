package com.example.cursedshenanigans;

import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.sounds.SoundEvent;

/** Custom sound effects (the .ogg files are in assets/cursedshenanigans/sounds, declared in sounds.json). */
public final class ModSounds {
	private ModSounds() {
	}

	public static final SoundEvent PURPLE_CHARGE = create("purple_charge");
	public static final SoundEvent PURPLE_MERGE = create("purple_merge");
	public static final SoundEvent PURPLE_FIRE = create("purple_fire");

	private static SoundEvent create(String name) {
		SoundEvent event = SoundEvent.createVariableRangeEvent(CursedShenanigans.id(name));
		return Registry.register(BuiltInRegistries.SOUND_EVENT, CursedShenanigans.id(name), event);
	}

	/** Touching the class registers the sounds (static initialisers); called once from the mod initialiser. */
	public static void register() {
	}
}
