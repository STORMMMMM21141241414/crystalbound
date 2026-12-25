package io.github.crystalbound.test;

import io.github.crystalbound.boss.ArenaWatch;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.nether.NetherKind;
import io.github.crystalbound.worldgen.RareBiome;
import java.util.Arrays;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceKey;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.GameType;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static io.github.crystalbound.test.PlayTest.check;

/** Bosses wait in their arenas like statues until somebody comes in. WHERE: rare biomes and halls of the Nether, separated by commas. */
public class WaitTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext game;
	private Vec3 home;
	private ResourceKey<Level> dimension;
	private Boss boss;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(ui -> ui.setSeed("7")).create()) {
			game = world;
			for (String place : System.getenv().getOrDefault("WHERE", "mist_marsh,elder_grove,refinery").split(",")) {
				NetherKind hall = Arrays.stream(NetherKind.values()).filter(k -> k.id().equals(place)).findFirst().orElse(null);
				dimension = hall != null ? Level.NETHER : Level.OVERWORLD;
				BossKind kind = hall != null ? hall.boss : game.getServer().computeOnServer(s -> ArenaWatch.kind(RareBiome.valueOf(place.toUpperCase(java.util.Locale.ROOT))));
				visit(place, kind);
			}
		}
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private List<Boss> all(MinecraftServer server) {
		return server.getLevel(dimension).getEntitiesOfClass(Boss.class, AABB.ofSize(home, 160, 160, 160), b -> !b.isRemoved());
	}

	private void mode(GameType mode) {
		game.getServer().runOnServer(s -> {
			player(s).setGameMode(mode);
			player(s).addEffect(new net.minecraft.world.effect.MobEffectInstance(net.minecraft.world.effect.MobEffects.RESISTANCE, 1200, 4));
			player(s).setHealth(player(s).getMaxHealth());
			if (mode == GameType.CREATIVE) {
				player(s).getAbilities().flying = true;
				player(s).onUpdateAbilities();
			}
		});
	}

	private void until(String what, int ticks, java.util.function.Predicate<MinecraftServer> when) {
		for (int i = 0; i < ticks; i++) {
			if (game.getServer().computeOnServer(when::test)) {
				check(true, what);
				return;
			}
			context.waitTick();
		}
		check(false, what);
	}

	private BlockPos middle0;

	private void visit(String place, BossKind kind) {
		boolean nether = kind.nether();
		game.getServer().runOnServer(s -> {
			home = DeathTest.home(s.getLevel(dimension), place).add(0, nether ? 0 : 1, 0);
			player(s).setGameMode(GameType.CREATIVE);
			player(s).getAbilities().flying = true;
			player(s).onUpdateAbilities();
			player(s).teleportTo(s.getLevel(dimension), home.x, home.y + (nether ? 4 : 7), home.z + (nether ? 17 : 26), Set.of(), 180, 8, true);
		});
		until(place + ": the boss is there without being called", 200, s -> all(s).size() == 1);
		context.waitTicks(60);
		float[] age = new float[2];
		Vec3[] at = new Vec3[1];
		game.getServer().runOnServer(s -> {
			boss = all(s).getFirst();
			at[0] = boss.position();
			check(boss.bossKind() == kind && boss.waiting() && !boss.shouldBeSaved(), place + ": " + kind.id() + " waits, " + boss.position() + " around " + home);
			check(Math.hypot(boss.getX() - home.x, boss.getZ() - home.z) < 1 && Math.abs(boss.getY() - home.y) < 13, place + ": in the middle");
		});
		context.runOnClient(mc -> age[0] = seen(mc).age(0.5F) + seen(mc).moveTime(0.5F));
		context.takeScreenshot("wait_" + place);
		context.waitTicks(40);
		context.runOnClient(mc -> age[1] = seen(mc).age(0.2F) + seen(mc).moveTime(0.7F));
		game.getServer().runOnServer(s -> check(all(s).size() == 1 && boss.position().equals(at[0]) && age[0] == age[1], place + ": it does not move at all: " + age[0] + " " + age[1]));

		// Somebody comes in.
		mode(GameType.SURVIVAL);
		until(place + ": it awakens", 40, s -> !boss.waiting());
		game.getServer().runOnServer(s -> check(boss.move().ordinal() == BossMove.AWAKEN && boss.moveTime(0) < 8 && boss.tickCount < 12, place + ": from the beginning: " + boss.moveTime(0)));
		int middle = kind == BossKind.GULGRATH ? 50 : 72;
		until(place + ": it rises", 120, s -> {
			player(s).setHealth(player(s).getMaxHealth());
			return boss.moveTime(0) >= middle;
		});
		context.takeScreenshot("wake_" + place);
		until(place + ": it fights", 300, s -> {
			player(s).setHealth(player(s).getMaxHealth());
			return boss.move().ordinal() > BossMove.DEATH;
		});

		// All are gone, and it waits again.
		mode(GameType.SPECTATOR);
		until(place + ": it leaves when nobody is there", 260, s -> boss.isRemoved());
		mode(GameType.CREATIVE);
		until(place + ": the next one waits", 60, s -> all(s).size() == 1 && all(s).getFirst().waiting());
		game.getServer().runOnServer(s -> {
			boss = all(s).getFirst();
			player(s).teleportTo(s.getLevel(dimension), home.x, home.y + 1, home.z + 14, Set.of(), 180, 0, true);
			boss.hurtServer(s.getLevel(dimension), boss.damageSources().playerAttack(player(s)), 50);
			check(!boss.waiting() && boss.getHealth() == boss.getMaxHealth(), place + ": a hit only awakens it");
		});
		until(place + ": it has awoken", 200, s -> boss.move().ordinal() != BossMove.AWAKEN);
		// Only those who really fight get something.
		mode(GameType.SURVIVAL);
		context.waitTicks(20);
		game.getServer().runOnServer(s -> boss.hurtServer(s.getLevel(dimension), boss.damageSources().genericKill(), 1_000_000));
		until(place + ": it dies", 200, s -> boss.isRemoved());
		context.waitTicks(50);
		game.getServer().runOnServer(s -> {
			BlockPos heart = BlockPos.containing(home).below(nether ? 2 : 0).above(nether ? 0 : 3);
			middle0 = nether ? io.github.crystalbound.nether.Halls.heart(s.getLevel(dimension), heart) : heart;
			check(all(s).isEmpty() && ArenaWatch.beaten(s.getLevel(dimension), middle0), place + ": a beaten boss stays away while somebody is there");
			net.minecraft.world.item.Item tome = io.github.crystalbound.ModItems.RECIPE_TOME;
			int books = player(s).getInventory().countItem(tome) + s.getLevel(dimension).getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, AABB.ofSize(home, 60, 60, 60), item -> item.getItem().is(tome)).size();
			check(books == 1, place + ": it leaves one book of recipe points: " + books);
			var progress = io.github.crystalbound.Progression.get(player(s)).recipePoints();
			player(s).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(tome));
			tome.use(s.getLevel(dimension), player(s), net.minecraft.world.InteractionHand.MAIN_HAND);
			check(io.github.crystalbound.Progression.get(player(s)).recipePoints() == progress + 2, place + ": it gives two points");
			var before = io.github.crystalbound.Progression.get(player(s));
			for (var rare : List.of(io.github.crystalbound.ModItems.STAT_TOME, io.github.crystalbound.ModItems.SKILL_TOME)) {
				player(s).setItemInHand(net.minecraft.world.InteractionHand.MAIN_HAND, new net.minecraft.world.item.ItemStack(rare));
				rare.use(s.getLevel(dimension), player(s), net.minecraft.world.InteractionHand.MAIN_HAND);
				check(player(s).getMainHandItem().isEmpty(), place + ": it is read");
			}
			var after = io.github.crystalbound.Progression.get(player(s));
			check(after.statPoints() == before.statPoints() + 1 && after.skillPoints() == before.skillPoints() + 1, place + ": a stat point and a skill point");
			player(s).getInventory().clearContent();
			s.getLevel(dimension).getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, AABB.ofSize(home, 60, 60, 60)).forEach(net.minecraft.world.entity.Entity::discard);
			player(s).teleportTo(s.getLevel(dimension), home.x, home.y + (nether ? 4 : 30), home.z + (nether ? 58 : 66), Set.of(), 180, 8, true);
		});
		until(place + ": it is back once everybody has left", 100, s -> !ArenaWatch.beaten(s.getLevel(dimension), middle0) && all(s).size() == 1 && all(s).getFirst().waiting());
		game.getServer().runOnServer(s -> player(s).teleportTo(s.overworld(), 0, 200, 0, Set.of(), 0, 0, true));
		context.waitTicks(10);
	}

	private static Boss seen(net.minecraft.client.Minecraft client) {
		return client.level.getEntitiesOfClass(Boss.class, client.player.getBoundingBox().inflate(60)).getFirst();
	}
}
