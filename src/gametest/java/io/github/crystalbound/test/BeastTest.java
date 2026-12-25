package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Progression;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossEffect;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.HeraldFight;
import io.github.crystalbound.boss.EffectMath;
import io.github.crystalbound.boss.SigilItem;
import io.github.crystalbound.boss.StoryFight;
import io.github.crystalbound.boss.FallenKnight;
import io.github.crystalbound.boss.Sporeling;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.LootRules;
import io.github.crystalbound.story.StoryBoss;
import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Locale;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.HolderSet;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.server.level.TicketType;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The same checks for each of the eight bosses between Gulgrath and the dragons. BEAST=ossuron chooses one, PART=attacks, dodge, fight,
 * pictures or altar only a part.
 */
public class BeastTest implements FabricClientGameTest {
	private static final int AWAKE = 104;
	/** Where the pillar stands that protects from the blizzard. */
	private static final Vec3 PILLAR = new Vec3(0, 0, 37);

	protected ClientGameTestContext context;
	protected TestSingleplayerContext game;
	protected BlockPos middle;
	protected Boss boss;
	protected BossKind kind;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		String one = System.getenv().getOrDefault("BEAST", "all");
		String part = System.getenv().getOrDefault("PART", "all");
		List<BossKind> kinds = List.of(BossKind.values()).stream().filter(k -> k.ordinal() > BossKind.GULGRATH.ordinal() && k.story() == story() && !k.nether() && (one.equals("all") || List.of(one.split("\\+")).contains(k.id()))).toList();
		check(!kinds.isEmpty() && (one.equals("all") || kinds.size() == one.split("\\+").length), "every boss of BEAST=" + one + " is known");
		if (!part.equals("altar") && !part.equals("journey")) {
			try (TestSingleplayerContext world = context.worldBuilder().create()) {
				game = world;
				world.getClientLevel().waitForChunksRender();
				prepare();
				server(s -> {
					middle = player(s).blockPosition();
					for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-3, 0, (int) PILLAR.z), middle.offset(3, 14, (int) PILLAR.z + 2))) {
						player(s).level().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
					}
				});
				for (BossKind beast : kinds) {
					kind = beast;
					run(part, "attacks", this::attacks);
					run(part, "dodge", this::dodges);
					// StoryEndTest plays the three phases of Herald of the Cosmos.
					if (kind != BossKind.HERALD) {
						run(part, "fight", this::fight);
						if (part.equals("loot")) {
							death();
						}
					}
					run(part, "pictures", this::pictures);
				}
			}
		}
		if (story()) {
			if (part.equals("all") || part.equals("journey")) {
				for (BossKind beast : kinds) {
					kind = beast;
					journey();
				}
			}
		} else if (part.equals("all") || part.equals("altar")) {
			for (BossKind beast : kinds) {
				kind = beast;
				try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).create()) {
					game = world;
					prepare();
					altar();
				}
			}
		}
	}

	/** Whether this is about the bosses of the story. */
	protected boolean story() {
		return false;
	}

	/** From the altar into the arena and back. */
	protected void journey() {
	}

	/** Ticks until it is awake. */
	private int awake() {
		return AWAKE + (story() ? StoryFight.STILL : 0);
	}

	protected static void run(String wanted, String part, Runnable test) {
		if (wanted.equals("all") || wanted.equals(part)) {
			test.run();
		}
	}

	protected void prepare() {
		context.runOnClient(mc -> mc.options.hideGui = true);
		for (String command : new String[] {"difficulty normal", "gamemode survival @a", "time set 5000", "gamerule minecraft:spawn_mobs false", "gamerule minecraft:natural_health_regeneration false",
				"gamerule minecraft:fall_damage false"}) {
			game.getServer().runCommand(command);
		}
		server(s -> {
			player(s).getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
			player(s).setHealth(1024);
		});
	}

	/** Everything it does between two rests. */
	protected List<BossMove> attackMoves() {
		return kind.moves().stream().filter(move -> move.ordinal() > BossMove.DEATH && !move.helpless())
				// What needs the island of the End is played by StoryEndTest.
				.filter(move -> !(move instanceof HeraldFight.Move own) || own.compareTo(HeraldFight.Move.RISE) < 0).toList();
	}

	// ---- Attacks ----
	/** Somebody who only stands there is hit by every attack at some distance, and nothing kills at once. */
	protected void attacks() {
		// The health of somebody with all the gear of this level who takes a whole attack without moving, and twice that for the big one.
		double most = io.github.crystalbound.core.CombatMath.health(kind.level) * 1.6;
		server(s -> {
			player(s).getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR).setBaseValue(io.github.crystalbound.core.CombatMath.fullArmor(kind.level));
			player(s).getAttribute(net.minecraft.world.entity.ai.attributes.Attributes.ARMOR_TOUGHNESS).setBaseValue(io.github.crystalbound.core.CombatMath.fullToughness(kind.level));
		});
		for (BossMove move : attackMoves()) {
			if (move.rule()) {
				// RuleTest plays those.
				continue;
			}
			List<String> tried = new ArrayList<>();
			float worst = 0;
			for (int distance : story() ? new int[] {7, 12, 20} : new int[] {5, 10, 17}) {
				float lost = stand(move, distance, false);
				tried.add(distance + ": " + lost);
				worst = Math.max(worst, lost);
			}
			boolean big = move == attackMoves().getLast() || move == HeraldFight.Move.JUDGEMENT || move == HeraldFight.Move.ECLIPSE || move == HeraldFight.Move.ECHO;
			// Children do the damage of their mother's call, and traps wait for a step.
			check(worst > 0 || move.id().equals("traps") || move.id().equals("children") || move.id().equals("call") || move.id().equals("salute"), kind.id() + " " + move.id() + " hits somebody who stands still " + tried);
			check(worst < most * (big ? 2 : 1), kind.id() + " " + move.id() + " does not kill at once " + tried + " of " + most);
		}
	}

	protected float stand(BossMove move, int distance, boolean enraged) {
		summon(new Vec3(0, 0, distance), enraged);
		server(s -> boss.fight().order(move));
		int length = move.length(kind) + 20;
		for (int t = 0; t < length; t++) {
			context.waitTick();
		}
		float lost = lost();
		clear();
		return lost;
	}

	// ---- Dodging ----
	/** Whoever reads the marks, sprints and jumps gets through every attack of the enraged boss unhurt. */
	protected void dodges() {
		for (BossMove move : attackMoves()) {
			if (move.rule() || move == io.github.crystalbound.boss.RosmarrowFight.Move.SIDE) {
				// Those ask for something else than dodging.
				continue;
			}
			if (move.id().equals("blizzard")) {
				blizzard(move);
				continue;
			}
			float calm = dodge(move, false);
			float angry = dodge(move, true);
			check(calm == 0 && angry == 0, kind.id() + " " + move.id() + " can be dodged: " + calm + ", enraged " + angry);
		}
	}

	protected void blizzard(BossMove move) {
		summon(new Vec3(0, 0, 17), true);
		server(s -> boss.fight().order(move));
		context.waitTicks(100);
		server(s -> stand(player(s), PILLAR.add(0, 0, 5)));
		context.waitTicks(80);
		check(lost() == 0, "a pillar keeps the blizzard off: " + lost());
		clear();
	}

	/** Heights of a jump, tick by tick. */
	private static final double[] JUMP = {0.42, 0.75, 1, 1.17, 1.25, 1.24, 1.16, 1, 0.77, 0.45, 0.06};

	protected float dodge(BossMove move, boolean enraged) {
		Vec3 start = new Vec3(0, 0, 12);
		summon(start, enraged);
		server(s -> boss.fight().order(move));
		Vec3[] at = {start};
		int[] air = {-1};
		float[] before = {0};
		int length = move.length(kind) + 40;
		for (int t = 0; t < length; t++) {
			int now = t;
			server(s -> {
				ServerPlayer player = player(s);
				Vec3 base = Vec3.atBottomCenterOf(middle);
				// Somebody may have been put to another place.
				Vec3 real = player.position().subtract(base).multiply(1, 0, 1);
				if (real.distanceTo(at[0]) > 4) {
					at[0] = real;
				}
				// Those who are called have to be fought, not dodged.
				player.level().getEntitiesOfClass(Entity.class, new AABB(middle).inflate(60), e -> e instanceof Sporeling || e instanceof FallenKnight || e instanceof io.github.crystalbound.cult.Cultist).forEach(Entity::discard);
				List<BossEffect> effects = player.level().getEntitiesOfClass(BossEffect.class, new AABB(middle).inflate(80));
				float lost = 1024 - player.getHealth();
				if (lost > before[0]) {
					org.slf4j.LoggerFactory.getLogger("crystalbound-test").info("hit {} {} at tick {}: {} at {}, boss {} yaw {}, {}", kind.id(), move.id(), now, lost - before[0], at[0], boss.position().subtract(base), boss.getYRot(), effects.stream().map(e -> e.effectKind() + "@" + e.tickCount + "/" + e.delay()).toList());
					before[0] = lost;
				}
				Vec3 best = at[0];
				boolean jump = false;
				double most = -99;
				for (int way = -1; way < 48; way++) {
					boolean up = way >= 24;
					if (up && air[0] >= 0) {
						break;
					}
					double angle = Math.PI * 2 * (way % 24) / 24;
					Vec3 step = way < 0 ? Vec3.ZERO : new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(0.27);
					int safe = 0;
					while (safe < 30) {
						int ahead = safe + 1;
						int flight = up ? ahead - 1 : air[0] >= 0 ? air[0] + ahead : 99;
						Vec3 feet = base.add(at[0]).add(step.scale(Math.min(ahead, 26))).add(0, flight < JUMP.length ? JUMP[flight] : 0, 0);
						if (effects.stream().anyMatch(e -> threatens(e, feet, ahead)) || danger(feet, ahead)) {
							break;
						}
						safe++;
					}
					double score = safe - Math.abs(at[0].add(step.scale(10)).horizontalDistance() - 13) * 0.05 - (up ? 0.6 : 0);
					if (score > most) {
						most = score;
						best = at[0].add(step);
						jump = up;
					}
				}
				at[0] = best;
				air[0] = jump ? 0 : air[0] >= 0 && air[0] + 1 < JUMP.length ? air[0] + 1 : -1;
				Vec3 spot = base.add(best).add(0, air[0] >= 0 ? JUMP[air[0]] : 0, 0);
				player.teleportTo(player.level(), spot.x, spot.y, spot.z, Set.of(), (float) Math.toDegrees(Math.atan2(best.x, -best.z)), -12, true);
				if (air[0] >= 0) {
					player.setOnGround(false);
				}
			});
			context.waitTick();
		}
		float lost = lost();
		clear();
		return lost;
	}

	protected static boolean threatens(BossEffect e, Vec3 feet, int ahead) {
		int age = e.tickCount + ahead;
		Vec3 way = feet.subtract(e.position());
		return switch (e.effectKind()) {
			// The body itself runs along it.
			case LINE -> e.harmless() ? age > e.delay() - 1 && age < e.delay() + 45 && EffectMath.line(way.x, way.y, way.z, 0.9, e.yaw(), e.length() + 2, e.size()) : e.threatens(feet, 0.4, ahead);
			case FEATHER -> e.burst() < 0 && e.position().add(e.flown(age)).distanceTo(feet.add(0, 0.9, 0)) < 1.6;
			// Its puddle.
			case SPIT -> e.threatens(feet, 0.4, ahead) || age > e.delay() && age < e.delay() + e.length() && way.horizontalDistance() < e.size() + 0.4;
			default -> e.threatens(feet, 0.4, ahead);
		};
	}

	/** Around the spinning shell, which follows. */
	protected boolean danger(Vec3 feet, int ahead) {
		if (boss.fight() instanceof io.github.crystalbound.boss.MorrowickFight fight && fight.moths().stream().anyMatch(at -> at.distanceTo(feet.add(0, 1, 0)) < 2.9 + Math.min(ahead, 10) * 0.1)) {
			return true;
		}
		return boss.move().id().equals("spin") && boss.moveTime(0) < 64
				&& feet.subtract(boss.position()).horizontalDistance() < 4.6 + 0.4 * (Math.clamp(boss.moveTime(0) + ahead - 26, 0, 36) - Math.clamp(boss.moveTime(0) - 26, 0, 36));
	}

	// ---- Fight ----
	protected void fight() {
		turningPoints();
		neverStuck();
		death();
	}

	protected void turningPoints() {
		BossMove big = attackMoves().getLast();
		summon(new Vec3(0, 0, 12), false);
		check(game.getServer().computeOnServer(s -> boss.move().ordinal() == BossMove.AWAKEN && !hit(s, 10)), kind.id() + " cannot be hurt while it awakens");
		check(game.getServer().computeOnServer(s -> boss.getMaxHealth()) == 150 + 17 * kind.level, kind.id() + " has the health of its level");
		until("begins", 300, () -> boss.move().ordinal() > BossMove.DEATH);
		// Far enough below it, because some of them heal with every hit.
		server(s -> boss.setHealth(boss.getMaxHealth() * 0.4F));
		until("roars at half health", 500, () -> boss.move().ordinal() == BossMove.ROAR);
		context.waitTicks(28);
		check(game.getServer().computeOnServer(s -> boss.enraged()), kind.id() + " is enraged");
		if (kind != BossKind.KARKATHEL) {
			until("uses its big attack", 400, () -> boss.move() == big);
		}
		until("is exhausted afterwards", 700, () -> boss.move().helpless());
		context.waitTicks(3);
		// Some have healed up to the next part of the fight, where a hit is cut off.
		server(s -> boss.setHealth(boss.getMaxHealth() * 0.4F));
		// Nobody guards the edge of a fight that no altar has begun, and a blow can throw somebody out.
		server(s -> stand(player(s), new Vec3(0, 0, 10)));
		float tired = game.getServer().computeOnServer(this::damage);
		until("recovers", 120, () -> boss.move().ordinal() == BossMove.IDLE);
		server(s -> boss.setHealth(boss.getMaxHealth() * 0.4F));
		server(s -> stand(player(s), new Vec3(0, 0, 10)));
		float alert = game.getServer().computeOnServer(this::damage);
		check(tired > alert * 1.4F, kind.id() + " takes more damage while exhausted: " + tired + " and " + alert);
		server(s -> boss.setHealth(boss.getMaxHealth() * 0.2F));
		until("uses its big attack again", 1500, () -> boss.move().helpless());
		clear();
	}

	/** On its own against somebody who walks around: every move ends in time, all attacks are used and it stays in its circle. */
	protected void neverStuck() {
		Set<BossMove> seen = new HashSet<>();
		List<String> stuck = new ArrayList<>();
		int[] hits = {0};
		int[] children = {0};
		List<String> when = new ArrayList<>();
		summon(new Vec3(0, 0, 14), false);
		List<BossMove> all = attackMoves().stream().filter(move -> !kind.id().equals("lethewyn") || !move.id().equals("tide")).filter(move -> !move.id().equals("scales")).toList();
		// Tzakuru only weighs somebody who has hit him often. What it does is chance, so it gets some more time if something is missing.
		for (int t = 0; t < 3000 || t < 6000 && !seen.containsAll(all); t++) {
			if (t % 1500 == 1499) {
				// A silent game counts as stuck.
				System.out.println("[crystalbound-test] " + kind.id() + " has used " + when);
			}
			double angle = t * 0.15 / 13;
			double radius = 13 + 9 * Math.sin(t / 150.0);
			int now = t;
			if (t % 3 == 0) {
				server(s -> stand(player(s), new Vec3(Math.cos(angle) * radius, 0, Math.sin(angle) * radius)));
			}
			context.waitTick();
			server(s -> {
				hits[0] += player(s).getHealth() < 1024 ? 1 : 0;
				player(s).setHealth(1024);
				player(s).removeAllEffects();
				// Nobody strikes back here, so mushrooms must not heal her out of it again.
				if (now >= 1200) {
					boss.setHealth(Math.min(boss.getHealth(), boss.getMaxHealth() * 0.45F));
				}
				BossMove move = boss.move();
				if (seen.add(move)) {
					when.add(move.id() + " " + now);
				}
				children[0] = Math.max(children[0], player(s).level().getEntitiesOfClass(Sporeling.class, new AABB(middle).inflate(60), child -> !child.dream()).size());
				if (boss.moveTime(0) > (move.ordinal() == BossMove.IDLE ? 200 : move.length(kind) + 2)) {
					stuck.add(move + " " + boss.moveTime(0));
				}
				if (boss.position().subtract(Vec3.atBottomCenterOf(middle)).horizontalDistance() > 46 || Math.abs(boss.getY() - middle.getY()) > 9) {
					stuck.add(move + " at " + boss.position().subtract(Vec3.atBottomCenterOf(middle)));
				}
			});
		}
		check(stuck.isEmpty(), kind.id() + " never gets stuck: " + stuck.stream().limit(3).toList());
		// Only in her own arena the water can rise. The journey sees it.
		check(seen.containsAll(all), kind.id() + " used everything: " + when + ", hits " + hits[0]);
		check(kind != BossKind.MYCELIA || children[0] >= 2 && children[0] <= 4, "mycelia calls children: " + children[0]);
		clear();
	}

	protected void death() {
		summon(new Vec3(0, 0, 14), false);
		context.waitTicks(awake() + 6);
		server(s -> {
			Progression.set(player(s), PlayerProgress.EMPTY);
			player(s).getInventory().clearContent();
			boss.fight().order(attackMoves().get(1));
		});
		context.waitTicks(22);
		server(s -> check(hit(s, 100_000), kind.id() + " can be killed"));
		check(game.getServer().computeOnServer(s -> Progression.get(player(s)).level()) > 1, kind.id() + " gives experience");
		context.waitTicks(72);
		check(game.getServer().computeOnServer(s -> !boss.isRemoved() && boss.move().ordinal() == BossMove.DEATH && Math.abs(boss.getY() - middle.getY()) < 3), kind.id() + " falls slowly");
		until("is gone", 60, () -> boss.isRemoved());
		server(s -> {
			List<String> left = new ArrayList<>();
			player(s).level().getEntities(EntityTypeTest.forClass(ItemEntity.class), e -> e.distanceToSqr(boss) < 900).forEach(e -> left.add(e.getItem().toString()));
			player(s).getInventory().forEach(stack -> left.add(stack.toString()));
			left.removeIf(text -> text.contains("minecraft:air"));
			// Those of the Nether have no core. A fragment and a relic are luck.
			check(left.size() >= (kind.nether() ? 2 : 3), kind.id() + " leaves something behind: " + left);
			essences(player(s), kind);
		});
		clear();
	}

	/** One kind of essence, as much as the level gives. */
	static void essences(ServerPlayer player, BossKind kind) {
		StoryBoss story = StoryBoss.of(kind);
		Element own = story != null ? story.element : kind.element();
		int[] found = new int[Element.NEUTRAL.ordinal()];
		for (int i = 0; i < found.length; i++) {
			var item = ModItems.essence(Element.values()[i]);
			found[i] = player.getInventory().countItem(item) + player.level().getEntities(EntityTypeTest.forClass(ItemEntity.class), e -> e.getItem().is(item)).stream().mapToInt(e -> e.getItem().getCount()).sum();
		}
		int all = java.util.Arrays.stream(found).sum();
		int most = kind == BossKind.SOLARETH || kind == BossKind.NOCTYRR ? 10 : LootRules.bossEssences(kind.level, 0.99);
		check(all >= LootRules.bossEssences(kind.level, 0) && all <= most && java.util.Arrays.stream(found).filter(n -> n > 0).count() == 1
				&& (own == Element.NEUTRAL || found[own.ordinal()] == all), kind.id() + " leaves essence of " + own + ": " + java.util.Arrays.toString(found));
	}

	// ---- Pictures ----
	/** Somebody else is attacked while the camera stands beside them. Each move in six pictures. */
	protected void pictures() {
		server(s -> player(s).setGameMode(GameType.SPECTATOR));
		FakePlayer[] victim = new FakePlayer[1];
		server(s -> {
			victim[0] = FakePlayer.get(player(s).level());
			victim[0].setGameMode(GameType.SURVIVAL);
			victim[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
		});
		String only = System.getenv().getOrDefault("MOVES", "");
		List<BossMove> moves = kind.moves().stream().filter(move -> move.ordinal() != BossMove.IDLE && (only.isEmpty() || List.of(only.split("\\+")).contains(move.id()))).toList();
		for (boolean enraged : new boolean[] {false, true}) {
			for (BossMove move : moves) {
				boolean usual = move.ordinal() > BossMove.DEATH;
				if (enraged && !usual || move == attackMoves().getLast() && !enraged) {
					continue;
				}
				if (enraged && !System.getenv().getOrDefault("ENRAGED", "").contains(move.id()) && move != attackMoves().getLast()) {
					continue;
				}
				summon(new Vec3(0, 0, 20), enraged, move.ordinal() != BossMove.AWAKEN);
				server(s -> {
					Vec3 spot = Vec3.atBottomCenterOf(middle).add(0, 0, 11);
					victim[0].snapTo(spot.x, spot.y, spot.z);
					victim[0].setHealth(1024);
					player(s).level().addNewPlayer(victim[0]);
					look(player(s), story() ? new Vec3(26, 10, 24) : new Vec3(17, 7, 15), new Vec3(0, story() ? kind.scale * 1.9 : 3.5, 4));
					if (move.ordinal() == BossMove.DEATH) {
						hit(s, 100_000);
					} else if (move.ordinal() != BossMove.AWAKEN) {
						boss.fight().order(move);
					}
				});
				int now = 0;
				for (double part : new double[] {0.15, 0.3, 0.42, 0.54, 0.7, 0.88}) {
					int tick = (int) (move.length(kind) * part);
					context.waitTicks(tick - now);
					now = tick;
					context.takeScreenshot(kind.id() + (enraged ? "_z" : "_") + move.id() + "_" + String.format(Locale.ROOT, "%03d", tick));
				}
				server(s -> player(s).level().removePlayerImmediately(victim[0], Entity.RemovalReason.DISCARDED));
				clear();
			}
		}
		server(s -> player(s).setGameMode(GameType.SURVIVAL));
	}

	protected void look(ServerPlayer player, Vec3 place, Vec3 at) {
		Vec3 spot = Vec3.atBottomCenterOf(middle).add(place);
		Vec3 way = at.subtract(place.add(0, 1.6, 0));
		player.getAbilities().flying = true;
		player.onUpdateAbilities();
		player.teleportTo(player.level(), spot.x, spot.y, spot.z, Set.of(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), true);
	}

	// ---- Altar ----
	/** It waits in its own arena, fights there for a while and then leaves. */
	protected void altar() {
		SigilItem sigil = (SigilItem) ModItems.sigil(kind);
		server(s -> {
			ServerLevel level = s.overworld();
			var arena = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id(sigil.home.id() + "_arena")));
			BlockPos pos = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(arena), BlockPos.ZERO, 100, false).getFirst();
			var chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
			var loading = level.getChunkSource().addTicketAndLoadWithRadius(TicketType.FORCED, chunk.getPos(), 6);
			while (!loading.isDone()) {
				if (!level.getChunkSource().pollTask()) {
					Thread.onSpinWait();
				}
			}
			middle = chunk.getStartForStructure(arena.value()).getPieces().getFirst().getLocatorPosition();
			player(s).teleportTo(level, middle.getX() + 0.5, middle.getY() - 3, middle.getZ() - 14, Set.of(), 0, -10, true);
		});
		until("awakens without being called", 200, () -> !home().getEntitiesOfClass(Boss.class, new AABB(middle).inflate(20), b -> !b.waiting()).isEmpty());
		server(s -> {
			boss = s.overworld().getEntitiesOfClass(Boss.class, new AABB(middle).inflate(20)).getFirst();
			check(boss.bossKind() == kind, "the right boss comes: " + boss.bossKind());
			player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(sigil, 2));
			check(!use(s, middle).consumesAction() && player(s).getMainHandItem().getCount() == 2, "there is only one at a time");
		});
		for (int tick : new int[] {20, 50, 75}) {
			until("altar " + tick, 120, () -> boss.moveTime(0) >= tick);
			context.takeScreenshot(kind.id() + "_altar_" + tick);
		}
		List<String> outside = new ArrayList<>();
		server(s -> boss.setHealth(boss.getMaxHealth() * 0.45F));
		for (int i = 0; i < 900; i++) {
			context.waitTick();
			server(s -> {
				double distance = Math.hypot(boss.getX() - middle.getX() - 0.5, boss.getZ() - middle.getZ() - 0.5);
				if (distance > 46 || Math.abs(boss.getY() - middle.getY()) > 12) {
					outside.add(boss.move() + " " + boss.position());
				}
				player(s).setHealth(1024);
			});
			if (i % 150 == 100) {
				context.takeScreenshot(kind.id() + "_arena_" + i);
			}
		}
		check(outside.isEmpty(), kind.id() + " stays in the arena: " + outside.stream().limit(3).toList());
		int damaged = game.getServer().computeOnServer(s -> boss.fight().wreckage(s.overworld()).size());
		check(damaged > 10, kind.id() + " leaves traces in the arena: " + damaged);
		server(s -> player(s).setGameMode(GameType.SPECTATOR));
		until("leaves when nobody is there", 230, () -> boss.isRemoved());
	}

	protected static InteractionResult use(MinecraftServer server, BlockPos pos) {
		ServerPlayer player = player(server);
		return player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
	}

	// ---- Helpers ----
	protected void summon(Vec3 place, boolean enraged) {
		summon(place, enraged, false);
	}

	/** In the middle, looking to +z. */
	protected void summon(Vec3 place, boolean enraged, boolean awake) {
		server(s -> {
			ServerPlayer player = player(s);
			player.setHealth(1024);
			player.invulnerableTime = 0;
			player.clearFire();
			player.setTicksFrozen(0);
			player.removeAllEffects();
			stand(player, place);
			boss = ModEntities.boss(kind).create(player.level(), EntitySpawnReason.COMMAND);
			boss.snapTo(Vec3.atBottomCenterOf(middle), 0, 0);
			player.level().addFreshEntity(boss);
		});
		context.waitTicks(4);
		if (enraged) {
			// Only the roar itself makes it angry.
			server(s -> boss.fight().order(kind.move(BossMove.ROAR)));
			context.waitTicks(62);
			server(s -> {
				boss.snapTo(Vec3.atBottomCenterOf(middle), 0, 0);
				stand(player(s), place);
			});
		} else if (awake) {
			context.waitTicks(awake() + 6);
			server(s -> boss.fight().order(kind.move(BossMove.IDLE)));
			context.waitTicks(6);
			server(s -> boss.snapTo(Vec3.atBottomCenterOf(middle), 0, 0));
		}
	}

	protected void clear() {
		server(s -> {
			boss.fight().wreckage(player(s).level()).restore(0);
			if (!boss.isRemoved()) {
				boss.discard();
			}
			player(s).level().getEntities(EntityTypeTest.forClass(ItemEntity.class), e -> true).forEach(ItemEntity::discard);
			player(s).level().getEntities(EntityTypeTest.forClass(Sporeling.class), e -> true).forEach(Sporeling::discard);
			player(s).clearFire();
			player(s).removeAllEffects();
		});
		context.waitTicks(3);
	}

	protected void stand(ServerPlayer player, Vec3 place) {
		Vec3 spot = Vec3.atBottomCenterOf(middle).add(place);
		player.teleportTo(player.level(), spot.x, spot.y, spot.z, Set.of(), (float) Math.toDegrees(Math.atan2(place.x, -place.z)), -8, true);
	}

	protected float lost() {
		return 1024 - game.getServer().computeOnServer(s -> player(s).getHealth());
	}

	protected boolean hit(MinecraftServer server, float damage) {
		boss.invulnerableTime = 0;
		if (damage >= 100_000) {
			// No single hit takes more than a tenth.
			boss.setHealth(1);
		}
		return boss.hurtServer(player(server).level(), boss.damageSources().playerAttack(player(server)), damage);
	}

	protected float damage(MinecraftServer server) {
		float before = boss.getHealth();
		if (!hit(server, 8)) {
			System.out.println("[crystalbound-test] no hit: " + kind.id() + " " + boss.move() + " " + before + " of " + boss.getMaxHealth() + ", player " + player(server).position()
					+ " " + player(server).getHealth() + " " + player(server).gameMode() + ", boss " + boss.position() + ", home " + boss.fight().home() + ", within " + boss.fight().within(player(server).position()));
		}
		return before - boss.getHealth();
	}

	protected void server(Consumer<MinecraftServer> task) {
		game.getServer().runOnServer(task::accept);
	}

	protected void until(String what, int ticks, BooleanSupplier condition) {
		for (int i = 0; i < ticks; i++) {
			if (game.getServer().computeOnServer(s -> condition.getAsBoolean())) {
				check(true, kind.id() + " " + what);
				return;
			}
			context.waitTick();
		}
		check(false, kind.id() + " " + what + ", but it is at " + game.getServer().computeOnServer(s -> boss.move()));
	}

	static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static net.minecraft.server.level.ServerLevel home() {
		return net.minecraft.client.Minecraft.getInstance().getSingleplayerServer().overworld();
	}
}
