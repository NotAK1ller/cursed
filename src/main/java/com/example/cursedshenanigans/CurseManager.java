package com.example.cursedshenanigans;

import java.util.ArrayList;
import java.util.HashMap;
import java.util.Iterator;
import java.util.List;
import java.util.Map;
import java.util.UUID;
import java.util.concurrent.ThreadLocalRandom;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.phys.Vec3;

/**
 * Curses: hostile spirits that spawn around players and give experience when exorcised (killed).
 * They are vanilla mobs with a tag, a name and boosted stats, so no custom entity or renderer is needed.
 * Grade 4 is the weakest, Grade 1 the strongest, and Special Grade (0) is a rare monster at high level.
 */
final class CurseManager {
	static final String TAG = "cs_curse";
	private static final String GRADE_TAG = "cs_grade_";

	private record Grade(EntityType<? extends Mob> type, String name, double health, double attack, int xp) {
	}

	/** Indexed by grade: 0 = Special Grade, 1 to 4. */
	private static final Grade[] GRADES = {
			new Grade(EntityType.WARDEN, "Special Grade Curse", 300, 0, 600),
			new Grade(EntityType.RAVAGER, "Grade 1 Curse", 140, 10, 220),
			new Grade(EntityType.VINDICATOR, "Grade 2 Curse", 60, 7, 100),
			new Grade(EntityType.HUSK, "Grade 3 Curse", 30, 4, 45),
			new Grade(EntityType.VEX, "Grade 4 Curse", 14, 3, 20)
	};

	private static final Map<UUID, Mob> TRACKED = new HashMap<>();

	private CurseManager() {
	}

	static void clear() {
		TRACKED.clear();
	}

	/** Removes every live curse so none are saved into the world. */
	static void clearAll() {
		for (Mob mob : new ArrayList<>(TRACKED.values())) {
			mob.discard();
		}
		TRACKED.clear();
	}

	/** True for a curse that is not one of this session's spawns (left over in a saved chunk). */
	static boolean isStrayCurse(Entity entity) {
		return entity.getTags().contains(TAG) && !TRACKED.containsKey(entity.getUUID());
	}

