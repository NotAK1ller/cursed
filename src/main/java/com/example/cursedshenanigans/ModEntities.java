package com.example.cursedshenanigans;

import net.fabricmc.fabric.api.object.builder.v1.entity.FabricDefaultAttributeRegistry;
import net.minecraft.core.Registry;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.MobCategory;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.monster.zombie.Zombie;

/** The five curse entity types, one per grade (index 0 = Special Grade, 1 to 4). */
public final class ModEntities {
	/** Hitbox size per grade, matched to the models in CurseModel. */
	public static final float[] WIDTH = {1.8f, 0.9f, 1.4f, 0.7f, 0.8f};
	public static final float[] HEIGHT = {3.4f, 2.5f, 2.0f, 1.9f, 1.5f};
	public static final String[] IDS = {"curse_special", "curse_grade_1", "curse_grade_2", "curse_grade_3", "curse_grade_4"};
	private static final double[] HEALTH = {300, 140, 60, 30, 14};
	private static final double[] ATTACK = {14, 10, 7, 4, 3};
	private static final double[] SPEED = {0.28, 0.26, 0.25, 0.24, 0.27};

	@SuppressWarnings("unchecked")
	public static final EntityType<Curse>[] TYPES = new EntityType[5];

	private ModEntities() {
	}

	public static void register() {
		for (int i = 0; i < TYPES.length; i++) {
			final int grade = i;
			Identifier id = CursedShenanigans.id(IDS[i]);
			ResourceKey<EntityType<?>> key = ResourceKey.create(Registries.ENTITY_TYPE, id);
			EntityType<Curse> type = EntityType.Builder.<Curse>of((t, level) -> new Curse(t, level, grade), MobCategory.MONSTER)
					.sized(WIDTH[i], HEIGHT[i])
					.noSave()
					.noLootTable()
					.build(key);
			TYPES[i] = Registry.register(BuiltInRegistries.ENTITY_TYPE, id, type);
			FabricDefaultAttributeRegistry.register(TYPES[i], Zombie.createAttributes()
					.add(Attributes.MAX_HEALTH, HEALTH[i])
					.add(Attributes.ATTACK_DAMAGE, ATTACK[i])
					.add(Attributes.MOVEMENT_SPEED, SPEED[i]));
		}
	}
}
