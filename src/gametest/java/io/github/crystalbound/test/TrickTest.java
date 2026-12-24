package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.MorrowickFight;
import io.github.crystalbound.boss.PlacedBlocks;
import io.github.crystalbound.story.ArenaLanternBlock;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.arena.LanternArena;
import java.util.Set;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.entity.animal.golem.IronGolem;
import net.minecraft.world.entity.item.PrimedTnt;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** Every easy way to beat a boss, tried against Morrowick. None of them may work. */
public class TrickTest extends BeastTest {
	private ArenaSite site;
	private ServerLevel overworld;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		kind = io.github.crystalbound.boss.BossKind.MORROWICK;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			game = world;
			world.getClientLevel().waitForChunksRender();
			prepare();
			game.getServer().runCommand("gamerule minecraft:mob_griefing false");
			start();
			blocks();
			tower();
			wall();
			air();
			away();
			shots();
			helpers();
			most();
			lantern();
			blackout();
			dead();
		}
	}

	private void start() {
		server(s -> {
			overworld = s.overworld();
			Arenas.build(s.overworld(), StoryBoss.MORROWICK);
			site = Arenas.site(StoryBoss.MORROWICK);
			middle = site.center();
			stand(player(s), new Vec3(0, 0, 38));
		});
		until("comes", 60, () -> Cosmos.fighting(level(), site) != null);
		server(s -> boss = Cosmos.fighting(s.overworld(), site));
		until("is awake", 300, () -> boss.move().ordinal() > BossMove.AWAKEN);
		calm();
	}

	private ServerLevel level() {
		return overworld;
	}

	/** Stands in the middle and only does what the arena makes it do. */
	private void calm() {
		server(s -> {
			boss.fight().order(MorrowickFight.Move.IDLE);
			boss.snapTo(site.middle(), 0, 0);
			boss.setHealth(boss.getMaxHealth());
			player(s).setHealth(1024);
			player(s).setDeltaMovement(Vec3.ZERO);
		});
		// Longer than the pause between two hits of the same player.
		context.waitTicks(12);
	}

	private boolean place(MinecraftServer s, BlockPos on, net.minecraft.world.item.Item item) {
		ServerPlayer player = player(s);
		player.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item, 64));
		InteractionResult result = player.gameMode.useItemOn(player, player.level(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(on).add(0, 0.5, 0), Direction.UP, on, false));
		return result.consumesAction();
	}

	private void blocks() {
		BlockPos ground = middle.offset(6, -1, 9);
		server(s -> {
			stand(player(s), new Vec3(6, 0, 12));
			check(place(s, ground, Items.OBSIDIAN) && s.overworld().getBlockState(ground.above()).is(Blocks.OBSIDIAN), "players may build in the arena during the fight");
			check(!player(s).gameMode.destroyBlock(ground), "but not break it");
			check(player(s).gameMode.destroyBlock(ground.above()) && s.overworld().getBlockState(ground.above()).isAir(), "their own blocks they can take away");
			check(place(s, ground, Items.OBSIDIAN), "and put there again");
			player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.WATER_BUCKET));
			player(s).teleportTo(s.overworld(), middle.getX() + 0.5, middle.getY(), middle.getZ() + 14.5, Set.of(), 0, 70, true);
			player(s).gameMode.useItem(player(s), s.overworld(), player(s).getMainHandItem(), InteractionHand.MAIN_HAND);
			check(BlockPos.betweenClosedStream(middle.offset(-5, -1, 10), middle.offset(5, 3, 20)).allMatch(pos -> s.overworld().getFluidState(pos).isEmpty()), "a bucket does nothing");
			stand(player(s), new Vec3(6, 0, 12));
			// Turned to the block.
			boss.snapTo(site.middle(), (float) Math.toDegrees(Math.atan2(-6, 9)), 0);
			boss.fight().order(MorrowickFight.Move.SLAM);
		});
		context.waitTicks(50);
		server(s -> check(s.overworld().getBlockState(ground.above()).isAir(), "an attack breaks obsidian, also with mob_griefing false"));
	}

	private void tower() {
		calm();
		server(s -> {
			for (int y = 0; y < 9; y++) {
				check(place(s, middle.offset(10, y - 1, 0), Items.OBSIDIAN), "a tower, block " + y);
			}
			player(s).teleportTo(s.overworld(), middle.getX() + 10.5, middle.getY() + 9, middle.getZ() + 0.5, Set.of(), 90, 30, true);
			boss.fight().resume();
		});
		context.waitTicks(20);
		context.takeScreenshot("trick_tower");
		boolean[] fell = {false};
		for (int t = 0; t < 160 && !fell[0]; t++) {
			context.waitTick();
			fell[0] = game.getServer().computeOnServer(s -> player(s).getY() < middle.getY() + 5 && player(s).getHealth() < 1024);
		}
		check(fell[0], "a tower does not help");
		until("no block is left of it", 100, () -> boss.fight().placed((ServerLevel) boss.level()).count() == 0);
	}

	private void wall() {
		calm();
		server(s -> {
			for (int x = -1; x <= 1; x++) {
				for (int y = 0; y < 3; y++) {
					place(s, middle.offset(x, y - 1, 17), Items.OBSIDIAN);
				}
			}
			stand(player(s), new Vec3(0, 0, 19.5));
			check(boss.fight().placed(s.overworld()).count() == 9, "a wall of nine blocks");
			boss.fight().resume();
		});
		until("breaks a wall between them", 160, () -> boss.fight().placed((ServerLevel) boss.level()).count() < 9);
	}

	private void air() {
		calm();
		server(s -> {
			boss.fight().resume();
			player(s).setNoGravity(true);
			player(s).teleportTo(s.overworld(), middle.getX() + 12, middle.getY() + 14, middle.getZ(), Set.of(), 90, 40, true);
		});
		until("whoever stays in the air is pulled down", 170, () -> player(game()).hasAttached(ModAttachments.GROUNDED));
		server(s -> player(s).setNoGravity(false));
		until("and can glide again on the ground", 100, () -> !player(game()).hasAttached(ModAttachments.GROUNDED));
	}

	private MinecraftServer game() {
		return boss.level().getServer();
	}

	/** Ten seconds without anybody near. */
	private void away() {
		calm();
		server(s -> boss.fight().resume());
		boolean[] close = {false};
		for (int t = 0; t < 420 && !close[0]; t++) {
			server(s -> {
				Vec3 way = player(s).position().subtract(boss.position()).multiply(1, 0, 1);
				if (now(way) > 22 || player(s).getDeltaMovement().horizontalDistance() < 0.3) {
					Vec3 out = way.normalize().scale(25);
					Vec3 spot = boss.position().add(out);
					if (spot.subtract(site.middle()).horizontalDistance() < 40) {
						player(s).teleportTo(s.overworld(), spot.x, middle.getY(), spot.z, Set.of(), 0, 0, true);
					} else {
						close[0] = way.horizontalDistance() < 13;
					}
				}
				close[0] |= player(s).getDeltaMovement().horizontalDistance() > 0.5 || way.horizontalDistance() < 13;
				player(s).setHealth(1024);
			});
			context.waitTick();
		}
		check(close[0], "it comes or pulls when nobody is near");
	}

	private static double now(Vec3 way) {
		return way.horizontalDistance();
	}

	private float shoot(MinecraftServer s, Vec3 from) {
		boss.invulnerableTime = 0;
		boss.setHealth(boss.getMaxHealth());
		Arrow arrow = EntityType.ARROW.create(s.overworld(), EntitySpawnReason.COMMAND);
		arrow.setOwner(player(s));
		arrow.setPos(from);
		s.overworld().addFreshEntity(arrow);
		boss.hurtServer(s.overworld(), boss.damageSources().arrow(arrow, player(s)), 10);
		arrow.discard();
		return boss.getMaxHealth() - boss.getHealth();
	}

	private void shots() {
		calm();
		server(s -> {
			Vec3 lantern = LanternArena.lantern(site.middle(), 0);
			LanternArena.of(StoryBoss.MORROWICK).prepare(s.overworld(), site.middle());
			player(s).teleportTo(s.overworld(), lantern.x, middle.getY(), lantern.z + 3, Set.of(), 0, 0, true);
			check(shoot(s, player(s).position()) > 0, "an arrow from inside hurts it");
			check(shoot(s, site.middle().add(0, 1, 52)) == 0, "one from the stairs does not");
			player(s).teleportTo(s.overworld(), middle.getX() + 0.5, middle.getY() + 1, middle.getZ() + 52, Set.of(), 180, 0, true);
			check(shoot(s, site.middle().add(0, 1, 30)) == 0, "nor one whose archer has left");
			stand(player(s), new Vec3(0, 0, 20));
		});
	}

	private float blow(MinecraftServer s, net.minecraft.world.damagesource.DamageSource source, float damage) {
		boss.invulnerableTime = 0;
		boss.setHealth(boss.getMaxHealth() * 0.9F);
		float before = boss.getHealth();
		boss.hurtServer(s.overworld(), source, damage);
		return before - boss.getHealth();
	}

	private void helpers() {
		calm();
		server(s -> {
			ServerLevel level = s.overworld();
			PrimedTnt tnt = new PrimedTnt(level, boss.getX(), boss.getY(), boss.getZ() + 3, player(s));
			check(blow(s, boss.damageSources().explosion(tnt, player(s)), 80) == 0, "TNT does nothing");
			IronGolem golem = EntityType.IRON_GOLEM.create(level, EntitySpawnReason.COMMAND);
			golem.snapTo(boss.position().add(0, 0, 4));
			Vec3 lantern = LanternArena.lantern(site.middle(), 1);
			boss.snapTo(lantern.x, middle.getY(), lantern.z, 0, 0);
			float mine = blow(s, boss.damageSources().playerAttack(player(s)), 10);
			float its = blow(s, boss.damageSources().mobAttack(golem), 10);
			check(its < mine * 0.4F, "a golem does less than a third: " + its + " of " + mine);
			boss.setHealth(2);
			boss.invulnerableTime = 0;
			boss.hurtServer(level, boss.damageSources().mobAttack(golem), 1000);
			check(!boss.isDeadOrDying() && boss.getHealth() >= 1, "and never the last hit");
			golem.discard();
		});
	}

	private void most() {
		calm();
		server(s -> {
			Vec3 lantern = LanternArena.lantern(site.middle(), 1);
			boss.snapTo(lantern.x, middle.getY(), lantern.z, 0, 0);
			float full = boss.getMaxHealth();
			float lost = blow(s, boss.damageSources().playerAttack(player(s)), 5000);
			check(Math.abs(lost - full * 0.1F) < 0.5F, "one hit takes a tenth at most: " + lost + " of " + full);
			boss.setHealth(full * 0.53F);
			boss.tickCount += 20;
			boss.invulnerableTime = 0;
			boss.hurtServer(s.overworld(), boss.damageSources().playerAttack(player(s)), 5000);
			check(Math.abs(boss.getHealth() - full * 0.5F) < 0.5F, "and never skips a part of the fight: " + boss.getHealth() / full);
		});
	}

	private void touch(MinecraftServer s, int lantern) {
		BlockPos pos = BlockPos.containing(LanternArena.lantern(site.middle(), lantern)).below();
		ServerPlayer player = player(s);
		player.teleportTo(s.overworld(), pos.getX() + 0.5, middle.getY(), pos.getZ() + 2.5, Set.of(), 180, 0, true);
		player.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		player.gameMode.useItemOn(player, s.overworld(), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
	}

	private boolean lit(MinecraftServer s, int lantern) {
		return s.overworld().getBlockState(BlockPos.containing(LanternArena.lantern(site.middle(), lantern))).getValue(ArenaLanternBlock.LIT);
	}

	/** The light in the hand draws the moths, and leads them back into the flame. */
	private void lantern() {
		calm();
		server(s -> {
			LanternArena.of(StoryBoss.MORROWICK).prepare(s.overworld(), site.middle());
			touch(s, 2);
			check(!lit(s, 2), "a burning lantern gives its light away");
			stand(player(s), new Vec3(0, 0, 18));
			boss.fight().order(MorrowickFight.Move.MOTHS);
		});
		context.waitTicks(60);
		context.takeScreenshot("morrowick_moths");
		int[] hurt = {0};
		for (int t = 0; t < 120; t++) {
			context.waitTick();
			hurt[0] += game.getServer().computeOnServer(s -> player(s).getHealth()) < 1024 ? 1 : 0;
		}
		check(hurt[0] > 0, "moths follow the light in a hand");
		float before = game.getServer().computeOnServer(s -> {
			player(s).setHealth(1024);
			stand(player(s), new Vec3(0, 0, 2.5));
			return boss.getHealth();
		});
		until("the moths burn", 200, () -> ((MorrowickFight) boss.fight()).moths().isEmpty());
		check(game.getServer().computeOnServer(s -> boss.getHealth()) < before, "which hurts it");
		server(s -> {
			touch(s, 2);
			check(lit(s, 2), "the light goes back into a lantern");
		});
	}

	private void blackout() {
		calm();
		server(s -> {
			stand(player(s), new Vec3(0, 0, 2));
			boss.fight().order(MorrowickFight.Move.BLACKOUT);
		});
		context.waitTicks(60);
		context.takeScreenshot("morrowick_blackout");
		server(s -> {
			check(boss.form() == MorrowickFight.HIDDEN && !lit(s, 0), "it hides in the dark");
			check(hit(s, 10), "but can be struck");
		});
		context.waitTicks(3);
		check(game.getServer().computeOnServer(s -> boss.form() == 0 && boss.move().helpless()), "which ends it");
	}

	/** Whoever died may not come back, and after the fight nothing is left of what was built. */
	private void dead() {
		calm();
		BlockPos ground = middle.offset(20, -1, 0);
		server(s -> check(place(s, ground, Items.STONE), "one more block"));
		// Far away the arena would be unloaded, and a fight that was interrupted like that is over.
		game.getServer().runCommand("spawnpoint @a " + middle.getX() + " " + middle.getY() + " " + (middle.getZ() + 20));
		server(s -> player(s).kill(s.overworld()));
		context.waitTicks(10);
		context.runOnClient(mc -> mc.player.respawn());
		context.waitTicks(20);
		context.runOnClient(mc -> mc.setScreen(null));
		server(s -> stand(player(s), new Vec3(0, 0, 20)));
		context.waitTicks(10);
		check(!game.getServer().computeOnServer(s -> boss.fight().within(player(s).position())), "whoever fell has to wait outside: " + game.getServer().computeOnServer(s -> player(s).position() + " " + player(s).gameMode() + ", arena " + middle + ", exit " + Cosmos.at(s.overworld(), Vec3.atCenterOf(middle)).exit() + ", boss " + boss.isRemoved()));
		until("goes when nobody is left", 260, () -> boss.isRemoved());
		server(s -> check(s.overworld().getBlockState(ground.above()).isAir() && !PlacedBlocks.isBuilt(s.overworld(), ground.above()), "nothing of what was built stays"));
	}
}
