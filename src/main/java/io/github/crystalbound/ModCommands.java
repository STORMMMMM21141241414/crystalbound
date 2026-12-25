package io.github.crystalbound;

import com.mojang.brigadier.arguments.IntegerArgumentType;
import com.mojang.brigadier.arguments.StringArgumentType;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryProgress;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.temple.StoryTemplePiece;
import io.github.crystalbound.story.temple.StoryTempleStructure;
import io.github.crystalbound.story.StoryWorld;
import io.github.crystalbound.story.end.Reveal;
import io.github.crystalbound.story.last.LastTemple;
import java.util.Comparator;
import java.util.Locale;
import java.util.stream.Stream;
import net.fabricmc.fabric.api.command.v2.CommandRegistrationCallback;
import net.minecraft.commands.CommandSourceStack;
import net.minecraft.commands.Commands;
import net.minecraft.network.chat.Component;
import net.minecraft.world.phys.AABB;

/** Helpers for testing: /crystalbound xp|reset|resetstats|boss|story. */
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
				.then(Commands.literal("story")
						.then(Commands.literal("keystones").executes(c -> {
							var player = c.getSource().getPlayerOrException();
							for (StoryBoss boss : StoryBoss.values()) {
								player.getInventory().placeItemBackInInventory(Story.keystone(c.getSource().getServer(), boss));
							}
							return StoryBoss.values().length;
						}))
						.then(Commands.literal("compass").executes(c -> {
							c.getSource().getPlayerOrException().getInventory().placeItemBackInInventory(Story.compass(c.getSource().getServer()));
							return 1;
						}))
						.then(Commands.literal("temple").executes(c -> {
							var player = c.getSource().getPlayerOrException();
							var at = LastTemple.place();
							player.teleportTo(c.getSource().getServer().overworld(), at.getX() + 0.5, at.getY() + 30, at.getZ() - 100, java.util.Set.of(), 0, 0, true);
							return 1;
						}))
						.then(Commands.literal("fight").then(Commands.argument("boss", StringArgumentType.word()).suggests((c, builder) -> {
							Stream.of(StoryBoss.values()).filter(boss -> boss.kind() != null).map(StoryBoss::id).forEach(builder::suggest);
							return builder.buildFuture();
						}).executes(c -> {
							var player = c.getSource().getPlayerOrException();
							return Stream.of(StoryBoss.values()).filter(boss -> boss.id().equals(StringArgumentType.getString(c, "boss"))).findFirst()
									.filter(boss -> fight(player, boss)).isPresent() ? 1 : 0;
						})))
						.then(Commands.literal("reveal").executes(c -> {
							Reveal.start(java.util.List.of(c.getSource().getPlayerOrException()));
							return 1;
						}))
						.then(Commands.literal("reset").executes(c -> {
							var player = c.getSource().getPlayerOrException();
							Story.setWorld(c.getSource().getServer(), StoryWorld.EMPTY);
							Story.setProgress(player, StoryProgress.EMPTY);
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
					Progression.learnFree(player);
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

	/** Awakens the boss of the arena the player is in, or takes the player to the next arena of this boss. */
	private static boolean fight(net.minecraft.server.level.ServerPlayer player, StoryBoss boss) {
		var level = player.level().getServer().overworld();
		var here = Cosmos.at(player.level(), player.position());
		if (here != null && here.boss() == boss) {
			if (Cosmos.fighting(level, here) == null) {
				Cosmos.awaken(level, here);
			}
			return true;
		}
		var structures = net.minecraft.core.HolderSet.direct(level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).listElements()
				.filter(holder -> holder.value() instanceof StoryTempleStructure temple && temple.boss() == boss).toList());
		var found = level.getChunkSource().getGenerator().findNearestMapStructure(level, structures, player.blockPosition(), 20, false);
		if (found == null) {
			return false;
		}
		// Only the chunk of the temple itself knows for sure where its start is.
		level.getChunkAt(found.getFirst());
		var start = level.structureManager().getStructureWithPieceAt(found.getFirst(), structures);
		if (!start.isValid() || !(start.getPieces().getFirst() instanceof StoryTemplePiece temple)) {
			return false;
		}
		var arena = temple.arena().middle().add(0, 0.1, Cosmos.EDGE + 4);
		player.teleportTo(level, arena.x, arena.y, arena.z, java.util.Set.of(), 180, 0, true);
		return true;
	}
}
