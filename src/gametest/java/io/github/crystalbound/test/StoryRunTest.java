package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.boss.Beast;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.HeraldFight;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryProgress;
import net.minecraft.world.level.ChunkPos;
import io.github.crystalbound.story.end.Ending;
import io.github.crystalbound.story.end.Reveal;
import io.github.crystalbound.story.last.LastTemple;
import io.github.crystalbound.story.last.LastTemplePlan;
import io.github.crystalbound.story.temple.StoryTemplePiece;
import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.Random;
import java.util.Set;
import java.util.function.Consumer;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.ChunkPos;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The whole story in a real world, from the first temple into the second cycle. Only the ways and the blows are shortened. SEED chooses the world. */
public class StoryRunTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext game;

	@Override
	public void runTest(ClientGameTestContext context) {
		this.context = context;
		String seed = System.getenv().getOrDefault("SEED", "777");
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(seed)).create()) {
			game = world;
			for (String command : new String[] {"difficulty normal", "gamemode survival @a", "gamerule minecraft:spawn_mobs false", "time set 4000", "gamerule minecraft:advance_time false"}) {
				world.getServer().runCommand(command);
			}
			server(s -> {
				player(s).getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
				player(s).setHealth(1024);
			});
			// In a mixed order.
			List<StoryBoss> order = new ArrayList<>(List.of(StoryBoss.values()));
			Collections.shuffle(order, new Random(seed.hashCode()));
			// SKIP=1 only plays what comes after the twelve.
			if (System.getenv("SKIP") != null) {
				world.getServer().runCommand("execute as @a at @s run crystalbound story keystones");
				server(s -> Story.setProgress(player(s), new StoryProgress(0, StoryProgress.ALL, true, false, 0)));
				order.clear();
			}
			for (StoryBoss boss : order) {
				beat(boss, order.indexOf(boss) + 1);
			}
			temple();
			herald();
			again();
			beat(StoryBoss.CERVANE, 1);
		}
	}

	private void beat(StoryBoss story, int count) {
		StoryTemplePiece[] temple = new StoryTemplePiece[1];
		server(s -> {
			temple[0] = TempleTest.find(s.overworld(), story, 1);
			BlockPos before = temple[0].world(new BlockPos(0, 4, 2));
			go(s, s.overworld(), Vec3.atBottomCenterOf(before));
		});
		context.waitTicks(40);
		server(s -> {
			// The way there on foot is part of TempleTest.
			TempleTest.load(s.overworld(), ChunkPos.containing(temple[0].arena().center()));
			go(s, s.overworld(), temple[0].arena().middle().add(0, 0, Cosmos.EDGE - 4));
		});
		until("the boss of the arena of " + story.id(), 300, s -> boss(s, story) != null);
		until(story.id() + " awakens", 300, s -> boss(s, story).move().ordinal() > BossMove.AWAKEN);
		if (count == 1) {
			context.waitTicks(20);
			context.takeScreenshot("run_" + story.id() + "_" + count);
		}
		// It may slip out of a blow, so there are several.
		for (int blow = 0; blow < 40 && !game.getServer().computeOnServer(s -> Story.progress(player(s)).hasBeaten(story)); blow++) {
			server(s -> {
				Boss boss = boss(s, story);
				if (boss != null && !boss.isDeadOrDying()) {
					player(s).setHealth(1024);
					boss.invulnerableTime = 0;
					boss.setHealth(1);
					boss.hurtServer((ServerLevel) boss.level(), player(s).damageSources().playerAttack(player(s)), 100_000);
				}
			});
			context.waitTicks(15);
		}
		until("the light after " + story.id(), 300, s -> s.overworld().getBlockState(temple[0].arena().center()).is(ModBlocks.COSMOS_LIGHT));
		collect(ModItems.byName(story.keystone()));
		server(s -> {
			check(Story.progress(player(s)).count() == count, count + " of twelve: " + Story.progress(player(s)));
			check(player(s).getInventory().countItem(ModItems.byName(story.keystone())) == 1, "the Keystone of " + story.id());
			check(player(s).getInventory().contains(stack -> stack.is(ModItems.UNKNOWN_COMPASS)) == (count == 12), "the compass comes with the twelfth");
			go(s, player(s).level(), temple[0].arena().middle());
		});
		until("home again", 200, s -> player(s).blockPosition().closerThan(temple[0].arena().exit(), 4));
	}

	/** Picks up everything of a kind that lies around. */
	private void collect(net.minecraft.world.item.Item item) {
		server(s -> player(s).level().getEntities(EntityTypeTest.forClass(ItemEntity.class), e -> e.getItem().is(item)).forEach(e -> {
			e.setNoPickUpDelay();
			e.playerTouch(player(s));
		}));
		context.waitTicks(5);
	}

	private void temple() {
		server(s -> {
			BlockPos middle = LastTemple.at(BlockPos.ZERO);
			BlockPos spawn = s.overworld().getRespawnData().pos();
			check(Math.hypot(middle.getX() - spawn.getX(), middle.getZ() - spawn.getZ()) >= 10_000, "far away: " + middle.toShortString());
			TempleTest.load(s.overworld(), ChunkPos.containing(LastTemple.place()));
			go(s, s.overworld(), Vec3.atBottomCenterOf(LastTemple.at(new BlockPos(0, 15, -30))));
		});
		until("the Saint waits before the door", 400, s -> saint(s) != null);
		context.waitTicks(60);
		for (int blow = 0; blow < 80 && !game.getServer().computeOnServer(s -> Story.world(s).saint()); blow++) {
			server(s -> {
				Boss saint = saint(s);
				if (saint != null && !saint.isDeadOrDying()) {
					go(s, s.overworld(), saint.position().add(0, 0, -4));
					saint.invulnerableTime = 0;
					saint.setHealth(1);
					saint.hurtServer(s.overworld(), player(s).damageSources().playerAttack(player(s)), 100_000);
				}
			});
			context.waitTicks(15);
		}
		server(s -> {
			check(Story.world(s).saint(), "the Saint is beaten");
			go(s, s.overworld(), Vec3.atBottomCenterOf(LastTemple.at(new BlockPos(0, 17, -4))));
		});
		context.waitTicks(20);
		server(s -> {
			for (StoryBoss boss : StoryBoss.values()) {
				var bag = player(s).getInventory();
				int slot = bag.findSlotMatchingItem(new ItemStack(ModItems.byName(boss.keystone())));
				if (slot < 0) {
					slot = java.util.stream.IntStream.range(0, bag.getContainerSize()).filter(i -> bag.getItem(i).is(ModItems.byName(boss.keystone()))).findFirst().orElseThrow();
				}
				ItemStack stack = bag.getItem(slot);
				bag.setItem(slot, player(s).getMainHandItem());
				player(s).setItemInHand(InteractionHand.MAIN_HAND, stack);
				BlockPos frame = LastTemple.at(LastTemplePlan.frame(boss));
				player(s).gameMode.useItemOn(player(s), s.overworld(), stack, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(frame), Direction.UP, frame, false));
			}
			check(Story.world(s).lit(), "twelve Keystones light the portal");
			go(s, s.overworld(), Vec3.atBottomCenterOf(LastTemple.at(new BlockPos(0, 18, 0))));
		});
		until("the portal leads to the End", 400, s -> player(s).level().dimension() == Level.END);
	}

	private void herald() {
		until("the Herald is there", 600, s -> Ending.herald(player(s).level()) != null);
		context.waitTicks(20);
		context.takeScreenshot("run_end_arrival");
		// On foot from the platform to him.
		until("the Herald's road is there", 200, s -> !player(s).level().getBlockState(new BlockPos(90, 55, 0)).isAir());
		context.waitTicks(20);
		server(s -> player(s).teleportTo(player(s).level(), 100.5, 49, 0.5, Set.of(), 90, 0, true));
		context.waitTicks(5);
		context.getInput().holdKeyFor(options -> options.keyUp, 90);
		server(s -> {
			check(player(s).getX() < 84 && player(s).getY() > 62, "the stairs lead up without a jump: " + player(s).position());
			player(s).teleportTo(player(s).level(), 82.5, 63, 0.5, Set.of(), 78.7F, 5, true);
		});
		context.waitTicks(5);
		context.takeScreenshot("run_end_road");
		// The Herald strikes up to the edge of the stage and would push a walker off the road.
		server(s -> player(s).setGameMode(net.minecraft.world.level.GameType.CREATIVE));
		context.getInput().holdKeyFor(options -> options.keyUp, 280);
		server(s -> player(s).setGameMode(net.minecraft.world.level.GameType.SURVIVAL));
		server(s -> check(player(s).position().horizontalDistance() < 36 && player(s).getY() > 62, "and the road to the stage: " + player(s).position() + ", hurt by " + player(s).getLastDamageSource() + ", " + player(s).getHealth()));
		server(s -> go(s, player(s).level(), new Vec3(0.5, 63, 14.5)));
		context.waitTicks(100);
		// Three bars, and the strands between the second and the third.
		for (int blow = 0; blow < 400 && !game.getServer().computeOnServer(s -> Story.world(s).finished()); blow++) {
			server(s -> {
				player(s).setHealth(1024);
				Beast herald = Ending.herald(player(s).level());
				if (herald == null) {
					return;
				}
				var strands = herald.level().getEntitiesOfClass(io.github.crystalbound.boss.FleshStrand.class, new AABB(herald.blockPosition()).inflate(60));
				if (herald.move() == HeraldFight.Move.HANG && !strands.isEmpty()) {
					strands.getFirst().hurtServer(player(s).level(), player(s).damageSources().playerAttack(player(s)), 5);
				} else if (!herald.isDeadOrDying()) {
					herald.invulnerableTime = 0;
					herald.setHealth(1);
					herald.hurtServer(player(s).level(), player(s).damageSources().playerAttack(player(s)), 100_000);
				}
			});
			context.waitTicks(11);
		}
		server(s -> check(Story.world(s).finished() && Reveal.isRunning(player(s)), "the Herald has fallen"));
		until("everything was said", 2500, s -> Story.progress(player(s)).reveal());
		until("the ending is over", 400, s -> !Reveal.isRunning());
		context.waitTicks(80);
		collect(ModItems.HEART);
		server(s -> check(player(s).getInventory().contains(stack -> stack.is(ModItems.HEART)), "the Heart is picked up"));
	}

	private void again() {
		server(s -> {
			var bag = player(s).getInventory();
			int slot = java.util.stream.IntStream.range(0, bag.getContainerSize()).filter(i -> bag.getItem(i).is(ModItems.HEART)).findFirst().orElseThrow();
			ItemStack heart = bag.removeItem(slot, 1);
			bag.setSelectedSlot(0);
			bag.setItem(0, heart);
			go(s, player(s).level(), new Vec3(0.5, 63, 6.5));
		});
		context.waitTicks(20);
		context.getInput().pressMouse(InputConstants.MOUSE_BUTTON_RIGHT);
		context.waitTicks(40);
		context.runOnClient(mc -> mc.screen.children().stream().filter(child -> child instanceof net.minecraft.client.gui.components.AbstractButton button && button.active && button.getMessage().getString().equals("Begin again"))
				.map(child -> (net.minecraft.client.gui.components.AbstractButton) child).findFirst().orElseThrow().onPress(null));
		until("the second cycle", 300, s -> Story.world(s).cycle() == 1 && player(s).level().dimension() == Level.OVERWORLD);
		context.waitTicks(120);
		server(s -> {
			StoryProgress progress = Story.progress(player(s));
			check(progress.loops() == 1 && progress.count() == 0 && !Story.world(s).lit(), "everything starts over: " + progress);
		});
	}

	// ---- helpers ----
	private static Boss boss(MinecraftServer server, StoryBoss story) {
		var site = Cosmos.at(server.overworld(), player(server).position());
		return site == null || site.boss() != story ? null : Cosmos.fighting(server.overworld(), site);
	}

	private static Boss saint(MinecraftServer server) {
		return server.overworld().getEntitiesOfClass(Boss.class, new AABB(LastTemple.at(BlockPos.ZERO)).inflate(90), boss -> boss.bossKind() == BossKind.SAINT).stream().findFirst().orElse(null);
	}

	private static void go(MinecraftServer server, ServerLevel level, Vec3 to) {
		player(server).setHealth(1024);
		player(server).teleportTo(level, to.x, to.y, to.z, Set.of(), 0, 0, true);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private void server(Consumer<MinecraftServer> action) {
		game.getServer().runOnServer(action::accept);
	}

	private void until(String what, int most, Predicate<MinecraftServer> done) {
		for (int t = 0; t < most; t++) {
			if (game.getServer().computeOnServer(done::test)) {
				check(true, what);
				return;
			}
			context.waitTick();
		}
		check(false, what);
	}
}
