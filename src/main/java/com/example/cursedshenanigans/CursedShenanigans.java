package com.example.cursedshenanigans;

import com.example.cursedshenanigans.net.AnimPayload;
import com.example.cursedshenanigans.net.BlockPayload;
import com.example.cursedshenanigans.net.DashPayload;
import com.example.cursedshenanigans.net.HintPayload;
import com.example.cursedshenanigans.net.KitSyncPayload;
import com.example.cursedshenanigans.net.UseMovePayload;
import net.fabricmc.api.ModInitializer;
import net.fabricmc.fabric.api.entity.event.v1.ServerLivingEntityEvents;
import net.fabricmc.fabric.api.event.player.PlayerBlockBreakEvents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.LivingEntity;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.fabricmc.fabric.api.networking.v1.ServerPlayNetworking;
import net.minecraft.resources.Identifier;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

public class CursedShenanigans implements ModInitializer {
	public static final String MOD_ID = "cursedshenanigans";
	public static final Logger LOGGER = LoggerFactory.getLogger(MOD_ID);

	public static Identifier id(String path) {
		return Identifier.fromNamespaceAndPath(MOD_ID, path);
	}

	@Override
	public void onInitialize() {
		ModParticles.register();
		ModSounds.register();
		ModCommands.register();
		PayloadTypeRegistry.clientboundPlay().register(KitSyncPayload.TYPE, KitSyncPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(UseMovePayload.TYPE, UseMovePayload.CODEC);

		PayloadTypeRegistry.clientboundPlay().register(AnimPayload.TYPE, AnimPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(HintPayload.TYPE, HintPayload.CODEC);
		PayloadTypeRegistry.clientboundPlay().register(com.example.cursedshenanigans.net.AwakenedPayload.TYPE,
				com.example.cursedshenanigans.net.AwakenedPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(DashPayload.TYPE, DashPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(BlockPayload.TYPE, BlockPayload.CODEC);
		ServerPlayNetworking.registerGlobalReceiver(DashPayload.TYPE,
				(payload, context) -> KitManager.dash(context.player(), payload.forward(), payload.strafe()));
		ServerPlayNetworking.registerGlobalReceiver(BlockPayload.TYPE,
				(payload, context) -> KitManager.setBlocking(context.player(), payload.holding()));

		// Damage hook: entities that are disarmed (caught by Blue, trapped in Infinite Void) cannot hurt anyone,
		// and a player holding Block stops melee and projectile hits from the front (unless the move ignores Block).
		ServerLivingEntityEvents.ALLOW_DAMAGE.register((entity, source, amount) -> {
			if (source.getEntity() instanceof LivingEntity attacker && Combat.isDisarmed(attacker)) {
				return false;
			}
			// Untouchable during Rapid Punches (void damage and /kill still work).
			if (Combat.isProtected(entity) && !source.is(net.minecraft.tags.DamageTypeTags.BYPASSES_INVULNERABILITY)) {
				return false;
			}
			if (entity instanceof ServerPlayer player && !Combat.ignoreBlock && KitManager.tryBlock(player, source, amount)) {
				return false;
			}
			return true;
		});

		// Ragdoll-ish deaths: whatever dies is thrown away from the killer and tumbles to the ground.
		ServerLivingEntityEvents.AFTER_DEATH.register((entity, source) -> {
			net.minecraft.world.entity.Entity from = source.getEntity();
			net.minecraft.world.phys.Vec3 away = from != null
					? Combat.horizontal(entity.position().subtract(from.position()))
					: Combat.horizontal(entity.getDeltaMovement());
			Combat.push(entity, away.scale(0.8).add(0, 0.5, 0));
			// Killing a curse grants experience.
			if (from instanceof ServerPlayer killer) {
				CurseManager.onDeath(entity, killer);
			}
		});

		// Curses that were saved with the world (or left behind by a crash) are removed on load.
		net.fabricmc.fabric.api.event.lifecycle.v1.ServerEntityEvents.ENTITY_LOAD.register((entity, world) -> {
			if (CurseManager.isStrayCurse(entity)) {
				entity.discard();
			}
		});

		// Domain walls cannot be mined out of.
		PlayerBlockBreakEvents.BEFORE.register((world, player, pos, state, blockEntity) ->
				!(world instanceof ServerLevel serverLevel && BlockDomain.isShell(serverLevel, pos)));

		// The server decides everything; the client only asks. Cooldowns and requirements are checked in KitManager.
		ServerPlayNetworking.registerGlobalReceiver(UseMovePayload.TYPE, (payload, context) -> {
			Input input = Input.byId(payload.input());
			if (input != null) {
				KitManager.tryUse(context.player(), input, payload.ultimate());
			}
		});

		ServerTickEvents.END_SERVER_TICK.register(KitManager::tick);
		ServerTickEvents.END_SERVER_TICK.register(CurseManager::tick);

		// Static state must not leak from one world into the next.
		// Put the Infinite Void dome's blocks back before the world closes.
		ServerLifecycleEvents.SERVER_STOPPING.register(server -> {
			BlockDomain.restoreAllNow();
			KitManager.saveAll(server);
			CurseManager.clearAll();
		});
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Scheduler.clear();
			KitManager.clear();
			CurseManager.clear();
		});
	}
}
