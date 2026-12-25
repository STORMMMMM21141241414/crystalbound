package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModComponents;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.CombatMath;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.Role;
import io.github.crystalbound.core.ShieldKind;
import io.github.crystalbound.entity.PalEntity;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.ai.attributes.Attributes;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Combos, heavy hits, posture, focus, shields and the behaviour of each role. */
public class CombatTest implements FabricClientGameTest {
	private static BlockPos home;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
			game.getServer().runCommand("gamerule minecraft:natural_health_regeneration false");
			game.getServer().runCommand("time set noon");
			game.getServer().runCommand("gamemode survival @a");
			game.getServer().runOnServer(s -> {
				home = player(s).blockPosition();
				player(s).getAttribute(Attributes.MAX_HEALTH).setBaseValue(100);
				player(s).setHealth(100);
			});
			if (part(0)) {
				combo(context, game);
				heavy(context, game);
				staff(context, game);
			}
			if (part(1)) {
				stagger(context, game);
				shield(context, game);
				wall(context, game);
			}
			if (part(2)) {
				for (Role role : Role.values()) {
					if (role != Role.ALPHA) {
						role(context, game, role);
					}
				}
			}
			if (part(3)) {
				for (String kind : System.getenv().getOrDefault("KINDS", "GULGRATH,CINDRAK,VATMOTHER,NOCTYRR").split(",")) {
					boss(context, game, io.github.crystalbound.boss.BossKind.valueOf(kind));
				}
			}
		}
	}

	/** COMBAT=0, 1 or 2 plays only a part, so that several can run at the same time. */
	private static boolean part(int number) {
		String wanted = System.getenv("COMBAT");
		return wanted == null || wanted.isEmpty() || Integer.parseInt(wanted) == number;
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private static PalEntity dummy;

	/** Stands still in front of the player and survives everything. */
	private static void dummy(TestSingleplayerContext game, EntityType<PalEntity> type, double distance, boolean ai) {
		game.getServer().runOnServer(s -> {
			clear(s);
			ServerPlayer player = player(s);
			player.teleportTo(home.getX() + 0.5, home.getY(), home.getZ() + 0.5);
			player.forceSetRotation(0, false, 12, false);
			dummy = type.create(player.level(), EntitySpawnReason.COMMAND);
			dummy.snapTo(player.getX(), player.getY(), player.getZ() + distance, 180, 0);
			player.level().addFreshEntity(dummy);
			dummy.setPalLevel(4);
			dummy.setNoAi(!ai);
			dummy.getAttribute(Attributes.MAX_HEALTH).setBaseValue(1000);
			dummy.setHealth(1000);
			dummy.setPersistenceRequired();
			player.lookAt(net.minecraft.commands.arguments.EntityAnchorArgument.Anchor.EYES, dummy.getBoundingBox().getCenter());
		});
	}

	private static void clear(MinecraftServer s) {
		player(s).level().getEntities(net.minecraft.world.level.entity.EntityTypeTest.forClass(PalEntity.class), p -> true).forEach(PalEntity::discard);
		player(s).level().getEntities(ModEntities.BOLT, b -> true).forEach(net.minecraft.world.entity.Entity::discard);
	}

	private static void hold(TestSingleplayerContext game, ItemStack main, ItemStack off) {
		game.getServer().runOnServer(s -> {
			player(s).setItemInHand(InteractionHand.MAIN_HAND, main);
			player(s).setItemInHand(InteractionHand.OFF_HAND, off);
		});
	}

	private static double health(TestSingleplayerContext game) {
		return game.getServer().computeOnServer(s -> (double) dummy.getHealth());
	}

	private static void combo(ClientGameTestContext context, TestSingleplayerContext game) {
		dummy(game, ModEntities.byName("puffram"), 2.2, false);
		hold(game, new ItemStack(Items.IRON_SWORD), ItemStack.EMPTY);
		context.waitTicks(30);
		game.getServer().runOnServer(s -> player(s).setAttached(ModAttachments.FOCUS, 0));
		List<Double> hits = new ArrayList<>();
		for (int i = 0; i < 4; i++) {
			double before = health(game);
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(16);
			hits.add(before - health(game));
		}
		double normal = CombatMath.weaponDamage(15);
		check(Math.abs(hits.get(0) - normal) < 0.1 && Math.abs(hits.get(1) - normal) < 0.1 && Math.abs(hits.get(2) - normal * 1.5) < 0.1 && Math.abs(hits.get(3) - normal) < 0.1,
				"the third hit of a combo is stronger: " + hits);
		game.getServer().runOnServer(s -> check(Combat.focus(player(s)) == 24, "four hits give 24 focus: " + Combat.focus(player(s))));
		context.takeScreenshot("combo");
	}

	private static io.github.crystalbound.boss.Boss boss;

	/** Blows against a boss count as much as any others, however much of them it withstands. */
	private static void boss(ClientGameTestContext context, TestSingleplayerContext game, io.github.crystalbound.boss.BossKind kind) {
		hold(game, new ItemStack(Items.IRON_SWORD), ItemStack.EMPTY);
		game.getServer().runCommand("effect give @a minecraft:resistance infinite 9 true");
		Vec3 middle = Vec3.atBottomCenterOf(home.above(20));
		game.getServer().runOnServer(s -> {
			clear(s);
			for (BlockPos pos : BlockPos.betweenClosed(home.offset(-12, 19, -12), home.offset(12, 19, 12))) {
				player(s).level().setBlock(pos, net.minecraft.world.level.block.Blocks.BEDROCK.defaultBlockState(), 2);
			}
			player(s).teleportTo(middle.x, middle.y, middle.z - 4);
			boss = ModEntities.boss(kind).create(player(s).level(), EntitySpawnReason.TRIGGERED);
			boss.snapTo(middle.x, middle.y, middle.z, 180, 0);
			boss.enterArena(middle, false);
			player(s).level().addFreshEntity(boss);
		});
		context.waitTicks(20);
		int[] counted = new int[3];
		List<String> all = new ArrayList<>();
		for (int i = 0; i < 40 && counted[0] < 9; i++) {
			context.waitTicks(16);
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				p.setHealth(p.getMaxHealth());
				p.teleportTo(middle.x, middle.y, middle.z - 3);
				p.setAttached(ModAttachments.FOCUS, 0);
				float health = boss.getHealth();
				int posture = boss.getAttachedOrElse(ModAttachments.POSTURE, 100);
				p.attack(boss);
				if (boss.getHealth() < health) {
					counted[0]++;
					counted[1] += Combat.focus(p);
					counted[2] += boss.getAttachedOrElse(ModAttachments.POSTURE, 100) != posture || Combat.staggered(boss) ? 1 : 0;
					all.add(String.format("%.1f", health - boss.getHealth()) + "/" + Combat.focus(p));
				}
				boss.setHealth(boss.getMaxHealth());
			});
		}
		System.out.println("[combat] " + kind + " damage/focus " + all);
		context.takeScreenshot("boss_" + kind);
		game.getServer().runOnServer(s -> boss.discard());
		check(counted[0] == 9, kind + ": nine blows have landed: " + counted[0]);
		check(counted[1] == 54, kind + ": each gives 6 focus: " + counted[1]);
		check(counted[2] == 9, kind + ": and each hurts its posture: " + counted[2]);
	}

	private static void heavy(ClientGameTestContext context, TestSingleplayerContext game) {
		for (var item : List.of(Items.IRON_SWORD, Items.IRON_SPEAR, Items.BOW)) {
			dummy(game, ModEntities.byName("puffram"), item == Items.IRON_SWORD ? 2.2 : 4, false);
			hold(game, new ItemStack(item), ItemStack.EMPTY);
			game.getServer().runOnServer(s -> player(s).getInventory().add(new ItemStack(Items.ARROW, 5)));
			context.waitTicks(30);
			context.getInput().holdKey(options -> options.keyAttack);
			context.waitTicks(22);
			context.takeScreenshot("charge_" + item);
			double before = health(game);
			int posture = game.getServer().computeOnServer(s -> dummy.getAttachedOrElse(ModAttachments.POSTURE, 100));
			context.getInput().releaseKey(options -> options.keyAttack);
			context.waitTicks(8);
			double dealt = before - health(game);
			int after = game.getServer().computeOnServer(s -> dummy.getAttachedOrElse(ModAttachments.POSTURE, 100));
			double weapon = new ItemStack(item).get(ModComponents.WEAPON).damage();
			double factor = new ItemStack(item).get(ModComponents.WEAPON).kind().heavy;
			check(dealt > weapon * factor * 0.9 && dealt < weapon * factor * 1.6, "heavy hit of " + item + ": " + dealt + ", normal " + weapon);
			check(posture - after >= 25, "it breaks posture: " + posture + " to " + after);
		}
	}

	private static void staff(ClientGameTestContext context, TestSingleplayerContext game) {
		double damage = CombatMath.weaponDamage(8);
		for (var pair : List.of(java.util.Map.entry("mossbuck", 1.5), java.util.Map.entry("ripplotter", 0.67), java.util.Map.entry("puffram", 1.0))) {
			dummy(game, ModEntities.byName(pair.getKey()), 7, false);
			hold(game, new ItemStack(ModItems.staff(Element.FIRE)), ItemStack.EMPTY);
			context.waitTicks(30);
			context.getInput().pressKey(options -> options.keyAttack);
			context.waitTicks(3);
			if (pair.getKey().equals("mossbuck")) {
				context.takeScreenshot("staff");
			}
			context.waitTicks(10);
			double dealt = 1000 - health(game);
			check(Math.abs(dealt - damage * pair.getValue()) < 0.1, "fire staff against " + pair.getKey() + ": " + dealt);
		}
		dummy(game, ModEntities.byName("puffram"), 7, false);
		context.waitTicks(20);
		context.getInput().holdKey(options -> options.keyAttack);
		context.waitTicks(24);
		double before = health(game);
		context.getInput().releaseKey(options -> options.keyAttack);
		context.waitTicks(12);
		check(Math.abs(before - health(game) - damage * 1.8) < 0.1, "charged orb: " + (before - health(game)));
	}

	private static void stagger(ClientGameTestContext context, TestSingleplayerContext game) {
		dummy(game, ModEntities.byName("puffram"), 5, true);
		game.getServer().runOnServer(s -> {
			dummy.setTarget(player(s));
			Combat.hurtPosture(dummy, 1000);
		});
		context.waitTicks(3);
		Vec3 before = game.getServer().computeOnServer(s -> dummy.position());
		context.waitTicks(30);
		context.takeScreenshot("staggered");
		game.getServer().runOnServer(s -> {
			check(dummy.position().distanceTo(before) < 0.2 && Combat.staggered(dummy), "a staggered enemy does nothing");
			float health = dummy.getHealth();
			player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
			dummy.hurtServer(player(s).level(), player(s).damageSources().playerAttack(player(s)), 10);
			check(Math.abs(health - dummy.getHealth() - 15) < 0.1, "and takes more damage: " + (health - dummy.getHealth()));
		});
		context.waitTicks(35);
		game.getServer().runOnServer(s -> check(!Combat.staggered(dummy) && dummy.position().distanceTo(before) > 0.05, "after three seconds it fights again"));
	}

	/** Hits the player from in front (or behind) and returns the damage. */
	private static double hit(TestSingleplayerContext game, float damage, double side) {
		return game.getServer().computeOnServer(s -> {
			ServerPlayer player = player(s);
			player.invulnerableTime = 0;
			player.setHealth(100);
			dummy.setPos(player.getX(), player.getY(), player.getZ() + side);
			float before = player.getHealth();
			player.hurtServer(player.level(), player.damageSources().mobAttack(dummy), damage);
			return (double) (before - player.getHealth());
		});
	}

	private static double guard(TestSingleplayerContext game) {
		return game.getServer().computeOnServer(s -> (double) player(s).getAttachedOrElse(ModAttachments.GUARD, 100));
	}

	private static void shield(ClientGameTestContext context, TestSingleplayerContext game) {
		for (ShieldKind kind : ShieldKind.values()) {
			dummy(game, ModEntities.byName("puffram"), 2, false);
			ItemStack shield = new ItemStack(Items.SHIELD);
			shield.set(ModComponents.SHIELD, kind);
			shield.set(DataComponents.BLOCKS_ATTACKS, ModComponents.blocking(kind));
			shield.set(DataComponents.USE_EFFECTS, ModComponents.slowdown(kind));
			hold(game, new ItemStack(Items.IRON_SWORD), shield);
			context.waitTicks(120);
			game.getServer().runOnServer(s -> player(s).setAttached(ModAttachments.FOCUS, 0));
			double full = hit(game, 10, 2);
			context.getInput().holdKey(options -> options.keyUse);
			context.waitTicks(3);
			game.getServer().runOnServer(s -> check(player(s).isBlocking(), kind + " is raised"));
			double perfect = hit(game, 10, 2);
			context.waitTicks(1);
			check(perfect == 0 && guard(game) == 100 && game.getServer().computeOnServer(s -> Combat.focus(player(s))) == 10, "perfect block with " + kind + ": " + perfect);
			if (kind == ShieldKind.BUCKLER) {
				context.takeScreenshot("shield_" + kind.id());
				context.getInput().releaseKey(options -> options.keyUse);
				parry(context, game, full);
				continue;
			}
			context.waitTicks(12);
			double blocked = hit(game, 10, 2);
			context.waitTicks(2);
			check(Math.abs(blocked - full * (1 - kind.blocked)) < 0.1, kind + " lets through " + blocked + " of " + full);
			check(Math.abs(100 - guard(game) - full * kind.blocked * kind.posture) <= 1.01, "it costs posture: " + (100 - guard(game)));
			context.takeScreenshot("shield_" + kind.id());
			check(Math.abs(hit(game, 10, -2) - full) < 0.1, "nothing is blocked from behind");
			hit(game, 60, 2);
			context.waitTicks(2);
			game.getServer().runOnServer(s -> check(!player(s).isBlocking() && player(s).getCooldowns().isOnCooldown(player(s).getOffhandItem()), "without posture the shield falls"));
			context.waitTicks(20);
			game.getServer().runOnServer(s -> check(!player(s).isBlocking(), "for a while"));
			context.getInput().releaseKey(options -> options.keyUse);
		}
		hold(game, new ItemStack(ModItems.staff(Element.FIRE)), new ItemStack(Items.SHIELD));
		context.waitTicks(70);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(5);
		game.getServer().runOnServer(s -> check(!player(s).isBlocking(), "a staff needs both hands"));
		context.getInput().releaseKey(options -> options.keyUse);
	}

	/** A buckler stops all of a hit or nothing, and one try takes a while. */
	private static void parry(ClientGameTestContext context, TestSingleplayerContext game, double full) {
		context.waitTicks(40);
		check(Math.abs(hit(game, 10, 2) - full) < 0.1, "a buckler that hangs down stops nothing");
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(3);
		check(Math.abs(hit(game, 10, -2) - full) < 0.1, "nothing is parried from behind");
		context.waitTicks(8);
		context.getInput().releaseKey(options -> options.keyUse);
		game.getServer().runOnServer(s -> check(!player(s).isBlocking() && player(s).getCooldowns().isOnCooldown(player(s).getOffhandItem()), "it goes down by itself and rests"));
		check(Math.abs(hit(game, 10, 2) - full) < 0.1 && guard(game) == 100, "too early: the hit does full damage");
		context.getInput().pressKey(options -> options.keyUse);
		context.waitTicks(3);
		check(Math.abs(hit(game, 10, 2) - full) < 0.1, "clicking again at once does not help");
		context.waitTicks(30);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(3);
		check(hit(game, 10, 2) == 0 && hit(game, 60, 2) == 0, "a parry stops even a strong hit");
		context.getInput().releaseKey(options -> options.keyUse);
		context.waitTicks(16);
		context.getInput().holdKey(options -> options.keyUse);
		context.waitTicks(3);
		check(hit(game, 10, 2) == 0, "after a parry the next one is soon possible");
		context.getInput().releaseKey(options -> options.keyUse);
	}

	/** Somebody who stands still is hit, but never without a warning. */
	private static void role(ClientGameTestContext context, TestSingleplayerContext game, Role role) {
		EntityType<PalEntity> type = game.getServer().computeOnServer(s -> ModEntities.PALS.stream().filter(t -> {
			PalEntity pal = t.create(s.overworld(), EntitySpawnReason.COMMAND);
			return pal.species().role() == role && pal.habitat() != io.github.crystalbound.entity.Habitat.WATER;
		}).findFirst().orElseThrow());
		dummy(game, type, 9, true);
		hold(game, ItemStack.EMPTY, ItemStack.EMPTY);
		game.getServer().runOnServer(s -> {
			player(s).setHealth(100);
			dummy.setTarget(player(s));
		});
		boolean hidden = false;
		boolean flew = false;
		int shots = 0;
		double nearest = 99;
		double lost = 0;
		for (int i = 0; i < 50; i++) {
			context.waitTicks(6);
			hidden |= game.getServer().computeOnServer(s -> dummy.isInvisible());
			flew |= game.getServer().computeOnServer(s -> dummy.getY() > home.getY() + 3);
			shots += game.getServer().computeOnServer(s -> s.overworld().getEntities(ModEntities.BOLT, b -> true).size());
			nearest = Math.min(nearest, game.getServer().computeOnServer(s -> (double) dummy.distanceTo(player(s))));
			lost += game.getServer().computeOnServer(s -> {
				double hurt = 100.0 - player(s).getHealth();
				player(s).setHealth(100);
				return hurt;
			});
			if (i == 5 || i == 12 || i == 20) {
				context.takeScreenshot("role_" + role.name().toLowerCase() + "_" + i);
			}
		}
		check(lost > 0, role + " " + dummy.speciesId() + " hits somebody who stands still: " + lost + ", nearest " + nearest);
		check(hidden == (role == Role.STALKER) && flew == (role == Role.FLYER) && (shots > 0) == (role == Role.SHOOTER),
				role + ": hidden " + hidden + ", flew " + flew + ", shots " + shots);
	}

	private static void wall(ClientGameTestContext context, TestSingleplayerContext game) {
		dummy(game, ModEntities.byName("cragoat"), 6, true);
		game.getServer().runOnServer(s -> {
			ServerLevel level = player(s).level();
			for (BlockPos pos : BlockPos.betweenClosed(home.offset(-3, 0, -2), home.offset(3, 3, -2))) {
				level.setBlockAndUpdate(pos, Blocks.STONE.defaultBlockState());
			}
			dummy.setTarget(player(s));
		});
		boolean staggered = false;
		for (int i = 0; i < 160 && !staggered; i++) {
			context.waitTicks(2);
			// Steps aside at the last moment.
			game.getServer().runOnServer(s -> {
				if (dummy.getDeltaMovement().horizontalDistance() > 0.5) {
					player(s).teleportTo(home.getX() + 3.4, home.getY(), home.getZ() + 0.5);
				}
			});
			staggered = game.getServer().computeOnServer(s -> Combat.staggered(dummy));
		}
		check(staggered, "a charger that runs into a wall is staggered");
	}
}
