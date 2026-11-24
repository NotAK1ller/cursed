package com.example.cursedshenanigans;

import com.mojang.brigadier.Command;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * Testing commands (available to everyone; remove the registration in {@code CursedShenanigans} for a public server):
 * {@code /resetcooldowns} and {@code /infiniteawakening}.
 */
final class ModCommands {
	private ModCommands() {
	}

	static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, registryAccess, environment) -> {
			dispatcher.register(Commands.literal("resetcooldowns").executes(context -> {
				ServerPlayer player = context.getSource().getPlayerOrException();
				KitManager.resetCooldowns(player);
				Combat.actionBar(player, "Cooldowns reset");
				return Command.SINGLE_SUCCESS;
			}));
			dispatcher.register(Commands.literal("infiniteawakening").executes(context -> {
				ServerPlayer player = context.getSource().getPlayerOrException();
				boolean on = KitManager.toggleInfiniteAwakening(player);
				Combat.actionBar(player, on ? "Infinite awakening ON" : "Infinite awakening OFF");
				return Command.SINGLE_SUCCESS;
			}));
		});
	}
}
