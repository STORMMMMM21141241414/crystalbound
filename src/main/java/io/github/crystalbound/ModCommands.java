package io.github.crystalbound;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.core.PlayerProgress;
import java.util.Comparator;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;

/** Helpers for testing: /crystalbound xp|reset|resetstats|boss. */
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
				.then(Commands.literal("boss").then(Commands.argument("move", StringArgumentType.word()).suggests((c, builder) -> {
					Stream.of(BossKind.values()).flatMap(kind -> kind.moves().stream()).map(BossMove::id).distinct().filter(id -> id.startsWith(builder.getRemainingLowerCase())).forEach(builder::suggest);
					builder.suggest("fight");
					return builder.buildFuture();
				}).executes(c -> boss(c.getSource(), StringArgumentType.getString(c, "move")))))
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

	/** The nearest boss plays one move and waits, or fights on its own again with "fight". */
	private static int boss(CommandSourceStack source, String name) {
		Boss boss = source.getLevel().getEntitiesOfClass(Boss.class, AABB.ofSize(source.getPosition(), 200, 200, 200)).stream()
				.min(Comparator.comparingDouble(d -> d.distanceToSqr(source.getPosition()))).orElse(null);
		if (boss == null) {
			source.sendFailure(Component.translatable("commands.crystalbound.no_boss"));
			return 0;
		}
		if (name.equals("fight")) {
			boss.fight().resume();
			return 1;
		}
		for (BossMove move : boss.bossKind().moves()) {
			if (name.toLowerCase(Locale.ROOT).equals(move.id())) {
				boss.fight().order(move);
				return 1;
			}
		}
		source.sendFailure(Component.translatable("commands.crystalbound.no_move", name));
		return 0;
	}
}
