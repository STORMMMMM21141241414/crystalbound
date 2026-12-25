package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.Progression;
import io.github.crystalbound.combat.Bolt;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffectsF;
import io.github.crystalbound.skill.Skills;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.animal.wolf.Wolf;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.item.Items;

/** The gear of Twilight Reach, Frostglass Spires and Soulwillow Valley. The biomes themselves are visited by RealmTest. */
public class RealmFTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext game;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			game = world;
			GearTest.prepare(context, world);
			for (String set : new String[] {"twilight", "frostglass", "soulwillow"}) {
				server(s -> GearTest.wear(player(s), set));
				context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(25);
				context.takeScreenshot("set_" + set);
				context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			}
			worn();
			twilightReach();
			frostglassSpires();
			soulwillowValley();
		}
	}

	private void worn() {
		server(s -> {
			ServerPlayer p = player(s);
			Progression.set(p, new PlayerProgress(50, 0, 0, 0, List.of(), Set.of(), Set.of(), new SkillBook(Set.of(Skill.BLINK, Skill.FROST_RING, Skill.EXECUTION), List.of("blink", "frost_ring"), true)));
			GearTest.hands(p, "hussar_sabre");
			GearTest.wear(p, "twilight");
			Zombie zombie = GearTest.zombie(p, 0, 0.5);
			check(p.isPushable() && !RealmEffectsF.slips(p), "usually others stand in the way");
			Combat.fighter(p).dodgedAt = p.tickCount;
			check(!p.isPushable() && RealmEffectsF.slips(p), "but not of a dodge");
			check(!zombie.hasEffect(MobEffects.SLOWNESS), "it is as fast as ever");
		});
		context.waitTicks(3);
		server(s -> check(GearTest.zombies(s).getFirst().hasEffect(MobEffects.SLOWNESS), "whoever is on the way gets slower"));
		context.waitTicks(10);
		server(s -> check(player(s).isPushable(), "afterwards as usual"));
		GearTest.clear(game);

		server(s -> {
			ServerPlayer p = player(s);
			GearTest.wear(p, null);
			GearTest.relic(p, "twilight_thread");
			check(RealmEffectsF.cost(p, Skill.FROST_RING) == Skill.FROST_RING.focus, "skills cost focus");
			p.setAttached(ModAttachments.FOCUS, Skill.BLINK.focus);
			Skills.use(p, "0");
			check(Combat.focus(p) == 0 && RealmEffectsF.cost(p, Skill.FROST_RING) == 0, "Blink pays for the next one: " + Combat.focus(p));
			Skills.use(p, "1");
			check(Combat.fighter(p).ready.getOrDefault(Skill.FROST_RING, 0) > p.tickCount, "which works without focus");
			check(RealmEffectsF.cost(p, Skill.FROST_RING) == Skill.FROST_RING.focus, "but only once");
			p.teleportTo(p.level(), 0.5, p.getY(), 0.5, Set.of(), 0, 0, true);
			GearTest.wear(p, "frostglass");
			GearTest.zombie(p, 0, 6);
			check(RealmEffectsF.taken(p, 5) == 1, "no ice yet");
		});
		context.waitTicks(55);
		context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
		context.waitTicks(5);
		context.takeScreenshot("frostglass_shield");
		context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
		server(s -> {
			ServerPlayer p = player(s);
			Zombie zombie = GearTest.zombies(s).getFirst();
			float half = GearTest.bite(p, zombie, 6);
			p.setHealth(p.getMaxHealth());
			float whole = GearTest.bite(p, zombie, 6);
			check(half > 0 && near(half / whole, 0.5), "the ice halves one hit: " + half + " " + whole);
			p.setHealth(p.getMaxHealth());
			GearTest.wear(p, "soulwillow");
		});
		GearTest.clear(game);
		server(s -> {
			ServerPlayer p = player(s);
			p.setHealth(5);
			p.heal(2);
			check(p.getHealth() == 7, "healing as usual: " + p.getHealth());
			Zombie weak = GearTest.zombie(p, 0, 2);
			weak.setHealth(1);
			weak.hurtServer(p.level(), p.damageSources().playerAttack(p), 10);
			p.setHealth(5);
			p.heal(2);
			check(p.getHealth() == 9, "twice after a victory: " + p.getHealth());
		});
		context.waitTicks(125);
		server(s -> {
			ServerPlayer p = player(s);
			p.setHealth(5);
			p.heal(2);
			check(p.getHealth() == 7, "for 6 seconds: " + p.getHealth());
			GearTest.wear(p, null);
			check(RealmEffectsF.weak(p) == 0.25, "Execution as usual");
			GearTest.relic(p, "spirit_bell");
			check(RealmEffectsF.weak(p) == 0.3, "Execution works earlier");
			GearTest.relic(p, "royal_snowflake");
			Zombie zombie = GearTest.zombie(p, 0, 3);
			GearEffects.broken(p, zombie);
			check(zombie.isFullyFrozen(), "who loses balance freezes");
		});
		context.waitTicks(3);
		context.takeScreenshot("royal_snowflake");
		GearTest.clear(game);
		server(s -> GearTest.relic(player(s), "summit_medal"));
	}

	private void twilightReach() {
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "duskbow");
			Zombie zombie = GearTest.zombie(p, 0, 9);
			Arrow arrow = new Arrow(p.level(), p, new ItemStack(Items.ARROW), p.getMainHandItem());
			arrow.setPos(zombie.getX() + 2, zombie.getY() + 2, zombie.getZ());
			arrow.setDeltaMovement(new Vec3(0, -1, 0));
			p.level().addFreshEntity(arrow);
		});
		context.waitTicks(6);
		context.takeScreenshot("weapon_duskbow");
		server(s -> check(GearTest.zombies(s).getFirst().getHealth() < GearTest.zombies(s).getFirst().getMaxHealth(), "its shadow is hit: " + GearTest.state(s)));
		GearTest.clear(game);
		for (String time : new String[] {"noon", "midnight"}) {
			game.getServer().runCommand("time set " + time);
			server(s -> GearTest.hands(player(s), "sunset_staff"));
			context.waitTicks(30);
			context.getInput().pressMouse(0);
			context.waitTicks(4);
			context.takeScreenshot("weapon_sunset_staff_" + time);
			server(s -> {
				ServerPlayer p = player(s);
				List<Bolt> bolts = p.level().getEntitiesOfClass(Bolt.class, p.getBoundingBox().inflate(30));
				check(bolts.size() == 1, "a bolt: " + bolts);
				check(GearEffects.bolt(p, Element.WATER) == (time.equals("noon") ? Element.FIRE : Element.NEUTRAL), "its element at " + time);
				check(near(GearEffects.factor(p, GearTest.zombie(p, 0, 20)), time.equals("noon") ? 1 : 1.2), "its damage at " + time);
				bolts.forEach(Bolt::discard);
			});
			GearTest.clear(game);
		}
		game.getServer().runCommand("time set noon");
	}

	private void frostglassSpires() {
		server(s -> {
			ServerPlayer p = player(s);
			p.teleportTo(p.level(), 0.5, p.getY(), 0.5, Set.of(), 0, 0, true);
			GearTest.hands(p, "frostglass_spear");
			// Too far for the stab itself
			GearTest.zombie(p, 0, 9);
		});
		GearTest.heavy(context);
		context.waitTicks(15);
		context.takeScreenshot("weapon_frostglass_spear");
		server(s -> check(GearTest.zombies(s).getFirst().getHealth() < GearTest.zombies(s).getFirst().getMaxHealth() && GearTest.zombies(s).getFirst().hasEffect(MobEffects.SLOWNESS), "spikes of ice grow up to it: " + GearTest.state(s)));
		GearTest.clear(game);
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "hussar_sabre");
			Zombie zombie = GearTest.zombie(p, 0, 3);
			check(GearEffects.factor(p, zombie) == 1, "nothing without a sprint");
			p.setSprinting(true);
			check(near(GearEffects.factor(p, zombie), 1.25), "more damage from a sprint: " + GearEffects.factor(p, zombie));
			p.setSprinting(false);
		});
		context.waitTicks(3);
		context.takeScreenshot("weapon_hussar_sabre");
		GearTest.clear(game);
	}

	private void soulwillowValley() {
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "ferry_staff");
			Zombie weak = GearTest.zombie(p, 1, 3);
			GearTest.zombie(p, -1, 7);
			weak.setHealth(1);
			weak.hurtServer(p.level(), p.damageSources().playerAttack(p), 10);
			check(!weak.isAlive(), "a victory");
		});
		context.waitTicks(20);
		context.takeScreenshot("weapon_ferry_staff");
		context.waitTicks(30);
		float[] health = new float[1];
		server(s -> {
			Zombie enemy = GearTest.zombies(s).stream().filter(Zombie::isAlive).findFirst().orElseThrow();
			check(enemy.getHealth() < enemy.getMaxHealth(), "the ghost fights: " + GearTest.state(s));
		});
		context.waitTicks(130);
		server(s -> health[0] = GearTest.zombies(s).getFirst().getHealth());
		context.waitTicks(40);
		server(s -> check(GearTest.zombies(s).getFirst().getHealth() >= health[0], "for 8 seconds"));
		GearTest.clear(game);

		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "willowbow");
			Zombie zombie = GearTest.zombie(p, 0, 12);
			Wolf wolf = EntityType.WOLF.create(p.level(), EntitySpawnReason.COMMAND);
			wolf.setPos(p.getX() + 2, p.getY(), p.getZ() + 12);
			wolf.tame(p);
			p.level().addFreshEntity(wolf);
			wolf.setHealth(5);
			p.setHealth(10);
			GearEffects.afterHit(p, zombie, p.getMainHandItem(), Element.NEUTRAL, false, false, false);
			check(near(wolf.getHealth(), 5 + wolf.getMaxHealth() * 0.05) && near(p.getHealth(), 10 + p.getMaxHealth() * 0.01), "it heals friends: " + wolf.getHealth() + " " + p.getHealth());
			wolf.discard();
		});
		context.waitTicks(3);
		context.takeScreenshot("weapon_willowbow");
		GearTest.clear(game);
	}

	private static boolean near(double a, double b) {
		return Math.abs(a - b) < 0.02;
	}

	private void server(Consumer<MinecraftServer> task) {
		game.getServer().runOnServer(task::accept);
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}
}
