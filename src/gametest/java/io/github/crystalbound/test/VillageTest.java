package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Progression;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.Quest;
import io.github.crystalbound.village.Quests;
import io.github.crystalbound.village.Townsman;
import io.github.crystalbound.village.TrainingDummy;
import java.util.ArrayList;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.TreeMap;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.inventory.MerchantMenu;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructurePiece;
import net.minecraft.world.level.levelgen.structure.StructureStart;

/** Villages with their special houses. STYLE=plains, desert, savanna, taiga or snowy builds one; without it the people are tried. */
public class VillageTest implements FabricClientGameTest {
	private static final List<String> STYLES = List.of("plains", "desert", "savanna", "taiga", "snowy");
	private static final Pattern OWN = Pattern.compile("crystalbound:village/\\w+/(\\w+)(?![\\w/])");
	private static final int VILLAGES = 12;

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static StructureStart plan(ServerLevel level, String style, ChunkPos at) {
		Holder<Structure> structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Identifier.withDefaultNamespace("village_" + style)));
		var chunks = level.getChunkSource();
		return structure.value().generate(structure, level.dimension(), level.registryAccess(), chunks.getGenerator(), chunks.getGenerator().getBiomeSource(), chunks.randomState(),
				level.getStructureManager(), level.getSeed(), at, 0, level, biome -> true);
	}

	private static Map<String, List<StructurePiece>> own(StructureStart start) {
		Map<String, List<StructurePiece>> found = new TreeMap<>();
		for (StructurePiece piece : start.getPieces()) {
			if (piece instanceof PoolElementStructurePiece part) {
				Matcher matcher = OWN.matcher(part.getElement().toString());
				if (matcher.find()) {
					found.computeIfAbsent(matcher.group(1), n -> new ArrayList<>()).add(piece);
				}
			}
		}
		return found;
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getClientLevel().waitForChunksRender();
			game.getServer().runCommand("time set noon");
			game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
			String style = System.getenv("STYLE");
			if (style == null) {
				people(context, game);
			} else {
				village(context, game, style);
			}
		}
	}

	/** Every village has a square and each of the seven houses at most once, nearly always all of them. */
	private static void village(ClientGameTestContext context, TestSingleplayerContext game, String style) {
		List<int[]> shots = new ArrayList<>();
		List<String> names = new ArrayList<>();
		ChunkPos here = new ChunkPos(20, 20);
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			Map<String, Integer> sum = new TreeMap<>();
			for (int i = 0; i < VILLAGES; i++) {
				var own = own(plan(level, style, i == 0 ? here : new ChunkPos(i * 40, -i * 7)));
				own.forEach((name, pieces) -> {
					sum.merge(name, 1, Integer::sum);
					check(pieces.size() == 1, name + " stands only once");
				});
			}
			System.out.println("[crystalbound-test] " + style + ": " + sum);
			// Abandoned ones stay as they are.
			check(sum.getOrDefault("square", 0) >= VILLAGES - 2, style + " villages have a square: " + sum);
			for (String name : List.of("smithy", "hunters_lodge", "essence_trader", "training_yard", "healing_house", "watchtower", "map_house")) {
				check(sum.getOrDefault(name, 0) >= VILLAGES * 3 / 4, style + " villages have a " + name + ": " + sum);
			}
			StructureStart start = plan(level, style, here);
			own(start).forEach((name, pieces) -> {
				var box = pieces.getFirst().getBoundingBox();
				// The front is where the entrance of the template looks to.
				var turn = pieces.getFirst().getRotation().rotate(net.minecraft.core.Direction.WEST);
				names.add(name);
				shots.add(new int[] {box.getCenter().getX(), box.minY(), box.getCenter().getZ(), turn.getStepX(), turn.getStepZ(), box.maxY() - box.minY()});
			});
			var box = start.getBoundingBox();
			names.add("village");
			shots.add(new int[] {box.getCenter().getX(), box.minY(), box.getCenter().getZ(), -1, 0, 60});
		});
		game.getServer().runCommand("gamemode spectator @a");
		game.getServer().runCommand("tp @a 328 20 328");
		context.waitTicks(60);
		game.getServer().runCommand("place structure minecraft:village_" + style + " 328 -60 328");
		context.waitTicks(40);
		context.runOnClient(mc -> mc.options.hideGui = true);
		for (int i = 0; i < shots.size(); i++) {
			int[] shot = shots.get(i);
			boolean all = names.get(i).equals("village");
			// From the front and a little from the side.
			double back = all ? 60 : names.get(i).equals("square") ? 14 : 13 + shot[5] * 0.35;
			double x = shot[0] + shot[3] * back + shot[4] * back * 0.45;
			double z = shot[2] + shot[4] * back - shot[3] * back * 0.45;
			double y = shot[1] + (all ? 50 : 5 + shot[5] * 0.4);
			game.getServer().runOnServer(s -> player(s).teleportTo(s.overworld(), x + 0.5, y, z + 0.5, Set.of(), 0, 0, true));
			game.getServer().runCommand("execute as @a at @s run tp @s ~ ~ ~ facing " + shot[0] + " " + (shot[1] + (all ? 0 : shot[5] * 0.4)) + " " + shot[2]);
			context.waitTicks(25);
			game.getClientLevel().waitForChunksRender();
			context.takeScreenshot("village_" + style + "_" + names.get(i));
		}
		game.getServer().runOnServer(s -> {
			var people = s.overworld().getEntities(ModEntities.TOWNSMAN, p -> true);
			int dummies = s.overworld().getEntities(ModEntities.TRAINING_DUMMY, p -> true).size();
			for (Townsman.Role role : Townsman.Role.values()) {
				String house = switch (role) {
					case HUNTER -> "hunters_lodge";
					case ESSENCE_TRADER -> "essence_trader";
					case TRAINER -> "training_yard";
					case HEALER -> "healing_house";
					case MAP_KEEPER -> "map_house";
					case GUARD -> "watchtower";
				};
				if (names.contains(house)) {
					check(people.stream().anyMatch(p -> p.role() == role), "a " + role.id() + " works in " + house);
				}
			}
			check(!names.contains("training_yard") || dummies == 3, "three dummies: " + dummies);
		});
	}

	private static Townsman person(ServerPlayer p, Townsman.Role role) {
		p.level().getEntities(ModEntities.TOWNSMAN, t -> true).forEach(net.minecraft.world.entity.Entity::discard);
		Townsman person = ModEntities.TOWNSMAN.create(p.level(), EntitySpawnReason.COMMAND);
		person.setRole(role);
		person.snapTo(p.getX(), p.getY(), p.getZ() + 2.5, 180, 0);
		p.level().addFreshEntity(person);
		return person;
	}

	private static int count(ServerPlayer p, net.minecraft.world.item.Item item) {
		return p.getInventory().countItem(item);
	}

	private static void people(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runCommand("gamemode survival @a");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.teleportTo(p.level(), p.getX(), p.getY(), p.getZ(), Set.of(), 0, 10, true);
			// How they look
			for (Townsman.Role role : Townsman.Role.values()) {
				Townsman person = ModEntities.TOWNSMAN.create(p.level(), EntitySpawnReason.COMMAND);
				person.setRole(role);
				person.setNoAi(true);
				person.snapTo(p.getX() - 3 + role.ordinal() * 1.2, p.getY(), p.getZ() + 4, 180, 0);
				person.setYHeadRot(180);
				person.setYBodyRot(180);
				p.level().addFreshEntity(person);
			}
			TrainingDummy dummy = ModEntities.TRAINING_DUMMY.create(p.level(), EntitySpawnReason.COMMAND);
			dummy.snapTo(p.getX() + 4, p.getY(), p.getZ() + 4, 180, 0);
			dummy.setYHeadRot(180);
			dummy.setYBodyRot(180);
			p.level().addFreshEntity(dummy);
		});
		context.waitTicks(20);
		context.takeScreenshot("townsmen");
		// The dummy takes blows and stays whole.
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			TrainingDummy dummy = p.level().getEntities(ModEntities.TRAINING_DUMMY, d -> true).getFirst();
			dummy.hurtServer(p.level(), p.damageSources().playerAttack(p), 7);
			check(dummy.lastDamage() > 6.9 && dummy.getHealth() == dummy.getMaxHealth() && dummy.hasCustomName(), "the dummy shows the damage: " + dummy.lastDamage());
		});
		context.waitTicks(3);
		context.takeScreenshot("dummy");
		game.getServer().runOnServer(s -> player(s).level().getEntities(ModEntities.TRAINING_DUMMY, d -> true).forEach(net.minecraft.world.entity.Entity::discard));

		// Healer
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Townsman healer = person(p, Townsman.Role.HEALER);
			p.setHealth(5);
			healer.mobInteract(p, InteractionHand.MAIN_HAND);
			check(p.getHealth() == p.getMaxHealth(), "the healer heals");
			p.setHealth(5);
			healer.mobInteract(p, InteractionHand.MAIN_HAND);
			check(p.getHealth() == 5, "but not twice in a row");
			p.setHealth(p.getMaxHealth());
			// Trainer
			Townsman trainer = person(p, Townsman.Role.TRAINER);
			Progression.addExperience(p, 100000);
			int points = Progression.get(p).skills().learned().size();
			check(points == 0, "nothing is learned yet");
			// Without the materials it costs.
			p.getAbilities().instabuild = true;
			io.github.crystalbound.skill.Skills.learn(p, "long_combo");
			p.getAbilities().instabuild = false;
			System.out.println("[crystalbound-test] learned " + Progression.get(p).skills().learned());
			trainer.mobInteract(p, InteractionHand.MAIN_HAND);
			p.getInventory().add(new ItemStack(ModItems.essence(Element.FIRE), 25));
			boolean some = !Progression.get(p).skills().learned().isEmpty();
			trainer.mobInteract(p, InteractionHand.MAIN_HAND);
			check(count(p, ModItems.essence(Element.FIRE)) == 25, "the trainer asks first");
			trainer.mobInteract(p, InteractionHand.MAIN_HAND);
			check(Progression.get(p).skills().learned().isEmpty() && count(p, ModItems.essence(Element.FIRE)) == (some ? 5 : 25), "the trainer resets the skills");
			check(some, "a skill had been learned");
		});

		// The trader. See GuildTest for the master of the guild.
		for (Townsman.Role role : List.of(Townsman.Role.ESSENCE_TRADER)) {
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				Townsman trader = person(p, role);
				trader.mobInteract(p, InteractionHand.MAIN_HAND);
				check(p.containerMenu instanceof MerchantMenu menu && menu.getOffers().size() == 20, role.id() + " trades");
			});
			context.waitTicks(10);
			context.takeScreenshot("trade_" + role.id());
			context.runOnClient(mc -> mc.player.closeContainer());
			context.waitTicks(5);
		}

		// A guard kills what threatens the village.
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
		});
		game.getServer().runCommand("time set midnight");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			person(p, Townsman.Role.GUARD);
			Zombie zombie = EntityType.ZOMBIE.create(p.level(), EntitySpawnReason.COMMAND);
			zombie.snapTo(p.getX() + 6, p.getY(), p.getZ() + 6, 0, 0);
			p.level().addFreshEntity(zombie);
		});
		context.waitTicks(20);
		context.takeScreenshot("guard");
		context.waitTicks(200);
		game.getServer().runOnServer(s -> {
			check(player(s).level().getEntities(EntityType.ZOMBIE, z -> z.isAlive()).isEmpty(), "the guard kills a zombie");
			player(s).level().getEntities(ModEntities.TOWNSMAN, t -> true).forEach(net.minecraft.world.entity.Entity::discard);
		});
		game.getServer().runCommand("time set noon");

		// Quest board
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setHealth(p.getMaxHealth());
			p.getInventory().clearContent();
			BlockPos at = p.blockPosition().offset(0, 1, 2);
			p.level().setBlockAndUpdate(at, io.github.crystalbound.ModBlocks.QUEST_BOARD.defaultBlockState());
			p.teleportTo(p.level(), at.getX() + 0.5, p.getY(), at.getZ() - 1.5, Set.of(), 0, 0, true);
		});
		context.waitTicks(10);
		context.takeScreenshot("quest_board");
		context.getInput().pressMouse(1);
		context.waitTicks(10);
		context.runOnClient(mc -> check(mc.screen != null && mc.screen.getClass().getSimpleName().equals("QuestScreen"), "a click opens the board"));
		context.takeScreenshot("quests_new");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Quests.Page page = p.getAttached(Quests.PAGES);
			check(page.quests().size() == 3, "three tasks");
			Quest bring = page.quests().get(1);
			Quests.claim(p, "1");
			check(!p.getAttached(Quests.PAGES).quests().get(1).done(), "nothing for nothing");
			p.getInventory().add(new ItemStack(ModItems.byName(bring.what()), bring.needed() + 1));
			for (int i = 0; i < page.quests().get(2).needed(); i++) {
				Zombie zombie = EntityType.ZOMBIE.create(p.level(), EntitySpawnReason.COMMAND);
				zombie.snapTo(p.getX() - 8, p.getY(), p.getZ() - 8, 0, 0);
				p.level().addFreshEntity(zombie);
				zombie.hurtServer(p.level(), p.damageSources().playerAttack(p), 1000);
			}
			check(p.getAttached(Quests.PAGES).quests().get(2).ready(), "defeated monsters count: " + p.getAttached(Quests.PAGES));
		});
		context.waitTicks(10);
		context.takeScreenshot("quests_ready");
		// Click on the middle task's button.
		context.runOnClient(mc -> mc.screen.children().stream().filter(c -> c instanceof net.minecraft.client.gui.components.AbstractWidget w && w.active).findFirst()
				.ifPresent(c -> ((net.minecraft.client.gui.components.AbstractButton) c).onPress(null)));
		context.waitTicks(10);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			Quests.Page page = p.getAttached(Quests.PAGES);
			check(page.quests().get(1).done() && count(p, ModItems.byName(page.quests().get(1).what())) == 1, "materials are handed in");
			check(count(p, Items.EMERALD) == Quest.emeralds(Progression.get(p).level()), "a reward in emeralds: " + count(p, Items.EMERALD));
			Quests.claim(p, "1");
			check(count(p, Items.EMERALD) == Quest.emeralds(Progression.get(p).level()), "only once");
		});
		context.takeScreenshot("quests_done");
		context.runOnClient(mc -> mc.setScreen(null));
	}
}
