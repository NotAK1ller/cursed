package com.example.cursedshenanigans;

import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.level.Level;

/**
 * A curse: a custom monster with its own entity type per grade. It walks and fights like a zombie but does not burn
 * in daylight or turn into anything in water, drops nothing, and is never saved with the world.
 */
public class Curse extends Zombie {
	private final int grade;

	public Curse(EntityType<? extends Curse> type, Level level, int grade) {
		super(type, level);
		this.grade = grade;
	}

	/** 0 = Special Grade, 1 to 4 (4 weakest). */
	public int grade() {
		return grade;
	}

	@Override
	protected boolean isSunSensitive() {
		return false;
	}

	@Override
	protected boolean convertsInWater() {
		return false;
	}
}
