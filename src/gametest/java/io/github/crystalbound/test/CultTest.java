package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModComponents;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.core.ShieldKind;
import io.github.crystalbound.cult.CampKey;
import io.github.crystalbound.cult.CampKind;
import io.github.crystalbound.cult.CampPiece;
import io.github.crystalbound.cult.CampState;
import io.github.crystalbound.cult.CampStructure;
import io.github.crystalbound.cult.Camps;
import io.github.crystalbound.cult.Cultist;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.story.temple.StoryTemplePiece;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.atomic.AtomicReference;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderSet;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.Identifier;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.block.entity.ChestBlockEntity;
import net.minecraft.world.level.levelgen.structure.BuiltinStructureSets;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.level.levelgen.structure.StructureSet;
import net.minecraft.world.level.levelgen.structure.placement.RandomSpreadStructurePlacement;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The cult: its people (PART=people), how camps are spread (PART=spread) and what happens in them (PART=camps). SEED repeats a world. */
public class CultTest implements FabricClientGameTest {
	private static final int AREA = 9000;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		String part = System.getenv().getOrDefault("PART", "people");
		if (part.equals("people")) {
			try (TestSingleplayerContext game = context.worldBuilder().create()) {
				people(context, game);
			}
			return;
		}
		if (part.equals("gallery")) {
			try (TestSingleplayerContext game = context.worldBuilder().create()) {
				gallery(context, game);
			}
			return;
		}
		String seed = System.getenv().getOrDefault("SEED", "" + new java.util.Random().nextLong());
		System.out.println("[cult] seed " + seed);
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(seed)).create()) {
			game.getServer().runCommand("gamemode creative @a");
			game.getServer().runCommand("time set 4000");
			game.getServer().runCommand("gamerule minecraft:advance_time false");
			game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
			context.runOnClient(mc -> {
				mc.options.renderDistance().set(10);
				mc.options.broadcastOptions();
				mc.options.hideGui = true;
			});
			if (part.equals("spread")) {
				game.getServer().runOnServer(s -> spread(s.overworld()));
			} else {
				camps(context, game);
			}
		}
	}

	private static ServerPlayer player(net.minecraft.server.MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	// ---- people ----

	private static void people(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
		game.getServer().runCommand("gamerule minecraft:natural_health_regeneration false");
		game.getServer().runCommand("time set 1000");
		AtomicReference<BlockPos> home = new AtomicReference<>();
		game.getServer().runOnServer(s -> home.set(player(s).blockPosition()));
		BlockPos at = home.get();
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			for (int own : new int[] {5, 20, 50}) {
				StringBuilder line = new StringBuilder("[cult] level " + own + ":");
				for (var type : List.of(ModEntities.CULTIST, ModEntities.CULT_ARCHER, ModEntities.CULT_BRUTE)) {
					for (Cultist.Rank rank : Cultist.Rank.values()) {
						if (rank != Cultist.Rank.MEMBER && type != ModEntities.CULT_BRUTE) {
							continue;
						}
						Cultist cultist = add(level, type, at.offset(3, 0, 3), own, rank);
						line.append(' ').append(cultist.getName().getString()).append(' ').append((int) cultist.getMaxHealth());
						check(cultist.getMaxHealth() <= BossKind.health(own) * 0.62, cultist.getName().getString() + " at " + own + " is weaker than a boss: " + (int) cultist.getMaxHealth());
						cultist.discard();
					}
				}
				PalEntity alpha = (PalEntity) ModEntities.PALS.stream().map(t -> t.create(level, EntitySpawnReason.COMMAND)).filter(p -> p.species().alpha()).findFirst().orElseThrow();
				alpha.setPalLevel(own);
				alpha.snapTo(at.getX(), at.getY(), at.getZ() + 5, 0, 0);
				level.addFreshEntity(alpha);
				System.out.println(line + " alpha " + (int) alpha.getMaxHealth() + " of a boss " + (int) BossKind.health(own));
				alpha.discard();
			}
		});
		// Pictures
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			int x = -4;
			for (var type : List.of(ModEntities.CULTIST, ModEntities.CULT_ARCHER, ModEntities.CULT_BRUTE, ModEntities.CULT_BRUTE)) {
				Cultist cultist = add(level, type, at.offset(x, 0, 6), 12, x == 5 ? Cultist.Rank.LEADER : Cultist.Rank.MEMBER);
				cultist.setNoAi(true);
				cultist.snapTo(at.getX() + x + 0.5, at.getY(), at.getZ() + 6.5, 180, 0);
				cultist.setYBodyRot(180);
				cultist.setYHeadRot(180);
				x += 3;
			}
			player(s).teleportTo(level, at.getX() + 1, at.getY(), at.getZ() + 0.5, java.util.Set.of(), 0, 4, true);
		});
		context.waitTicks(20);
		context.takeScreenshot("people");
		clear(game);
		// Loot, and they stand by each other
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			int medallions = 0;
			int emeralds = 0;
			for (int i = 0; i < 30; i++) {
				Cultist cultist = add(level, i % 3 == 0 ? ModEntities.CULT_BRUTE : ModEntities.CULTIST, at.offset(0, 0, 4), 10, Cultist.Rank.MEMBER);
				cultist.hurtServer(level, level.damageSources().playerAttack(player(s)), 10000);
			}
			for (ItemEntity item : level.getEntitiesOfClass(ItemEntity.class, new AABB(at).inflate(20))) {
				medallions += item.getItem().is(ModItems.CULT_MEDALLION) ? item.getItem().getCount() : 0;
				emeralds += item.getItem().is(Items.EMERALD) ? item.getItem().getCount() : 0;
				item.discard();
			}
			check(medallions >= 12 && medallions <= 35 && emeralds >= 10, "30 of them leave " + medallions + " medallions and " + emeralds + " emeralds");
		});
		game.getServer().runCommand("gamemode survival @a");
		// An archer keeps away and hits from afar
		AtomicReference<Cultist> one = new AtomicReference<>();
		game.getServer().runOnServer(s -> {
			player(s).setHealth(player(s).getMaxHealth());
			one.set(add(s.overworld(), ModEntities.CULT_ARCHER, at.offset(0, 0, 4), 3, Cultist.Rank.MEMBER));
		});
		context.waitTicks(120);
		context.takeScreenshot("archer");
		game.getServer().runOnServer(s -> {
			double distance = one.get().distanceTo(player(s));
			check(distance > 6 && distance < 22, "the archer keeps its distance: " + distance);
			check(player(s).getHealth() < player(s).getMaxHealth(), "and hits: " + player(s).getHealth());
			one.get().discard();
			player(s).setHealth(player(s).getMaxHealth());
			// A tower shield holds the hits of a hand, but not the slam.
			ItemStack shield = new ItemStack(Items.SHIELD);
			shield.set(ModComponents.SHIELD, ShieldKind.TOWER);
			shield.set(DataComponents.BLOCKS_ATTACKS, ModComponents.blocking(ShieldKind.TOWER));
			player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
			player(s).setItemInHand(InteractionHand.OFF_HAND, shield);
			one.set(add(s.overworld(), ModEntities.CULT_BRUTE, player(s).blockPosition().offset(0, 0, 2), 3, Cultist.Rank.MEMBER));
			player(s).teleportTo(s.overworld(), player(s).getX(), player(s).getY(), player(s).getZ(), java.util.Set.of(), 0, 0, true);
		});
		context.getInput().holdKey(options -> options.keyUse);
		float least = 20;
		boolean taken = false;
		for (int i = 0; i < 60 && !taken; i++) {
			context.waitTicks(3);
			AtomicReference<Float> now = new AtomicReference<>();
			game.getServer().runOnServer(s -> {
				now.set(player(s).getMaxHealth() - player(s).getHealth());
				player(s).lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, one.get().getEyePosition());
			});
			if (i == 8) {
				context.takeScreenshot("slam");
			}
			taken = now.get() > 1;
			least = now.get();
		}
		context.getInput().releaseKey(options -> options.keyUse);
		check(taken, "the slam of a Brute goes through a shield: " + least);
		game.getServer().runCommand("gamemode creative @a");
		clear(game);
	}

	private static void clear(TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			List<Cultist> all = new ArrayList<>();
			s.overworld().getAllEntities().forEach(e -> {
				if (e instanceof Cultist cultist) {
					all.add(cultist);
				}
			});
			all.forEach(Cultist::discard);
		});
	}

	private static Cultist add(ServerLevel level, EntityType<Cultist> type, BlockPos at, int own, Cultist.Rank rank) {
		Cultist cultist = type.create(level, EntitySpawnReason.COMMAND);
		cultist.snapTo(at.getX() + 0.5, at.getY(), at.getZ() + 0.5, 180, 0);
		cultist.setPalLevel(own);
		cultist.setRank(rank);
		level.addFreshEntity(cultist);
		return cultist;
	}

	/** All kinds next to each other in a flat world. */
	private static void gallery(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runCommand("gamemode creative @a");
		game.getServer().runCommand("time set 3000");
		game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
		context.runOnClient(mc -> {
			mc.options.renderDistance().set(12);
			mc.options.broadcastOptions();
			mc.options.hideGui = true;
		});
		int x = 0;
		for (CampKind kind : CampKind.values()) {
			for (int variant = 0; variant < (kind.large ? 1 : 2); variant++) {
				x += kind.reach + 30;
				int at = x;
				x += kind.reach;
				int own = variant;
				AtomicReference<CampPiece> built = new AtomicReference<>();
				game.getServer().runOnServer(s -> {
					ServerLevel level = s.overworld();
					BlockPos ground = new BlockPos(at, player(s).blockPosition().getY() - 1, 0);
					CampPiece piece = CampPiece.at(kind, own, ground);
					load(level, ChunkPos.containing(ground));
					// As many heights as the world has there
					piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), piece.getBoundingBox(), ChunkPos.containing(ground), ground);
					Camps.populate(level, new CampKey(kind, own), piece).forEach(cultist -> {
						check(level.noCollision(cultist, cultist.getBoundingBox().deflate(0.05)), kind + ": " + cultist.getName().getString() + " stands free at " + cultist.blockPosition().subtract(ground).toShortString());
						cultist.setNoAi(true);
					});
					built.set(piece);
				});
				int r = kind.reach;
				double[][] shots = {{0, 3, -r - 7, 0, 3, 0}, {-r * 0.7 - 4, r * 0.7 + 5, -r - 5, 0, 1, 0}, {r * 0.8 + 2, r * 0.6 + 7, r + 3, 0, 1, 0}, {0, r * 1.5 + 8, -1, 0, 0, 0}, {0, 4, -r * 0.35, 0, 3, r * 0.5},
						{0, 5, 5, 0, 6, 24}, {-15, 3, 0, -21, 2, 5}, {24, 11, -28, 0, 3, 0}};
				for (int i = 0; i < (kind == CampKind.FORTRESS ? 8 : kind.large ? 5 : 3); i++) {
					double[] shot = shots[i];
					look(game, Vec3.atCenterOf(built.get().world(BlockPos.containing(shot[0], shot[1], shot[2]))), Vec3.atCenterOf(built.get().world(BlockPos.containing(shot[3], shot[4], shot[5]))));
					context.waitTicks(i == 0 ? 60 : 20);
					context.takeScreenshot("gallery_" + kind.id() + variant + "_" + i);
				}
				clear(game);
			}
		}
	}

	// ---- spread ----

	private static StructureSet set(ServerLevel level, ResourceKey<StructureSet> key) {
		return level.registryAccess().lookupOrThrow(Registries.STRUCTURE_SET).getValueOrThrow(key);
	}

	private static ResourceKey<StructureSet> key(String name) {
		return ResourceKey.create(Registries.STRUCTURE_SET, Crystalbound.id(name));
	}

	/** Where all of a set would start in a square around the middle of the world. */
	private static List<BlockPos> all(ServerLevel level, StructureSet set) {
		List<BlockPos> found = new ArrayList<>();
		var source = level.getChunkSource();
		RandomSpreadStructurePlacement placement = (RandomSpreadStructurePlacement) set.placement();
		int step = placement.spacing();
		for (int x = -AREA / 2 >> 4; x <= AREA / 2 >> 4; x += step) {
			for (int z = -AREA / 2 >> 4; z <= AREA / 2 >> 4; z += step) {
				ChunkPos start = placement.getPotentialStructureChunk(level.getSeed(), x, z);
				for (var entry : set.structures()) {
					Structure structure = entry.structure().value();
					var point = structure.findValidGenerationPoint(new Structure.GenerationContext(level.registryAccess(), source.getGenerator(), source.getGenerator().getBiomeSource(),
							source.randomState(), level.getStructureManager(), level.getSeed(), start, level, structure.biomes()::contains));
					if (point.isPresent()) {
						found.add(point.get().position());
						break;
					}
				}
			}
		}
		return found;
	}

	private static double nearest(BlockPos pos, List<BlockPos> others) {
		return others.stream().filter(other -> other != pos).mapToDouble(other -> Math.hypot(other.getX() - pos.getX(), other.getZ() - pos.getZ())).min().orElse(1e6);
	}

	private static void spread(ServerLevel level) {
		List<BlockPos> villages = all(level, set(level, BuiltinStructureSets.VILLAGES));
		List<BlockPos> arenas = all(level, set(level, key("arenas")));
		System.out.println("[cult] villages " + villages.size() + ", arenas " + arenas.size());
		int[] planned = {500, 700, 1500};
		for (CampKind kind : List.of(CampKind.SHRINE, CampKind.SMALL, CampKind.LARGE)) {
			long begin = System.nanoTime();
			List<BlockPos> camps = all(level, set(level, key("camp_" + kind.id())));
			long took = (System.nanoTime() - begin) / 1_000_000;
			double cells = Math.pow((double) AREA / planned[kind.ordinal()], 2);
			System.out.printf("[cult] %s: %d of %.0f planned (%.0f %%), %d ms, nearest pair %.0f%n", kind, camps.size(), cells, camps.size() * 100 / cells, took,
					camps.stream().mapToDouble(c -> nearest(c, camps)).min().orElse(-1));
			check(!camps.isEmpty(), "there are places for " + kind);
			double village = camps.stream().mapToDouble(c -> nearest(c, villages)).min().orElse(1e6);
			double arena = camps.stream().mapToDouble(c -> nearest(c, arenas)).min().orElse(1e6);
			check(village > CampStructure.APART, kind + " keeps away from villages: " + (int) village);
			check(arena > CampStructure.APART, kind + " keeps away from arenas: " + (int) arena);
			double closest = camps.stream().mapToDouble(c -> Math.hypot(c.getX(), c.getZ())).min().orElse(0);
			check(camps.stream().allMatch(c -> io.github.crystalbound.PlaceLevel.of(level).surface(c.getX(), c.getZ()) >= CampStructure.LOWEST_LEVEL - 1), kind + " only from level 5 on, the first " + (int) closest + " blocks away");
		}
	}

	// ---- camps ----

	private static void look(TestSingleplayerContext game, Vec3 eye, Vec3 at) {
		Vec3 d = at.subtract(eye);
		double yaw = Math.toDegrees(Math.atan2(-d.x, d.z));
		double pitch = -Math.toDegrees(Math.atan2(d.y, Math.hypot(d.x, d.z)));
		game.getServer().runOnServer(s -> {
			player(s).getAbilities().flying = true;
			player(s).onUpdateAbilities();
			player(s).teleportTo(s.overworld(), eye.x, eye.y - 1.62, eye.z, java.util.Set.of(), (float) yaw, (float) pitch, true);
		});
	}

	private static void load(ServerLevel level, ChunkPos middle) {
		var loading = level.getChunkSource().addTicketAndLoadWithRadius(TicketType.FORCED, middle, 6);
		while (!loading.isDone()) {
			if (!level.getChunkSource().pollTask()) {
				Thread.onSpinWait();
			}
		}
	}

	private static void camps(ClientGameTestContext context, TestSingleplayerContext game) {
		String only = System.getenv().getOrDefault("KIND", "shrine,small,large");
		for (CampKind kind : CampKind.values()) {
			if (!List.of(only.split(",")).contains(kind.id())) {
				continue;
			}
			AtomicReference<CampPiece> found = new AtomicReference<>();
			AtomicReference<CampKey> key = new AtomicReference<>();
			game.getServer().runOnServer(s -> {
				ServerLevel level = s.overworld();
				var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id("camp_" + kind.id())));
				var place = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), new BlockPos(3000, 64, 0), 60, false);
				check(place != null, "a " + kind + " is found");
				ChunkPos start = ChunkPos.containing(place.getFirst());
				for (int i = 0; i < 25 && found.get() == null; i++) {
					ChunkPos at = new ChunkPos(start.x() + i % 5 - 2, start.z() + i / 5 - 2);
					var begin = level.getChunk(at.x(), at.z()).getStartForStructure(structure.value());
					if (begin != null && begin.isValid()) {
						found.set((CampPiece) begin.getPieces().getFirst());
						key.set(new CampKey(kind, at.pack()));
					}
				}
				System.out.println("[cult] " + found.get());
				load(level, ChunkPos.containing(found.get().middle()));
				check(Camps.state(level, key.get()) == null, "nobody has been there");
			});
			CampPiece camp = found.get();
			int reach = kind.reach;
			double[][] shots = {{0, 3, -reach - 9, 0, 3, 0}, {-reach * 0.8 - 5, reach * 0.7 + 6, -reach - 6, 0, 1, 0}, {reach + 4, reach + 8, reach + 4, 0, 0, 0}};
			for (int i = 0; i < shots.length; i++) {
				double[] shot = shots[i];
				Vec3 eye = Vec3.atCenterOf(camp.world(BlockPos.containing(shot[0], shot[1], shot[2])));
				look(game, eye, Vec3.atCenterOf(camp.world(BlockPos.containing(shot[3], shot[4], shot[5]))));
				context.waitTicks(i == 0 ? 100 : 40);
				context.takeScreenshot(kind.id() + "_" + i);
			}
			AtomicReference<Integer> count = new AtomicReference<>();
			game.getServer().runOnServer(s -> {
				ServerLevel level = s.overworld();
				List<Cultist> people = people(level, camp);
				CampState state = Camps.state(level, key.get());
				check(state != null && state.alive().size() == people.size() && state.cleared() == -1, people.size() + " people are in the " + kind);
				int[] range = kind == CampKind.SHRINE ? new int[] {1, 2} : kind == CampKind.SMALL ? new int[] {4, 6} : kind == CampKind.LARGE ? new int[] {10, 15} : new int[] {30, 40};
				check(people.size() >= range[0] && people.size() <= range[1], "as many as planned");
				count.set(people.size());
				for (Cultist cultist : people) {
					check(level.noCollision(cultist, cultist.getBoundingBox().deflate(0.05)), cultist.getName().getString() + " stands free at " + cultist.blockPosition().toShortString());
				}
				if (kind.large) {
					check(people.stream().filter(c -> c.rank() != Cultist.Rank.MEMBER).count() == 1, "one of them leads");
				}
				long loot = BlockPos.betweenClosedStream(camp.getBoundingBox()).filter(pos -> level.getBlockEntity(pos) instanceof ChestBlockEntity chest && chest.getLootTable() != null).count();
				check(loot > 0, loot + " chests with loot");
				var chest = BlockPos.betweenClosedStream(camp.getBoundingBox()).filter(pos -> level.getBlockEntity(pos) instanceof ChestBlockEntity).map(pos -> (ChestBlockEntity) level.getBlockEntity(pos)).findFirst().orElseThrow();
				chest.unpackLootTable(player(s));
				check(!chest.isEmpty(), "with something in them");
			});
			if (kind.large) {
				battle(context, game, camp);
			}
			// All but one, then the last
			game.getServer().runOnServer(s -> {
				ServerLevel level = s.overworld();
				List<Cultist> people = people(level, camp);
				for (int i = 0; i < people.size(); i++) {
					check(Camps.state(level, key.get()).cleared() == -1, i + " have fallen");
					people.get(i).hurtServer(level, level.damageSources().playerAttack(player(s)), 100000);
				}
			});
			context.waitTicks(25);
			game.getServer().runOnServer(s -> {
				check(Camps.state(s.overworld(), key.get()).cleared() >= 0 && people(s.overworld(), camp).isEmpty(), "the " + kind + " is empty and stays so");
				var time = s.overworld().getLevelData();
				((net.minecraft.world.level.storage.ServerLevelData) time).setGameTime(time.getGameTime() + Camps.RETURN + 100);
			});
			context.waitTicks(45);
			game.getServer().runOnServer(s -> check(people(s.overworld(), camp).size() == (kind.large ? count.get() : 0), "after seven days there are " + people(s.overworld(), camp).size()));
		}
		temple(context, game);
	}

	/** Everybody attacks at once, and the game must stay smooth. */
	private static void battle(ClientGameTestContext context, TestSingleplayerContext game, CampPiece camp) {
		game.getServer().runCommand("effect give @a minecraft:resistance infinite 4 true");
		game.getServer().runOnServer(s -> {
			BlockPos at = camp.world(new BlockPos(0, 1, -7));
			player(s).teleportTo(s.overworld(), at.getX() + 0.5, at.getY(), at.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
		});
		game.getServer().runCommand("gamemode survival @a");
		context.waitTicks(100);
		context.takeScreenshot("battle");
		context.waitTicks(200);
		game.getServer().runOnServer(s -> {
			long fighting = people(s.overworld(), camp).stream().filter(c -> c.getTarget() instanceof ServerPlayer).count();
			double tick = s.getAverageTickTimeNanos() / 1e6;
			check(fighting >= 6, fighting + " of them fight");
			check(tick < 25, "a tick takes " + String.format("%.1f", tick) + " ms");
		});
		game.getServer().runCommand("gamemode creative @a");
	}

	/** Its guards come back every time. */
	private static void temple(ClientGameTestContext context, TestSingleplayerContext game) {
		AtomicReference<StoryTemplePiece> found = new AtomicReference<>();
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id("temple_morrowick")));
			var place = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), new BlockPos(0, 64, 0), 60, false);
			if (place == null) {
				System.out.println("[cult] no temple near");
				return;
			}
			ChunkPos start = ChunkPos.containing(place.getFirst());
			for (int i = 0; i < 289 && found.get() == null; i++) {
				var begin = level.getChunk(start.x() + i % 17 - 8, start.z() + i / 17 - 8, net.minecraft.world.level.chunk.status.ChunkStatus.STRUCTURE_STARTS).getStartForStructure(structure.value());
				if (begin != null && begin.isValid()) {
					found.set((StoryTemplePiece) begin.getPieces().getFirst());
				}
			}
			load(level, ChunkPos.containing(found.get().middle()));
		});
		StoryTemplePiece temple = found.get();
		if (temple == null) {
			return;
		}
		for (int visit = 1; visit <= 2; visit++) {
			look(game, Vec3.atCenterOf(temple.world(new BlockPos(0, 6, -28))), Vec3.atCenterOf(temple.world(new BlockPos(0, 4, 0))));
			context.waitTicks(100);
			context.takeScreenshot("temple_" + visit);
			int now = visit;
			game.getServer().runOnServer(s -> {
				List<Cultist> guards = Camps.guards(temple).stream().filter(LivingEntity::isAlive).toList();
				check(guards.size() >= 6 && guards.size() <= 10, "visit " + now + ": " + guards.size() + " guards");
				guards.forEach(guard -> check(s.overworld().noCollision(guard, guard.getBoundingBox().deflate(0.05)), "one stands free at " + guard.blockPosition().toShortString()));
				guards.forEach(guard -> guard.hurtServer(s.overworld(), s.overworld().damageSources().playerAttack(player(s)), 100000));
			});
			context.waitTicks(60);
			game.getServer().runOnServer(s -> check(Camps.guards(temple).stream().noneMatch(LivingEntity::isAlive), "nobody comes while the player stays"));
			look(game, Vec3.atCenterOf(temple.world(new BlockPos(0, 40, -300))), Vec3.atCenterOf(temple.world(new BlockPos(0, 4, 0))));
			context.waitTicks(40);
		}
	}

	private static List<Cultist> people(ServerLevel level, CampPiece camp) {
		return level.getEntitiesOfClass(Cultist.class, AABB.of(camp.getBoundingBox()).inflate(30), LivingEntity::isAlive);
	}
}
