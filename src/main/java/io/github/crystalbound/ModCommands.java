package io.github.crystalbound;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import io.github.crystalbound.core.PlayerProgress;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.Commands;

/** Helpers for testing: /crystalbound xp|reset|resetstats. */
final class ModCommands {
	private ModCommands() {
	}

	static void register() {
		CommandRegistrationCallback.EVENT.register((dispatcher, context, selection) -> dispatcher.register(Commands.literal("crystalbound")
				.requires(Commands.hasPermission(Commands.LEVEL_GAMEMASTERS))
				.then(Commands.literal("xp").then(Commands.argument("amount", IntegerArgumentType.integer(1)).executes(c -> {
					Progression.addExperience(c.getSource().getPlayerOrException(), IntegerArgumentType.getInteger(c, "amount"));
					return 1;
				})))
				.then(Commands.literal("resetstats").executes(c -> {
					var player = c.getSource().getPlayerOrException();
					Progression.set(player, Progression.get(player).resetStats());
					Progression.applyStats(player);
					return 1;
				}))
				.then(Commands.literal("reset").executes(c -> {
					var player = c.getSource().getPlayerOrException();
					Progression.set(player, PlayerProgress.EMPTY);
					Progression.applyStats(player);
					return 1;
				}))));
	}
}
