package com.example.cursedshenanigans;

import com.mojang.brigadier.Command;
import com.mojang.brigadier.arguments.IntegerArgumentType;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;
import net.minecraft.server.level.ServerPlayer;

/**
 * Testing commands (available to everyone; remove the registration in {@code CursedShenanigans} for a public server):
 * {@code /resetcooldowns}, {@code /infinitece}, {@code /setlevel <1-20>} and
 * {@code /spawncurse <grade>} (4 = weakest ... 1 = strongest, 0 = special grade).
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
			dispatcher.register(Commands.literal("infinitece").executes(context -> {
				ServerPlayer player = context.getSource().getPlayerOrException();
				boolean on = KitManager.toggleInfiniteCe(player);
				Combat.actionBar(player, on ? "Infinite cursed energy ON" : "Infinite cursed energy OFF");
				return Command.SINGLE_SUCCESS;
			}));
			dispatcher.register(Commands.literal("setlevel")
					.then(Commands.argument("level", IntegerArgumentType.integer(1, Balance.MAX_LEVEL)).executes(context -> {
						ServerPlayer player = context.getSource().getPlayerOrException();
						int level = IntegerArgumentType.getInteger(context, "level");
						KitManager.setLevel(player, level);
						Combat.actionBar(player, "Level set to " + level);
						return Command.SINGLE_SUCCESS;
					})));
			dispatcher.register(Commands.literal("spawncurse")
					.then(Commands.argument("grade", IntegerArgumentType.integer(0, 4)).executes(context -> {
						ServerPlayer player = context.getSource().getPlayerOrException();
						int grade = IntegerArgumentType.getInteger(context, "grade");
						boolean ok = CurseManager.spawnNear(player, grade);
						Combat.actionBar(player, ok ? "Curse spawned" : "Could not find a place to spawn");
						return Command.SINGLE_SUCCESS;
					})));
		});
	}
}
