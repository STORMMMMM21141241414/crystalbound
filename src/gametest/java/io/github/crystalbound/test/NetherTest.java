package io.github.crystalbound.test;

import com.mojang.datafixers.util.Pair;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.boss.AchromaFight;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.MorthaneFight;
import io.github.crystalbound.boss.NadirraFight;
import io.github.crystalbound.boss.PyrrhexFight;
import io.github.crystalbound.boss.VatmotherFight;
import io.github.crystalbound.nether.Halls;
import io.github.crystalbound.nether.NetherBlocks;
import io.github.crystalbound.nether.NetherCreatures;
import io.github.crystalbound.nether.NetherGear;
import io.github.crystalbound.nether.NetherHelper;
import io.github.crystalbound.nether.NetherKind;
import io.github.crystalbound.nether.NetherPiece;
import io.github.crystalbound.nether.NetherPlaces;
import io.github.crystalbound.nether.Songs;
import io.github.crystalbound.nether.Upside;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.Mob;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.LeverBlock;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.levelgen.structure.BoundingBox;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.Arrays;
import java.util.HashSet;
import java.util.List;
import java.util.Set;
import java.util.function.Predicate;

import static io.github.crystalbound.test.PlayTest.check;

/**
 * The structures and the bosses of the Nether. PART=places looks for all eight in a real Nether, PART=hall calls the boss BEAST in its hall
 * in its own way and tries the answer to it, PART=attacks, fight and pictures are those of BeastTest, PART=gear tries the drops.
 */
