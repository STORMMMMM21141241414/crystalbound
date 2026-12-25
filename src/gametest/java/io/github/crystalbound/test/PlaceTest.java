package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Progression;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.place.PlaceBlocks;
import io.github.crystalbound.place.PlaceKind;
import io.github.crystalbound.place.PlacePiece;
import io.github.crystalbound.place.PlaceState;
import io.github.crystalbound.place.PlaceStructure;
import io.github.crystalbound.place.Places;
import io.github.crystalbound.place.TravelersChest;
import io.github.crystalbound.tier.ChestLoot;
import io.github.crystalbound.tier.Tier;
import io.github.crystalbound.tier.Tiers;
import java.util.ArrayDeque;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Set;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.util.RandomSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.npc.villager.Villager;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.properties.IntegerProperty;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.level.storage.loot.LootParams;
import net.minecraft.world.level.storage.loot.LootTable;
import net.minecraft.world.level.storage.loot.parameters.LootContextParamSets;
import net.minecraft.world.level.storage.loot.parameters.LootContextParams;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.EntityHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The ten places. PART=gallery (pictures in a flat world), blocks, tasks, loot, flat (these four), spread (how many there are) or world (real ones).
 * PLACE=a,b takes only some, SEED repeats a world.
 */
public class PlaceTest implements FabricClientGameTest {
	private static final int AREA = 26000;
	private static final Map<PlaceKind, Integer> PLANNED = Map.of(PlaceKind.FALLEN_WATCHTOWER, 1800, PlaceKind.HUNTERS_REST, 2400, PlaceKind.SUNKEN_CARAVAN, 2800, PlaceKind.TOLL_BRIDGE, 3200,
			PlaceKind.OLD_BATTLEFIELD, 3200, PlaceKind.WINDMILL_FARM, 2400, PlaceKind.STAR_OBSERVATORY, 4200, PlaceKind.FORGOTTEN_MINE, 2400, PlaceKind.GIANTS_TABLE, 5200, PlaceKind.SMUGGLERS_DEN, 4200);

