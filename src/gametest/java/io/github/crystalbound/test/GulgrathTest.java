package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Progression;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossDamage;
import io.github.crystalbound.boss.BossEffect;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.GulgrathBoss;
import io.github.crystalbound.boss.GulgrathMove;
import io.github.crystalbound.core.PlayerProgress;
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
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Every attack of Gulgrath, once standing still and once doing what the mark asks for, and the course of a fight. GULGRATH=pictures, attacks, fight or altar plays only that part. */
public class GulgrathTest implements FabricClientGameTest {
	/** Health of a player at level 5 without armour is 20 to 28, so nothing may kill at once. */
	private static final float MOST = 10;

	private ClientGameTestContext context;
	private TestSingleplayerContext game;
	private BlockPos middle;
	private GulgrathBoss boss;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		String part = System.getenv().getOrDefault("GULGRATH", "all");
		if (!part.equals("altar")) {
			try (TestSingleplayerContext world = context.worldBuilder().create()) {
				game = world;
				world.getClientLevel().waitForChunksRender();
				prepare();
				server(s -> middle = player(s).blockPosition());
				if (part.equals("all") || part.equals("attacks")) {
					chomp();
					tongue();
					slam();
					spit();
					erupt();
				}
				if (part.equals("all") || part.equals("fight")) {
					targeting();
					turningPoints();
					neverStuck();
					death();
				}
				if (part.equals("all") || part.equals("pictures")) {
					pictures();
				}
			}
		}
		if (part.equals("all") || part.equals("altar")) {
			try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).create()) {
				game = world;
				prepare();
				altar();
			}
		}
	}

	private void prepare() {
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

	// ---- Attacks ----
	private void chomp() {
		blow("chomp", play(GulgrathMove.CHOMP, 38, at(0, 0, 6)));
		check(play(GulgrathMove.CHOMP, 38, t -> t < 5 ? new Vec3(0, 0, 6) : new Vec3(0, 0, 11)) == 0, "stepping back avoids the chomp");
		check(play(GulgrathMove.CHOMP, 38, t -> t < 5 ? new Vec3(0, 0, 6) : new Vec3(5, 0, 6)) == 0, "stepping aside avoids the chomp");
	}

	private void tongue() {
		for (int distance : new int[] {8, 14, 19}) {
			summon(new Vec3(0, 0, distance));
			server(s -> boss.fight().order(GulgrathMove.TONGUE));
			context.waitTicks(30);
			float lost = lost();
			blow("tongue at " + distance, lost);
			context.waitTicks(14);
			double left = game.getServer().computeOnServer(s -> player(s).position().subtract(boss.position()).horizontalDistance());
			check(left < 8, "the tongue pulls somebody at " + distance + " to the mouth: " + left);
			until("the maw snaps at its catch", 30, () -> boss.move() == GulgrathMove.CHOMP);
			context.waitTicks(30);
			check(lost() > lost, "the maw bites who stays there: " + lost());
			clear();
		}
		check(play(GulgrathMove.TONGUE, 58, t -> t < 7 ? new Vec3(0, 0, 14) : new Vec3(2.5, 0, 14)) == 0, "a step aside avoids the tongue");
		// Whoever was caught can still run.
		summon(new Vec3(0, 0, 14));
		server(s -> boss.fight().order(GulgrathMove.TONGUE));
		until("the maw follows the tongue", 90, () -> boss.move() == GulgrathMove.CHOMP);
		context.waitTicks(4);
		float lost = lost();
		Vec3[] at = {game.getServer().computeOnServer(s -> player(s).position().subtract(Vec3.atBottomCenterOf(middle)))};
		for (int t = 0; t < 30; t++) {
			at[0] = at[0].add(0, 0, 0.27);
			server(s -> stand(player(s), at[0]));
			context.waitTick();
		}
		check(lost() == lost, "a sprint saves the catch from the maw");
		clear();
	}

	private void slam() {
		blow("slam", play(GulgrathMove.SLAM, 68, at(0, 0, 12)));
		blow("slam at somebody below it", play(GulgrathMove.SLAM, 68, at(0, 0, 3)));
		blow("slam at somebody behind it", play(GulgrathMove.SLAM, 68, at(0, 0, -12)));
		wave(GulgrathMove.SLAM, 37);
	}

	/** Leaves the circle of a blow. Whoever then stands still is hit by the wave, whoever jumps is not. */
	private void wave(GulgrathMove move, int lands) {
		for (boolean jump : new boolean[] {false, true}) {
			summon(new Vec3(0, 0, 12));
			server(s -> boss.fight().order(move));
			context.waitTicks(14);
			server(s -> stand(player(s), new Vec3(0, 0, 22)));
			context.waitTicks(lands - 14);
			check(lost() == 0, "outside of the circle nothing happens yet");
			for (int t = 0; t < 40; t++) {
				boolean near = game.getServer().computeOnServer(s -> player(s).level().getEntitiesOfClass(BossEffect.class, new AABB(middle).inflate(60),
						e -> e.effectKind() == BossEffect.Kind.RING && Math.abs(e.position().subtract(player(s).position()).horizontalDistance() - e.waveRadius(e.tickCount) - 2.6) < 0.4).size() > 0);
				if (jump && near) {
					context.getInput().holdKeyFor(options -> options.keyJump, 2);
					t += 2;
				}
				context.waitTick();
			}
			float lost = lost();
			check(jump ? lost == 0 : lost > 0 && lost < MOST, (jump ? "a jump clears" : "nobody just stands in") + " the wave of " + move.id() + ": " + lost);
			clear();
		}
	}

	private void spit() {
		blow("spit", play(GulgrathMove.SPIT, 60, at(0, 0, 16)));
		check(play(GulgrathMove.SPIT, 100, t -> new Vec3(Math.sin(t * 0.21 / 16) * 16, 0, Math.cos(t * 0.21 / 16) * 16)) == 0, "whoever keeps walking is not hit by mud");
		// The puddle holds back whoever walks through it.
		summon(new Vec3(0, 0, 16));
		server(s -> boss.fight().order(GulgrathMove.SPIT));
		context.waitTicks(58);
		check(game.getServer().computeOnServer(s -> player(s).hasEffect(MobEffects.SLOWNESS)), "a puddle slows");
		clear();
	}

	private void erupt() {
		summon(new Vec3(0, 0, 16));
		server(s -> boss.fight().order(GulgrathMove.BURROW));
		until("gulgrath digs under its target", 160, () -> boss.move() == GulgrathMove.ERUPT);
		context.waitTicks(3);
		check(marks(true) == 1, "the mark of the big attack is red");
		context.waitTicks(28);
		blow("erupt", lost());
		check(game.getServer().computeOnServer(s -> player(s).getLastDamageSource() instanceof BossDamage damage && damage.unblockable()), "its damage says that it cannot be blocked");
		until("gulgrath is back on the ground", 60, () -> boss.move() == GulgrathMove.IDLE && Math.abs(boss.getY() - middle.getY()) < 2.2);
		clear();

		for (boolean jump : new boolean[] {false, true}) {
			summon(new Vec3(0, 0, 16));
			server(s -> boss.fight().order(GulgrathMove.BURROW));
			until("gulgrath digs once more", 160, () -> boss.move() == GulgrathMove.ERUPT);
			context.waitTicks(3);
			Vec3 away = game.getServer().computeOnServer(s -> boss.position().subtract(Vec3.atBottomCenterOf(middle)).multiply(1, 0, 1).add(0, 0, 8));
			server(s -> stand(player(s), away));
			context.waitTicks(40);
			check(lost() == 0, "leaving the red circle avoids the big attack");
			for (int t = 0; t < 32; t++) {
				boolean near = jump && game.getServer().computeOnServer(s -> !player(s).level().getEntitiesOfClass(BossEffect.class, new AABB(middle).inflate(60),
						e -> e.effectKind() == BossEffect.Kind.RING && Math.abs(e.position().subtract(player(s).position()).horizontalDistance() - e.waveRadius(e.tickCount) - 2.6) < 0.4).isEmpty());
				if (near) {
					context.getInput().holdKeyFor(options -> options.keyJump, 2);
					t += 2;
				}
				context.waitTick();
			}
			check(jump ? lost() == 0 : lost() > 0, (jump ? "a jump clears" : "nobody just stands in") + " the wave of the landing: " + lost());
			clear();
		}
	}

	private int marks(boolean unblockable) {
		return game.getServer().computeOnServer(s -> player(s).level().getEntitiesOfClass(BossEffect.class, new AABB(middle).inflate(60), e -> e.unblockable() == unblockable && !e.harmless()).size());
	}

	private void blow(String what, float lost) {
		check(lost > 0 && lost <= MOST + 4, what + " hurts, but does not kill at level 5: " + lost);
	}

	private static IntFunction<Vec3> at(double x, double y, double z) {
		return t -> new Vec3(x, y, z);
	}

	/** Gulgrath stands in the middle and looks to +z. Returns the lost health. */
	private float play(GulgrathMove move, int length, IntFunction<Vec3> place) {
		summon(place.apply(0));
		server(s -> boss.fight().order(move));
		for (int t = 0; t < length; t++) {
			Vec3 spot = place.apply(t);
			if (t > 0 && !spot.equals(place.apply(t - 1))) {
				server(s -> stand(player(s), spot));
			}
			context.waitTick();
		}
		float lost = lost();
		int damaged = game.getServer().computeOnServer(s -> boss.fight().wreckage(player(s).level()).size());
		check(damaged > 0, move.id() + " leaves traces: " + damaged);
		clear();
		return lost;
	}

	private float lost() {
		return 1024 - game.getServer().computeOnServer(s -> player(s).getHealth());
	}

	// ---- Fight ----
	private final List<String> aims = new ArrayList<>();

	private void targeting() {
		summon(new Vec3(0, 0, 14));
		check(game.getServer().computeOnServer(s -> boss.move() == GulgrathMove.AWAKEN && !hit(s, 10)), "gulgrath cannot be hurt while it awakens");
		until("gulgrath attacks on its own", 220, () -> boss.move().ordinal() > GulgrathMove.DEATH.ordinal());
		for (Vec3 side : new Vec3[] {new Vec3(0, 0, 14), new Vec3(14, 0, 0), new Vec3(0, 0, -14), new Vec3(-28, 0, 0), new Vec3(3, 0, 3)}) {
			check(fight(300, t -> side) > 0, "gulgrath hits a player at " + side);
		}
		aims.clear();
		fight(700, t -> new Vec3(Math.cos(t * 0.27 / 14) * 14, 0, Math.sin(t * 0.27 / 14) * 14));
		check(aims.size() >= 4 && aims.stream().allMatch(a -> a.endsWith("ok")), "gulgrath aims at a runner: " + aims);

		server(s -> player(s).setGameMode(GameType.CREATIVE));
		until("gulgrath calms down", 500, () -> boss.move() == GulgrathMove.IDLE);
		boolean[] calm = {true};
		for (int t = 0; t < 150; t++) {
			context.waitTick();
			server(s -> calm[0] &= boss.move() == GulgrathMove.IDLE);
		}
		check(calm[0], "gulgrath does not attack in creative mode");
		server(s -> player(s).setGameMode(GameType.SURVIVAL));
		clear();
	}

	/** Lets it do what it wants, and notes at whom every attack is aimed. */
	private float fight(int ticks, IntFunction<Vec3> place) {
		GulgrathMove[] before = {null};
		server(s -> player(s).setHealth(1024));
		for (int t = 0; t < ticks; t++) {
			Vec3 spot = place.apply(t);
			// Standing players are put back when the tongue has pulled them away.
			if (t % 60 == 0 || !spot.equals(place.apply(t - 1))) {
				server(s -> stand(player(s), spot));
			}
			context.waitTick();
			server(s -> {
				GulgrathMove move = (GulgrathMove) boss.move();
				if (before[0] == GulgrathMove.IDLE && move != GulgrathMove.IDLE) {
					double yaw = Math.toDegrees(Math.atan2(boss.getX() - player(s).getX(), player(s).getZ() - boss.getZ()));
					double off = Math.abs(Mth.wrapDegrees(yaw - boss.getYRot()));
					double distance = boss.position().subtract(player(s).position()).horizontalDistance();
					boolean around = move == GulgrathMove.SLAM || move == GulgrathMove.BURROW;
					aims.add(move + " " + Math.round(off) + " degrees " + Math.round(distance) + " blocks " + (off < 30 || around || distance < 3 ? "ok" : "missed"));
				}
				before[0] = move;
			});
		}
		return lost();
	}

	private void turningPoints() {
		summon(new Vec3(0, 0, 12));
		check(game.getServer().computeOnServer(s -> boss.getMaxHealth()) == 235, "gulgrath has the health of a boss at level 5");
		until("gulgrath begins", 220, () -> boss.move().ordinal() > GulgrathMove.DEATH.ordinal());
		check(!game.getServer().computeOnServer(s -> boss.enraged()), "gulgrath is calm at first");
		server(s -> boss.setHealth(110));
		until("gulgrath roars at half health", 400, () -> boss.move() == GulgrathMove.ROAR);
		context.waitTicks(28);
		check(game.getServer().computeOnServer(s -> boss.enraged()), "gulgrath is enraged");
		until("gulgrath dives for its big attack", 300, () -> boss.move() == GulgrathMove.BURROW);
		until("gulgrath is exhausted afterwards", 600, () -> boss.move() == GulgrathMove.DAZED);
		context.waitTicks(3);
		float tired = game.getServer().computeOnServer(s -> damage(s));
		until("gulgrath recovers", 120, () -> boss.move() == GulgrathMove.IDLE);
		float alert = game.getServer().computeOnServer(s -> damage(s));
		check(tired > alert * 1.4F, "gulgrath takes more damage while exhausted: " + tired + " and " + alert);
		server(s -> boss.setHealth(50));
		until("gulgrath uses its big attack again", 1200, () -> boss.move() == GulgrathMove.DAZED);
		clear();
	}

	/** Two minutes on its own against somebody who walks around: every move ends in time, and all attacks are used. */
	private void neverStuck() {
		summon(new Vec3(0, 0, 14));
		until("gulgrath is awake", 220, () -> boss.move().ordinal() > GulgrathMove.DEATH.ordinal());
		server(s -> boss.setHealth(100));
		Set<GulgrathMove> seen = EnumSet.noneOf(GulgrathMove.class);
		List<String> stuck = new ArrayList<>();
		for (int t = 0; t < 2400; t++) {
			double angle = t * 0.15 / 13;
			double radius = 13 + 9 * Math.sin(t / 150.0);
			if (t % 3 == 0) {
				server(s -> stand(player(s), new Vec3(Math.cos(angle) * radius, 0, Math.sin(angle) * radius)));
			}
			context.waitTick();
			server(s -> {
				player(s).setHealth(1024);
				GulgrathMove move = (GulgrathMove) boss.move();
				seen.add(move);
				int most = move == GulgrathMove.IDLE ? 160 : move == GulgrathMove.TUNNEL ? 95 : move.length(BossKind.GULGRATH) + 2;
				if (boss.moveTime(0) > most) {
					stuck.add(move + " " + boss.moveTime(0));
				}
			});
		}
		check(stuck.isEmpty(), "gulgrath never gets stuck: " + stuck.stream().limit(3).toList());
		check(seen.containsAll(EnumSet.of(GulgrathMove.CHOMP, GulgrathMove.TONGUE, GulgrathMove.SLAM, GulgrathMove.SPIT, GulgrathMove.BURROW, GulgrathMove.TUNNEL, GulgrathMove.ERUPT, GulgrathMove.DAZED)),
				"gulgrath used everything: " + seen);
		clear();
	}

	private void death() {
		// Under the ground too: it has to come up to fall.
		for (GulgrathMove move : new GulgrathMove[] {GulgrathMove.IDLE, GulgrathMove.TUNNEL}) {
			summon(new Vec3(0, 0, 14));
			context.waitTicks(115);
			server(s -> {
				Progression.set(player(s), PlayerProgress.EMPTY);
				boss.fight().order(move);
			});
			context.waitTicks(12);
			server(s -> check(hit(s, 100_000), "gulgrath can be killed during " + move.id()));
			check(game.getServer().computeOnServer(s -> Progression.get(player(s)).level()) > 1, "gulgrath gives experience");
			context.waitTicks(70);
			check(game.getServer().computeOnServer(s -> !boss.isRemoved() && boss.move() == GulgrathMove.DEATH && Math.abs(boss.getY() - middle.getY()) < 2.5), "gulgrath falls slowly");
			until("gulgrath is gone", 60, () -> boss.isRemoved());
			server(s -> check(!player(s).level().getEntities(EntityTypeTest.forClass(ItemEntity.class), e -> e.distanceToSqr(boss) < 400).isEmpty() || !player(s).getInventory().isEmpty(), "gulgrath leaves something behind"));
			clear();
		}
	}

	// ---- Pictures ----
	/** Somebody else is attacked while the camera stands beside them. */
	private void pictures() {
		record Shot(GulgrathMove move, Vec3 target, Vec3 camera, int... ticks) {
		}
		server(s -> player(s).setGameMode(GameType.SPECTATOR));
		FakePlayer[] victim = new FakePlayer[1];
		summon(new Vec3(-14, 5, 12));
		for (int tick : new int[] {4, 30, 47, 52, 62, 88}) {
			until("awaken " + tick, 120, () -> boss.moveTime(0) >= tick);
			context.takeScreenshot("gulgrath_awaken_" + tick);
		}
		clear();
		summon(new Vec3(0, 3, 12));
		context.waitTicks(112);
		server(s -> boss.fight().order(GulgrathMove.IDLE));
		context.waitTicks(10);
		int n = 0;
		for (Vec3 side : new Vec3[] {new Vec3(0, 2, 12), new Vec3(9, 2, 9), new Vec3(12, 2, 0), new Vec3(-8, 4, -9), new Vec3(-5, 1, 9), new Vec3(3, 10, 8)}) {
			server(s -> look(player(s), side, new Vec3(0, 3, 0)));
			context.waitTicks(6);
			context.takeScreenshot("gulgrath_look_" + n++);
		}
		clear();
		server(s -> {
			victim[0] = FakePlayer.get(player(s).level());
			victim[0].setGameMode(GameType.SURVIVAL);
			victim[0].getAttribute(Attributes.MAX_HEALTH).setBaseValue(1024);
		});
		for (Shot shot : new Shot[] {
				new Shot(GulgrathMove.CHOMP, new Vec3(0, 0, 6), new Vec3(10, 3, 10), 12, 18, 21),
				new Shot(GulgrathMove.TONGUE, new Vec3(0, 0, 16), new Vec3(13, 4, 14), 14, 22, 25, 32),
				new Shot(GulgrathMove.SLAM, new Vec3(0, 0, 13), new Vec3(18, 5, 14), 14, 22, 28, 34, 38, 44),
				new Shot(GulgrathMove.SPIT, new Vec3(0, 0, 15), new Vec3(12, 4, 14), 26, 34, 46, 53, 64),
				new Shot(GulgrathMove.BURROW, new Vec3(0, 0, 15), new Vec3(15, 5, 12), 14, 26, 50, 60),
				new Shot(GulgrathMove.ERUPT, new Vec3(0, 0, 3), new Vec3(15, 4, 14), 18, 31, 34, 40, 48, 52),
				new Shot(GulgrathMove.ROAR, new Vec3(0, 0, 10), new Vec3(7, 2, 11), 30),
				new Shot(GulgrathMove.DAZED, new Vec3(0, 0, 10), new Vec3(8, 3, 10), 30),
				new Shot(GulgrathMove.DEATH, new Vec3(0, 0, 10), new Vec3(10, 4, 10), 50, 64, 76, 105)}) {
			summon(new Vec3(0, 0, 20));
			server(s -> {
				Vec3 spot = Vec3.atBottomCenterOf(middle).add(shot.target);
				victim[0].snapTo(spot.x, spot.y, spot.z);
				victim[0].setHealth(1024);
				player(s).level().addNewPlayer(victim[0]);
				look(player(s), shot.camera, new Vec3(0, 3.5, shot.target.z / 2));
			});
			context.waitTicks(112);
			server(s -> {
				if (shot.move == GulgrathMove.DEATH) {
					hit(s, 100_000);
				} else {
					boss.fight().order(shot.move);
				}
			});
			int now = 0;
			for (int tick : shot.ticks) {
				context.waitTicks(tick - now);
				now = tick;
				context.takeScreenshot("gulgrath_" + shot.move.id() + "_" + tick);
			}
			server(s -> player(s).level().removePlayerImmediately(victim[0], Entity.RemovalReason.DISCARDED));
			clear();
		}
		server(s -> player(s).setGameMode(GameType.SURVIVAL));
		// What the player sees.
		for (GulgrathMove move : new GulgrathMove[] {GulgrathMove.SLAM, GulgrathMove.TONGUE, GulgrathMove.SPIT, GulgrathMove.BURROW}) {
			summon(new Vec3(0, 0, 15));
			context.waitTicks(112);
			server(s -> {
				stand(player(s), new Vec3(0, 0, 15));
				boss.fight().order(move);
			});
			context.waitTicks(move == GulgrathMove.SPIT ? 44 : move == GulgrathMove.BURROW ? 56 : 20);
			context.takeScreenshot("gulgrath_first_person_" + move.id());
			clear();
		}
	}

	private void look(ServerPlayer player, Vec3 place, Vec3 at) {
		Vec3 spot = Vec3.atBottomCenterOf(middle).add(place);
		Vec3 way = at.subtract(place.add(0, 1.6, 0));
		player.getAbilities().flying = true;
		player.onUpdateAbilities();
		player.teleportTo(player.level(), spot.x, spot.y, spot.z, Set.of(), (float) Math.toDegrees(Math.atan2(-way.x, way.z)), (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), true);
	}

	// ---- Altar ----
	/** The bog sigil works only at the altar of the mist marsh, and the sigils of the dragons do not work there. */
	private void altar() {
		server(s -> {
			ServerLevel level = s.overworld();
			var arena = level.registryAccess().lookupOrThrow(Registries.STRUCTURE).getOrThrow(ResourceKey.create(Registries.STRUCTURE, Crystalbound.id(RareBiome.MIST_MARSH.id() + "_arena")));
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
		context.waitTicks(60);
		server(s -> {
			for (Item other : new Item[] {ModItems.SUN_SIGIL, ModItems.STORM_SIGIL}) {
				player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(other, 1));
				check(!use(s, middle).consumesAction() && s.overworld().getEntitiesOfClass(Boss.class, new AABB(middle).inflate(20)).isEmpty(), "the " + other + " does not work in the mist marsh");
			}
			player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(ModItems.BOG_SIGIL, 2));
			check(!use(s, middle.offset(12, -4, 0)).consumesAction(), "the bog sigil needs the altar");
			check(use(s, middle).consumesAction(), "the bog sigil works on the altar");
			check(player(s).getMainHandItem().getCount() == 1, "the bog sigil is used up");
			check(!use(s, middle).consumesAction(), "there is only one boss at a time");
			boss = s.overworld().getEntitiesOfClass(GulgrathBoss.class, new AABB(middle).inflate(20)).getFirst();
		});
		for (int tick : new int[] {34, 48, 90}) {
			until("altar " + tick, 120, () -> boss.moveTime(0) >= tick);
			context.takeScreenshot("gulgrath_altar_" + tick);
		}
		List<String> outside = new ArrayList<>();
		server(s -> boss.setHealth(110));
		for (int i = 0; i < 1100; i++) {
			context.waitTick();
			server(s -> {
				double distance = Math.hypot(boss.getX() - middle.getX() - 0.5, boss.getZ() - middle.getZ() - 0.5);
				if (distance > 46 || boss.getY() < middle.getY() - 15 || boss.getY() > middle.getY() + 14) {
					outside.add(boss.move() + " " + boss.position());
				}
				player(s).setHealth(1024);
			});
			if (i % 180 == 100) {
				context.takeScreenshot("gulgrath_arena_" + i);
			}
		}
		check(outside.isEmpty(), "gulgrath stays in the arena: " + outside.stream().limit(3).toList());
		check(game.getServer().computeOnServer(s -> boss.fight().wreckage(s.overworld()).size()) > 60, "gulgrath churns up the arena");
		check(game.getServer().computeOnServer(s -> s.overworld().getBlockState(middle).is(RareBiome.MIST_MARSH.arena.trim())), "the altar stays whole");
		server(s -> player(s).setGameMode(GameType.SPECTATOR));
		until("gulgrath leaves when nobody is there", 230, () -> boss.isRemoved());
		server(s -> check(!s.overworld().getEntitiesOfClass(ItemEntity.class, new AABB(middle).inflate(3), e -> e.getItem().is(ModItems.BOG_SIGIL)).isEmpty(), "the sigil lies on the altar again"));
	}

	private static InteractionResult use(MinecraftServer server, BlockPos pos) {
		ServerPlayer player = player(server);
		return player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos).add(0, 0.5, 0), Direction.UP, pos, false));
	}

	// ---- Helpers ----
	private void summon(Vec3 place) {
		server(s -> {
			ServerPlayer player = player(s);
			player.setHealth(1024);
			player.invulnerableTime = 0;
			player.removeAllEffects();
			stand(player, place);
			boss = ModEntities.GULGRATH.create(player.level(), EntitySpawnReason.COMMAND);
			boss.snapTo(Vec3.atBottomCenterOf(middle), 0, 0);
			player.level().addFreshEntity(boss);
		});
		context.waitTicks(4);
	}

	private void clear() {
		server(s -> {
			boss.fight().wreckage(player(s).level()).restore(0);
			if (!boss.isRemoved()) {
				boss.discard();
			}
			player(s).level().getEntities(EntityTypeTest.forClass(ItemEntity.class), e -> true).forEach(ItemEntity::discard);
		});
		context.waitTicks(3);
	}

	private void stand(ServerPlayer player, Vec3 place) {
		Vec3 spot = Vec3.atBottomCenterOf(middle).add(place);
		player.teleportTo(player.level(), spot.x, spot.y, spot.z, Set.of(), (float) Math.toDegrees(Math.atan2(place.x, -place.z)), -8, true);
	}

	private boolean hit(MinecraftServer server, float damage) {
		boss.invulnerableTime = 0;
		if (damage >= 100_000) {
			boss.setHealth(1);
		}
		return boss.hurtServer(player(server).level(), boss.damageSources().playerAttack(player(server)), damage);
	}

	private float damage(MinecraftServer server) {
		float before = boss.getHealth();
		hit(server, 8);
		return before - boss.getHealth();
	}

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
		check(false, what + ", but it is at " + game.getServer().computeOnServer(s -> boss.move()));
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
