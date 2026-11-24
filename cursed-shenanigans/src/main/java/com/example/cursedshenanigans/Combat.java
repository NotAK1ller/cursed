package com.example.cursedshenanigans;

import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.network.protocol.game.ClientboundSetEntityMotionPacket;
import com.example.cursedshenanigans.net.AnimPayload;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.item.component.SwingAnimation;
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
		ServerPlayNetworking.send(player, new com.example.cursedshenanigans.net.HintPayload(message));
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
		boolean previous = ignoreBlock;
		ignoreBlock = unblockable; // lets the damage hook know whether Block may stop this hit
		boolean hurt;
		try {
			hurt = victim.hurtServer(level, level.damageSources().playerAttack(attacker), damage);
		} finally {
			ignoreBlock = previous;
		}
		if (hurt) {
			KitManager.addAwakening(attacker, robloxDamage);
		}
		return hurt;
	}

	/** Blocks no move can break: vanilla's blast-resistant blocks (the ones explosions cannot destroy). */
	private static final java.util.Set<net.minecraft.world.level.block.Block> BLAST_RESISTANT = java.util.Set.of(
			net.minecraft.world.level.block.Blocks.OBSIDIAN,
			net.minecraft.world.level.block.Blocks.CRYING_OBSIDIAN,
			net.minecraft.world.level.block.Blocks.ANCIENT_DEBRIS,
			net.minecraft.world.level.block.Blocks.REINFORCED_DEEPSLATE,
			net.minecraft.world.level.block.Blocks.NETHERITE_BLOCK,
			net.minecraft.world.level.block.Blocks.RESPAWN_ANCHOR,
			net.minecraft.world.level.block.Blocks.ENCHANTING_TABLE,
			net.minecraft.world.level.block.Blocks.ANVIL,
			net.minecraft.world.level.block.Blocks.CHIPPED_ANVIL,
			net.minecraft.world.level.block.Blocks.DAMAGED_ANVIL,
			net.minecraft.world.level.block.Blocks.ENDER_CHEST,
			net.minecraft.world.level.block.Blocks.END_PORTAL_FRAME
	);

	public static boolean blastResistant(net.minecraft.world.level.block.state.BlockState state) {
		return BLAST_RESISTANT.contains(state.getBlock());
	}

	/** True while {@link #hit} applies an unblockable move: Block must not stop it. */
	public static boolean ignoreBlock = false;

	/** Entities that cannot deal damage until the given scheduler tick (caught by Blue, trapped in Infinite Void). */
	private static final Map<LivingEntity, Long> DISARMED = new IdentityHashMap<>();

	public static void disarm(LivingEntity entity, int ticks) {
		DISARMED.merge(entity, Scheduler.now() + ticks, Math::max);
	}

	public static boolean isDisarmed(LivingEntity entity) {
		Long until = DISARMED.get(entity);
		if (until == null) {
			return false;
		}
		if (Scheduler.now() >= until) {
			DISARMED.remove(entity);
			return false;
		}
		return true;
	}

	public static void clearDisarmed() {
		DISARMED.clear();
		PROTECTED.clear();
	}

	/** Entities that cannot be hurt until the given scheduler tick (the caster during Rapid Punches). */
	private static final Map<LivingEntity, Long> PROTECTED = new IdentityHashMap<>();

	public static void protect(LivingEntity entity, int ticks) {
		PROTECTED.merge(entity, Scheduler.now() + ticks, Math::max);
	}

	public static boolean isProtected(LivingEntity entity) {
		Long until = PROTECTED.get(entity);
		if (until == null) {
			return false;
		}
		if (Scheduler.now() >= until) {
			PROTECTED.remove(entity);
			return false;
		}
		return true;
	}

	/** Swings the main hand, which also plays the first-person arm swing for the player. */
	public static void swing(ServerPlayer player) {
		player.swing(InteractionHand.MAIN_HAND, SwingAnimation.DEFAULT, true);
	}

	/** Asks the client to play a first-person arm pose for {@code ticks}. */
	public static void anim(ServerPlayer player, AnimPose pose, int ticks) {
		ServerPlayNetworking.send(player, new AnimPayload(pose.ordinal(), ticks));
	}

	/** Roughly where the player's right hand is, for orbs and charge effects. */
	public static Vec3 handPos(ServerPlayer player) {
		Vec3 look = player.getLookAngle();
		Vec3 right = look.cross(new Vec3(0, 1, 0));
		right = right.lengthSqr() < 1.0e-6 ? new Vec3(1, 0, 0) : right.normalize();
		return player.getEyePosition().add(look.scale(0.9)).add(right.scale(0.35)).add(0, -0.3, 0);
	}

	/** Slows the caster while a move winds up. */
	public static void castSlow(ServerPlayer player, int ticks) {
		player.addEffect(new MobEffectInstance(MobEffects.SLOWNESS, ticks, 2, false, false));
	}

	/** Moves an entity without a client round trip: players via their connection, everything else directly. */
	public static void moveTo(LivingEntity entity, Vec3 pos) {
		if (entity instanceof ServerPlayer player) {
			player.connection.teleport(pos.x, pos.y, pos.z, player.getYRot(), player.getXRot());
		} else {
			entity.setPos(pos.x, pos.y, pos.z);
		}
	}

	/** True if {@code attackerPos} is in front of {@code defender} (within about 80 degrees of where they face). */
	public static boolean inFront(LivingEntity defender, Vec3 attackerPos) {
		Vec3 toAttacker = horizontal(attackerPos.subtract(defender.position()));
		Vec3 facing = horizontal(defender.getLookAngle());
		if (Double.isNaN(toAttacker.x) || Double.isNaN(facing.x)) {
			return true;
		}
		return toAttacker.dot(facing) > 0.17;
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
		Vec3 flat = v.multiply(1, 0, 1);
		return flat.lengthSqr() < 1.0e-8 ? Vec3.ZERO : flat.normalize();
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
