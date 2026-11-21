package com.example.cursedshenanigans;

import com.example.cursedshenanigans.net.KitSyncPayload;
import com.example.cursedshenanigans.net.UseMovePayload;
import net.fabricmc.api.ModInitializer;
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
		PayloadTypeRegistry.clientboundPlay().register(KitSyncPayload.TYPE, KitSyncPayload.CODEC);
		PayloadTypeRegistry.serverboundPlay().register(UseMovePayload.TYPE, UseMovePayload.CODEC);

		// The server decides everything; the client only asks. Cooldowns and requirements are checked in KitManager.
		ServerPlayNetworking.registerGlobalReceiver(UseMovePayload.TYPE, (payload, context) -> {
			Input input = Input.byId(payload.input());
			if (input != null) {
				KitManager.tryUse(context.player(), input);
			}
		});

		ServerTickEvents.END_SERVER_TICK.register(KitManager::tick);

		// Static state must not leak from one world into the next.
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> {
			Scheduler.clear();
			KitManager.clear();
		});
	}
}
