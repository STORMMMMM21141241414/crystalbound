package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.boss.Beast;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.SaintFight.Move;
import io.github.crystalbound.cult.Cultist;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.last.Faithful;
import io.github.crystalbound.story.last.LastTemple;
import io.github.crystalbound.story.last.StarGateBlock;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Function;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The cult before the last temple, the Saint at its gate, and what is different after him. His attacks alone are in BeastTest with BEAST=saint. */
public class SaintTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext game;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(System.getenv().getOrDefault("SEED", "last"))).create()) {
			game = world;
			for (String command : new String[] {"gamemode creative @a", "difficulty normal", "time set 13500", "weather clear", "gamerule minecraft:spawn_mobs false", "gamerule minecraft:advance_time false",
					"gamerule minecraft:natural_health_regeneration false"}) {
				world.getServer().runCommand(command);
			}
			context.runOnClient(mc -> {
				mc.options.renderDistance().set(12);
				mc.options.broadcastOptions();
			});
			server(s -> player(s).getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024));
			camp();
			appears();
			fight();
			wakes();
			falls();
			after();
		}
	}

	private void camp() {
		stand(new Vec3(0, 1, -106), 0, 5);
		until("the camp and the stair are full", 900, s -> Faithful.people().size() == 27);
		context.waitTicks(60);
		server(s -> {
			List<Cultist> people = Faithful.people();
			long kneeling = people.stream().filter(Cultist::kneeling).count();
			check(kneeling == 8, "eight of them kneel: " + kneeling);
			people.forEach(p -> check(s.overworld().noCollision(p, p.getBoundingBox().deflate(0.05)) && Math.abs(p.blockPosition().getY() - LastTemple.place().getY() - 8) < 9, p.getName().getString() + " stands free at " + plan(p.position())));
		});
		context.takeScreenshot("camp_front");
		look(new Vec3(8, 2, -101), new Vec3(-1, 1.5, -95));
		context.waitTicks(30);
		context.takeScreenshot("camp_kneeling");
		look(new Vec3(22, 9, -100), new Vec3(8, 3, -76));
		context.waitTicks(30);
		context.takeScreenshot("camp_side");
		look(new Vec3(0, 6, -76), new Vec3(0, 12, -50));
		context.waitTicks(30);
		context.takeScreenshot("stair");
		server(s -> {
			Cultist one = Faithful.people().stream().filter(Cultist::kneeling).findFirst().orElseThrow();
			player(s).setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
			one.hurtServer(s.overworld(), player(s).damageSources().playerAttack(player(s)), 1);
			player(s).setGameMode(net.minecraft.world.level.GameType.CREATIVE);
			check(!one.kneeling() && Faithful.people().stream().filter(Cultist::kneeling).count() == 7, "whoever is hit stands up, the others go on praying");
		});
	}

	private void appears() {
		server(s -> {
			check(!Story.world(s).saint() && !gateOpen(s), "the gate is closed");
			check(Faithful.saint(s.overworld()) == null, "nobody waits there yet");
			// Those on the stair would only be in the way.
			Faithful.people().forEach(Cultist::discard);
		});
		look(new Vec3(0, 15, -44), new Vec3(0, 16, -34));
		until("the Saint comes", 300, s -> Faithful.saint(s.overworld()) != null);
		server(s -> check(saint(s).getMaxHealth() == 700 && saint(s).bossKind().level == 50 && saint(s).getBbHeight() < 2, "level 50, 700 health, as large as a player"));
		context.waitTicks(45);
		context.takeScreenshot("saint_intro");
		context.waitTicks(75);
		context.takeScreenshot("saint_words");
	}

	private void fight() {
		game.getServer().runCommand("gamemode survival @a");
		for (Move move : Move.values()) {
			if (move.ordinal() <= BossMove.DEATH || move.helpless()) {
				continue;
			}
			look(new Vec3(-3, 15, -42.5), new Vec3(0, 16, -37));
			server(s -> {
				saint(s).setPos(Vec3.atBottomCenterOf(LastTemple.at(new BlockPos(1, 15, -36))));
				player(s).setHealth(1024);
				saint(s).fight().order(move);
			});
			int[] at = switch (move) {
				case STRIKE -> new int[] {11, 33};
				case SHARDS -> new int[] {13, 20};
				case STEP -> new int[] {27, 35};
				case PULL -> new int[] {25, 46};
				case SHIELD -> new int[] {30, 54};
				case CALL -> new int[] {24, 58};
				default -> new int[] {50, 80};
			};
			context.waitTicks(at[0]);
			context.takeScreenshot("saint_" + move.id() + "_1");
			if (move == Move.SHIELD) {
				server(s -> {
					float before = saint(s).getHealth();
					saint(s).hurtServer(s.overworld(), player(s).damageSources().playerAttack(player(s)), 50);
					check(before - saint(s).getHealth() < 8, "the light holds off nearly everything: " + (before - saint(s).getHealth()));
				});
			}
			context.waitTicks(at[1] - at[0]);
			context.takeScreenshot("saint_" + move.id() + "_2");
			context.waitTicks(move.length(null) - at[1] + 10);
			server(s -> check(inside(plan(saint(s).position())), move.id() + ": he stays in the forecourt: " + plan(saint(s).position())));
			if (move == Move.CALL) {
				server(s -> {
					check(Faithful.helpers(s.overworld()) == 3, "three come when he calls");
					Faithful.dismiss(s.overworld());
				});
			}
		}
		server(s -> saint(s).fight().resume());
		// Eight hits are far from half of his health now, so he begins closer to it.
		server(s -> saint(s).setHealth(375));
		for (int i = 0; i < 16; i++) {
			context.waitTicks(40);
			int now = i;
			server(s -> {
				player(s).setHealth(1024);
				if (now % 2 == 1) {
					saint(s).hurtServer(s.overworld(), player(s).damageSources().playerAttack(player(s)), 60);
				}
				check(inside(plan(saint(s).position())), "he stays in the forecourt: " + plan(saint(s).position()));
			});
		}
		server(s -> {
			check(saint(s).enraged(), "with " + (int) saint(s).getHealth() + " health the starlight takes over");
			saint(s).setPos(Vec3.atBottomCenterOf(LastTemple.at(new BlockPos(0, 15, -37))));
		});
		look(new Vec3(-1, 15, -42), new Vec3(0, 16, -37));
		context.takeScreenshot("saint_enraged");
	}

	/** Whoever dies wakes up beside him. Then the fight begins again. */
	private void wakes() {
		server(s -> player(s).setGameMode(net.minecraft.world.level.GameType.SPECTATOR));
		context.waitTicks(75);
		server(s -> {
			check(saint(s).getHealth() == 700 && !saint(s).enraged() && Faithful.helpers(s.overworld()) == 0, "without anybody to fight he is as strong as before: " + saint(s).getHealth() + " " + saint(s).enraged() + " " + Faithful.helpers(s.overworld()));
			player(s).setGameMode(net.minecraft.world.level.GameType.SURVIVAL);
		});
	}

	private void falls() {
		look(new Vec3(-3, 15, -42), new Vec3(0, 16, -37));
		server(s -> {
			player(s).setHealth(1024);
			saint(s).setPos(Vec3.atBottomCenterOf(LastTemple.at(new BlockPos(0, 15, -37))));
			saint(s).setHealth(1);
			saint(s).hurtServer(s.overworld(), player(s).damageSources().playerAttack(player(s)), 5000);
			check(Story.world(s).saint() && gateOpen(s), "with the last hit the gate opens");
		});
		context.waitTicks(60);
		context.takeScreenshot("saint_dies");
		until("he is gone", 300, s -> Faithful.saint(s.overworld()) == null);
		context.waitTicks(20);
		server(s -> {
			for (var item : List.of(ModItems.CULT_MEDALLION, ModItems.MEMORY_SHARD, ModBlocks.SAINT_HALO.asItem())) {
				int count = player(s).getInventory().countItem(item) + s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(LastTemple.at(new BlockPos(0, 15, -37))).inflate(20)).stream()
						.filter(e -> e.getItem().is(item)).mapToInt(e -> e.getItem().getCount()).sum();
				check(count >= 1, "he leaves " + count + " " + item);
			}
			BeastTest.essences(player(s), io.github.crystalbound.boss.BossKind.SAINT);
			BlockPos wall = LastTemple.at(new BlockPos(0, 17, -42));
			s.overworld().setBlockAndUpdate(wall, net.minecraft.world.level.block.Blocks.DEEPSLATE_BRICKS.defaultBlockState());
			s.overworld().setBlockAndUpdate(wall.south(), ModBlocks.SAINT_HALO.defaultBlockState().setValue(net.minecraft.world.level.block.HorizontalDirectionalBlock.FACING, net.minecraft.core.Direction.SOUTH));
		});
		look(new Vec3(1.5, 15.5, -37), new Vec3(0, 17, -42));
		context.waitTicks(20);
		context.takeScreenshot("halo");
	}

	private void after() {
		look(new Vec3(0, 15, -44), new Vec3(0, 18, -28));
		context.waitTicks(120);
		context.takeScreenshot("gate_open");
		server(s -> {
			check(Faithful.saint(s.overworld()) == null, "he does not come back");
			Story.setWorld(s, Story.world(s).next());
		});
		until("until the cycle begins again", 300, s -> Faithful.saint(s.overworld()) != null && !gateOpen(s));
	}

	// ---- helpers ----
	private static boolean inside(Vec3 plan) {
		return Math.abs(plan.x) < 28 && plan.z > -43.5 && plan.z < -32.5 && plan.y >= 14.5;
	}

	private static boolean gateOpen(MinecraftServer server) {
		return server.overworld().getBlockState(LastTemple.at(new BlockPos(0, 16, -28))).getValue(StarGateBlock.OPEN);
	}

	private static Beast saint(MinecraftServer server) {
		return Faithful.saint(server.overworld());
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static Vec3 plan(Vec3 spot) {
		return spot.subtract(Vec3.atBottomCenterOf(LastTemple.place()));
	}

	private void stand(Vec3 plan, float yaw, float pitch) {
		server(s -> {
			ServerLevel level = s.overworld();
			Vec3 at = Vec3.atBottomCenterOf(LastTemple.place()).add(plan);
			player(s).getAbilities().flying = player(s).isCreative();
			player(s).onUpdateAbilities();
			player(s).teleportTo(level, at.x, at.y, at.z, Set.of(), yaw, pitch, true);
		});
		context.waitTick();
	}

	private void look(Vec3 from, Vec3 to) {
		Vec3 way = to.subtract(from.add(0, 1.62, 0));
		stand(from, (float) Math.toDegrees(Math.atan2(way.z, way.x)) - 90, (float) -Math.toDegrees(Math.atan2(way.y, Math.hypot(way.x, way.z))));
	}

	private void server(Consumer<MinecraftServer> task) {
		game.getServer().runOnServer(task::accept);
	}

	private void until(String what, int ticks, Function<MinecraftServer, Boolean> done) {
		for (int i = 0; i < ticks; i += 5) {
			if (game.getServer().computeOnServer(done::apply)) {
				check(true, what);
				return;
			}
			context.waitTicks(5);
		}
		check(false, what);
	}
}
