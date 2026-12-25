package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.boss.ArenaThing;
import io.github.crystalbound.boss.ArenaThing.Look;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.CindrakFight;
import io.github.crystalbound.boss.Sporeling;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import java.util.Comparator;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/** The rule of every boss: the wrong answer hurts, and the right one helps. BEAST=cindrak plays only one. */
public final class RuleTest extends BeastTest {
	private interface Each {
		void at(int tick, ServerPlayer player);
	}

	private static final Each NOTHING = (tick, player) -> { };

	/** Whether the boss was exhausted at some time. */
	private boolean dazed;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		String one = System.getenv().getOrDefault("BEAST", "all");
		for (String id : one.split("\\+")) {
			check(one.equals("all") || List.of(BossKind.values()).stream().anyMatch(known -> known.id().equals(id)), "there is a boss called " + id);
		}
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			game = world;
			world.getClientLevel().waitForChunksRender();
			prepare();
			server(s -> middle = player(s).blockPosition());
			for (BossKind beast : BossKind.values()) {
				if (one.equals("all") || List.of(one.split("\\+")).contains(beast.id())) {
					kind = beast;
					switch (beast) {
						case CINDRAK -> cindrak();
						case HRIMGARD -> hrimgard();
						case KARKATHEL -> karkathel();
						case MYCELIA -> mycelia();
						case PRISMARA -> prismara();
						case OSSURON -> ossuron();
						case NIHILEX -> nihilex();
						case VESPERGONG -> vespergong();
						case GULGRATH -> gulgrath();
						case SOLARETH -> solareth();
						case NOCTYRR -> noctyrr();
						case CALLIGRAVE -> calligrave();
						case CERVANE -> cervane();
						case MOURNHILD -> mournhild();
						case TZAKURU -> tzakuru();
						case HOROLITH -> horolith();
						case SKAELOR -> skaelor();
						case VIPRESSA -> vipressa();
						case LETHEWYN -> lethewyn();
						case VHOOR -> vhoor();
						case ORREVANE -> orrevane();
						default -> { }
					}
				}
			}
		}
	}

	private BossMove move(String id) {
		return kind.moves().stream().filter(move -> move.id().equals(id)).findFirst().orElseThrow();
	}

	/** Plays a move in an arena and does something in every tick of it. Returns what it has cost. */
	private float play(String id, Vec3 place, boolean enraged, int more, Each each) {
		summon(place, enraged);
		dazed = false;
		server(s -> {
			boss.enterArena(Vec3.atBottomCenterOf(middle), false);
			boss.fight().order(move(id));
		});
		int length = move(id).length(kind) + more;
		for (int t = 0; t < length; t++) {
			context.waitTick();
			int now = t;
			server(s -> {
				dazed |= boss.move().helpless();
				each.at(now, player(s));
			});
			if (now == length / 2) {
				context.takeScreenshot("rule_" + kind.id() + "_" + id + (enraged ? "_z" : "") + (each == NOTHING ? "_wrong" : "_right"));
			}
		}
		return lost();
	}

	private void wrong(String id, Vec3 place, int more) {
		server(s -> {
			player(s).getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(io.github.crystalbound.core.CombatMath.fullArmor(kind.level));
			player(s).getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS).setBaseValue(io.github.crystalbound.core.CombatMath.fullToughness(kind.level));
		});
		float lost = play(id, place, false, more, NOTHING);
		check(lost > 0, kind.id() + " " + id + " hurts whoever does nothing: " + lost);
		check(lost < io.github.crystalbound.core.CombatMath.health(kind.level) * 1.6, kind.id() + " " + id + " does not kill at once: " + lost);
		clear();
	}

	private List<ArenaThing> things(Look look) {
		return boss.fight().things(look);
	}

	private boolean strike(ArenaThing thing, ServerPlayer player) {
		return thing.hurtServer(player.level(), player.damageSources().playerAttack(player), 5);
	}

	/** Relative to the middle of the arena. */
	private Vec3 near(Vec3 at) {
		return at.subtract(Vec3.atBottomCenterOf(middle));
	}

	private void looking(ServerPlayer player, boolean at) {
		Vec3 way = boss.position().subtract(player.position());
		player.teleportTo(player.level(), player.getX(), player.getY(), player.getZ(), Set.of(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)) + (at ? 0 : 180), 0, true);
	}

	/** Runs to and fro. */
	private static final Each RUNNING = (t, player) -> player.teleportTo(player.getX() + (t / 8 % 2 == 0 ? 0.3 : -0.3), player.getY(), player.getZ());

	private void on(ServerPlayer player, ArenaThing thing) {
		stand(player, near(thing.position()).add(0, thing.getBbHeight() + 0.02, 0));
	}

	private void gulgrath() {
		wrong("swallow", new Vec3(0, 0, 12), 0);
		float freed = play("swallow", new Vec3(0, 0, 12), false, 0, (t, player) -> {
			if (t == 70) {
				check(player.getY() > middle.getY() + 30, "somebody lands in its belly");
			}
			if (t > 80 && t % 10 == 0) {
				things(Look.HEART).forEach(heart -> strike(heart, player));
			}
		});
		server(s -> check(dazed && player(s).getY() < middle.getY() + 3, "and gets out through its heart: " + freed));
		clear();
		play("mud", new Vec3(0, 0, 12), false, 0, NOTHING);
		server(s -> {
			ArenaThing bubble = things(Look.BUBBLE).getFirst();
			boss.snapTo(bubble.position().add(0, 0, -9), 0, 0);
			boss.setPos(boss.getX(), middle.getY(), boss.getZ());
			stand(player(s), near(bubble.position()).multiply(1, 0, 1).add(0, 0, 3));
			boss.fight().order(move("tongue"));
		});
		context.waitTicks(30);
		server(s -> check(boss.move().helpless() && player(s).getHealth() == 1024, "a bubble stuns it"));
		clear();
	}

	private void solareth() {
		wrong("noon", new Vec3(0, 0, 14), 0);
		float shade = play("noon", new Vec3(0, 0, 14), true, 0, (t, player) -> {
			if (t == 40) {
				stand(player, near(things(Look.SHADE).stream().filter(one -> one.number() == 1).findFirst().orElseThrow().position()).add(1.5, 0, 0));
			}
		});
		check(shade == 0, "nobody burns in the shade: " + shade);
		clear();
		play("burning_sky", new Vec3(0, 0, 14), false, 4, NOTHING);
		check(lost() > 0 && dazed, "the sky burns, and in the evening it is tired: " + lost());
		clear();
	}

	private void noctyrr() {
		wrong("surge", new Vec3(0, 0, 14), 0);
		float dry = play("surge", new Vec3(0, 0, 14), true, 0, (t, player) -> {
			if (t == 40) {
				on(player, things(Look.DRY).getFirst());
			}
		});
		check(dry == 0, "a dry stone does not carry the current: " + dry);
		clear();
		wrong("hunt", new Vec3(0, 0, 14), 0);
		float rods = play("hunt", new Vec3(0, 0, 14), false, 6, (t, player) -> {
			if (t > 24 && t < 60 && t % 10 == 0) {
				things(Look.ROD).stream().filter(rod -> rod.mood() == 0).findFirst().ifPresent(rod -> strike(rod, player));
			}
			if (t == 186) {
				stand(player, new Vec3(0, 2, -30));
			}
		});
		check(dazed, "its own prongs beat it: " + rods);
		clear();
	}

	private void calligrave() {
		wrong("word", new Vec3(0, 0, 14), 40);
		float word = play("word", new Vec3(0, 0, 14), true, 0, (t, player) -> {
			if (t > 34 && t % 5 == 0) {
				things(Look.INK).stream().findFirst().ifPresent(ink -> stand(player, near(ink.position())));
			}
		});
		check(dazed && word == 0, "a word can be crossed out: " + word);
		clear();
		wrong("page", new Vec3(0, 0, 14), 0);
		float page = play("page", new Vec3(0, 0, 14), false, 0, (t, player) -> {
			if (t == 50) {
				stand(player, new Vec3(0, 0, -14));
			}
		});
		check(page == 0, "where the page was, nothing falls: " + page);
		clear();
		for (int part : new int[] {30, 45, 58}) {
			summon(new Vec3(26, 8, 6), false);
			server(s -> boss.fight().order(move("page")));
			context.waitTicks(part);
			context.takeScreenshot("rule_calligrave_page_" + part);
			clear();
		}
	}

	private void cervane() {
		play("hunt", new Vec3(0, 0, 14), false, 0, (t, player) -> {
			if (t == 40) {
				check(boss.isInvulnerableTo(player.level(), player.damageSources().playerAttack(player)), "nobody can strike the hunter in the dark");
			}
		});
		check(lost() > 0, "the hunter strikes whoever does not listen: " + lost());
		clear();
		summon(new Vec3(0, 0, 14), false);
		server(s -> {
			boss.enterArena(Vec3.atBottomCenterOf(middle), false);
			boss.fight().order(move("ride"));
		});
		dazed = false;
		context.waitTicks(40);
		for (int t = 0; t < 170 && !dazed; t++) {
			int now = t;
			server(s -> {
				dazed |= boss.move().helpless();
				if (now == 0) {
					strike(things(Look.STAG).getFirst(), player(s));
					check(player(s).getVehicle() instanceof ArenaThing, "somebody rides a ghost");
				}
			});
			Vec3 at = game.getServer().computeOnServer(s -> boss.position());
			context.runOnClient(client -> {
				Vec3 way = at.subtract(client.player.position());
				client.player.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
			});
			if (now == 12) {
				context.takeScreenshot("rule_cervane_riding");
			}
			context.waitTick();
		}
		check(dazed, "and rides it into the stag");
		clear();
	}

	private void mournhild() {
		wrong("buried", new Vec3(0, 0, 12), 170);
		float dug = play("buried", new Vec3(0, 0, 12), false, 10, (t, player) -> {
			if (t > 42 && t % 10 == 0) {
				things(Look.MOUND).forEach(mound -> strike(mound, player));
			}
		});
		server(s -> check(things(Look.MOUND).isEmpty(), "five blows dig somebody out: " + dug));
		clear();
		float still = play("bell", new Vec3(0, 0, 12), false, 0, NOTHING);
		check(still == 0, "nobody finds whoever stands still: " + still);
		clear();
		float moved = play("bell", new Vec3(0, 0, 12), false, 0, RUNNING);
		check(moved > 0, "but everybody who moves: " + moved);
		clear();
	}

	private void tzakuru() {
		wrong("command", new Vec3(0, 0, 12), 0);
		summon(new Vec3(0, 0, 12), false);
		server(s -> boss.fight().order(move("command")));
		dazed = false;
		boolean down = false;
		for (int t = 0; t < move("command").length(kind) + 4; t++) {
			int order = game.getServer().computeOnServer(s -> {
				dazed |= boss.move().helpless();
				return things(Look.ORDER).stream().findFirst().map(ArenaThing::mood).orElse(-1);
			});
			if (order == 0 != down) {
				down = order == 0;
				if (down) {
					context.getInput().holdKey(options -> options.keyShift);
				} else {
					context.getInput().releaseKey(options -> options.keyShift);
				}
			}
			if (order == 2) {
				server(s -> player(s).swing(net.minecraft.world.InteractionHand.MAIN_HAND));
			}
			if (t == 40) {
				context.takeScreenshot("rule_tzakuru_order" + order);
			}
			context.waitTick();
		}
		if (down) {
			context.getInput().releaseKey(options -> options.keyShift);
		}
		check(lost() == 0 && dazed, "whoever obeys is not struck: " + lost());
		clear();
		summon(new Vec3(0, 0, 12), false);
		server(s -> {
			for (int i = 0; i < 9; i++) {
				boss.tickCount += 20;
				hit(s, 5);
			}
			boss.fight().order(move("scales"));
		});
		context.waitTicks(40);
		context.takeScreenshot("rule_tzakuru_scales");
		server(s -> {
			check(((io.github.crystalbound.boss.TzakuruFight) boss.fight()).punished() == 0, "the scales have seen the weapon");
			boss.tickCount += 20;
			float before = boss.getHealth();
			hit(s, 20);
			float melee = before - boss.getHealth();
			Combat.fighter(player(s)).spell = Element.NEUTRAL;
			boss.tickCount += 20;
			before = boss.getHealth();
			hit(s, 20);
			Combat.fighter(player(s)).spell = null;
			check(before - boss.getHealth() > melee * 2, "something else hurts more: " + (before - boss.getHealth()) + " and " + melee);
		});
		clear();
	}

	private void horolith() {
		wrong("frozen", new Vec3(0, 0, 14), 0);
		float gap = play("frozen", new Vec3(0, 0, 14), false, 0, (t, player) -> {
			if (t == 60) {
				double[] xs = things(Look.DART).stream().mapToDouble(dart -> near(dart.position()).x).sorted().toArray();
				double best = 0;
				double at = 0;
				for (int i = 1; i < xs.length; i++) {
					if (xs[i] - xs[i - 1] > best) {
						best = xs[i] - xs[i - 1];
						at = (xs[i] + xs[i - 1]) / 2;
					}
				}
				stand(player, new Vec3(at, 0, 14));
			}
		});
		check(gap == 0, "there is a gap in the darts: " + gap);
		clear();
		wrong("longhand", new Vec3(0, 0, 14), 0);
		play("longhand", new Vec3(0, 0, 14), false, 0, (t, player) -> {
			if (t > 60 && t < 90 && !dazed) {
				things(Look.CLOCKHAND).stream().filter(piece -> piece.number() == (t < 75 ? 6 : 0)).findFirst().ifPresent(piece -> on(player, piece));
			}
		});
		check(dazed, "up the hand somebody reaches the works");
		clear();
	}

	private void skaelor() {
		wrong("updraft", new Vec3(0, 0, 12), 0);
		double[] high = new double[1];
		float up = play("updraft", new Vec3(0, 0, 12), false, 40, (t, player) -> {
			List<ArenaThing> clouds = things(Look.CLOUD);
			if (t == 40) {
				Vec3 draft = clouds.get(0).position().add(clouds.get(1).position()).add(clouds.get(2).position()).scale(1 / 3.0);
				stand(player, near(new Vec3(draft.x, middle.getY(), draft.z)));
			}
			if (t > 40 && t < 80) {
				high[0] = Math.max(high[0], player.getY() - middle.getY());
			}
			if (t == 80) {
				on(player, clouds.getFirst());
			}
			if (t == 104) {
				check(player.getY() > middle.getY() + 5, "a cloud carries somebody: " + (player.getY() - middle.getY()));
			}
		});
		check(high[0] > 5 && up == 0, "the wind lifts to the clouds, and nobody is struck there: " + high[0] + ", " + up);
		clear();
		wrong("beads", new Vec3(0, 0, 16), 0);
		float beads = play("beads", new Vec3(0, 0, 16), false, 30, (t, player) -> {
			Combat.fighter(player).heavy = true;
			things(Look.BEAD).stream().filter(bead -> bead.distanceTo(player) < 5).forEach(bead -> strike(bead, player));
			Combat.fighter(player).heavy = false;
		});
		check(beads == 0 && dazed, "heavy hits send the beads back: " + beads);
		clear();
	}

	private List<io.github.crystalbound.boss.ShedSkin> queens(ServerPlayer player) {
		return player.level().getEntitiesOfClass(io.github.crystalbound.boss.ShedSkin.class, new AABB(middle).inflate(90));
	}

	private void vipressa() {
		wrong("five", new Vec3(0, 0, 14), 0);
		play("five", new Vec3(0, 0, 14), false, 0, (t, player) -> {
			if (t == 60) {
				check(queens(player).size() == 5 && queens(player).stream().filter(queen -> queen.real()).count() == 1, "there are five queens: " + queens(player).size());
				queens(player).stream().filter(queen -> !queen.real()).findFirst().orElseThrow().hurtServer(player.level(), player.damageSources().playerAttack(player), 5);
				check(!boss.move().helpless(), "a skin is only a skin");
			}
			if (t == 100) {
				queens(player).stream().filter(queen -> queen.real()).findFirst().orElseThrow().hurtServer(player.level(), player.damageSources().playerAttack(player), 5);
			}
		});
		check(dazed, "whoever strikes the real one ends it");
		clear();
		wrong("coil", new Vec3(0, 0, 14), 0);
		float over = play("coil", new Vec3(0, 0, 14), false, 0, (t, player) -> {
			if (t == 110) {
				stand(player, new Vec3(0, 0, 32));
			}
		});
		check(over == 0, "outside of her coils nobody is crushed: " + over);
		clear();
	}

	private void lethewyn() {
		play("screen", new Vec3(0, 0, 14), true, 0, (t, player) -> {
			if (t == 50) {
				check(player.getAttachedOrElse(io.github.crystalbound.ModAttachments.LOST_SCREEN, 0) == 3, "she takes the screen");
			}
			if (t == 60) {
				strike(things(Look.PORTRAIT).stream().filter(picture -> picture.number() == 0).findFirst().orElseThrow(), player);
				check(player.getHealth() < 1024, "a false portrait hurts");
			}
			if (t == 72) {
				strike(things(Look.PORTRAIT).stream().filter(picture -> picture.number() == 1).findFirst().orElseThrow(), player);
				check(!player.hasAttached(io.github.crystalbound.ModAttachments.LOST_SCREEN), "the true one gives everything back");
			}
		});
		check(dazed, "and exhausts her");
		clear();
		wrong("portraits", new Vec3(0, 0, 14), 0);
	}

	private void vhoor() {
		float quiet = play("loud", new Vec3(0, 0, 14), false, 10, NOTHING);
		check(quiet == 0 && dazed, "it does not find silence: " + quiet);
		clear();
		float loud = play("loud", new Vec3(0, 0, 14), false, 0, RUNNING);
		check(loud > 0, "but every step: " + loud);
		clear();
		float still = play("breath", new Vec3(0, 0, 14), false, 10, NOTHING);
		check(still == 0 && dazed, "its hands do not feel somebody who is still: " + still);
		clear();
		float moving = play("breath", new Vec3(0, 0, 14), false, 0, RUNNING);
		check(moving > 0, "but whoever moves: " + moving);
		clear();
	}

	private void orrevane() {
		wrong("orbit", new Vec3(0, 0, 14), 0);
		play("orbit", new Vec3(0, 0, 14), false, 0, (t, player) -> {
			if (t > 60 && t < 90 && !dazed) {
				things(Look.SHARD).stream().filter(piece -> piece.number() == (t < 75 ? 4 : 9)).findFirst().ifPresent(piece -> on(player, piece));
			}
		});
		check(dazed, "over the pieces somebody reaches the core");
		clear();
		wrong("collapse", new Vec3(0, 0, 14), 0);
		float hidden = play("collapse", new Vec3(0, 0, 14), true, 0, (t, player) -> {
			if (t == 100) {
				Vec3 star = near(things(Look.STAR).getFirst().position());
				stand(player, star.add(star.normalize().scale(4)));
			}
		});
		check(hidden == 0 && dazed, "a cooled star keeps the burst away: " + hidden);
		clear();
	}

	private void cindrak() {
		wrong("boil", new Vec3(0, 0, 10), 10);
		double part = Math.sqrt(0.5);
		float lost = play("boil", new Vec3(part * 23, 0, part * 23), false, 0, (t, player) -> { });
		CindrakFight fight = (CindrakFight) boss.fight();
		check(lost == 0 && fight.crust() == 3, "a steam vent cools Cindrak: " + lost + ", " + fight.crust());
		server(s -> {
			float before = boss.getHealth();
			hit(s, 20);
			float light = before - boss.getHealth();
			check(fight.crust() == 3, "a light hit does not break the crust");
			boss.tickCount += 20;
			Combat.fighter(player(s)).heavy = true;
			before = boss.getHealth();
			hit(s, 20);
			check(before - boss.getHealth() > light * 1.5 && fight.crust() == 2, "a heavy hit breaks a third of the crust");
			boss.tickCount += 20;
			hit(s, 20);
			boss.tickCount += 20;
			hit(s, 20);
			Combat.fighter(player(s)).heavy = false;
			check(boss.move().helpless(), "without its crust Cindrak lies there");
		});
		clear();
		play("slag", new Vec3(0, 0, 12), false, 20, NOTHING);
		server(s -> {
			List<ArenaThing> walls = things(Look.SLAG);
			check(walls.size() >= 3 && walls.stream().allMatch(ArenaThing::isPickable), "slag stays as walls: " + walls.size());
			strike(walls.getFirst(), player(s));
			boss.fight().order(move("boil"));
		});
		context.waitTicks(40);
		clear();
	}

	private void hrimgard() {
		wrong("slide", new Vec3(0, 0, 14), 10);
		double angle = Math.PI / 8;
		play("slide", new Vec3(Math.cos(angle) * 16, 0, Math.sin(angle) * 16), false, 10, (t, player) -> {
			if (t == 20) {
				stand(player, new Vec3(-10, 0, 10));
			}
		});
		check(dazed && lost() == 0, "Hrimgard gets stuck in a pillar: " + lost());
		clear();
		wrong("frost", new Vec3(0, 0, 12), 200);
		float warm = play("frost", new Vec3(0, 0, 12), false, 200, (t, player) -> {
			if (t == 60) {
				stand(player, new Vec3(0, 0, 18));
			}
		});
		check(warm == 0, "a fire bowl keeps warm: " + warm);
		clear();
	}

	private void karkathel() {
		wrong("broadside", new Vec3(0, 0, 14), 40);
		float back = play("broadside", new Vec3(0, 0, 16), false, 40, (t, player) -> things(Look.SHELL).stream().filter(shell -> shell.distanceTo(player) < 5).forEach(shell -> strike(shell, player)));
		check(back == 0 && dazed, "struck back, the shells beat Karkathel: " + back);
		server(s -> {
			boss.fight().order(move("claw"));
			check(things(Look.TOWER).size() == 4, "four towers stand on its back: " + things(Look.TOWER).size());
		});
		for (int i = 0; i < 4 * 45 && game.getServer().computeOnServer(s -> !things(Look.TOWER).isEmpty()); i++) {
			context.waitTick();
			server(s -> things(Look.TOWER).stream().findFirst().ifPresent(tower -> strike(tower, player(s))));
		}
		server(s -> check(things(Look.TOWER).isEmpty() && boss.move().helpless(), "without its towers it is exhausted"));
		clear();
		wrong("hightide", new Vec3(0, 0, 12), 0);
		float dry = play("hightide", new Vec3(0, 0, 12), true, 0, (t, player) -> {
			if (t == 50) {
				Vec3 stone = near(things(Look.DRY).getFirst().position());
				stand(player, stone.add(0, 0.6, 0));
			}
		});
		check(dry == 0, "the stones stay dry: " + dry);
		server(s -> check(player(s).getY() > middle.getY() + 0.7, "somebody can stand on them"));
		clear();
	}

	private void mycelia() {
		play("bed", new Vec3(0, 0, 12), false, 10, NOTHING);
		server(s -> {
			check(things(Look.SHROOM).size() >= 4, "mushrooms cover the floor: " + things(Look.SHROOM).size());
			boss.setHealth(boss.getMaxHealth() * 0.8F);
		});
		float hurt = game.getServer().computeOnServer(s -> boss.getHealth());
		context.waitTicks(45);
		server(s -> {
			check(boss.getHealth() > hurt + 3, "they heal her: " + (boss.getHealth() - hurt));
			Combat.fighter(player(s)).spell = Element.FIRE;
			strike(things(Look.SHROOM).getFirst(), player(s));
			Combat.fighter(player(s)).spell = null;
		});
		context.waitTicks(40);
		int left = game.getServer().computeOnServer(s -> things(Look.SHROOM).size());
		check(left <= 4, "fire jumps from one to the next, left are " + left);
		for (int i = 0; i < left; i++) {
			server(s -> {
				Combat.fighter(player(s)).spell = Element.FIRE;
				things(Look.SHROOM).stream().findFirst().ifPresent(shroom -> strike(shroom, player(s)));
				Combat.fighter(player(s)).spell = null;
			});
			context.waitTicks(12);
		}
		server(s -> check(things(Look.SHROOM).isEmpty() && boss.move().helpless(), "a free floor takes her strength"));
		clear();
		play("dream", new Vec3(0, 0, 25), false, 5, NOTHING);
		context.takeScreenshot("rule_mycelia_children");
		server(s -> {
			List<Sporeling> family = player(s).level().getEntitiesOfClass(Sporeling.class, new AABB(middle).inflate(60));
			check(family.size() == 6 && family.stream().filter(Sporeling::dream).count() == 5, "one of six children is real: " + family.size());
			Sporeling dream = family.stream().filter(Sporeling::dream).findFirst().orElseThrow();
			dream.hurtServer(player(s).level(), player(s).damageSources().playerAttack(player(s)), 5);
			check(dream.isRemoved(), "a dream bursts");
			player(s).setHealth(1024);
		});
		context.waitTicks(25);
		check(lost() > 0, "and hurts: " + lost());
		server(s -> {
			Sporeling real = player(s).level().getEntitiesOfClass(Sporeling.class, new AABB(middle).inflate(60), Sporeling::real).getFirst();
			real.hurtServer(player(s).level(), player(s).damageSources().playerAttack(player(s)), 5);
			check(boss.move().helpless() && player(s).level().getEntitiesOfClass(Sporeling.class, new AABB(middle).inflate(60), Sporeling::dream).isEmpty(), "the real one ends the dream");
		});
		clear();
	}

	private void prismara() {
		wrong("rope", new Vec3(0, 0, 12), 0);
		play("rope", new Vec3(0, 0, 12), false, 0, (t, player) -> {
			player.setHealth(1024);
			if (t == 60 || t == 72) {
				check(boss.getY() > middle.getY() + 6, "she runs above everybody: " + (boss.getY() - middle.getY()));
				// The end of the thread she is on is the one in line with her.
				Vec3 at = near(boss.position()).multiply(1, 0, 1);
				things(Look.KNOT).stream().min(Comparator.comparingDouble(knot -> {
					Vec3 way = near(knot.position()).normalize();
					return Math.abs(at.x * way.z - at.z * way.x);
				})).ifPresent(knot -> strike(knot, player));
			}
		});
		check(dazed, "she falls when her thread is cut");
		server(s -> check(boss.getY() < middle.getY() + 1, "down to the ground"));
		clear();
		wrong("lightnet", new Vec3(0, 0, 9), 0);
		play("lightnet", new Vec3(0, 0, 9), true, 0, (t, player) -> {
			player.setHealth(1024);
			if (t > 20 && t % 9 == 0) {
				things(Look.MIRROR).stream().filter(mirror -> mirror.mood() == 0).findFirst().ifPresent(mirror -> strike(mirror, player));
			}
		});
		check(dazed, "her light comes back from turned mirrors");
		clear();
	}

	private void ossuron() {
		play("newarm", new Vec3(0, 0, 14), false, 0, NOTHING);
		int first = game.getServer().computeOnServer(s -> boss.form());
		server(s -> boss.fight().order(move("newarm")));
		context.waitTicks(60);
		int second = game.getServer().computeOnServer(s -> boss.form());
		check(first > 0 && second > 0 && first != second, "Ossuron takes another bone every time: " + first + ", " + second);
		clear();
		float thrown = play("shake", new Vec3(0, 0, 14), false, 0, (t, player) -> {
			if (t == 80) {
				stand(player, near(things(Look.BONE).get(3).position()).add(0, 0.95, 0));
			}
		});
		check(thrown > 0, "whoever stays on the arm is thrown off: " + thrown);
		clear();
		float heart = play("shake", new Vec3(0, 0, 14), false, 0, (t, player) -> {
			if (t > 40 && t % 10 == 0) {
				things(Look.HEART).forEach(one -> strike(one, player));
			}
		});
		check(dazed && heart == 0, "three blows to the heart stop it: " + heart);
		clear();
	}

	private void nihilex() {
		float seen = play("openeye", new Vec3(0, 0, 12), false, 0, (t, player) -> looking(player, true));
		check(seen > 0, "the open eye hurts whoever looks: " + seen);
		clear();
		float away = play("openeye", new Vec3(0, 0, 12), false, 0, (t, player) -> looking(player, false));
		check(away == 0, "and nobody else: " + away);
		clear();
		float caught = play("closedeye", new Vec3(0, 0, 18), false, 0, (t, player) -> looking(player, false));
		check(caught > 0, "with closed eyes it comes from behind: " + caught);
		clear();
		float watched = play("closedeye", new Vec3(0, 0, 18), false, 10, (t, player) -> looking(player, true));
		check(watched == 0 && dazed, "watched, it stands still and gives up: " + watched);
		clear();
	}

	private void vespergong() {
		wrong("echo", new Vec3(0, 0, 20), 30);
		play("echo", new Vec3(0, 0, 20), true, 0, (t, player) -> things(Look.GONG).stream().filter(gong -> gong.mood() == 1).forEach(gong -> strike(gong, player)));
		check(dazed && lost() == 0, "struck in time, the gongs send the scream back: " + lost());
		clear();
	}
}
