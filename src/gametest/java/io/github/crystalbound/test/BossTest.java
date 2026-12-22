package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Progression;
import io.github.crystalbound.boss.BossEffect;
import io.github.crystalbound.boss.DragonBoss;
import io.github.crystalbound.boss.DragonKind;
import io.github.crystalbound.boss.DragonMove;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.worldgen.RareBiome;
import java.util.ArrayList;
import java.util.EnumSet;
import java.util.List;
import java.util.Set;
import java.util.function.BooleanSupplier;
import java.util.function.IntFunction;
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
import net.minecraft.util.Mth;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Every move of both dragons, once standing in it and once in the safe place, and the course of a fight. BOSS=0/6 plays only a sixth. */
public class BossTest implements FabricClientGameTest {
	private static final Vec3 PILLAR = new Vec3(0, 0, 25);

	private ClientGameTestContext context;
	private TestSingleplayerContext game;
	private BlockPos middle;
	private DragonBoss dragon;
	/** Blocks changed by the last move. */
	private int damaged;

	@Override
	public void runTest(ClientGameTestContext context) {
		this.context = context;
		List<Runnable> cases = List.of(
				() -> move(DragonKind.SOLARETH, DragonMove.BITE, 15, 40, at(0, 0, 10), at(0, 0, -24)),
				() -> move(DragonKind.SOLARETH, DragonMove.BREATH, 46, 90, at(0, 0, 18), at(0, 0, 4)),
				() -> move(DragonKind.SOLARETH, DragonMove.FEATHERS, 34, 110, at(0, 0, 18), at(0, 0, 30)),
				() -> move(DragonKind.SOLARETH, DragonMove.TAIL_WHIP, 20, 40, at(0, 0, -8), at(0, 0, 13)),
				() -> move(DragonKind.SOLARETH, DragonMove.PILLARS, 108, 135, at(0, 0, 18), null),
				() -> move(DragonKind.SOLARETH, DragonMove.TAKEOFF, 106, 210, at(0, 0, 18), null),
				() -> move(DragonKind.SOLARETH, DragonMove.LAND, 12, 60, at(0, 0, 18), at(0, 2, 18)),
				() -> move(DragonKind.SOLARETH, DragonMove.NOVA, 121, 150, at(0, 0, 18), at(0, 0, 30)),
				() -> move(DragonKind.NOCTYRR, DragonMove.CLAWS, 30, 90, at(0, 0, 9), at(0, 0, -38)),
				() -> move(DragonKind.NOCTYRR, DragonMove.LEAP, 41, 110, at(0, 0, 18), t -> t < 8 ? new Vec3(0, 0, 18) : new Vec3(0, 0, -32)),
				() -> move(DragonKind.NOCTYRR, DragonMove.STORM, 57, 100, at(0, 0, 18), null),
				() -> move(DragonKind.NOCTYRR, DragonMove.LANCE, 35, 90, at(0, 0, 18), null),
				() -> move(DragonKind.NOCTYRR, DragonMove.TAIL_SWEEP, 20, 40, at(0, 0, -8), at(0, 0, 14)),
				() -> move(DragonKind.NOCTYRR, DragonMove.OVERLOAD, 81, 200, at(0, 0, 24), null),
				this::charge,
				this::waves,
				() -> dodge(DragonKind.SOLARETH, DragonMove.PILLARS, 140),
				() -> dodge(DragonKind.NOCTYRR, DragonMove.OVERLOAD, 200),
				() -> turningPoints(DragonKind.SOLARETH),
				() -> turningPoints(DragonKind.NOCTYRR),
				() -> death(DragonKind.SOLARETH),
				() -> death(DragonKind.NOCTYRR),
				() -> targeting(DragonKind.SOLARETH),
				() -> targeting(DragonKind.NOCTYRR),
				this::rules,
				() -> altar(RareBiome.ELDER_GROVE, DragonKind.SOLARETH, ModItems.SUN_SIGIL),
				() -> altar(RareBiome.STORM_REEF, DragonKind.NOCTYRR, ModItems.STORM_SIGIL));
		String[] part = System.getenv().getOrDefault("BOSS", "0/1").split("/");
		int parts = Integer.parseInt(part[1]);
		int own = Integer.parseInt(part[0]);
		// The last two need a real world, all others play on flat ground.
		int flat = cases.size() - 2;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			game = world;
			world.getClientLevel().waitForChunksRender();
			prepare();
			server(s -> {
				ServerPlayer player = player(s);
				middle = player.blockPosition();
				for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-3, 0, (int) PILLAR.z), middle.offset(3, 14, (int) PILLAR.z + 2))) {
					player.level().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
				}
			});
			for (int i = own; i < flat; i += parts) {
				cases.get(i).run();
			}
		}
		for (int i = flat; i < cases.size(); i++) {
			if (i % parts == own) {
				try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).create()) {
					game = world;
					prepare();
					cases.get(i).run();
				}
			}
		}
	}

	private void prepare() {
		// Hundreds of hearts would cover the pictures.
		context.runOnClient(mc -> mc.options.hideGui = true);
		for (String command : new String[] {"difficulty normal", "gamemode survival @a", "time set 5000", "gamerule minecraft:spawn_mobs false", "gamerule minecraft:natural_health_regeneration false",
				"gamerule minecraft:fall_damage false"}) {
			game.getServer().runCommand(command);
		}
		server(s -> {
			ServerPlayer player = player(s);
			player.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
			player.getAttribute(Attributes.KNOCKBACK_RESISTANCE).setBaseValue(1);
			player.setHealth(1024);
		});
	}

	// ---- One move ----
	private static IntFunction<Vec3> at(double x, double y, double z) {
		return t -> new Vec3(x, y, z);
	}

	/** The dragon stands in the middle and looks to +z. Places are relative to it, {@code safe} may depend on the tick. */
	private void move(DragonKind kind, DragonMove move, int photo, int length, IntFunction<Vec3> danger, IntFunction<Vec3> safe) {
		float hurt = play(kind, move, photo, length, danger);
		check(hurt > 0, kind.id() + " " + move.id() + " hurts: " + hurt);
		check(damaged > 0, kind.id() + " " + move.id() + " leaves traces: " + damaged);
		if (safe != null) {
			float spared = play(kind, move, -1, length, safe);
			check(spared == 0, kind.id() + " " + move.id() + " can be avoided: " + spared);
		}
	}

	private float play(DragonKind kind, DragonMove move, int photo, int length, IntFunction<Vec3> place) {
		summon(kind, place.apply(0));
		float before = game.getServer().computeOnServer(s -> player(s).getHealth());
		server(s -> dragon.fight().order(move));
		Vec3[] stood = {place.apply(0)};
		for (int t = 0; t < length; t++) {
			Vec3 spot = place.apply(t);
			if (!spot.equals(stood[0])) {
				stood[0] = spot;
				server(s -> stand(player(s), spot));
			}
			context.waitTick();
			if (t == photo) {
				context.takeScreenshot("boss_" + kind.id() + "_" + move.id());
			}
		}
		float after = game.getServer().computeOnServer(s -> player(s).getHealth());
		damaged = game.getServer().computeOnServer(s -> dragon.fight().wreckage(player(s).level()).size());
		clear();
		return before - after;
	}

	/** Waits until the dragon is there and awake, and the player is unhurt. */
	private void summon(DragonKind kind, Vec3 place) {
		server(s -> {
			ServerPlayer player = player(s);
			player.setHealth(1024);
			player.invulnerableTime = 0;
			stand(player, place);
			dragon = ModEntities.dragon(kind).create(player.level(), EntitySpawnReason.COMMAND);
			dragon.snapTo(Vec3.atBottomCenterOf(middle), 0, 0);
			player.level().addFreshEntity(dragon);
		});
		context.waitTicks(4);
	}

	private void clear() {
		server(s -> {
			// The next move needs flat ground again.
			dragon.fight().wreckage(player(s).level()).restore(0);
			if (!dragon.isRemoved()) {
				dragon.discard();
			}
			player(s).level().getEntities(EntityTypeTest.forClass(ItemEntity.class), e -> true).forEach(ItemEntity::discard);
		});
		context.waitTicks(3);
	}

	/** Puts the player there, looking at the dragon. A place in the air gets a block below it. */
	private void stand(ServerPlayer player, Vec3 place) {
		Vec3 spot = Vec3.atBottomCenterOf(middle).add(place);
		if (place.y > 0) {
			player.level().setBlockAndUpdate(BlockPos.containing(spot).below(), Blocks.STONE.defaultBlockState());
		}
		float yaw = (float) Math.toDegrees(Math.atan2(place.x, -place.z));
		player.teleportTo(player.level(), spot.x, spot.y, spot.z, Set.of(), yaw, -22, true);
	}

	// ---- Charge ----
	private void charge() {
		// Straight into the pillar, with the player in front of it.
		float hurt = play(DragonKind.NOCTYRR, DragonMove.CHARGE_START, 46, 0, at(0, 0, 20));
		check(hurt == 0, "nothing happens before the charge");
		summon(DragonKind.NOCTYRR, new Vec3(0, 0, 20));
		server(s -> dragon.fight().order(DragonMove.CHARGE_START));
		context.waitTicks(38);
		context.takeScreenshot("boss_noctyrr_charge");
		until("a pillar stuns noctyrr", 40, () -> dragon.move() == DragonMove.STUNNED);
		check(game.getServer().computeOnServer(s -> player(s).getHealth()) < 1024, "the charge hurts");
		context.waitTicks(10);
		context.takeScreenshot("boss_noctyrr_stunned");
		clear();
		// To the other side nothing is in the way. The player steps aside after the warning.
		summon(DragonKind.NOCTYRR, new Vec3(0, 0, -20));
		server(s -> dragon.fight().order(DragonMove.CHARGE_START));
		context.waitTicks(18);
		server(s -> stand(player(s), new Vec3(12, 0, -20)));
		until("without a pillar noctyrr skids", 90, () -> dragon.move() == DragonMove.SKID);
		check(game.getServer().computeOnServer(s -> player(s).getHealth()) == 1024, "the charge can be avoided");
		clear();
	}

	// ---- Dodging ----
	/** A player who sees the marks and never runs faster than a sprint has to get through without a scratch. */
	private void dodge(DragonKind kind, DragonMove move, int length) {
		Vec3 start = new Vec3(0, 0, 17);
		summon(kind, start);
		server(s -> dragon.fight().order(move));
		Vec3[] at = {start};
		int[] close = {0};
		for (int t = 0; t < length; t++) {
			server(s -> {
				List<BossEffect> effects = player(s).level().getEntitiesOfClass(BossEffect.class, new AABB(middle).inflate(80));
				Vec3 base = Vec3.atBottomCenterOf(middle);
				Vec3 best = at[0];
				double most = -1;
				for (int way = -1; way < 24; way++) {
					double angle = Math.PI * 2 * way / 24;
					Vec3 step = way < 0 ? Vec3.ZERO : new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(0.27);
					int safe = 0;
					while (safe < 26 && threatened(effects, base.add(at[0]).add(step.scale(Math.min(safe + 1, 20))), safe + 1) == 0) {
						safe++;
					}
					// If two ways are equally good, the one that stays on the ring around the dragon.
					double score = safe - Math.abs(at[0].add(step.scale(10)).horizontalDistance() - 15) * 0.05;
					if (score > most) {
						most = score;
						best = at[0].add(step);
					}
				}
				close[0] += most < 20 ? 1 : 0;
				at[0] = best;
				Vec3 spot = base.add(best);
				player(s).teleportTo(player(s).level(), spot.x, spot.y, spot.z, Set.of(), (float) Math.toDegrees(Math.atan2(best.x, -best.z)), -12, true);
			});
			context.waitTick();
			if (move == DragonMove.OVERLOAD ? t == 148 : t == 72 || t == 87 || t == 107) {
				context.takeScreenshot("boss_" + kind.id() + "_" + move.id() + "_dodged_" + t);
			}
		}
		float lost = 1024 - game.getServer().computeOnServer(s -> player(s).getHealth());
		clear();
		check(lost == 0, kind.id() + " " + move.id() + " can be dodged on foot: " + lost + ", close calls: " + close[0]);
	}

	private static int threatened(List<BossEffect> effects, Vec3 feet, int ahead) {
		return (int) effects.stream().filter(e -> e.threatens(feet, 0.35, ahead)).count();
	}

	// ---- Waves ----
	/** With the real jump key: every wave hurts who stands still and spares who jumps, also inside a crater. */
	private void waves() {
		check(wave(false, 0.8F, 20, 0) > 0, "a wave hurts");
		check(wave(true, 0.8F, 20, 0) == 0, "a jump clears the wave");
		check(wave(false, 0.8F, 20, 2) > 0, "a wave hurts in a crater");
		check(wave(true, 0.8F, 20, 2) == 0, "a jump clears the wave in a crater");
		check(wave(true, 0.6F, 20, 0) == 0, "a jump clears the slow wave of a blow");
		// The waves of the real moves, from outside of their marked circles.
		for (DragonMove move : new DragonMove[] {DragonMove.CLAWS, DragonMove.LEAP}) {
			check(play(DragonKind.NOCTYRR, move, -1, 100, at(0, 0, move == DragonMove.LEAP ? -16 : -9)) > 0, move.id() + " sends out waves");
		}
		check(play(DragonKind.SOLARETH, DragonMove.BITE, -1, 60, at(6.5, 0, 8.5)) > 0, "bite sends out a wave");
	}

	private float wave(boolean jump, float speed, float reach, int deep) {
		int distance = 12;
		summon(DragonKind.NOCTYRR, new Vec3(0, 0, distance));
		server(s -> {
			// One move that does nothing, and a pit under the player.
			dragon.fight().order(DragonMove.IDLE);
			for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-2, -deep, distance - 2), middle.offset(2, -1, distance + 2))) {
				if (deep > 0) {
					player(s).level().setBlockAndUpdate(pos, Blocks.AIR.defaultBlockState());
				}
			}
			if (deep > 0) {
				for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-2, -deep - 1, distance - 2), middle.offset(2, -deep - 1, distance + 2))) {
					player(s).level().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
				}
			}
		});
		context.waitTicks(15);
		float before = game.getServer().computeOnServer(s -> player(s).getHealth());
		server(s -> BossEffect.ring(dragon, Vec3.atBottomCenterOf(middle), speed, reach, 10, 20));
		context.waitTicks((int) (10 + distance / speed) - 5);
		if (jump) {
			context.getInput().holdKeyFor(options -> options.keyJump, 2);
			context.waitTicks(23);
		} else {
			context.waitTicks(25);
		}
		float after = game.getServer().computeOnServer(s -> player(s).getHealth());
		server(s -> {
			for (BlockPos pos : BlockPos.betweenClosed(middle.offset(-2, -deep, distance - 2), middle.offset(2, -1, distance + 2))) {
				if (deep > 0) {
					player(s).level().setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
				}
			}
		});
		clear();
		return before - after;
	}

	// ---- Whom it attacks ----
	/** A free fight without orders: from all sides, with a runner, with players who must not be attacked and with companions. */
	private void targeting(DragonKind kind) {
		summon(kind, new Vec3(0, 0, 18));
		until(kind.id() + " awakens", 200, () -> dragon.move().ordinal() > DragonMove.STAGGER.ordinal());
		for (Vec3 side : new Vec3[] {new Vec3(0, 0, 18), new Vec3(18, 0, 0), new Vec3(0, 0, -18), new Vec3(-18, 0, 0)}) {
			check(fight(260, t -> side) > 0, kind.id() + " hits a player at " + side);
		}
		// Around the middle at the speed of a sprint.
		aims.clear();
		float run = fight(700, t -> new Vec3(Math.cos(t * 0.27 / 16) * 16, 0, Math.sin(t * 0.27 / 16) * 16));
		// Running is the way to dodge, so not every attack hits. But every one has to be meant for the runner.
		check(aims.size() >= 3 && aims.stream().allMatch(a -> a.endsWith("ok")), kind.id() + " aims at a runner: " + aims + ", damage " + run);

		server(s -> player(s).setGameMode(GameType.CREATIVE));
		until(kind.id() + " calms down", 500, () -> dragon.move() == DragonMove.IDLE);
		context.waitTicks(20);
		boolean[] calm = {true};
		for (int t = 0; t < 150; t++) {
			context.waitTick();
			server(s -> calm[0] &= dragon.move() == DragonMove.IDLE);
		}
		check(calm[0], kind.id() + " does not attack in creative mode");

		// A second player in survival mode, on the other side.
		FakePlayer[] second = new FakePlayer[1];
		server(s -> {
			stand(player(s), new Vec3(-20, 0, 0));
			second[0] = FakePlayer.get(player(s).level());
			second[0].setGameMode(GameType.SURVIVAL);
			Vec3 spot = Vec3.atBottomCenterOf(middle).add(20, 0, 0);
			second[0].snapTo(spot.x, spot.y, spot.z);
			player(s).level().addNewPlayer(second[0]);
		});
		until(kind.id() + " attacks the second player", 200, () -> dragon.move() != DragonMove.IDLE);
		String aim = game.getServer().computeOnServer(s -> aim(second[0]));
		check(aim.endsWith("ok"), kind.id() + " aims at the second player: " + aim);
		server(s -> {
			player(s).level().removePlayerImmediately(second[0], Entity.RemovalReason.DISCARDED);
			player(s).setGameMode(GameType.SURVIVAL);
		});
		check(fight(300, t -> new Vec3(-20, 0, 0)) > 0, kind.id() + " turns to the first player when the second is gone");

		// A companion helps and gets hit, a wild creature next to it does not.
		PalEntity[] pals = new PalEntity[2];
		float[] health = new float[1];
		Set<String> wild = new java.util.TreeSet<>();
		server(s -> {
			for (int i = 0; i < 2; i++) {
				pals[i] = ModEntities.MOSSBUCK.spawn(player(s).level(), BlockPos.containing(dragon.position()).offset(i * 2 - 1, 0, 7), EntitySpawnReason.COMMAND);
				pals[i].getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
				pals[i].setHealth(1024);
			}
			pals[1].setNoAi(true);
			pals[0].tame(player(s));
			hit(s, 1);
		});
		int[] helped = {0};
		for (int t = 0; t < 600; t++) {
			context.waitTick();
			server(s -> {
				player(s).setHealth(1024);
				helped[0] += dragon.getLastHurtByMob() == pals[0] ? 1 : 0;
				if (pals[1].getLastDamageSource() != null) {
					wild.add(pals[1].getLastDamageSource().getMsgId() + (pals[1].getLastDamageSource().getEntity() == dragon ? " by the dragon" : ""));
				}
				if (s.getTickCount() % 20 == 0) {
					// Close to the dragon, where the wild one gets into the attacks too.
					Vec3 spot = dragon.position().add(0, 0, 8);
					pals[1].setPos(spot.x, pals[0].getY(), spot.z);
				}
			});
		}
		server(s -> {
			health[0] = pals[0].getHealth();
			pals[0].discard();
			pals[1].discard();
		});
		clear();
		check(helped[0] > 0, "a companion attacks " + kind.id());
		check(health[0] < 1024, kind.id() + " also hits companions: " + (1024 - health[0]));
		check(wild.stream().noneMatch(source -> source.endsWith("dragon")), kind.id() + " spares wild creatures, other damage: " + wild);
	}

	/** The attack that has just begun, by how many degrees it looks past somebody and how far away they are. The tail is for those behind, and inside the dragon there is no direction. */
	private String aim(Entity whom) {
		double yaw = Math.toDegrees(Math.atan2(dragon.getX() - whom.getX(), whom.getZ() - dragon.getZ()));
		double off = Math.abs(Mth.wrapDegrees(yaw - dragon.getYRot()));
		double distance = dragon.position().subtract(whom.position()).horizontalDistance();
		boolean tail = (dragon.move() == DragonMove.TAIL_WHIP || dragon.move() == DragonMove.TAIL_SWEEP) && distance < 15;
		return dragon.move() + " " + Math.round(off) + " degrees " + Math.round(distance) + " blocks " + (off < 30 || tail || distance < 3 ? "ok" : "missed");
	}

	/** Every attack that began after a pause during {@link #fight}, and whether it was towards the player. */
	private final List<String> aims = new ArrayList<>();

	/** Lets the dragon do what it wants. Returns the lost health. */
	private float fight(int ticks, IntFunction<Vec3> place) {
		DragonMove[] before = {null};
		server(s -> player(s).setHealth(1024));
		for (int t = 0; t < ticks; t++) {
			Vec3 spot = place.apply(t);
			if (t == 0 || !spot.equals(place.apply(t - 1))) {
				server(s -> stand(player(s), spot));
			}
			context.waitTick();
			server(s -> {
				DragonMove move = dragon.move();
				if (before[0] == DragonMove.IDLE && move != DragonMove.IDLE) {
					aims.add(aim(player(s)));
				}
				before[0] = move;
			});
		}
		return 1024 - game.getServer().computeOnServer(s -> player(s).getHealth());
	}

	// ---- Several players, death in the air, late guests ----
	private void rules() {
		summon(DragonKind.SOLARETH, new Vec3(0, 0, 18));
		context.waitTicks(110);
		server(s -> {
			FakePlayer friend = FakePlayer.get(player(s).level());
			dragon.fight().order(DragonMove.IDLE);
			check(hurtBy(player(s), 10) > 0, "a first hit counts");
			check(hurtBy(friend, 10) > 0, "the hit of a friend right after it counts too");
			check(hurtBy(player(s), 10) == 0, "nobody can hit twice at once");
			check(hurtBy(friend, 10) == 0, "a friend cannot either");
			dragon.fight().order(DragonMove.PILLARS);
		});
		// Far away and back in the middle of the attack.
		server(s -> ((ServerLevel) dragon.level()).setChunkForced(middle.getX() >> 4, middle.getZ() >> 4, true));
		context.waitTicks(45);
		server(s -> stand(player(s), new Vec3(0, 0, 600)));
		context.waitTicks(25);
		check(context.computeOnClient(mc -> dragons(mc).isEmpty()), "the dragon is out of sight");
		server(s -> stand(player(s), new Vec3(0, 0, 40)));
		for (int t = 0; t < 40 && context.computeOnClient(mc -> dragons(mc).isEmpty()); t++) {
			context.waitTick();
		}
		context.waitTicks(3);
		float real = game.getServer().computeOnServer(s -> dragon.moveTime(0));
		DragonMove move = game.getServer().computeOnServer(s -> dragon.move());
		float seen = context.computeOnClient(mc -> dragons(mc).getFirst().move() == move ? dragons(mc).getFirst().moveTime(0) : -99);
		check(move == DragonMove.PILLARS && Math.abs(real - seen) < 8, "a late guest sees the move as far as it is: " + seen + " of " + real);
		int effects = context.computeOnClient(mc -> {
			int late = 0;
			for (Entity e : mc.level.entitiesForRendering()) {
				late += e instanceof BossEffect && e.tickCount > 12 ? 1 : 0;
			}
			return late;
		});
		check(effects > 0, "a late guest sees the pillars as far as they are: " + effects);
		server(s -> ((ServerLevel) dragon.level()).setChunkForced(middle.getX() >> 4, middle.getZ() >> 4, false));
		clear();

		summon(DragonKind.SOLARETH, new Vec3(0, 0, 18));
		context.waitTicks(110);
		server(s -> dragon.fight().order(DragonMove.NOVA));
		context.waitTicks(40);
		double high = game.getServer().computeOnServer(s -> dragon.getY() - middle.getY());
		check(high > 5, "it flies: " + high);
		server(s -> hit(s, 100_000));
		context.waitTicks(60);
		double low = game.getServer().computeOnServer(s -> dragon.getY() - middle.getY());
		check(low < 1, "a dragon killed in the air falls down: " + low);
		clear();
	}

	private static List<DragonBoss> dragons(net.minecraft.client.Minecraft mc) {
		List<DragonBoss> found = new ArrayList<>();
		for (Entity e : mc.level.entitiesForRendering()) {
			if (e instanceof DragonBoss boss) {
				found.add(boss);
			}
		}
		return found;
	}

	private float hurtBy(ServerPlayer player, float damage) {
		float before = dragon.getHealth();
		dragon.hurtServer(player.level(), dragon.damageSources().playerAttack(player), damage);
		return before - dragon.getHealth();
	}

	// ---- Course of a fight ----
	private void turningPoints(DragonKind kind) {
		boolean sun = kind == DragonKind.SOLARETH;
		summon(kind, new Vec3(0, 0, 14));
		check(game.getServer().computeOnServer(s -> dragon.move() == DragonMove.AWAKEN && !hit(s, 10)), kind.id() + " cannot be hurt while it awakens");
		context.waitTicks(74);
		context.takeScreenshot("boss_" + kind.id() + "_awaken");
		until(kind.id() + " attacks on its own", 220, () -> dragon.move().ordinal() > DragonMove.STAGGER.ordinal());
		check(game.getServer().computeOnServer(s -> !dragon.hurtServer(player(s).level(), dragon.damageSources().lava(), 10)), kind.id() + " is only hurt by the living");
		check(!game.getServer().computeOnServer(s -> dragon.enraged()), kind.id() + " is calm at first");
		server(s -> dragon.setHealth(480));
		until(kind.id() + " roars at half health", 500, () -> dragon.move() == DragonMove.ROAR);
		context.waitTicks(28);
		context.takeScreenshot("boss_" + kind.id() + "_roar");
		check(game.getServer().computeOnServer(s -> dragon.enraged()), kind.id() + " is enraged");
		until(kind.id() + " uses its big attack", 400, () -> dragon.move() == (sun ? DragonMove.NOVA : DragonMove.OVERLOAD));
		until(kind.id() + " is exhausted afterwards", 300, () -> dragon.move() == (sun ? DragonMove.STAGGER : DragonMove.STUNNED));
		float tired = game.getServer().computeOnServer(s -> damage(s));
		context.waitTicks(20);
		context.takeScreenshot("boss_" + kind.id() + "_exhausted");
		until(kind.id() + " recovers", 120, () -> dragon.move() == DragonMove.IDLE);
		float alert = game.getServer().computeOnServer(s -> damage(s));
		check(tired > alert * 1.4F, kind.id() + " takes more damage while exhausted: " + tired + " and " + alert);
		server(s -> dragon.setHealth(200));
		until(kind.id() + " uses its big attack again", 900, () -> dragon.move() == (sun ? DragonMove.NOVA : DragonMove.OVERLOAD));
		clear();
	}

	private boolean hit(MinecraftServer server, float damage) {
		dragon.invulnerableTime = 0;
		return dragon.hurtServer(player(server).level(), dragon.damageSources().playerAttack(player(server)), damage);
	}

	private float damage(MinecraftServer server) {
		float before = dragon.getHealth();
		hit(server, 40);
		return before - dragon.getHealth();
	}

	private void death(DragonKind kind) {
		summon(kind, new Vec3(0, 0, 14));
		context.waitTicks(110);
		int before = game.getServer().computeOnServer(s -> {
			Progression.set(player(s), PlayerProgress.EMPTY);
			return Progression.get(player(s)).level();
		});
		server(s -> check(hit(s, 100_000), kind.id() + " can be killed"));
		check(game.getServer().computeOnServer(s -> Progression.get(player(s)).level()) > before, kind.id() + " gives experience");
		context.waitTicks(70);
		context.takeScreenshot("boss_" + kind.id() + "_death");
		check(game.getServer().computeOnServer(s -> !dragon.isRemoved() && dragon.move() == DragonMove.DEATH), kind.id() + " falls slowly");
		until(kind.id() + " is gone", 60, () -> dragon.isRemoved());
		server(s -> {
			for (Item item : new Item[] {Items.DIAMOND, ModItems.IRON_CRYSTAL, Items.NETHERITE_INGOT}) {
				boolean dropped = player(s).level().getEntities(EntityTypeTest.forClass(ItemEntity.class), e -> e.getItem().is(item)).size()
						+ player(s).getInventory().countItem(item) > 0;
				check(dropped, kind.id() + " drops " + item);
			}
		});
		clear();
	}

	// ---- Altar ----
	private void altar(RareBiome biome, DragonKind kind, Item sigil) {
		server(s -> {
			ServerLevel level = s.overworld();
			var arena = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id(biome.id() + "_arena")));
			BlockPos pos = level.getChunkSource().getGenerator().findNearestMapStructure(level, HolderSet.direct(arena), BlockPos.ZERO, 100, false).getFirst();
			var chunk = level.getChunk(pos.getX() >> 4, pos.getZ() >> 4);
			var loading = level.getChunkSource().addTicketAndLoadWithRadius(TicketType.FORCED, chunk.getPos(), 6);
			while (!loading.isDone()) {
				if (!level.getChunkSource().pollTask()) {
					Thread.onSpinWait();
				}
			}
			middle = chunk.getStartForStructure(arena.value()).getPieces().getFirst().getLocatorPosition();
			ServerPlayer player = player(s);
			player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(sigil, 2));
			player.teleportTo(level, middle.getX() + 0.5, middle.getY() - 3, middle.getZ() - 14, Set.of(), 0, -10, true);
		});
		context.waitTicks(60);
		server(s -> {
			check(!use(s, middle.offset(12, -4, 0)).consumesAction(), "the " + sigil + " needs the altar");
			check(use(s, middle).consumesAction(), "the " + sigil + " works on the altar");
			check(player(s).getMainHandItem().getCount() == 1, "the sigil is used up");
			check(!use(s, middle).consumesAction(), "there is only one dragon at a time");
			dragon = s.overworld().getEntitiesOfClass(DragonBoss.class, new AABB(middle).inflate(20)).getFirst();
			check(dragon.kind() == kind, kind.id() + " appears");
		});
		context.waitTicks(76);
		context.takeScreenshot("boss_" + kind.id() + "_altar");
		// A whole fight in the arena, in which the dragon has to stay on the fighting ground.
		Set<DragonMove> seen = EnumSet.noneOf(DragonMove.class);
		List<String> outside = new ArrayList<>();
		server(s -> dragon.setHealth(500));
		for (int i = 0; i < 900; i++) {
			context.waitTick();
			server(s -> {
				seen.add(dragon.move());
				double distance = Math.hypot(dragon.getX() - middle.getX() - 0.5, dragon.getZ() - middle.getZ() - 0.5);
				if (distance > 46 || dragon.getY() < middle.getY() - 3.1 || dragon.getY() > middle.getY() + 14) {
					outside.add(dragon.move() + " " + dragon.position());
				}
				player(s).setHealth(1024);
			});
		}
		context.takeScreenshot("boss_" + kind.id() + "_arena");
		check(outside.isEmpty(), kind.id() + " stays in the arena: " + outside.stream().limit(3).toList());
		check(seen.size() >= 6, kind.id() + " used " + seen);
		check(game.getServer().computeOnServer(s -> dragon.fight().wreckage(s.overworld()).size()) > 100, kind.id() + " destroys the arena");
		check(game.getServer().computeOnServer(s -> s.overworld().getBlockState(middle).is(biome.arena.trim())), "the altar stays whole");
		if (kind == DragonKind.NOCTYRR) {
			breakPillar(biome);
		}
		server(s -> player(s).setGameMode(GameType.SPECTATOR));
		until(kind.id() + " leaves when nobody is there", 230, () -> dragon.isRemoved());
		server(s -> check(!s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(3), e -> e.getItem().is(sigil)).isEmpty(), "the sigil lies on the altar again"));
		// The damage stays until the next dragon awakens.
		check(game.getServer().computeOnServer(s -> dragon.fight().wreckage(s.overworld()).size()) > 100, "the arena stays destroyed");
		server(s -> {
			player(s).setGameMode(GameType.SURVIVAL);
			player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(sigil, 1));
			check(use(s, middle).consumesAction(), "the dragon can be called again");
			dragon = s.overworld().getEntitiesOfClass(DragonBoss.class, new AABB(middle).inflate(20)).getFirst();
		});
		until("the arena repairs itself", 90, () -> dragon.move() == DragonMove.AWAKEN && dragon.fight().wreckage((ServerLevel) dragon.level()).size() == 0);
	}

	/** Runs from the altar towards the player in front of a pillar. */
	private void breakPillar(RareBiome biome) {
		double angle = Math.PI * 2 * 0.5 / 8;
		Vec3 way = new Vec3(Math.cos(angle), 0, Math.sin(angle));
		BlockPos pillar = BlockPos.containing(Vec3.atCenterOf(middle).add(way.scale(37)));
		server(s -> {
			dragon.fight().wreckage(s.overworld()).restore(0);
			Vec3 start = Vec3.atBottomCenterOf(middle.below(3)).add(way.scale(12));
			dragon.setPos(start);
			dragon.setYRot((float) Math.toDegrees(Math.atan2(-way.x, way.z)));
			Vec3 spot = Vec3.atBottomCenterOf(middle.below(3)).add(way.scale(31));
			player(s).teleportTo(s.overworld(), spot.x, spot.y, spot.z, Set.of(), 0, 0, true);
			check(!s.overworld().getBlockState(pillar).isAir(), "a pillar stands there");
			dragon.fight().order(DragonMove.CHARGE_START);
		});
		until("the pillar stops noctyrr", 90, () -> dragon.move() == DragonMove.STUNNED);
		check(game.getServer().computeOnServer(s -> s.overworld().getBlockState(pillar).isAir()), "the pillar breaks");
	}


	private static InteractionResult use(MinecraftServer server, BlockPos pos) {
		ServerPlayer player = player(server);
		return player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND,
				new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
	}

	// ---- Helpers ----
	private interface Task {
		void run(MinecraftServer server);
	}

	private void server(Task task) {
		game.getServer().runOnServer(task::run);
	}

	private void until(String what, int ticks, BooleanSupplier condition) {
		for (int i = 0; i < ticks; i++) {
			if (game.getServer().computeOnServer(s -> condition.getAsBoolean())) {
				check(true, what);
				return;
			}
			context.waitTick();
		}
		DragonMove move = game.getServer().computeOnServer(s -> dragon.move());
		check(false, what + ", but it is at " + move);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