public class NetherTest extends BeastTest {
	private static final BlockPos PLACE = new BlockPos(200, 0, 0);

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		String part = System.getenv().getOrDefault("PART", "all");
		String one = System.getenv().getOrDefault("BEAST", "all");
		run(part, "places", this::places);
		run(part, "silence", this::silence);
		for (BossKind beast : BossKind.values()) {
			if (!beast.nether() || !one.equals("all") && !one.equals(beast.id()) || part.equals("places") || part.equals("silence")) {
				continue;
			}
			kind = beast;
			try (TestSingleplayerContext world = context.worldBuilder().create()) {
				game = world;
				world.getClientLevel().waitForChunksRender();
				prepare();
				build();
				run(part, "hall", this::hall);
				run(part, "attacks", this::attacks);
				run(part, "fight", this::fight);
				if (part.equals("loot")) {
					death();
				}
				run(part, "pictures", this::pictures);
				run(part, "gear", this::gear);
			}
		}
	}

	/** Its hall, in the air over the flat world. */
	private void build() {
		server(s -> {
			ServerLevel level = s.overworld();
			NetherPiece piece = NetherPiece.at(Arrays.stream(NetherKind.values()).filter(k -> k.boss == kind).findFirst().orElseThrow(), PLACE);
			BoundingBox box = piece.getBoundingBox();
			player(s).setGameMode(GameType.SPECTATOR);
			player(s).teleportTo(level, PLACE.getX(), PLACE.getY() + 5, PLACE.getZ(), Set.of(), 0, 0, true);
			for (int x = box.minX() >> 4; x <= box.maxX() >> 4; x++) {
				for (int z = box.minZ() >> 4; z <= box.maxZ() >> 4; z++) {
					level.getChunk(x, z);
				}
			}
			piece.postProcess(level, level.structureManager(), level.getChunkSource().getGenerator(), level.getRandom(), box.inflatedBy(4), new ChunkPos(PLACE.getX() >> 4, PLACE.getZ() >> 4), PLACE);
			middle = Halls.heart(level, PLACE).above(2);
			level.getEntitiesOfClass(Mob.class, new AABB(PLACE).inflate(50)).forEach(Mob::discard);
		});
		context.waitTicks(40);
		game.getClientLevel().waitForChunksRender();
		server(s -> {
			player(s).setGameMode(GameType.SURVIVAL);
			stand(player(s), new Vec3(0, 0, 12));
		});
		context.waitTicks(10);
	}

	private List<BlockPos> find(ServerLevel level, Predicate<BlockState> which) {
		return Halls.blocks(level, middle, 34, which);
	}

	private void touch(ServerPlayer player, BlockPos pos) {
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.gameMode.useItemOn(player, player.level(), ItemStack.EMPTY, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.UP, pos, false));
	}

	// ---- calling and answering ----
	private void hall() {
		server(s -> player(s).setGameMode(GameType.SPECTATOR));
		for (int[] view : new int[][] {{0, 14, 20}, {15, 4, 14}, {-15, 10, -14}}) {
			server(s -> look(player(s), new Vec3(view[0], view[1], view[2]), new Vec3(0, 3, 0)));
			context.waitTicks(20);
			context.takeScreenshot("hall_" + kind.id() + "_" + view[0]);
		}
		server(s -> {
			player(s).setGameMode(GameType.SURVIVAL);
			stand(player(s), new Vec3(0, 0, 12));
		});
		call();
		context.waitTicks(3);
		server(s -> {
			boss = Halls.boss(s.overworld(), middle);
			check(boss != null && boss.bossKind() == kind, "called in its own way: " + boss);
			check(boss.position().distanceTo(Vec3.atBottomCenterOf(middle)) < 1, "in the middle of its hall: " + boss.position() + " " + middle);
		});
		for (int tick : new int[] {40, 80}) {
			until("comes " + tick, 120, () -> boss.moveTime(0) >= tick || boss.move().ordinal() != BossMove.AWAKEN);
			context.takeScreenshot("call_" + kind.id() + "_" + tick);
		}
		until("is awake", 120, () -> boss.move().ordinal() != BossMove.AWAKEN);
		answer();
		// It leaves its things, and the hall is quiet for a day.
		server(s -> {
			player(s).setHealth(1024);
			player(s).getInventory().clearContent();
			boss.fight().order(kind.move(BossMove.IDLE));
		});
		context.waitTicks(3);
		server(s -> check(hit(s, 100_000), kind.id() + " can be killed"));
		until("is gone", 200, () -> boss.isRemoved());
		context.waitTicks(5);
		server(s -> {
			Set<String> left = new HashSet<>();
			player(s).level().getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(40)).forEach(e -> left.add(e.getItem().getItem().toString()));
			player(s).getInventory().forEach(stack -> left.add(stack.getItem().toString()));
			check(left.contains(NetherGear.material(kind).toString()), kind.id() + " leaves its material: " + left);
			essences(player(s), kind);
			check(Halls.call(s.overworld(), Halls.heart(s.overworld(), middle), kind, player(s)) == null, "nobody comes on the same day");
		});
	}

	private void call() {
		switch (kind) {
			case VATMOTHER -> {
				List<BlockPos> valves = game.getServer().computeOnServer(s -> find(s.overworld(), state -> state.is(NetherPlaces.VALVE)));
				check(valves.size() == 3, "three valves: " + valves);
				for (BlockPos valve : valves) {
					server(s -> {
						check(Halls.boss(s.overworld(), middle) == null, "nobody comes before the last valve");
						touch(player(s), valve);
					});
					context.waitTicks(5);
				}
			}
			case ACHROMA -> {
				BlockPos heart = middle.below(2);
				List<Integer> tones = Songs.melody(heart, 5);
				server(s -> check(find(s.overworld(), state -> state.is(NetherPlaces.CHIME) && state.getValue(NetherBlocks.STAGE)).size() >= 4, "chimes stand around the stage"));
				strike(tones.getFirst());
				context.waitTicks(40);
				context.takeScreenshot("melody");
				context.waitTicks(50);
				for (int tone : tones) {
					strike(tone);
					context.waitTicks(6);
				}
			}
			case MORTHANE -> server(s -> touch(player(s), find(s.overworld(), state -> state.is(NetherPlaces.TROPHY)).getFirst()));
			case PYRRHEX -> {
				server(s -> {
					BlockPos mouth = find(s.overworld(), state -> state.is(NetherPlaces.FURNACE_MOUTH)).getFirst();
					ServerPlayer player = player(s);
					Vec3 before = Vec3.atBottomCenterOf(mouth.relative(s.overworld().getBlockState(mouth).getValue(NetherBlocks.FACING), 3)).add(0, 0.2, 0);
					player.teleportTo(player.level(), before.x, before.y, before.z, Set.of(), 0, 0, true);
					Vec3 way = Vec3.atCenterOf(mouth).subtract(before.add(0, 1.6, 0));
					ItemEntity scrap = new ItemEntity(player.level(), before.x, before.y + 1.3, before.z, new ItemStack(Items.NETHERITE_SCRAP), way.x * 0.12, way.y * 0.12 + 0.18, way.z * 0.12);
					scrap.setThrower(player);
					scrap.setPickUpDelay(40);
					player.level().addFreshEntity(scrap);
				});
				context.waitTicks(40);
			}
			case NADIRRA -> {
				server(s -> {
					player(s).setGameMode(GameType.SURVIVAL);
					stand(player(s), new Vec3(3, 0, 8));
					Upside.turn(player(s), 400);
				});
				context.waitTicks(50);
				context.takeScreenshot("upside");
				server(s -> {
					check(player(s).getY() > middle.getY() + 10, "stands on the ceiling: " + (player(s).getY() - middle.getY()));
					touch(player(s), find(s.overworld(), state -> state.is(NetherPlaces.THRONE)).getFirst());
				});
				context.waitTicks(20);
				context.takeScreenshot("throne");
				context.waitTicks(40);
			}
			default -> throw new IllegalStateException();
		}
	}

	private void strike(int tone) {
		server(s -> touch(player(s), find(s.overworld(), state -> state.is(NetherPlaces.CHIME) && state.getValue(NetherBlocks.STAGE) && state.getValue(NetherBlocks.TONE) == tone).getFirst()));
	}

	/** The rule of each fight and how to beat it. */
	private void answer() {
		switch (kind) {
			case VATMOTHER -> {
				server(s -> boss.fight().order(VatmotherFight.Move.SPLIT));
				context.waitTicks(80);
				context.takeScreenshot("answer_split");
				server(s -> {
					int parts = slimes(s.overworld()).size();
					check(parts >= 5, "she falls into parts: " + parts);
					// One stands where a drain is.
					BlockPos lever = find(s.overworld(), state -> state.is(Blocks.LEVER)).getFirst();
					Vec3 at = Vec3.atCenterOf(lever).add(Vec3.atBottomCenterOf(middle).subtract(Vec3.atCenterOf(lever)).multiply(1, 0, 1).normalize().scale(3));
					slimes(s.overworld()).getFirst().snapTo(at.x, middle.getY(), at.z);
					s.overworld().setBlockAndUpdate(lever, s.overworld().getBlockState(lever).setValue(LeverBlock.POWERED, true));
				});
				int before = game.getServer().computeOnServer(s -> slimes(s.overworld()).size());
				context.waitTicks(4);
				context.takeScreenshot("answer_drain");
				server(s -> check(slimes(s.overworld()).size() < before, "a drain takes parts away: " + before + " to " + slimes(s.overworld()).size()));
			}
			case ACHROMA -> {
				server(s -> boss.fight().order(kind.move(BossMove.IDLE)));
				until("plays a melody", 900, () -> !fight(AchromaFight.class).melody().isEmpty());
				List<Integer> tones = game.getServer().computeOnServer(s -> fight(AchromaFight.class).melody());
				context.waitTicks(40 + tones.size() * 12);
				for (int tone : tones) {
					strike(tone);
					context.waitTicks(5);
				}
				server(s -> check(boss.move().helpless(), "the right melody silences her: " + boss.move()));
				context.waitTicks(20);
				context.takeScreenshot("answer_melody");
			}
			case MORTHANE -> {
				until("hides", 600, () -> fight(MorthaneFight.class).hidden());
				context.waitTicks(30);
				server(s -> check(!find(s.overworld(), state -> state.is(NetherPlaces.FOOTPRINT) && state.getValue(NetherBlocks.OPEN)).isEmpty(), "he leaves footprints"));
				context.takeScreenshot("answer_fog");
				boolean[] caught = {false};
				for (int i = 0; i < 400 && !caught[0]; i++) {
					server(s -> {
						if (fight(MorthaneFight.class).hidden() && boss.move().ordinal() == BossMove.IDLE) {
							Vec3 back = boss.position().subtract(Vec3.directionFromRotation(0, boss.getYRot()).scale(2.5));
							player(s).teleportTo(s.overworld(), back.x, back.y, back.z, Set.of(), boss.getYRot(), 0, true);
							hit(s, 8);
						}
						player(s).setHealth(1024);
						caught[0] = boss.move().helpless();
					});
					context.waitTick();
				}
				check(caught[0], "a blow from behind brings him down");
				context.waitTicks(20);
				context.takeScreenshot("answer_back");
			}
			case PYRRHEX -> {
				server(s -> boss.fight().order(PyrrhexFight.Move.FORGE));
				until("leaves the weapon to cool", 200, () -> fight(PyrrhexFight.class).glowing());
				context.waitTicks(6);
				context.takeScreenshot("answer_anvil");
				server(s -> {
					find(s.overworld(), state -> state.is(NetherPlaces.GREAT_ANVIL)).forEach(anvil -> touch(player(s), anvil));
					check(fight(PyrrhexFight.class).broken() == 1 && boss.move().helpless(), "the weapon and a chain break: " + fight(PyrrhexFight.class).broken() + " " + boss.move());
				});
				context.waitTicks(20);
				context.takeScreenshot("answer_chain");
			}
			case NADIRRA -> {
				server(s -> {
					Upside.end(player(s));
					stand(player(s), new Vec3(0, 0, 10));
				});
				context.waitTicks(40);
				server(s -> {
					player(s).setHealth(1024);
					boss.fight().order(NadirraFight.Move.TURN);
				});
				context.waitTicks(30);
				context.takeScreenshot("answer_dust");
				until("turns gravity", 90, () -> Upside.is(player(boss.level().getServer())));
				context.waitTicks(10);
				context.takeScreenshot("answer_turning");
				context.waitTicks(30);
				context.takeScreenshot("answer_ceiling");
				server(s -> {
					check(player(s).getY() > middle.getY() + 10, "floor and ceiling have changed places");
					float above = damage(s);
					Upside.end(player(s));
					stand(player(s), new Vec3(0, 0, 10));
					float below = damage(s);
					check(above > below * 1.6, "from the ceiling she is hit harder: " + above + " and " + below);
				});
			}
			default -> throw new IllegalStateException();
		}
	}

	private <T> T fight(Class<T> type) {
		return type.cast(boss.fight());
	}

	private List<NetherHelper> slimes(ServerLevel level) {
		return level.getEntitiesOfClass(NetherHelper.class, new AABB(middle).inflate(40), e -> e.getType() == NetherCreatures.VAT_SLIME);
	}

	// ---- what they drop ----
	private void gear() {
		server(s -> {
			ServerPlayer player = player(s);
			for (int i = 0; i < 40; i++) {
				check(NetherGear.drops(player, kind, player.getRandom()).stream().noneMatch(ItemStack::isEmpty), "drops " + i);
			}
			if (kind == BossKind.VATMOTHER) {
				player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.byName("vat_ladle")));
				player.addEffect(new MobEffectInstance(MobEffects.POISON, 200));
			}
			if (kind == BossKind.NADIRRA) {
				Upside.turn(player, 60);
			}
			for (String name : List.of("vat_ladle", "tuning_blade", "huntsmans_bow", "four_link_spear", "ceiling_staff", "drain_valve", "metronome", "hound_whistle", "furnace_heart", "upside_crown")) {
				check(ModItems.byName(name) != null, name + " exists");
			}
		});
		context.waitTicks(100);
		server(s -> check(!Upside.is(player(s)) && player(s).onGround(), "stands on the floor again"));
	}

	// ---- in a real Nether ----
	private void places() {
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> settings.setSeed(System.getenv().getOrDefault("SEED", "4711"))).create()) {
			game = world;
			prepare();
			server(s -> {
				player(s).setGameMode(GameType.SPECTATOR);
				player(s).addEffect(new MobEffectInstance(MobEffects.NIGHT_VISION, -1, 0, false, false));
			});
			List<String> found = new ArrayList<>();
			for (NetherKind place : NetherKind.values()) {
				BlockPos[] at = {null};
				server(s -> {
					ServerLevel level = s.getLevel(Level.NETHER);
					var structure = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id("nether_" + place.id())));
					Pair<BlockPos, ?> pair = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(structure), BlockPos.ZERO, 30, false);
					check(pair != null, "somewhere in the Nether is a " + place.id());
					Structure own = structure.value();
					at[0] = level.getChunk(pair.getFirst().getX() >> 4, pair.getFirst().getZ() >> 4).getStartForStructure(own).getPieces().getFirst().getLocatorPosition();
					found.add(place.id() + " " + at[0].toShortString());
					check(at[0].getY() - 1 > 31 && at[0].getY() + place.up <= 127, place.id() + " fits below the roof: " + at[0]);
				});
				double[][] views = place.boss != null ? new double[][] {{0, 13, 18}, {14, 3, 10}, {-place.reach - 6, place.up - 4, place.reach + 6}} : new double[][] {{0, 6, place.reach}, {place.reach, 9, 4}, {-6, 3, 7}};
				int number = 0;
				for (double[] view : views) {
					server(s -> {
						Vec3 spot = Vec3.atBottomCenterOf(at[0]).add(view[0], view[1], view[2]);
						Vec3 way = new Vec3(0, 3, 0).subtract(view[0], view[1] + 1.6, view[2]);
						player(s).teleportTo(s.getLevel(Level.NETHER), spot.x, spot.y, spot.z, Set.of(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), true);
					});
					context.waitTicks(number == 0 ? 100 : 40);
					context.takeScreenshot("place_" + place.id() + "_" + number++);
				}
				server(s -> {
					ServerLevel level = s.getLevel(Level.NETHER);
					if (place.boss != null) {
						check(Halls.heart(level, at[0]) != null && Halls.kind(level, Halls.heart(level, at[0])) == place, place.id() + " has its hall");
					}
					int people = level.getEntitiesOfClass(Mob.class, new AABB(at[0]).inflate(40), e -> e.getType() == NetherPlaces.GHOST || e.getType() == NetherPlaces.TOLL_GUARD).size();
					check(place != NetherKind.CARAVAN && place != NetherKind.BRIDGE || people > 0, place.id() + " has somebody: " + people);
				});
			}
			System.out.println("[nether] " + found);
		}
	}

	/** A function of the name incendium, which is in the resources of these tests, must never run. */
	private void silence() {
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			game = world;
			prepare();
			context.waitTicks(20);
			// The tag for every tick calls it.
			server(s -> {
				check(s.overworld().getEntitiesOfClass(Mob.class, new AABB(player(s).blockPosition()).inflate(60), e -> e.getType() == EntityType.PIGLIN_BRUTE).isEmpty(), "no function of Incendium runs by itself");
			});
			world.getServer().runCommand("function incendium:tick");
			world.getServer().runCommand("function crystalbound-gametest:loud");
			context.waitTicks(20);
			server(s -> {
				check(s.overworld().getEntitiesOfClass(Mob.class, new AABB(player(s).blockPosition()).inflate(60), e -> e.getType() == EntityType.PIGLIN_BRUTE).isEmpty(), "nor by command");
				check(!s.overworld().getEntitiesOfClass(Mob.class, new AABB(player(s).blockPosition()).inflate(60), e -> e.getType() == EntityType.PIG).isEmpty(), "those of others do");
			});
		}
	}
}
