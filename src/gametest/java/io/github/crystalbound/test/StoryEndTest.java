package io.github.crystalbound.test;

import io.github.crystalbound.client.Debris;
import io.github.crystalbound.client.EndSky;
import io.github.crystalbound.client.HeraldScene;
import io.github.crystalbound.client.StoryHud;
import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.boss.Beast;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.HeraldFight;
import io.github.crystalbound.herald.FloatingPiece;
import io.github.crystalbound.herald.HeraldWing;
import io.github.crystalbound.herald.Island;
import io.github.crystalbound.herald.Pieces;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryProgress;
import io.github.crystalbound.story.StoryWorld;
import io.github.crystalbound.story.end.Ending;
import io.github.crystalbound.story.end.Reveal;
import java.util.Optional;
import java.util.Set;
import java.util.stream.Stream;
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

/** The End: Herald of the Cosmos instead of the dragon, his three phases, the ending, and the beginning of the next cycle. PART=one, two, three or ending: only this part and what leads to it. */
public class StoryEndTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext game;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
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
			boolean all = part.equals("all");
			if (all || part.equals("one")) {
				first();
				alone();
			}
			if (!part.equals("one")) {
				second(all || part.equals("two"));
			}
			if (all || part.equals("three") || part.equals("ending")) {
				third(all || part.equals("three"));
			}
			if (all || part.equals("ending")) {
				ending();
				again();
			}
		}
	}

	private void arrive() {
		go(20);
		until("Herald of the Cosmos comes", 600, s -> herald(s) != null);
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
		hud(false);
		context.takeScreenshot("herald_idle");
	}

	/** Whoever stands still is hit by everything he does in this phase, but not killed at once. */
	private void attacks(HeraldFight.Move... moves) {
		for (HeraldFight.Move move : moves) {
			StringBuilder tried = new StringBuilder();
			float worst = 0;
			for (int distance : new int[] {2, 8}) {
				server(s -> {
					herald(s).fight().order(HeraldFight.Move.IDLE);
					Vec3 spot = new Vec3(0.5, 63, 0.5 + distance);
					if (herald(s).phase() == 3) {
						FloatingPiece piece = Pieces.nearest(end(s), new Vec3(0.5, 63, 14));
						spot = piece.stand(piece.place(1));
						herald(s).setPos(spot.x, spot.y + 1, spot.z - distance);
					} else {
						herald(s).setPos(0.5, 63, 0.5);
					}
					player(s).teleportTo(end(s), spot.x, spot.y, spot.z, Set.of(), 180, 0, true);
				});
				context.waitTicks(25);
				server(s -> {
					player(s).setHealth(1024);
					herald(s).fight().order(move);
				});
				for (int t = 0; t < move.length(null) + 30; t++) {
					context.waitTick();
					if (distance == 8 && t == shot(move)) {
						context.takeScreenshot("herald_" + move.id());
					}
				}
				float lost = game.getServer().computeOnServer(s -> 1024 - player(s).getHealth());
				tried.append(distance).append(": ").append(lost).append(' ');
				worst = Math.max(worst, lost);
			}
			check(worst > 0, move.id() + " hits somebody who stands still: " + tried);
			// The same as for the other bosses.
			boolean big = move == HeraldFight.Move.JUDGEMENT || move == HeraldFight.Move.ECLIPSE || move == HeraldFight.Move.LAST || move == HeraldFight.Move.ECHO || move == HeraldFight.Move.SIX;
			check(worst < (big ? 144 : 72), move.id() + " does not do too much: " + tried);
		}
		server(s -> {
			herald(s).fight().order(HeraldFight.Move.IDLE);
			herald(s).fight().resume();
		});
	}

	/** The tick of an attack that shows best what it is. */
	private static int shot(HeraldFight.Move move) {
		return switch (move) {
			case HORN -> 34;
			case JUDGEMENT -> 60;
			case GRASP -> 44;
			case ECLIPSE -> 60;
			case BLADES -> 38;
			case VOLLEY -> 52;
			case GUARD -> 60;
			case PULL -> 80;
			default -> move.length(null) / 2;
		};
	}

	private void hud(boolean on) {
		context.runOnClient(mc -> mc.options.hideGui = !on);
	}

	private void first() {
		look(-14);
		context.takeScreenshot("phase_1");
		eyes(5, 8, "a few eyes");
		attacks(HeraldFight.Move.COMBO, HeraldFight.Move.THRUST, HeraldFight.Move.MIRROR, HeraldFight.Move.HORN, HeraldFight.Move.JUDGEMENT);
		int gone = missing();
		check(gone > 20 && gone <= 365, "trenches and craters, but not more than a tenth of the floor: " + gone);
		look(-6);
		context.takeScreenshot("phase_1_craters");
	}

	/** Blocks of the floor that are not there. */
	private int missing() {
		return game.getServer().computeOnServer(s -> (int) BlockPos.betweenClosedStream(-34, 62, -34, 34, 62, 34)
				.filter(pos -> Math.hypot(pos.getX(), pos.getZ()) < 33 && end(s).getBlockState(pos).isAir()).count());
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
		check(missing() == 0, "on a whole floor");
		until("he is awake", 300, s -> herald(s).move().ordinal() != BossMove.AWAKEN);
	}

	private void eyes(int least, int most, String what) {
		context.waitTicks(20);
		int open = context.computeOnClient(mc -> EndSky.open());
		check(open >= least && open <= most, what + ": " + open);
	}

	/** To the edge of the island, with the eyes on the middle. */
	private void look(float pitch) {
		server(s -> {
			herald(s).fight().order(HeraldFight.Move.IDLE);
			herald(s).setPos(0.5, 63, 0.5);
			player(s).setHealth(1024);
			player(s).teleportTo(end(s), 11.5, 63, 0.5, Set.of(), 90, pitch, true);
		});
		context.waitTicks(30);
	}

	/** A blow that would kill him, and the scene after it. */
	private void next(int phase, HeraldFight.Move scene, int... shots) {
		hit(5000);
		server(s -> check(herald(s).isAlive() && herald(s).phase() == phase && herald(s).move() == scene, "phase " + phase + " begins with " + herald(s).move().id()));
		context.waitTicks(3);
		check(context.computeOnClient(mc -> HeraldScene.runs() && mc.gameRenderer.getMainCamera().isDetached()), "the camera shows it");
		int age = 3;
		for (int shot : shots) {
			context.waitTicks(shot - age);
			age = shot;
			context.takeScreenshot("scene_" + phase + "_" + shot);
		}
		server(s -> {
			float before = herald(s).getHealth();
			player(s).setHealth(1024);
			herald(s).hurtServer(end(s), player(s).damageSources().playerAttack(player(s)), 100);
			check(herald(s).getHealth() >= before, "nothing hurts him meanwhile");
		});
		until("the scene ends", 200, s -> herald(s).move() != scene);
		server(s -> check(herald(s).getHealth() > 900 && herald(s).enraged(), "with all of his health"));
		context.waitTicks(3);
		check(context.computeOnClient(mc -> !HeraldScene.runs()), "and the camera is back");
	}

	private void second(boolean all) {
		next(2, HeraldFight.Move.RISE, 26, 66, 110, 134);
		look(-12);
		context.waitTicks(100);
		look(-12);
		eyes(70, 80, "about eighty eyes");
		context.takeScreenshot("phase_2");
		context.runOnClient(mc -> check(EndSky.shadow()[0] == 1, "his shadow stands behind him"));
		if (all) {
			attacks(HeraldFight.Move.GRASP, HeraldFight.Move.ECLIPSE, HeraldFight.Move.ECHO);
			int gone = missing();
			check(gone > 200 && gone < 1900, "whole edges have broken off, but never more than half of the floor: " + gone);
			look(0);
			context.takeScreenshot("phase_2_broken");
		}
	}

	private void third(boolean all) {
		next(3, HeraldFight.Move.UNVEIL, 40, 78, 116, 146);
		server(s -> check(herald(s).move() == HeraldFight.Move.END, "the end of all things"));
		// Behind one of the rocks.
		context.waitTicks(30);
		context.takeScreenshot("end_silence");
		context.waitTicks(30);
		server(s -> {
			player(s).setHealth(1024);
			Vec3 rock = rock(s);
			// As close to it as there is room.
			Vec3 behind = Stream.iterate(4.0, d -> d + 0.5).map(d -> rock.scale((rock.length() + d) / rock.length()))
					.filter(at -> end(s).noCollision(player(s).getBoundingBox().move(new Vec3(at.x, 63, at.z).subtract(player(s).position())).inflate(0.3, 0, 0.3))).findFirst().orElseThrow();
			player(s).teleportTo(end(s), behind.x, 63, behind.z, Set.of(), (float) Math.toDegrees(Math.atan2(rock.x, -rock.z)), -5, true);
		});
		context.waitTicks(60);
		context.takeScreenshot("end_rock");
		until("the explosion", 200, s -> fight(s).hollow());
		server(s -> check(player(s).getHealth() > 1023, "behind a rock nothing happens: " + player(s).getHealth()));
		context.waitTicks(8);
		context.takeScreenshot("end_explosion");
		context.runOnClient(mc -> check(Debris.count() <= Debris.MOST && Debris.count() > 50, "pieces fly: " + Debris.count()));
		server(s -> check(Pieces.floating(end(s)).size() == 7, "seven pieces: " + Pieces.floating(end(s)).size()));
		context.waitTicks(40);
		server(s -> check(Island.of(end(s)).busiest() <= Island.MOST, "never too many blocks at once: " + Island.of(end(s)).busiest()));
		until("he goes on", 300, s -> herald(s).move() != HeraldFight.Move.END && herald(s).move() != HeraldFight.Move.DAZED);
		eyes(400, 420, "hundreds of eyes");
		stand();
		pictures();
		if (all) {
			server(s -> check(Pieces.floating(end(s)).stream().noneMatch(FloatingPiece::isCut), "no piece is split yet"));
			attacks(HeraldFight.Move.CLAW, HeraldFight.Move.VOLLEY, HeraldFight.Move.GUARD, HeraldFight.Move.PULL, HeraldFight.Move.BLADES, HeraldFight.Move.SIX);
			wings();
			fall();
		}
		last();
	}

	/** The rock that is nearest to the player, by what stands on the floor. */
	private static Vec3 rock(MinecraftServer server) {
		return BlockPos.betweenClosedStream(-18, 66, -18, 18, 66, 18).filter(pos -> !end(server).getBlockState(pos).isAir()).map(BlockPos::immutable)
				.min(java.util.Comparator.comparingDouble(pos -> pos.distSqr(player(server).blockPosition()))).map(pos -> new Vec3(pos.getX(), 0, pos.getZ())).orElseThrow();
	}

	/** Whoever stands on a piece moves with it and does not fall. */
	private void stand() {
		server(s -> {
			herald(s).fight().order(HeraldFight.Move.IDLE);
			FloatingPiece piece = Pieces.nearest(end(s), new Vec3(14, 63, 0));
			Vec3 top = piece.stand(piece.place(1));
			player(s).teleportTo(end(s), top.x, top.y, top.z, Set.of(), 90, 0, true);
		});
		context.waitTicks(20);
		Vec3 before = context.computeOnClient(mc -> mc.player.position());
		int fell = 0;
		double moved = 0;
		double worst = 0;
		for (int t = 0; t < 240; t++) {
			context.waitTick();
			if (t % 40 == 0) {
				server(s -> herald(s).fight().order(HeraldFight.Move.IDLE));
			}
			int tick = t;
			context.runOnClient(mc -> {
				if (tick < 5 || tick % 20 == 0 || !mc.player.onGround() && tick % 4 == 0) {
					FloatingPiece under = Pieces.under(mc.level, mc.player.position());
					System.out.println("[stand] " + tick + " " + mc.player.position() + " speed " + mc.player.getDeltaMovement() + " ground " + mc.player.onGround() + " health " + mc.player.getHealth()
							+ " on " + (under == null ? null : under.slot() + " " + under.place(1)) + " time " + mc.level.getGameTime());
				}
			});
			fell += context.computeOnClient(mc -> mc.player.onGround()) ? 0 : 1;
			Vec3 now = context.computeOnClient(mc -> mc.player.position());
			moved = Math.max(moved, now.distanceTo(before));
			worst = Math.max(worst, now.distanceTo(game.getServer().computeOnServer(s -> player(s).position())));
		}
		check(fell == 0, "somebody who stands on a piece never loses the ground: " + fell + ", from " + before + " to " + context.computeOnClient(mc -> mc.player.position()));
		check(moved > 0.5 && worst < 1, "and moves with it: " + moved + ", client and server agree: " + worst);
		context.getInput().holdKeyFor(options -> options.keyJump, 3);
		context.waitTicks(25);
		context.runOnClient(mc -> check(mc.player.onGround() && Pieces.under(mc.level, mc.player.position()) != null, "a jump ends on the piece"));
		context.getInput().holdKeyFor(options -> options.keyUp, 6);
		context.waitTicks(5);
		context.runOnClient(mc -> check(mc.player.onGround(), "one can walk on it"));
	}

	/** The third phase from a piece, in all directions. */
	private void pictures() {
		server(s -> {
			herald(s).fight().order(HeraldFight.Move.IDLE);
			FloatingPiece piece = Pieces.nearest(end(s), new Vec3(14, 63, 0));
			Vec3 top = piece.stand(piece.place(1));
			player(s).teleportTo(end(s), top.x, top.y, top.z, Set.of(), (float) Math.toDegrees(Math.atan2(top.x, -top.z)), 0, true);
			Vec3 way = new Vec3(-top.x, 0, -top.z).normalize();
			herald(s).setPos(top.x + way.x * 10, top.y + 2.3, top.z + way.z * 10);
			player(s).setHealth(1024);
		});
		context.waitTicks(12);
		context.takeScreenshot("phase_3");
		for (int turn = 1; turn < 4; turn++) {
			int now = turn;
			context.runOnClient(mc -> mc.player.setYRot(mc.player.getYRot() + 90));
			context.waitTicks(4);
			context.takeScreenshot("phase_3_turn_" + now);
		}
		for (int pitch : new int[] {-80, 60}) {
			context.runOnClient(mc -> mc.player.setXRot(pitch));
			context.waitTicks(4);
			context.takeScreenshot("phase_3_" + (pitch < 0 ? "above" : "below"));
		}
		context.runOnClient(mc -> mc.player.setXRot(0));
	}

	/** Each pair has its own health, he feels it, and it changes what he can do. */
	private void wings() {
		for (int pair : new int[] {HeraldFight.LOWER, HeraldFight.UPPER, HeraldFight.MIDDLE}) {
			server(s -> {
				herald(s).setHealth(1000);
				herald(s).fight().order(HeraldFight.Move.IDLE);
				herald(s).invulnerableTime = 0;
				var wing = end(s).getEntitiesOfClass(HeraldWing.class, herald(s).getBoundingBox().inflate(8), one -> one.pair() == pair).getFirst();
				wing.hurtServer(end(s), player(s).damageSources().playerAttack(player(s)), 260);
				check(fight(s).broken(pair), "a pair of wings breaks: " + pair);
				check(herald(s).getHealth() < 1000, "and he feels it: " + herald(s).getHealth());
			});
			context.waitTicks(10);
			pictures();
			server(s -> herald(s).fight().order(HeraldFight.Move.IDLE));
		}
		context.takeScreenshot("wings_broken");
	}

	/** Into the depth costs four hearts and ends on the nearest piece. */
	private void fall() {
		server(s -> {
			herald(s).fight().order(HeraldFight.Move.IDLE);
			player(s).setHealth(1024);
			player(s).teleportTo(end(s), 0.5, 52, 0.5, Set.of(), 0, 0, true);
		});
		context.waitTicks(15);
		server(s -> check(Math.abs(player(s).getHealth() - 1016) < 0.1 && Pieces.under(end(s), player(s).position()) != null, "falling costs four hearts and ends on a piece: " + player(s).getHealth()));
	}

	/** Once more, smaller, and only four pieces are left. */
	private void last() {
		server(s -> {
			herald(s).fight().resume();
			herald(s).setHealth(190);
			player(s).setHealth(1024);
			herald(s).fight().order(HeraldFight.Move.LAST);
		});
		context.waitTicks(80);
		context.takeScreenshot("last_end");
		context.waitTicks(140);
		server(s -> check(Pieces.floating(end(s)).size() == 4, "four pieces are left: " + Pieces.floating(end(s)).size()));
		server(s -> check(Pieces.under(end(s), player(s).position()) != null, "and the player stands on one of them"));
		eyes(400, 420, "all eyes are still there");
	}

	private void ending() {
		hud(true);
		server(s -> {
			herald(s).fight().order(HeraldFight.Move.IDLE);
			herald(s).invulnerableTime = 0;
			herald(s).setHealth(1);
			herald(s).hurtServer(end(s), player(s).damageSources().playerAttack(player(s)), 5000);
			check(Story.world(s).finished() && !Reveal.isRunning(), "the last hit, and nothing is said yet");
		});
		for (int shot : new int[] {30, 80, 112}) {
			until("tick " + shot + " of his death", 200, s -> herald(s) == null || herald(s).deathTime >= shot);
			context.takeScreenshot("death_" + shot);
		}
		until("the island is whole again", 400, s -> Island.of(end(s)).whole() && Pieces.in(end(s)).isEmpty());
		check(missing() == 0, "nothing is missing");
		server(s -> check(Island.of(end(s)).busiest() <= Island.MOST, "never too many blocks at once: " + Island.of(end(s)).busiest()));
		until("the Heart lies there", 200, s -> !hearts(s).isEmpty());
		eyes(400, 420, "the eyes are still open");
		context.takeScreenshot("ending_heart");
		server(s -> {
			Vec3 at = hearts(s).getFirst().position();
			player(s).teleportTo(end(s), at.x, at.y, at.z, Set.of(), 90, -14, true);
		});
		until("the Heart begins the ending", 100, s -> Reveal.isRunning(player(s)));
		eyes(640, 660, "everywhere");
		context.takeScreenshot("ending_stare");
		Vec3 spot = game.getServer().computeOnServer(s -> player(s).position());
		context.getInput().holdKeyFor(options -> options.keyUp, 40);
		server(s -> {
			double way = player(s).position().distanceTo(spot);
			check(way > 0.8 && way < 5, "one can only walk slowly: " + way);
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
			check(player(s).level() == end(s) && player(s).position().horizontalDistance() > 4, "and pulls nobody in: " + player(s).position());
			player(s).getInventory().clearContent();
			// Not where it comes back, or it would be picked up again at once.
			player(s).teleportTo(end(s), 0.5, 63, 14.5, Set.of(), 90, -35, true);
		});
		context.runOnClient(mc -> check(mc.gui.getChat().getRecentChat().isEmpty(), "nothing in the chat"));
		eyes(640, 660, "the eyes stay until one leaves");
		context.runOnClient(mc -> check(!StoryHud.alone(), "but the hand comes back"));
		context.waitTicks(60);
		server(s -> check(hearts(s).size() == 1, "a lost Heart comes back: " + hearts(s).size() + ", in the bag " + player(s).getInventory().countItem(ModItems.HEART) + ", player at " + player(s).position()));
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
		until("Herald of the Cosmos waits again", 600, s -> herald(s) != null);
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
			if (damage >= 5000) {
				// No single hit takes more than a tenth.
				herald(s).setHealth(1);
			}
			herald(s).fight().order(HeraldFight.Move.IDLE);
			herald(s).fight().resume();
			herald(s).hurtServer(end(s), player(s).damageSources().playerAttack(player(s)), damage);
		});
	}

	private static java.util.List<? extends ItemEntity> hearts(MinecraftServer server) {
		return end(server).getEntities(EntityTypeTest.forClass(ItemEntity.class), item -> item.getItem().is(ModItems.HEART));
	}

	private static HeraldFight fight(MinecraftServer server) {
		return (HeraldFight) herald(server).fight();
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