	private static List<PlaceKind> kinds() {
		String only = System.getenv().getOrDefault("PLACE", "");
		return Arrays.stream(PlaceKind.values()).filter(kind -> only.isEmpty() || List.of(only.split(",")).contains(kind.id())).toList();
	}

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		String part = System.getenv().getOrDefault("PART", "gallery");
		if (List.of("flat", "gallery", "blocks", "tasks", "loot").contains(part)) {
			try (TestSingleplayerContext game = context.worldBuilder().create()) {
				prepare(context, game, 12);
				boolean all = part.equals("flat");
				if (all || part.equals("blocks")) {
					blocks(context, game);
				}
				if (all || part.equals("gallery")) {
					gallery(context, game);
				}
				if (all || part.equals("loot")) {
					game.getServer().runOnServer(PlaceTest::loot);
				}
				if (all || part.equals("tasks")) {
					tasks(context, game);
				}
			}
			return;
		}
		String seed = System.getenv().getOrDefault("SEED", "" + new java.util.Random().nextLong());
		System.out.println("[place] seed " + seed);
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(seed)).create()) {
			prepare(context, game, 10);
			if (part.equals("spread")) {
				game.getServer().runOnServer(s -> spread(s.overworld()));
			} else {
				world(context, game);
			}
		}
	}

	private static void prepare(ClientGameTestContext context, TestSingleplayerContext game, int distance) {
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("time set 3000");
		game.getServer().runCommand("gamerule minecraft:advance_time false");
		game.getServer().runCommand("gamerule minecraft:advance_weather false");
		game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
		context.runOnClient(mc -> {
			mc.options.renderDistance().set(distance);
			mc.options.broadcastOptions();
			mc.options.hideGui = true;
		});
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static void look(TestSingleplayerContext game, Vec3 eye, Vec3 at) {
		Vec3 d = at.subtract(eye);
		double yaw = Math.toDegrees(Math.atan2(-d.x, d.z));
		double pitch = -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
		game.getServer().runOnServer(s -> {
			player(s).getAbilities().flying = true;
			player(s).onUpdateAbilities();
			player(s).teleportTo(s.overworld(), eye.x, eye.y - 1.62, eye.z, Set.of(), (float) yaw, (float) pitch, true);
		});
	}

	private static void load(ServerLevel level, ChunkPos middle) {
		var loading = level.getChunkSource().addTicketAndLoadWithRadius(TicketType.FORCED, middle, 5);
		while (!loading.isDone()) {
			if (!level.getChunkSource().pollTask()) {
				Thread.onSpinWait();
			}
		}
	}

	/** From where to where, seen from the plan. */
	private static double[][] shots(PlaceKind kind) {
		return switch (kind) {
			case FALLEN_WATCHTOWER -> new double[][] {{-17, 13, -19, 0, 11, 0}, {20, 8, -10, 0, 9, 0}, {4, 23, -5, -3, 20, 1}, {2, 3, -3, -3, 6, 3}};
			case HUNTERS_REST -> new double[][] {{-3, 5, -15, 0, 1, 0}, {13, 9, -11, 0, 1, 0}, {-12, 6, 12, 0, 1, -1}, {-3, 2.4, -10, -3, 2, -7}};
			case OLD_BATTLEFIELD -> new double[][] {{-14, 9, -18, 0, 1, 0}, {17, 7, 14, 0, 2, 0}, {6, 4, 7, 0, 3, -1}, {0, 26, -12, 0, 0, 0}};
			case WINDMILL_FARM -> new double[][] {{-14, 13, -22, 0, 8, 4}, {22, 11, -12, 2, 6, 6}, {-3, 3, 6.5, 2, 2, 11}, {6, 3, 0, 14, 3, 5}};
			case STAR_OBSERVATORY -> new double[][] {{-10, 9, -21, 0, 7, 0}, {19, 14, -10, 0, 7, 0}, {0, 5, -8, 0, 4, 5}, {-5, 4.5, -4, 1, 4, 3}};
			case SUNKEN_CARAVAN -> new double[][] {{-10, 9, -13, 0, 1, 0}, {13, 7, 9, 0, 1, 0}, {-2, 5, -12, 0, 3, -5}, {-12, 5, 11, -7, 1, 3}};
			case TOLL_BRIDGE -> new double[][] {{-22, 12, -18, 0, 4, 0}, {18, 6, 0, 0, 5, 0}, {1, 7, -12, 0, 7, 0}, {-3, 3, -25, 6, 2, -18}};
			case FORGOTTEN_MINE -> new double[][] {{-9, 7, 9, 0, 3, -3}, {0, 4, 7, 0, 0, -6}, {0, -25.4, -7, 0, -26.5, 8}, {-5, -23, 5, 3, -27, 13}, {-2, -25.4, -11, -14, -26, -11}};
			case GIANTS_TABLE -> new double[][] {{-24, 24, -28, 0, 13, 0}, {-3, 3, -19, -4, 13, 5}, {-8, 28, -9, 5, 24, 6}, {-5, 18, -6, -15, 14, 4}, {12, 30, -8, 2, 24, 7}};
			case SMUGGLERS_DEN -> new double[][] {{-8, 5, -9, 0, 3, 0}, {0, 3, -4.5, 0, 1, 0}, {-8, -8, 3, 3, -10, 1}, {5, -8, -3, 9, -11, 2}};
		};
	}

	private static PlacePiece build(ServerLevel level, PlaceKind kind, int variant, BlockPos ground) {
		PlacePiece piece = PlacePiece.at(kind, variant, ground);
		load(level, ChunkPos.containing(ground));
		piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), piece.getBoundingBox(), ChunkPos.containing(ground), ground);
		return piece;
	}

	private static BlockPos ground(MinecraftServer s, PlaceKind kind, int x) {
		// What lies below the ground needs a higher one in a flat world.
		return new BlockPos(x, player(s).level().getHeight(net.minecraft.world.level.levelgen.Heightmap.Types.WORLD_SURFACE, x, 200) - 1 + (kind.depth > 4 ? kind.depth : 0), 0);
	}

	private static void gallery(ClientGameTestContext context, TestSingleplayerContext game) {
		int x = 0;
		for (PlaceKind kind : kinds()) {
			x += 100;
			int at = x;
			AtomicReference<PlacePiece> built = new AtomicReference<>();
			game.getServer().runOnServer(s -> {
				load(s.overworld(), new ChunkPos(at >> 4, 12));
				built.set(build(s.overworld(), kind, Integer.parseInt(System.getenv().getOrDefault("VARIANT", "0")), ground(s, kind, at)));
			});
			pictures(context, game, built.get(), "gallery_" + kind.id());
		}
	}

	private static void pictures(ClientGameTestContext context, TestSingleplayerContext game, PlacePiece piece, String name) {
		double[][] shots = shots(piece.kind());
		for (int i = 0; i < shots.length; i++) {
			double[] s = shots[i];
			look(game, in(piece, s[0], s[1], s[2]), in(piece, s[3], s[4], s[5]));
			context.waitTicks(i == 0 ? 80 : 25);
			context.takeScreenshot(name + "_" + i);
		}
	}

	private static Vec3 in(PlacePiece piece, double x, double y, double z) {
		return Vec3.atCenterOf(piece.world(BlockPos.containing(x, y, z)));
	}

	private static void blocks(ClientGameTestContext context, TestSingleplayerContext game) {
		AtomicReference<BlockPos> home = new AtomicReference<>();
		game.getServer().runOnServer(s -> {
			BlockPos at = player(s).blockPosition().offset(0, 0, 40);
			home.set(at);
			int i = 0;
			for (Block block : PlaceBlocks.all()) {
				BlockPos pos = at.offset((i % 5) * 2 - 4, i / 5 * 2, i / 5 * 2);
				s.overworld().setBlockAndUpdate(pos.below(), Blocks.SMOOTH_STONE.defaultBlockState());
				s.overworld().setBlockAndUpdate(pos, block.defaultBlockState());
				if (block.asItem() != Items.AIR) {
					player(s).getInventory().setItem(i, new ItemStack(block));
				}
				i++;
			}
			player(s).getInventory().setItem(10, new ItemStack(ModItems.byName("merchant_cargo")));
			check(PlaceBlocks.all().size() == 5, "five blocks");
			// Old worlds: the little blocks from before are air, and in inventories an emerald.
			check(BuiltInRegistries.BLOCK.getValue(Crystalbound.id("brass_orrery")) == Blocks.AIR && BuiltInRegistries.ITEM.getValue(Crystalbound.id("brass_orrery")) == Items.EMERALD, "the orrery is gone");
			var ops = s.registryAccess().createSerializationContext(net.minecraft.nbt.NbtOps.INSTANCE);
			net.minecraft.nbt.CompoundTag old = new net.minecraft.nbt.CompoundTag();
			old.putString("id", "crystalbound:toll_bell");
			old.putInt("count", 3);
			ItemStack read = ItemStack.CODEC.parse(ops, old).getOrThrow();
			check(read.is(Items.EMERALD) && read.getCount() == 3, "an old stack is read as " + read);
			net.minecraft.nbt.CompoundTag state = new net.minecraft.nbt.CompoundTag();
			state.putString("Name", "crystalbound:watch_banner");
			net.minecraft.nbt.CompoundTag facing = new net.minecraft.nbt.CompoundTag();
			facing.putString("facing", "east");
			state.put("Properties", facing);
			check(net.minecraft.world.level.block.state.BlockState.CODEC.parse(ops, state).getOrThrow().isAir(), "an old block is read as air");
		});
		Vec3 middle = Vec3.atCenterOf(home.get());
		for (int i = 0; i < 3; i++) {
			look(game, middle.add(0, i * 2 + 1.6, i * 2 - 3.6), middle.add(0, i * 2, i * 2));
			context.waitTicks(20);
			context.takeScreenshot("blocks_" + i);
		}
		look(game, middle.add(-5, 5.6, -4), middle.add(0, 2, 2));
		context.waitTicks(20);
		context.takeScreenshot("blocks_all");
		context.runOnClient(mc -> {
			mc.options.hideGui = false;
			mc.setScreen(new net.minecraft.client.gui.screens.inventory.InventoryScreen(mc.player));
		});
		context.waitTicks(10);
		context.takeScreenshot("blocks_items");
		context.setScreen(() -> null);
	}

	// ---- loot ----

	private static void loot(MinecraftServer s) {
		ServerLevel level = s.overworld();
		RandomSource random = RandomSource.create(7);
		int[] dangers = {1, 5, 18, 33, 47};
		for (int danger : dangers) {
			for (int i = 0; i < 3000; i++) {
				List<ItemStack> chest = ChestLoot.chest(danger, 0, random);
				check2(chest.stream().noneMatch(stack -> stack.isEmpty() || stack.isEnchanted() || Tiers.isGear(stack) || stack.isDamageableItem() || stack.is(ModItems.ESSENCE_TAG)), "danger " + danger + " gives no gear and no essence: " + chest);
			}
		}
		check(true, "15000 chests without gear and essence");
		ChestLoot.Danger high = ChestLoot.Danger.of(33);
		check(high.chance(Tier.RARE, 0.5) == 63 && high.chance(Tier.COMMON, 0.5) == 19 && high.chance(Tier.LEGENDARY, 0.5) == 1 && high.chance(Tier.EPIC, 0.5) == 17, "luck only makes Rare things more likely");
		// Everything the game itself puts into chests
		int tables = 0;
		int items = 0;
		LootParams params = new LootParams.Builder(level).withParameter(LootContextParams.ORIGIN, Vec3.atCenterOf(player(s).blockPosition())).create(LootContextParamSets.CHEST);
		for (ResourceKey<LootTable> key : level.getServer().reloadableRegistries().lookup().lookupOrThrow(Registries.LOOT_TABLE).listElementIds().toList()) {
			Identifier id = key.identifier();
			if (!id.getNamespace().equals("minecraft") || !id.getPath().startsWith("chests/") || id.getPath().equals("chests/spawn_bonus_chest")) {
				continue;
			}
			tables++;
			for (int i = 0; i < 40; i++) {
				List<ItemStack> found = s.reloadableRegistries().getLootTable(key).getRandomItems(params);
				items += found.size();
				for (ItemStack stack : found) {
					String name = BuiltInRegistries.ITEM.getKey(stack.getItem()).getPath();
					check2(!stack.is(ModItems.ESSENCE_TAG) && !Tiers.isGear(stack) && !stack.isEnchanted() && !stack.is(Items.ENCHANTED_BOOK) && !((name.startsWith("diamond_") || name.startsWith("netherite_")) && stack.isDamageableItem()), id + " holds " + stack);
				}
				check2(found.stream().filter(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem()).getNamespace().equals(Crystalbound.MOD_ID)).count() >= 2, id + " has the two things of the mod: " + found);
			}
		}
		check(tables > 30, tables + " tables of the game with " + items + " stacks hold no diamond gear, no gear, no essence, nothing enchanted and always one good slot and a part");
	}

	/** Quiet, because it is asked thousands of times. */
	private static void check2(boolean condition, String what) {
		if (!condition) {
			throw new AssertionError(what);
		}
	}

	// ---- tasks ----

	private static List<Mob> mobs(ServerLevel level, PlacePiece piece) {
		return Places.state(level, piece).mobs().stream().map(level::getEntity).filter(Mob.class::isInstance).map(Mob.class::cast).filter(LivingEntity::isAlive).toList();
	}

	private static void click(ServerPlayer player, BlockPos pos) {
		player.teleportTo(player.level(), pos.getX() + 0.5, pos.getY() + 1, pos.getZ() - 1.2, Set.of(), 0, 40, true);
		player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	/** Opens the chest and counts what lies in it, or returns -1. */
	private static int open(ServerPlayer player, PlacePiece piece) {
		player.closeContainer();
		click(player, piece.mark("chest"));
		if (player.containerMenu == player.inventoryMenu) {
			return -1;
		}
		int stacks = 0;
		for (int i = 0; i < 27; i++) {
			ItemStack stack = player.containerMenu.getSlot(i).getItem();
			stacks += stack.isEmpty() ? 0 : 1;
		}
		player.closeContainer();
		return stacks;
	}

	private static void kill(ServerPlayer player, List<Mob> mobs) {
		mobs.forEach(mob -> mob.hurtServer(player.level(), player.level().damageSources().playerAttack(player), 1000000));
	}

	private static void tasks(ClientGameTestContext context, TestSingleplayerContext game) {
		int x = 2000;
		for (PlaceKind kind : kinds()) {
			x += 100;
			int at = x;
			AtomicReference<PlacePiece> built = new AtomicReference<>();
			game.getServer().runOnServer(s -> {
				System.out.println("[place] " + kind);
				load(s.overworld(), new ChunkPos(at >> 4, 12));
				PlacePiece piece = build(s.overworld(), kind, 1, ground(s, kind, at));
				built.set(piece);
				Places.loose(piece);
				player(s).getInventory().clearContent();
				BlockPos in = piece.middle();
				player(s).teleportTo(s.overworld(), in.getX() + 0.5, in.getY() + 1, in.getZ() - kind.reach + 0.5, Set.of(), 0, 0, true);
				if (!piece.marks("chest").isEmpty()) {
					check(s.overworld().getBlockEntity(piece.mark("chest")) instanceof TravelersChest, "the last chest stands there");
				}
			});
			context.waitTicks(40);
			PlacePiece piece = built.get();
			switch (kind) {
				case FALLEN_WATCHTOWER -> watchtower(context, game, piece);
				case HUNTERS_REST -> rest(context, game, piece);
				case SUNKEN_CARAVAN -> caravan(context, game, piece);
				case TOLL_BRIDGE -> bridge(context, game, piece, at);
				case OLD_BATTLEFIELD -> battlefield(context, game, piece);
				case WINDMILL_FARM -> farm(context, game, piece);
				case STAR_OBSERVATORY -> observatory(context, game, piece);
				case FORGOTTEN_MINE -> mine(context, game, piece);
				case GIANTS_TABLE -> game.getServer().runOnServer(s -> {
					walk(s.overworld(), piece, piece.middle().offset(0, 1, -17), piece.mark("chest"), true);
					check(open(player(s), piece) > 5, "and the chest on the cake opens");
				});
				case SMUGGLERS_DEN -> den(context, game, piece);
			}
			game.getServer().runOnServer(s -> {
				player(s).closeContainer();
				player(s).teleportTo(s.overworld(), at + 50, piece.middle().getY() + 40, 300, Set.of(), 0, 0, true);
			});
			context.waitTicks(30);
		}
	}

	private static void locked(ServerPlayer player, PlacePiece piece) {
		check(open(player, piece) == -1, "the chest is locked at first");
	}

	private static void until(ClientGameTestContext context, TestSingleplayerContext game, java.util.function.Predicate<MinecraftServer> condition, int ticks) {
		for (int i = 0; i < ticks; i += 5) {
			if (game.getServer().computeOnServer(condition::test)) {
				return;
			}
			context.waitTicks(5);
		}
		throw new AssertionError("waited too long");
	}

	private static void watchtower(ClientGameTestContext context, TestSingleplayerContext game, PlacePiece piece) {
		game.getServer().runOnServer(s -> {
			walk(s.overworld(), piece, piece.middle().offset(0, 1, -8), piece.mark("top"), false);
			walk(s.overworld(), piece, piece.middle().offset(0, 1, -8), piece.mark("chest"), false);
			BlockPos top = piece.mark("top");
			player(s).teleportTo(s.overworld(), top.getX() + 0.5, top.getY() + 1, top.getZ() + 0.5, Set.of(), 0, 0, true);
		});
		// A flat world has no places far away, so there is nothing to mark.
		until(context, game, s -> !Places.state(s.overworld(), piece).players().isEmpty(), 1200);
		game.getServer().runOnServer(s -> check(open(player(s), piece) > 5, "the chest on top opens"));
	}

	private static void rest(ClientGameTestContext context, TestSingleplayerContext game, PlacePiece piece) {
		game.getServer().runOnServer(s -> {
			locked(player(s), piece);
			click(player(s), piece.mark("notice"));
			List<Mob> prey = mobs(s.overworld(), piece);
			check(prey.size() == 1 && prey.getFirst() instanceof PalEntity, "the contract calls one creature: " + prey);
			PalEntity pal = (PalEntity) prey.getFirst();
			check(pal.getName().getString().startsWith("Old ") && pal.getScale() > 1.3 && pal.getHealth() == pal.getMaxHealth(), pal.getName().getString() + ", level " + pal.palLevel() + ", " + (int) pal.getMaxHealth() + " health");
			double far = Math.sqrt(pal.blockPosition().distSqr(piece.middle()));
			check(far > 20 && far < 45, "it is " + (int) far + " blocks away");
			click(player(s), piece.mark("notice"));
			check(mobs(s.overworld(), piece).size() == 1, "nobody gets the contract twice");
			kill(player(s), prey);
		});
		context.waitTicks(30);
		game.getServer().runOnServer(s -> check(open(player(s), piece) > 5, "then the chest opens"));
	}

	private static void caravan(ClientGameTestContext context, TestSingleplayerContext game, PlacePiece piece) {
		game.getServer().runOnServer(s -> {
			click(player(s), piece.mark("cargo"));
			click(player(s), piece.mark("cargo"));
			check(player(s).getInventory().countItem(ModItems.byName("merchant_cargo")) == 1, "everybody takes the cargo once");
			Villager villager = EntityType.VILLAGER.spawn(s.overworld(), player(s).blockPosition().offset(2, 0, 0), net.minecraft.world.entity.EntitySpawnReason.COMMAND);
			villager.setNoAi(true);
			for (int i = 0; i < 9; i++) {
				if (player(s).getInventory().getItem(i).is(ModItems.byName("merchant_cargo"))) {
					player(s).getInventory().setSelectedSlot(i);
				}
			}
			var result = net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(player(s), s.overworld(), InteractionHand.MAIN_HAND, villager, new EntityHitResult(villager));
			check(result.consumesAction() && player(s).getInventory().countItem(ModItems.byName("merchant_cargo")) == 0, "a villager takes it");
			check(player(s).getInventory().countItem(Items.EMERALD) >= 8, "and pays with emeralds and more");
			villager.discard();
		});
	}

	private static void talk(MinecraftServer s, Entity who) {
		net.fabricmc.fabric.api.event.player.UseEntityCallback.EVENT.invoker().interact(player(s), s.overworld(), InteractionHand.MAIN_HAND, who, new EntityHitResult(who));
	}

	private static long bars(ServerLevel level, PlacePiece piece) {
		return piece.marks("gate").stream().filter(pos -> level.getBlockState(pos).is(Blocks.IRON_BARS)).count();
	}

	private static void bridge(ClientGameTestContext context, TestSingleplayerContext game, PlacePiece piece, int at) {
		game.getServer().runCommand("gamemode survival @a");
		game.getServer().runCommand("effect give @a minecraft:resistance infinite 4 true");
		game.getServer().runOnServer(s -> {
			BlockPos road = piece.middle().offset(0, 6, -7);
			player(s).teleportTo(s.overworld(), road.getX() + 0.5, road.getY(), road.getZ() + 0.5, Set.of(), 0, 0, true);
		});
		context.waitTicks(100);
		context.takeScreenshot("task_bandits");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			List<Mob> bandits = mobs(s.overworld(), piece);
			check(bandits.size() == 5 && bandits.stream().allMatch(b -> b.getTarget() == null), "five bandits wait and nobody attacks");
			check(bars(s.overworld(), piece) == 20, "the gate is closed");
			Mob captain = bandits.getLast();
			talk(s, captain);
			talk(s, captain);
			check(bars(s.overworld(), piece) == 20, "nobody passes without money");
			p.getInventory().setItem(3, new ItemStack(Items.EMERALD, 7));
			talk(s, captain);
			check(p.getInventory().countItem(Items.EMERALD) == 2 && bars(s.overworld(), piece) == 0, "for five emeralds the gate opens");
			walk(s.overworld(), piece, piece.middle().offset(0, 1, -21), piece.middle().offset(0, 1, 21), false);
			locked(p, piece);
		});
		context.waitTicks(20);
		game.getServer().runOnServer(s -> {
			check(mobs(s.overworld(), piece).stream().allMatch(b -> b.getTarget() == player(s)), "whoever touches their chest has all of them as enemies");
			kill(player(s), mobs(s.overworld(), piece));
		});
		context.waitTicks(20);
		game.getServer().runOnServer(s -> check(open(player(s), piece) > 5, "after the fight the chest opens"));
		game.getServer().runCommand("gamemode creative @a");
	}

	private static void battlefield(ClientGameTestContext context, TestSingleplayerContext game, PlacePiece piece) {
		game.getServer().runOnServer(s -> {
			locked(player(s), piece);
			click(player(s), piece.mark("weapon"));
			ItemStack weapon = player(s).getInventory().getItem(0);
			check(weapon.isDamageableItem() && weapon.getMaxDamage() - weapon.getDamageValue() == 3 && s.overworld().getBlockState(piece.mark("weapon")).isAir(), "a weapon to repair: " + weapon);
		});
		context.waitTicks(30);
		game.getServer().runOnServer(s -> check(mobs(s.overworld(), piece).isEmpty(), "nobody comes by day"));
		game.getServer().runCommand("time set 16000");
		for (int wave = 1; wave <= 3; wave++) {
			int now = wave;
			until(context, game, s -> {
				BlockPos in = piece.mark("middle");
				player(s).teleportTo(s.overworld(), in.getX() + 0.5, in.getY(), in.getZ() + 0.5, Set.of(), 180, 0, true);
				return Places.state(s.overworld(), piece).stage() == now;
			}, 400);
			context.waitTicks(10);
			game.getServer().runOnServer(s -> {
				List<Mob> soldiers = mobs(s.overworld(), piece);
				check(soldiers.size() == 3 + now * 2 + (now == 3 ? 1 : 0), "wave " + now + ": " + soldiers.size() + " soldiers");
			});
			if (now == 3) {
				context.runOnClient(mc -> mc.options.hideGui = false);
				context.waitTicks(30);
				context.takeScreenshot("task_wave");
				context.runOnClient(mc -> mc.options.hideGui = true);
			}
			game.getServer().runOnServer(s -> kill(player(s), mobs(s.overworld(), piece)));
		}
		context.waitTicks(20);
		game.getServer().runOnServer(s -> check(open(player(s), piece) > 5, "after the third wave the chest opens"));
		game.getServer().runCommand("time set 3000");
	}

	private static void farm(ClientGameTestContext context, TestSingleplayerContext game, PlacePiece piece) {
		context.waitTicks(20);
		game.getServer().runOnServer(s -> {
			locked(player(s), piece);
			List<Mob> monsters = mobs(s.overworld(), piece);
			check(monsters.size() == 8, monsters.size() + " monsters are on the farm");
			kill(player(s), monsters);
		});
		context.waitTicks(20);
		game.getServer().runOnServer(s -> {
			check(open(player(s), piece) > 5, "without them the chest opens");
			List<Mob> farmer = mobs(s.overworld(), piece);
			check(farmer.size() == 1 && farmer.getFirst() instanceof Villager, "and the farmer is back");
			var offers = ((Villager) farmer.getFirst()).getOffers();
			check(offers.size() == 6 && offers.getFirst().getResult().is(Items.BREAD) && offers.getFirst().getResult().getCount() == 12, "who sells " + offers.getFirst().getResult() + " for one emerald");
			talk(s, farmer.getFirst());
			((Villager) farmer.getFirst()).mobInteract(player(s), InteractionHand.MAIN_HAND);
			check(player(s).containerMenu instanceof net.minecraft.world.inventory.MerchantMenu, "a click opens the shop");
		});
		context.waitTicks(10);
		context.takeScreenshot("task_farmer");
	}

	private static void observatory(ClientGameTestContext context, TestSingleplayerContext game, PlacePiece piece) {
		game.getServer().runOnServer(s -> {
			locked(player(s), piece);
			click(player(s), piece.mark("telescope"));
			check(s.overworld().getBlockState(piece.mark("telescope")).is(PlaceBlocks.all().getLast()), "the telescope stands there");
		});
		// A flat world has no temples. The rest is tried in a real one: PART=world.
		context.waitTicks(20);
	}

	private static void mine(ClientGameTestContext context, TestSingleplayerContext game, PlacePiece piece) {
		game.getServer().runOnServer(s -> {
			walk(s.overworld(), piece, piece.middle().offset(0, 1, 4), piece.mark("chest"), false);
			locked(player(s), piece);
		});
		context.waitTicks(20);
		game.getServer().runOnServer(s -> {
			List<Mob> boss = mobs(s.overworld(), piece);
			check(boss.size() == 1 && boss.getFirst().getMaxHealth() > 60, "something digs below: " + boss.getFirst().getName().getString() + " with " + (int) boss.getFirst().getMaxHealth() + " health");
			BlockPos in = piece.middle().offset(0, -25, 3);
			player(s).teleportTo(s.overworld(), in.getX() + 0.5, in.getY(), in.getZ() + 0.5, Set.of(), 0, 0, true);
		});
		context.waitTicks(130);
		context.takeScreenshot("task_mine");
		game.getServer().runOnServer(s -> kill(player(s), mobs(s.overworld(), piece)));
		context.waitTicks(20);
		game.getServer().runOnServer(s -> check(open(player(s), piece) > 5, "without it the chest opens"));
	}

	private static void den(ClientGameTestContext context, TestSingleplayerContext game, PlacePiece piece) {
		context.waitTicks(30);
		game.getServer().runOnServer(s -> {
			walk(s.overworld(), piece, piece.middle().offset(0, 1, -4), piece.mark("chest"), false);
			locked(player(s), piece);
			List<Mob> people = mobs(s.overworld(), piece);
			check(people.size() == 1, "one smuggler waits below");
			Villager smuggler = (Villager) people.getFirst();
			check(smuggler.getOffers().stream().allMatch(offer -> offer.getItemCostA().item().value() == ModItems.CULT_MEDALLION), "who wants nothing but medallions");
			check(smuggler.getOffers().stream().noneMatch(offer -> Tier.of(offer.getResult()) == Tier.LEGENDARY), "and sells nothing Legendary");
			smuggler.mobInteract(player(s), InteractionHand.MAIN_HAND);
		});
		context.waitTicks(10);
		context.takeScreenshot("task_smuggler");
		game.getServer().runOnServer(s -> {
			player(s).closeContainer();
			Villager smuggler = (Villager) mobs(s.overworld(), piece).getFirst();
			smuggler.setTradingPlayer(player(s));
			smuggler.getOffers().getFirst().increaseUses();
			smuggler.setTradingPlayer(null);
		});
		context.waitTicks(20);
		game.getServer().runOnServer(s -> check(open(player(s), piece) > 5, "after a trade the chest opens"));
	}

	/** Whether nothing is in the way of a whole player at the height of a jump. */
	private static boolean leap(ServerLevel level, BlockPos from, BlockPos to) {
		Vec3 start = Vec3.atBottomCenterOf(from).add(0, 1.05, 0);
		Vec3 way = Vec3.atBottomCenterOf(to.atY(from.getY())).subtract(Vec3.atBottomCenterOf(from));
		for (double part = 0; part <= 1; part += 0.05) {
			if (!level.noCollision(AABB.ofSize(start.add(way.scale(part)).add(0, 0.9, 0), 0.6, 1.8, 0.6))) {
				return false;
			}
		}
		return true;
	}

	/** Whether somebody can walk and jump from one block to another without building. {@code jumps}: with a run, over gaps of up to three blocks. */
	private static void walk(ServerLevel level, PlacePiece piece, BlockPos from, BlockPos to, boolean jumps) {
		ArrayDeque<BlockPos> open = new ArrayDeque<>(List.of(floor(level, from)));
		Set<BlockPos> seen = new HashSet<>(open);
		BlockPos nearest = from;
		while (!open.isEmpty()) {
			BlockPos at = open.poll();
			if (at.distSqr(to) < nearest.distSqr(to)) {
				nearest = at;
			}
			if (at.closerThan(to, 2.5)) {
				check(true, piece.kind() + ": there is a way from " + from.subtract(piece.middle()).toShortString() + " to " + to.subtract(piece.middle()).toShortString() + ", " + seen.size() + " blocks tried");
				return;
			}
			List<BlockPos> next = new ArrayList<>();
			for (Direction way : Direction.Plane.HORIZONTAL) {
				for (int up = 1; up >= -3; up--) {
					BlockPos step = at.relative(way).above(up);
					if (stand(level, step) && (up <= 0 ? free(level, step.atY(at.getY())) : free(level, at.above()))) {
						next.add(step);
						break;
					}
				}
			}
			if (climb(level, at) || climb(level, at.below()) || level.getBlockState(at.below()).is(net.minecraft.tags.BlockTags.TRAPDOORS)) {
				next.add(at.above());
				next.add(at.below());
			}
			if (jumps) {
				for (int dx = -4; dx <= 4; dx++) {
					for (int dz = -4; dz <= 4; dz++) {
						double far = Math.hypot(dx, dz);
						for (int up = 1; up >= -2 && far > 1 && far <= 4; up--) {
							BlockPos land = at.offset(dx, up, dz);
							if (stand(level, land) && leap(level, at, land)) {
								next.add(land);
							}
						}
					}
				}
			}
			for (BlockPos pos : next) {
				if (pos.closerThan(piece.middle(), 60) && (stand(level, pos) || climb(level, pos)) && seen.add(pos)) {
					open.add(pos);
				}
			}
		}
		BlockPos middle = piece.middle();
		seen.stream().sorted(Comparator.comparingInt(BlockPos::getY)).limit(12).forEach(pos -> System.out.println("[place] lowest " + pos.subtract(middle).toShortString() + " in " + level.getBlockState(pos) + " on " + level.getBlockState(pos.below())));
		throw new AssertionError(piece.kind() + ": no way to " + to.subtract(piece.middle()).toShortString() + ", it ends at " + nearest.subtract(piece.middle()).toShortString());
	}

	private static BlockPos floor(ServerLevel level, BlockPos pos) {
		for (int i = 0; i < 6; i++) {
			if (stand(level, pos.below(i))) {
				return pos.below(i);
			}
		}
		return pos;
	}

	private static boolean climb(ServerLevel level, BlockPos pos) {
		return level.getBlockState(pos).is(net.minecraft.tags.BlockTags.CLIMBABLE);
	}

	private static boolean free(ServerLevel level, BlockPos pos) {
		return low(level, pos) && (climb(level, pos.above()) || level.getBlockState(pos.above()).is(net.minecraft.tags.BlockTags.TRAPDOORS) || level.getBlockState(pos.above()).getCollisionShape(level, pos.above()).isEmpty());
	}

	/** Slabs, stairs, carpets and ladders are no obstacle, and hatches can be opened. */
	private static boolean low(ServerLevel level, BlockPos pos) {
		var shape = level.getBlockState(pos).getCollisionShape(level, pos);
		return shape.isEmpty() || climb(level, pos) || shape.max(Direction.Axis.Y) <= 0.5 || level.getBlockState(pos).is(net.minecraft.tags.BlockTags.TRAPDOORS);
	}

	private static boolean stand(ServerLevel level, BlockPos pos) {
		var below = level.getBlockState(pos.below()).getCollisionShape(level, pos.below());
		return free(level, pos) && (!below.isEmpty() && below.max(Direction.Axis.Y) >= 0.4 && below.max(Direction.Axis.Y) <= 1 || climb(level, pos) || climb(level, pos.below()));
	}

	// ---- in a real world ----

	private static void spread(ServerLevel level) {
		var source = level.getChunkSource();
		double land = 0;
		for (PlaceKind kind : kinds()) {
			StructureSet set = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, Crystalbound.id("place_" + kind.id())));
			Structure structure = set.structures().getFirst().structure().value();
			RandomSpreadStructurePlacement placement = (RandomSpreadStructurePlacement) set.placement();
			List<BlockPos> found = new ArrayList<>();
			int tries = 0;
			int right = 0;
			long begin = System.nanoTime();
			for (int x = -AREA / 2 >> 4; x <= AREA / 2 >> 4; x += placement.spacing()) {
				for (int z = -AREA / 2 >> 4; z <= AREA / 2 >> 4; z += placement.spacing()) {
					ChunkPos start = placement.getPotentialStructureChunk(level.getSeed(), x, z);
					tries++;
					var context = new Structure.GenerationContext(level.registryAccess(), source.getGenerator(), source.getGenerator().getBiomeSource(), source.randomState(), level.getStructureManager(), level.getSeed(),
							start, level, structure.biomes()::contains);
					right += structure.biomes().contains(source.getGenerator().getBiomeSource().getNoiseBiome(start.x() * 4 + 2, 26, start.z() * 4 + 2, source.randomState().sampler())) ? 1 : 0;
					structure.findValidGenerationPoint(context).ifPresent(point -> found.add(point.position()));
				}
			}
			long took = (System.nanoTime() - begin) / 1_000_000;
			double wanted = Math.pow((double) AREA / PLANNED.get(kind), 2);
			double nearest = found.stream().mapToDouble(a -> found.stream().filter(b -> b != a).mapToDouble(b -> Math.sqrt(a.distSqr(b))).min().orElse(1e6)).min().orElse(-1);
			System.out.printf("[place] %s: %d of %d tries, the right biome at %.0f %%, planned everywhere %.0f, in its biomes %.0f, %d ms, nearest pair %.0f, first %.0f%n", kind, found.size(), tries, right * 100.0 / tries, wanted,
					wanted * right / tries, took, nearest, found.stream().mapToDouble(p -> Math.hypot(p.getX(), p.getZ())).min().orElse(-1));
			check(!found.isEmpty(), "there are places for " + kind);
		}
	}

	private static PlacePiece find(ServerLevel level, PlaceKind kind) {
		var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id("place_" + kind.id())));
		var set = level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValueOrThrow(ResourceKey.create(Registries.STRUCTURE_SET, Crystalbound.id("place_" + kind.id())));
		RandomSpreadStructurePlacement placement = (RandomSpreadStructurePlacement) set.placement();
		for (int ring = 0; ring < 14; ring++) {
			for (int x = -ring; x <= ring; x++) {
				for (int z = -ring; z <= ring; z += Math.abs(x) == ring || ring == 0 ? 1 : ring * 2) {
					ChunkPos start = placement.getPotentialStructureChunk(level.getSeed(), x * placement.spacing(), z * placement.spacing());
					var source = level.getChunkSource();
					var context = new Structure.GenerationContext(level.registryAccess(), source.getGenerator(), source.getGenerator().getBiomeSource(), source.randomState(), level.getStructureManager(), level.getSeed(),
							start, level, structure.value().biomes()::contains);
					if (structure.value().findValidGenerationPoint(context).isPresent()) {
						var begin = level.getChunk(start.x(), start.z(), net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure.value());
						if (begin != null && begin.isValid()) {
							return (PlacePiece) begin.getPieces().getFirst();
						}
					}
				}
			}
		}
		return null;
	}

	private static void world(ClientGameTestContext context, TestSingleplayerContext game) {
		for (PlaceKind kind : kinds()) {
			AtomicReference<PlacePiece> found = new AtomicReference<>();
			game.getServer().runOnServer(s -> {
				found.set(find(s.overworld(), kind));
				check(found.get() != null, "there is a " + kind + ": " + found.get());
				load(s.overworld(), ChunkPos.containing(found.get().middle()));
				check(s.overworld().structureManager().startsForStructure(ChunkPos.containing(found.get().middle()), structure -> structure instanceof PlaceStructure).size() == 1, "the world knows it");
			});
			PlacePiece piece = found.get();
			pictures(context, game, piece, "world_" + kind.id());
			double[] far = {-kind.reach * 1.3 - 12, kind.height * 0.7 + 16, -kind.reach * 1.3 - 14};
			look(game, in(piece, far[0], far[1], far[2]), in(piece, 0, kind.ground == PlaceKind.Ground.WATER ? 12 : 3, 0));
			context.waitTicks(30);
			context.takeScreenshot("world_" + kind.id() + "_far");
			game.getServer().runOnServer(s -> check(Places.awake().contains(kind), kind + " is awake"));
			if (kind == PlaceKind.FALLEN_WATCHTOWER) {
				game.getServer().runOnServer(s -> {
					player(s).getInventory().clearContent();
					BlockPos top = piece.mark("top");
					player(s).teleportTo(s.overworld(), top.getX() + 0.5, top.getY() + 1, top.getZ() + 0.5, Set.of(), 0, 60, true);
				});
				map(context, game, piece, 3);
			} else if (kind == PlaceKind.STAR_OBSERVATORY) {
				game.getServer().runOnServer(s -> {
					player(s).getInventory().clearContent();
					click(player(s), piece.mark("telescope"));
				});
				IntegerProperty way = (IntegerProperty) PlaceBlocks.all().getLast().getStateDefinition().getProperty("way");
				for (int i = 0; i < 300 && !game.getServer().computeOnServer(s -> Places.state(s.overworld(), piece).done()); i++) {
					context.waitTicks(10);
					game.getServer().runOnServer(s -> {
						BlockState before = s.overworld().getBlockState(piece.mark("telescope"));
						click(player(s), piece.mark("telescope"));
						BlockState after = s.overworld().getBlockState(piece.mark("telescope"));
						if (before != after) {
							System.out.println("[place] telescope " + before.getValue(way) + " -> " + after.getValue(way));
						}
					});
				}
				map(context, game, piece, 1);
				game.getServer().runOnServer(s -> check(open(player(s), piece) > 5, "and the chest opens"));
			}
		}
	}

	private static void map(ClientGameTestContext context, TestSingleplayerContext game, PlacePiece piece, int marks) {
		long begin = System.nanoTime();
		for (int i = 0; i < 360 && game.getServer().computeOnServer(s -> Places.state(s.overworld(), piece).players().isEmpty()); i++) {
			context.waitTicks(10);
		}
		game.getServer().runOnServer(s -> {
			ItemStack map = player(s).getInventory().getItem(0);
			check(map.is(Items.FILLED_MAP) && map.get(DataComponents.MAP_DECORATIONS).decorations().size() == marks, "a map with " + marks + " marks after " + (System.nanoTime() - begin) / 1_000_000 + " ms: " + map.get(DataComponents.MAP_DECORATIONS));
			player(s).getInventory().setSelectedSlot(0);
			player(s).setXRot(70);
		});
		context.runOnClient(mc -> mc.options.hideGui = false);
		context.waitTicks(40);
		context.takeScreenshot("map_" + piece.kind().id());
		context.runOnClient(mc -> mc.options.hideGui = true);
	}
}
