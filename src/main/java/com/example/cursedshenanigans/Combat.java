package com.example.cursedshenanigans;

import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** Shared combat helpers used by the moves. */
public final class Combat {
	private Combat() {
	}

	public static ServerLevel levelOf(Entity entity) {
		return (ServerLevel) entity.level();
	}

	public static boolean alive(ServerPlayer player) {
		return player.isAlive() && !player.isRemoved();
	}

	public static void actionBar(ServerPlayer player, String message) {
		player.sendSystemMessage(Component.literal(message), true);
	}

	/**
	 * Damages {@code victim} for a number of Roblox damage units (100 HP scale). Blockable hits do half damage
	 * against a shield, mirroring the "6.25 if blocked" rule on Reversal Red. Landing damage fills the attacker's
	 * awakening bar.
	 */
	public static boolean hit(ServerPlayer attacker, LivingEntity victim, float robloxDamage, boolean unblockable) {
		ServerLevel level = levelOf(victim);
		float damage = robloxDamage * Balance.HP_SCALE;
		if (!unblockable && victim.isBlocking()) {
			damage *= 0.5f;
		}
		victim.setInvulnerableTime(0); // multi-hit moves must not be swallowed by invulnerability frames
		boolean hurt = victim.hurtServer(level, level.damageSources().playerAttack(attacker), damage);
		if (hurt) {
			KitManager.addAwakening(attacker, robloxDamage);
		}
		return hurt;
	}

	/** True if a hit of this many Roblox damage units would kill, allowing health up to 5% above the damage. */
	public static boolean wouldKill(LivingEntity victim, float robloxDamage, boolean unblockable) {
		float damage = robloxDamage * Balance.HP_SCALE;
		if (!unblockable && victim.isBlocking()) {
			damage *= 0.5f;
		}
		return victim.getHealth() + victim.getAbsorptionAmount() <= damage * Balance.FINISHER_TOLERANCE;
	}

	/** Deals a lethal blow credited to the attacker, even through armor. */
	public static void kill(ServerPlayer attacker, LivingEntity victim) {
		if (!victim.isAlive()) {
			return;
		}
		hit(attacker, victim, (victim.getHealth() + victim.getAbsorptionAmount()) / Balance.HP_SCALE + 1f, true);
		if (victim.isAlive()) {
			ServerLevel level = levelOf(victim);
			victim.hurtServer(level, level.damageSources().genericKill(), Float.MAX_VALUE);
		}
	}

	/** Sets an entity's velocity and tells clients about it. */
	public static void push(LivingEntity entity, Vec3 velocity) {
		entity.setDeltaMovement(velocity);
		// hurtMarked is gone in 26.x: mobs are synced by the entity tracker, players need the packet.
		if (entity instanceof ServerPlayer player) {
			player.connection.send(new ClientboundSetEntityMotionPacket(player));
		}
	}

	/** Roots an entity in place: movement and jumping are disabled. */
	public static void stun(LivingEntity entity, int ticks) {
		entity.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 6, false, false));
		entity.addEffect(new MobEffectInstance(MobEffects.JUMP_BOOST, ticks, 200, false, false));
	}

	public static Vec3 horizontal(Vec3 v) {
		return v.multiply(1, 0, 1).normalize();
	}

	public static Vec3 center(LivingEntity entity) {
		return entity.position().add(0, entity.getBbHeight() * 0.5, 0);
	}

	public static Vec3 aimPoint(ServerPlayer player, double distance) {
		return player.getEyePosition().add(player.getLookAngle().scale(distance));
	}

	public static boolean solidAt(ServerLevel level, Vec3 pos) {
		BlockPos blockPos = BlockPos.containing(pos);
		return !level.getBlockState(blockPos).getCollisionShape(level, blockPos).isEmpty();
	}

	public static List<LivingEntity> inRadius(ServerLevel level, Vec3 center, double radius, Entity exclude) {
		return level.getEntitiesOfClass(
				LivingEntity.class,
				AABB.ofSize(center, radius * 2, radius * 2, radius * 2),
				e -> e != exclude && e.isAlive() && !e.isSpectator() && e.position().distanceToSqr(center) <= radius * radius
		);
	}

	public static boolean anyNear(ServerLevel level, Vec3 pos, double radius, Entity exclude) {
		return !level.getEntitiesOfClass(
				LivingEntity.class,
				AABB.ofSize(pos, radius * 2, radius * 2, radius * 2),
				e -> e != exclude && e.isAlive() && !e.isSpectator()
		).isEmpty();
	}

	public static LivingEntity nearest(List<LivingEntity> entities, Vec3 point) {
		LivingEntity best = null;
		double bestDistance = Double.MAX_VALUE;
		for (LivingEntity entity : entities) {
			double distance = entity.position().distanceToSqr(point);
			if (distance < bestDistance) {
				best = entity;
				bestDistance = distance;
			}
		}
		return best;
	}

	/** Nearest living entity along the player's line of sight within {@code range} blocks, or null. */
	public static LivingEntity findTarget(ServerPlayer player, ServerLevel level, double range) {
		Vec3 eye = player.getEyePosition();
		Vec3 look = player.getLookAngle();
		Vec3 end = eye.add(look.scale(range));
		AABB search = player.getBoundingBox().expandTowards(look.scale(range)).inflate(1.0);

		LivingEntity best = null;
		double bestDistance = range * range;
		for (LivingEntity entity : level.getEntitiesOfClass(
				LivingEntity.class,
				search,
				e -> e != player && e.isAlive() && !e.isSpectator()
		)) {
			AABB box = entity.getBoundingBox().inflate(0.4);
			Optional<Vec3> hit = box.clip(eye, end);
			if (hit.isPresent()) {
				double distance = eye.distanceToSqr(hit.get());
				if (distance < bestDistance) {
					best = entity;
					bestDistance = distance;
				}
			} else if (box.contains(eye)) {
				best = entity;
				bestDistance = 0;
			}
		}
		return best;
	}
}
