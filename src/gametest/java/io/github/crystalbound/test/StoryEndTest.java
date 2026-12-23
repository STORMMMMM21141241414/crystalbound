package io.github.crystalbound.test;

import io.github.crystalbound.boss.FleshStrand;
import io.github.crystalbound.client.EndSky;
import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.boss.Beast;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.HeraldFight;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryProgress;
import io.github.crystalbound.story.StoryWorld;
import io.github.crystalbound.story.end.Ending;
import io.github.crystalbound.story.end.Reveal;
import java.util.Optional;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.Vec3;

/** The End: the Herald instead of the dragon, his three phases, the ending, and the beginning of the next cycle. PART=fight or ending only a part. */
public class StoryEndTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext game;

	@Override
	public void runTest(ClientGameTestContext context) {
		this.context = context;
		String part = System.getenv().getOrDefault("PART", "all");
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			game = world;
			world.getClientLevel().waitForChunksRender();
			for (String command : new String[] {"difficulty normal", "gamemode survival @a", "gamerule minecraft:spawn_mobs false", "gamerule minecraft:natural_health_regeneration false"}) {
				world.getServer().runCommand(command);
			}
			server(s -> {
				Story.setWorld(s, new StoryWorld(0, Optional.of(Story.world(s).temple().orElseThrow()), StoryProgress.ALL, true, true, false));
				Story.setProgress(player(s), new StoryProgress(0, StoryProgress.ALL, true, false, 0));
				player(s).getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
			});
			context.runOnClient(mc -> mc.options.hideGui = false);
			arrive();
			if (!part.equals("ending")) {
				attacks();
				alone();
			}
			phases();
			ending();
			again();
		}
	}

	private void arrive() {
		go(20);
		until("the Herald comes", 600, s -> herald(s) != null);
		server(s -> {
			ServerLevel end = end(s);
			check(end.getDragons().isEmpty(), "there is no dragon");
			check(end.getBlockState(new BlockPos(0, 62, 0)).isSolid() && end.getBlockState(new BlockPos(0, 63, 0)).isAir(), "he stands on a flat floor");
			check(end.getBlockState(new BlockPos(30, 63, 0)).isAir() && end.getBlockState(new BlockPos(-20, 62, 20)).isSolid(), "that reaches far");
			check(herald(s).getMaxHealth() == 1000 && herald(s).phase() == 1 && herald(s).getBbHeight() < 2.5, "1000 health, first phase, as large as a player");
		});
		context.waitTicks(40);
		context.takeScreenshot("herald_intro");
		until("he is awake", 200, s -> herald(s).move().ordinal() > BossMove.AWAKEN || herald(s).move().ordinal() == BossMove.IDLE);
		context.takeScreenshot("herald_idle");
	}

	/** Whoever stands still is hit by everything he does, but not killed at once. */
	private void attacks() {
		for (HeraldFight.Move move : HeraldFight.Move.values()) {
			if (move.ordinal() <= BossMove.DEATH || move.helpless() || move == HeraldFight.Move.KNEEL || move == HeraldFight.Move.HANG) {
				continue;
			}
			StringBuilder tried = new StringBuilder();
			float worst = 0;
			for (int distance : new int[] {2, 6, 12}) {
				server(s -> {
					herald(s).fight().order(HeraldFight.Move.IDLE);
					herald(s).setPos(0.5, 63, 0.5);
					player(s).teleportTo(end(s), 0.5, 63, 0.5 + distance, Set.of(), 180, 0, true);
				});
				context.waitTicks(25);
				server(s -> {
					player(s).setHealth(1024);
					herald(s).fight().order(move);
				});
				for (int t = 0; t < move.length(null) + 30; t++) {
					context.waitTick();
					if (distance == 6 && t == move.length(null) / 2) {
						context.takeScreenshot("herald_" + move.id());
					}
				}
				float lost = game.getServer().computeOnServer(s -> 1024 - player(s).getHealth());
				tried.append(distance).append(": ").append(lost).append(' ');
				worst = Math.max(worst, lost);
			}
			check(worst > 0, move.id() + " hits somebody who stands still: " + tried);
			// The same as for the other bosses.
			check(worst < (move == HeraldFight.Move.ANNOUNCE || move == HeraldFight.Move.DEVOUR ? 144 : 72), move.id() + " does not do too much: " + tried);
		}
		server(s -> herald(s).fight().resume());
	}

	private void alone() {
		server(s -> {
			herald(s).setHealth(400);
			player(s).teleportTo(s.overworld(), 0, 100, 0, Set.of(), 0, 0, true);
		});
		context.waitTicks(240);
		go(20);
		// The old one is still there for a moment.
		until("he is back", 600, s -> herald(s) != null && herald(s).move().ordinal() == BossMove.AWAKEN);
		server(s -> check(herald(s).getHealth() == 1000 && herald(s).phase() == 1, "the fight begins again when everybody has left"));
		until("he is awake", 300, s -> herald(s).move().ordinal() != BossMove.AWAKEN);
	}

	private void phases() {
		for (int phase = 2; phase <= 3; phase++) {
			int now = phase;
			hit(5000);
			server(s -> check(herald(s).isAlive() && herald(s).phase() == now && herald(s).move() == HeraldFight.Move.KNEEL, "he kneels down and phase " + now + " begins"));
			context.waitTicks(50);
			context.takeScreenshot("herald_kneel_" + phase);
			server(s -> {
				float before = herald(s).getHealth();
				player(s).setHealth(1024);
				herald(s).hurtServer(end(s), player(s).damageSources().playerAttack(player(s)), 100);
				check(herald(s).getHealth() >= before, "nothing hurts him meanwhile");
			});
			context.waitTicks(75);
			server(s -> check(herald(s).getHealth() == 1000 && herald(s).enraged(), "with all of his health"));
			if (phase == 2) {
				shadow();
			} else {
				inside();
			}
			// He fights on his own for a while.
			for (int i = 0; i < 6; i++) {
				context.waitTicks(50);
				server(s -> player(s).setHealth(1024));
			}
			context.takeScreenshot("herald_phase_" + phase);
		}
	}

	/** His shadow stands behind him and lies on the ground, too. */
	private void shadow() {
		context.waitTicks(40);
		context.runOnClient(mc -> check(EndSky.herald()[1] > 0.9F && EndSky.herald()[0] == 0, "his shadow stands behind him instead of the sun"));
		server(s -> {
			long dark = BlockPos.betweenClosedStream(-34, 62, -34, 34, 62, 34).filter(pos -> end(s).getBlockState(pos).is(Blocks.BLACK_CONCRETE)).count();
			check(dark > 700 && dark < 1900, "a part of the ground lies in the shadow, most of it does not: " + dark);
			herald(s).fight().order(HeraldFight.Move.IDLE);
		});
		for (boolean dark : new boolean[] {true, false}) {
			for (int t = 0; t < 60; t++) {
				server(s -> {
					if (place(s, dark) instanceof BlockPos spot) {
						player(s).teleportTo(end(s), spot.getX() + 0.5, 63, spot.getZ() + 0.5, Set.of(), 180, -10, true);
					}
				});
				context.waitTick();
			}
			float lost = game.getServer().computeOnServer(s -> 1024 - player(s).getHealth());
			server(s -> player(s).setHealth(1024));
			check(dark ? lost > 0 : lost == 0, (dark ? "hands reach out of the shadow: " : "bright ground is safe: ") + lost);
		}
		server(s -> player(s).teleportTo(end(s), 0.5, 63, 24.5, Set.of(), 180, -12, true));
		context.waitTicks(30);
		context.takeScreenshot("herald_shadow");
		server(s -> herald(s).fight().order(HeraldFight.Move.HERD));
		context.waitTicks(50);
		context.takeScreenshot("herald_shadow_herd");
		server(s -> herald(s).fight().resume());
	}

	/** A place that lies in the shadow, or far away from it, as near to the middle as possible. */
	private static BlockPos place(MinecraftServer server, boolean dark) {
		return BlockPos.betweenClosedStream(-26, 62, -26, 26, 62, 26).filter(pos -> pos.distToCenterSqr(0.5, 62, 0.5) > 100)
				.filter(pos -> BlockPos.betweenClosedStream(pos.offset(-2, 0, -2), pos.offset(2, 0, 2)).allMatch(near -> end(server).getBlockState(near).is(Blocks.BLACK_CONCRETE) == dark))
				.map(BlockPos::immutable).min(java.util.Comparator.comparingDouble(pos -> pos.distSqr(player(server).blockPosition()))).orElse(null);
	}

	private static java.util.List<FleshStrand> strands(MinecraftServer server) {
		return end(server).getEntitiesOfClass(FleshStrand.class, new net.minecraft.world.phys.AABB(-30, 50, -30, 30, 90, 30));
	}

	/** Ribs instead of a sky, and he hangs in the middle until all strands are cut. */
	private void inside() {
		context.waitTicks(15);
		context.runOnClient(mc -> check(EndSky.herald()[2] == 1 && EndSky.herald()[1] == 0, "there is no sky any more"));
		server(s -> {
			check(herald(s).move() == HeraldFight.Move.HANG && herald(s).getY() > 72, "he hangs in the middle: " + herald(s).getY());
			check(strands(s).size() == 6, "six strands: " + strands(s).size());
			check(end(s).getBlockState(new BlockPos(0, 107, 0)).isSolid(), "ribs above");
			player(s).teleportTo(end(s), 0.5, 63, 27.5, Set.of(), 180, -18, true);
		});
		context.waitTicks(20);
		context.takeScreenshot("herald_inside");
		for (int i = 0; i < 6; i++) {
			int left = 6 - i;
			server(s -> {
				check(strands(s).size() == left && herald(s).move() == HeraldFight.Move.HANG, "still held by " + left);
				Vec3 at = strands(s).getFirst().position();
				player(s).setHealth(1024);
				player(s).teleportTo(end(s), at.x * 1.2, 63, at.z * 1.2, Set.of(), (float) Math.toDegrees(Math.atan2(at.x, -at.z)), 0, true);
			});
			for (int blow = 0; blow < 3; blow++) {
				context.waitTicks(8);
				server(s -> {
					FleshStrand strand = strands(s).stream().min(java.util.Comparator.comparingDouble(player(s)::distanceToSqr)).orElseThrow();
					strand.hurtServer(end(s), player(s).damageSources().playerAttack(player(s)), 5);
				});
			}
			context.waitTicks(3);
			if (i == 2) {
				context.takeScreenshot("herald_strands");
			}
		}
		server(s -> check(herald(s).move() == HeraldFight.Move.FALL, "the last one lets him fall"));
		context.waitTicks(30);
		context.takeScreenshot("herald_fallen");
		server(s -> check(herald(s).getY() < 63.5, "he lies on the ground: " + herald(s).getY()));
		until("he goes on", 200, s -> herald(s).move() != HeraldFight.Move.FALL);
		int[] closed = new int[1];
		server(s -> closed[0] = wall(s));
		for (int i = 0; i < 7; i++) {
			context.waitTicks(50);
			server(s -> player(s).setHealth(1024));
		}
		server(s -> check(wall(s) < closed[0], "the walls come closer: " + closed[0] + ", " + wall(s)));
	}

	/** Distance of the first tooth or gum from the middle. Further out stand the towers of the End. */
	private static int wall(MinecraftServer server) {
		for (int x = 5; x < 38; x++) {
			if (!end(server).getBlockState(new BlockPos(x, 63, 0)).isAir()) {
				return x;
			}
		}
		return 99;
	}

	private void ending() {
		server(s -> player(s).teleportTo(end(s), 0.5, 63, 9.5, Set.of(), 180, -10, true));
		hit(5000);
		server(s -> check(Story.world(s).finished() && Reveal.isRunning(player(s)), "the last hit begins the ending"));
		context.waitTicks(3);
		server(s -> check(wall(s) == 99 && end(s).getBlockState(new BlockPos(0, 107, 0)).isAir() && end(s).getBlockState(new BlockPos(30, 62, 0)).isSolid(), "everything else has fallen away: " + wall(s)));
		Vec3 spot = game.getServer().computeOnServer(s -> player(s).position());
		context.getInput().holdKeyFor(options -> options.keyUp, 40);
		server(s -> {
			check(player(s).position().distanceTo(spot) < 0.8, "nobody can walk away: " + player(s).position().distanceTo(spot));
			float before = player(s).getHealth();
			player(s).hurtServer(end(s), end(s).damageSources().generic(), 20);
			check(player(s).getHealth() == before, "nobody can be hurt");
		});
		context.waitTicks(60);
		context.takeScreenshot("ending_line_1");
		context.waitTicks(300);
		context.runOnClient(mc -> mc.player.setXRot(-35));
		context.waitTicks(10);
		context.takeScreenshot("ending_line_later");
		until("everything was said", 1500, s -> Story.progress(player(s)).reveal());
		context.waitTicks(40);
		context.takeScreenshot("ending_saved");
		context.waitTicks(80);
		context.takeScreenshot("ending_delayed");
		until("it is over", 300, s -> !Reveal.isRunning());
		context.waitTicks(80);
		server(s -> {
			var advancement = s.getAdvancements().get(Crystalbound.id("saved"));
			check(advancement != null && player(s).getAdvancements().getOrStartProgress(advancement).isDone(), "the hidden achievement is there");
			check(player(s).getAttributeValue(Attributes.MOVEMENT_SPEED) > 0.05, "everybody can walk again");
			check(BlockPos.betweenClosedStream(-4, 55, -4, 4, 70, 4).anyMatch(pos -> end(s).getBlockState(pos).is(Blocks.END_PORTAL)), "the way home is open");
			check(!hearts(s).isEmpty(), "the Heart lies there");
			hearts(s).forEach(item -> item.discard());
		});
		context.runOnClient(mc -> check(mc.gui.getChat().getRecentChat().isEmpty(), "nothing in the chat"));
		context.waitTicks(60);
		server(s -> check(hearts(s).size() == 1, "a lost Heart comes back"));
		context.takeScreenshot("ending_heart");
	}

	private void again() {
		server(s -> {
			hearts(s).forEach(item -> item.discard());
			player(s).getInventory().setItem(0, new ItemStack(ModItems.HEART));
			player(s).getInventory().setSelectedSlot(0);
		});
		context.waitTicks(5);
		context.runOnClient(mc -> mc.gameMode.useItem(mc.player, net.minecraft.world.InteractionHand.MAIN_HAND));
		context.waitTicks(40);
		context.takeScreenshot("again_question");
		String yes = "Begin again";
		context.runOnClient(mc -> mc.screen.children().stream().filter(child -> child instanceof net.minecraft.client.gui.components.AbstractButton button && button.active && button.getMessage().getString().equals(yes))
				.map(child -> (net.minecraft.client.gui.components.AbstractButton) child).findFirst().orElseThrow().onPress(null));
		context.waitTicks(25);
		context.takeScreenshot("again_black");
		until("the cycle begins again", 200, s -> Story.world(s).cycle() == 1);
		context.waitTicks(120);
		server(s -> {
			StoryWorld world = Story.world(s);
			StoryProgress progress = Story.progress(player(s));
			check(!world.lit() && !world.finished() && !world.saint() && world.keystones() == 0 && world.temple().isPresent(), "the portal is dark, the temple stays");
			check(progress.count() == 0 && progress.loops() == 1 && progress.reveal() && !progress.compass(), "the player starts again: " + progress);
			check(player(s).level().dimension() == Level.OVERWORLD && player(s).isAlive(), "and wakes up at home");
			check(!player(s).getInventory().contains(stack -> stack.is(ModItems.HEART)), "the Heart is used up");
		});
		context.takeScreenshot("again_home");
		go(20);
		until("the Herald waits again", 600, s -> herald(s) != null);
		server(s -> check(BlockPos.betweenClosedStream(-4, 55, -4, 4, 70, 4).noneMatch(pos -> end(s).getBlockState(pos).is(Blocks.END_PORTAL)), "and the way home is closed"));
	}

	// ---- helpers ----
	private void go(double x) {
		server(s -> {
			player(s).setHealth(1024);
			player(s).teleportTo(end(s), x, 70, 0.5, Set.of(), 90, 5, true);
		});
		game.getServer().runCommand("effect give @a minecraft:slow_falling 5 0 true");
	}

	private void hit(float damage) {
		server(s -> {
			herald(s).fight().order(HeraldFight.Move.IDLE);
			herald(s).fight().resume();
			herald(s).hurtServer(end(s), player(s).damageSources().playerAttack(player(s)), damage);
		});
	}

	private static java.util.List<? extends ItemEntity> hearts(MinecraftServer server) {
		return end(server).getEntities(EntityTypeTest.forClass(ItemEntity.class), item -> item.getItem().is(ModItems.HEART));
	}

	private static Beast herald(MinecraftServer server) {
		return Ending.herald(end(server));
	}

	private static ServerLevel end(MinecraftServer server) {
		return server.getLevel(Level.END);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private void server(Consumer<MinecraftServer> action) {
		game.getServer().runOnServer(action::accept);
	}

	private void until(String what, int most, java.util.function.Predicate<MinecraftServer> done) {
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