	static void tick(MinecraftServer server) {
		int now = server.getTickCount();

		Iterator<Mob> it = TRACKED.values().iterator();
		while (it.hasNext()) {
			Mob mob = it.next();
			if (!mob.isAlive() || mob.isRemoved()) {
				it.remove();
				continue;
			}
			ServerLevel level = Combat.levelOf(mob);
			if (mob.tickCount > Balance.CURSE_LIFETIME_TICKS || nearestPlayerDistanceSqr(level, mob) > sq(Balance.CURSE_DESPAWN_DISTANCE)) {
				mob.discard();
				it.remove();
				continue;
			}
			if (now % 10 == 0) {
				Fx.dust(level, mob.position().add(0, mob.getBbHeight() / 2, 0), 0x3A1058, 1.6f, 3, 0.4);
			}
		}

		if (now % Balance.CURSE_SPAWN_INTERVAL_TICKS != 0) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (!player.isAlive() || player.isCreative() || player.isSpectator()) {
				continue;
			}
			int playerLevel = KitManager.levelOf(player);
			int cap = Math.min(7, 2 + playerLevel / 4);
			if (nearbyCurses(player) >= cap || ThreadLocalRandom.current().nextInt(100) >= 60) {
				continue;
			}
			spawnNear(player, pickGrade(playerLevel));
		}
	}

	private static double sq(double v) {
		return v * v;
	}

	private static double nearestPlayerDistanceSqr(ServerLevel level, Mob mob) {
		double best = Double.MAX_VALUE;
		for (ServerPlayer player : level.getServer().getPlayerList().getPlayers()) {
			if (player.level() == mob.level()) {
				best = Math.min(best, mob.distanceToSqr(player));
			}
		}
		return best;
	}

	private static int nearbyCurses(ServerPlayer player) {
		int count = 0;
		for (Mob mob : TRACKED.values()) {
			if (mob.level() == player.level() && mob.distanceToSqr(player) < sq(64)) {
				count++;
			}
		}
		return count;
	}

	/** Higher levels bring stronger curses: weights per grade grow with the player's level. */
	private static int pickGrade(int playerLevel) {
		int[] weights = {
				playerLevel >= 18 ? 2 : 0,   // special grade
				playerLevel >= 12 ? 10 : 0,  // grade 1
				playerLevel >= 7 ? 20 : 0,   // grade 2
				playerLevel >= 3 ? 30 : 0,   // grade 3
				60                           // grade 4
		};
		int total = 0;
		for (int w : weights) {
			total += w;
		}
		int roll = ThreadLocalRandom.current().nextInt(total);
		for (int grade = 0; grade < weights.length; grade++) {
			roll -= weights[grade];
			if (roll < 0) {
				return grade;
			}
		}
		return 4;
	}

	/** Spawns a curse of the given grade (0 = special, 1 to 4) at a random spot 24 to 40 blocks from the player. */
	static boolean spawnNear(ServerPlayer player, int grade) {
		if (grade < 0 || grade >= GRADES.length) {
			return false;
		}
		ServerLevel level = Combat.levelOf(player);
		Vec3 spot = findSpot(level, player);
		if (spot == null) {
			return false;
		}
		Grade g = GRADES[grade];
		Entity entity = g.type().create(level, EntitySpawnReason.EVENT);
		if (!(entity instanceof Mob mob)) {
			return false;
		}
		mob.setPos(spot.x, spot.y, spot.z);
		mob.addTag(TAG);
		mob.addTag(GRADE_TAG + grade);
		mob.setCustomName(Component.literal(g.name()));
		mob.setCustomNameVisible(true);
		var health = mob.getAttribute(Attributes.MAX_HEALTH);
		if (health != null) {
			health.setBaseValue(g.health());
			mob.setHealth((float) g.health());
		}
		var attack = mob.getAttribute(Attributes.ATTACK_DAMAGE);
		if (attack != null && g.attack() > 0) {
			attack.setBaseValue(g.attack());
		}
		mob.setTarget(player);
		TRACKED.put(mob.getUUID(), mob);
		level.addFreshEntity(mob);
		return true;
	}

	private static Vec3 findSpot(ServerLevel level, ServerPlayer player) {
		ThreadLocalRandom random = ThreadLocalRandom.current();
		for (int attempt = 0; attempt < 12; attempt++) {
			double angle = random.nextDouble() * Math.PI * 2;
			double distance = Balance.CURSE_MIN_DISTANCE + random.nextDouble() * (Balance.CURSE_MAX_DISTANCE - Balance.CURSE_MIN_DISTANCE);
			int x = (int) Math.floor(player.getX() + Math.cos(angle) * distance);
			int z = (int) Math.floor(player.getZ() + Math.sin(angle) * distance);
			if (!level.hasChunkAt(new BlockPos(x, (int) player.getY(), z))) {
				continue;
			}
			int top = (int) player.getY() + 12;
			for (int y = top; y >= (int) player.getY() - 12; y--) {
				BlockPos pos = new BlockPos(x, y, z);
				var below = level.getBlockState(pos.below());
				if (!below.isAir() && below.getFluidState().isEmpty()
						&& level.getBlockState(pos).isAir() && level.getBlockState(pos.above()).isAir()) {
					return new Vec3(x + 0.5, y, z + 0.5);
				}
			}
		}
		return null;
	}

	/** Called when anything dies with a player as the killer: curses pay out experience. */
	static void onDeath(Entity victim, ServerPlayer killer) {
		if (!victim.getTags().contains(TAG)) {
			return;
		}
		TRACKED.remove(victim.getUUID());
		int grade = 4;
		for (int i = 0; i < GRADES.length; i++) {
			if (victim.getTags().contains(GRADE_TAG + i)) {
				grade = i;
			}
		}
		int xp = GRADES[grade].xp();
		Combat.actionBar(killer, "Exorcised " + GRADES[grade].name() + "  +" + xp + " XP");
		KitManager.gainXp(killer, xp);
	}
}
