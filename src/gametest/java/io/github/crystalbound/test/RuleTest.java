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
		this.context = context;
		String one = System.getenv().getOrDefault("BEAST", "all");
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
		float lost = play(id, place, false, more, NOTHING);
		check(lost > 0, kind.id() + " " + id + " hurts whoever does nothing: " + lost);
		check(lost < (20 + kind.level * 0.8) * 1.9, kind.id() + " " + id + " does not kill at once: " + lost);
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
