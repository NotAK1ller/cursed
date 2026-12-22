package com.example.cursedshenanigans.client;

import com.example.cursedshenanigans.ModParticles;
import net.minecraft.client.Minecraft;
import net.minecraft.client.multiplayer.ClientLevel;
import net.minecraft.client.player.AbstractClientPlayer;

/** Tiny blue sparks drifting up from the eyes of every awakened player (hidden for your own first-person view). */
public final class EyeParticles {
	private EyeParticles() {
	}

	public static void tick(Minecraft client) {
		ClientLevel level = client.level;
		if (level == null) {
			return;
		}
		boolean firstPerson = client.options.getCameraType().isFirstPerson();
		for (AbstractClientPlayer player : level.players()) {
			if (!player.isAlive() || player.isInvisible() || !ClientAwakened.is(player.getUUID())) {
				continue;
			}
			if (player == client.player && firstPerson) {
				continue;
			}
			if (level.getRandom().nextFloat() > 0.5f) {
				continue;
			}
			double yaw = Math.toRadians(player.getYHeadRot());
			double aheadX = -Math.sin(yaw);
			double aheadZ = Math.cos(yaw);
			double rightX = -Math.cos(yaw);
			double rightZ = -Math.sin(yaw);
			double side = level.getRandom().nextBoolean() ? 0.11 : -0.11; // one eye or the other
			double x = player.getX() + aheadX * 0.27 + rightX * side + (level.getRandom().nextDouble() - 0.5) * 0.08;
			double y = player.getEyeY() + (level.getRandom().nextDouble() - 0.5) * 0.12;
			double z = player.getZ() + aheadZ * 0.27 + rightZ * side + (level.getRandom().nextDouble() - 0.5) * 0.08;
			level.addParticle(ModParticles.EYE_SPARK, x, y, z, 0.0, 0.015, 0.0);
		}
	}
}
