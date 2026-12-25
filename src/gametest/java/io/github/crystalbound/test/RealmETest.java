package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.Progression;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.core.Skill;
import io.github.crystalbound.core.SkillBook;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.gear.RealmEffectsE;
import io.github.crystalbound.skill.Skills;
import java.util.List;
import java.util.Set;
import java.util.function.Consumer;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.effect.MobEffects;
import net.minecraft.world.entity.monster.zombie.Zombie;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

/** The gear of Sunken Library, Ember Orchard and Bloodrose Thicket. The biomes themselves are visited by RealmTest. */
public class RealmETest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext game;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			game = world;
			GearTest.prepare(context, world);
			for (String set : new String[] {"archivist", "orchard", "bloodrose"}) {
				server(s -> GearTest.wear(player(s), set));
				context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.THIRD_PERSON_FRONT));
				context.waitTicks(25);
				context.takeScreenshot("set_" + set);
				context.runOnClient(mc -> mc.options.setCameraType(net.minecraft.client.CameraType.FIRST_PERSON));
			}
			worn();
			sunkenLibrary();
			emberOrchard();
			bloodroseThicket();
		}
	}

	private void worn() {
		server(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			GearTest.wear(p, "archivist");
			check(near(RealmEffectsE.skill(p, Element.WATER), 1.1), "skills deal more damage");
			GearTest.wear(p, "orchard");
			check(RealmEffectsE.skill(p, Element.WATER) == 1, "skills as usual");
			p.igniteForSeconds(5);
			p.invulnerableTime = 0;
			check(!p.hurtServer(p.level(), p.damageSources().lava(), 4) && p.getHealth() == p.getMaxHealth() && !p.isOnFire(), "fire does nothing: " + p.getHealth());
			check(p.hurtServer(p.level(), p.damageSources().cactus(), 4), "but thorns do");
			GearTest.wear(p, "bloodrose");
			p.setHealth(10);
			Zombie weak = GearTest.zombie(p, 0, 2);
			weak.setHealth(1);
			weak.hurtServer(p.level(), p.damageSources().playerAttack(p), 10);
			check(!weak.isAlive() && near(p.getHealth(), 10 + p.getMaxHealth() * 0.03), "a victory heals: " + p.getHealth());
			GearTest.wear(p, null);
			GearTest.relic(p, "ember_seal");
			check(near(RealmEffectsE.skill(p, Element.FIRE), 1.12) && RealmEffectsE.skill(p, Element.WATER) == 1, "more damage with fire");
			GearTest.relic(p, "royal_seal");
			check(GearEffects.factor(p, GearTest.zombie(p, 0, 3)) == 1, "only bosses take more damage");
			GearTest.hands(p, "harvest_sword");
			GearTest.relic(p, "rose_signet");
			Zombie zombie = GearTest.zombie(p, 0, 4);
			p.setAttached(ModAttachments.FOCUS, 0);
			GearEffects.afterHit(p, zombie, p.getMainHandItem(), Element.NEUTRAL, false, false, true);
			check(Combat.focus(p) == 0, "no more focus from others");
			Combat.bleed(p, zombie);
			GearEffects.afterHit(p, zombie, p.getMainHandItem(), Element.NEUTRAL, false, false, true);
			check(Combat.focus(p) > 0, "more focus from bleeding enemies: " + Combat.focus(p));
			GearTest.relic(p, "summit_medal");
		});
		GearTest.clear(game);
		shield("volume_shield");
		shield("rosewindow_shield");
	}

	private void shield(String name) {
		server(s -> {
			ServerPlayer p = player(s);
			// A shield needs a weapon beside it.
			GearTest.hands(p, "harvest_sword");
			p.setItemInHand(InteractionHand.OFF_HAND, GearTest.stack(name));
			p.setAttached(ModAttachments.FOCUS, 0);
			p.setHealth(10);
			GearTest.zombie(p, 0, 6);
		});
		// Long enough for the block to be a perfect one
		context.waitTicks(30);
		context.getInput().holdMouse(1);
		context.waitTicks(3);
		int[] before = new int[1];
		server(s -> {
			ServerPlayer p = player(s);
			check(p.isBlocking(), name + " is raised");
			Zombie zombie = GearTest.zombies(s).getFirst();
			if (name.equals("rosewindow_shield")) {
				float health = p.getHealth();
				GearTest.bite(p, zombie, 5);
				check(near(p.getHealth() - health, p.getMaxHealth() * 0.03), "a perfect block heals: " + health + " " + p.getHealth());
			}
		});
		context.takeScreenshot("shield_" + name);
		context.waitTicks(20);
		server(s -> {
			ServerPlayer p = player(s);
			Zombie zombie = GearTest.zombies(s).getFirst();
			before[0] = (int) Combat.focus(p);
			if (name.equals("volume_shield")) {
				GearTest.bite(p, zombie, 2);
				check(Combat.focus(p) == before[0], "nothing for a bite");
				Arrow arrow = new Arrow(p.level(), zombie, new ItemStack(Items.ARROW), null);
				arrow.setPos(p.getX(), p.getEyeY(), p.getZ() + 1);
				p.invulnerableTime = 0;
				p.hurtServer(p.level(), p.damageSources().arrow(arrow, zombie), 2);
				check(Combat.focus(p) == before[0] + 5, "focus for an arrow: " + before[0] + " " + Combat.focus(p));
			}
		});
		context.getInput().releaseMouse(1);
		GearTest.clear(game);
	}

	private void sunkenLibrary() {
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "quillbow");
			Zombie first = GearTest.zombie(p, 0, 6);
			GearTest.zombie(p, 1.5, 6);
			GearEffects.afterHit(p, first, p.getMainHandItem(), Element.NEUTRAL, false, false, false);
		});
		context.waitTicks(10);
		server(s -> check(GearTest.zombies(s).stream().allMatch(z -> z.getHealth() == z.getMaxHealth()), "the arrow still sticks"));
		context.waitTicks(12);
		context.takeScreenshot("weapon_quillbow");
		server(s -> check(GearTest.zombies(s).stream().allMatch(z -> z.getHealth() < z.getMaxHealth()), "and explodes: " + GearTest.state(s)));
		GearTest.clear(game);

		server(s -> {
			ServerPlayer p = player(s);
			Progression.set(p, new PlayerProgress(50, 0, 0, 0, List.of(), Set.of(), Set.of(), new SkillBook(Set.of(Skill.FROST_RING, Skill.METEOR), List.of("frost_ring", "meteor"), true)));
			GearTest.hands(p, "tome_staff");
			Zombie zombie = GearTest.zombie(p, 0, 3);
			check(!Skills.echo(p, 0.5), "no skill to repeat yet");
			p.setAttached(ModAttachments.FOCUS, 100);
			Skills.use(p, "0");
			float whole = zombie.getMaxHealth() - zombie.getHealth();
			zombie.setHealth(zombie.getMaxHealth());
			zombie.invulnerableTime = 0;
			double focus = Combat.focus(p);
			RealmEffectsE.charged(p);
			float half = zombie.getMaxHealth() - zombie.getHealth();
			check(whole > 0 && near(half / whole, 0.5) && Combat.focus(p) == focus, "the staff repeats the skill: " + whole + " " + half);
			zombie.setHealth(zombie.getMaxHealth());
			RealmEffectsE.charged(p);
			check(zombie.getHealth() == zombie.getMaxHealth(), "not again right away");
		});
		context.waitTicks(2);
		context.takeScreenshot("weapon_tome_staff");
		GearTest.clear(game);
		// The meteor hits much later than it is called.
		float[] hurt = new float[2];
		for (int i = 0; i < 2; i++) {
			int n = i;
			server(s -> {
				ServerPlayer p = player(s);
				// Away from the crater of the first one
				p.teleportTo(p.level(), 0.5 + n * 24, p.getY(), 0.5, Set.of(), 0, 0, true);
				GearTest.zombie(p, 0, 9);
				p.setAttached(ModAttachments.FOCUS, 100);
				if (n == 0) {
					Skills.use(p, "1");
				} else {
					Skills.echo(p, 0.5);
				}
			});
			context.waitTicks(28);
			server(s -> hurt[n] = GearTest.zombies(s).getFirst().getMaxHealth() - GearTest.zombies(s).getFirst().getHealth());
			context.waitTicks(100);
			GearTest.clear(game);
		}
		check(hurt[0] > 0 && Math.abs(hurt[1] / hurt[0] - 0.5) < 0.08, "and that of a repeated one is weak, too: " + hurt[0] + " " + hurt[1]);
	}

	private void emberOrchard() {
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "harvest_sword");
			var ready = Combat.fighter(p).ready;
			ready.put(Skill.FROST_RING, p.tickCount + 100);
			ready.put(Skill.METEOR, p.tickCount + 900);
			Zombie weak = GearTest.zombie(p, 0, 2);
			weak.setHealth(1);
			weak.hurtServer(p.level(), p.damageSources().playerAttack(p), 10);
			check(ready.get(Skill.METEOR) <= p.tickCount && ready.get(Skill.FROST_RING) == p.tickCount + 100, "a victory makes a skill ready: " + ready);
		});
		context.waitTicks(3);
		context.takeScreenshot("weapon_harvest_sword");
		GearTest.clear(game);

		server(s -> {
			ServerPlayer p = player(s);
			p.teleportTo(p.level(), 60.5, p.getY(), 0.5, Set.of(), 0, 0, true);
			GearTest.hands(p, "phoenix_bow");
			Zombie far = GearTest.zombie(p, 0, 10);
			GearTest.zombie(p, 0, 5);
			GearTest.zombie(p, 4, 5);
			GearEffects.afterHit(p, far, p.getMainHandItem(), Element.NEUTRAL, false, false, false);
		});
		context.waitTicks(12);
		context.takeScreenshot("weapon_phoenix_bow");
		server(s -> check(GearTest.zombies(s).stream().allMatch(z -> z.isOnFire() == z.getX() < player(s).getX() + 2), "the arrow burns all on its way back: " + GearTest.state(s)));
		GearTest.clear(game);
	}

	private void bloodroseThicket() {
		String[] swords = {"tyrant_sword", "bloodrose_blade"};
		for (int i = 0; i < 2; i++) {
			int n = i;
			server(s -> {
				ServerPlayer p = player(s);
				GearTest.hands(p, swords[n]);
				Zombie zombie = GearTest.zombie(p, 0, 2);
				GearEffects.afterHit(p, zombie, p.getMainHandItem(), Element.NEUTRAL, true, false, true);
				check(Combat.bleeds(zombie) == (n == 1), swords[n] + " and bleeding");
				Combat.bleed(p, zombie);
			});
			context.waitTicks(100);
			server(s -> check(Combat.bleeds(GearTest.zombies(s).getFirst()) == (n == 1), swords[n] + " after 5 seconds"));
			if (n == 1) {
				context.takeScreenshot("weapon_bloodrose_blade");
				context.waitTicks(70);
				server(s -> check(!Combat.bleeds(GearTest.zombies(s).getFirst()), "not for ever"));
			}
			GearTest.clear(game);
		}
		server(s -> {
			ServerPlayer p = player(s);
			GearTest.hands(p, "briar_spear");
			Zombie zombie = GearTest.zombie(p, 0, 3);
			GearEffects.afterHit(p, zombie, p.getMainHandItem(), Element.NEUTRAL, false, false, true);
			check(zombie.getHealth() == zombie.getMaxHealth(), "the thorns have to grow");
		});
		context.waitTicks(8);
		context.takeScreenshot("weapon_briar_spear");
		server(s -> check(GearTest.zombies(s).getFirst().getHealth() < GearTest.zombies(s).getFirst().getMaxHealth() && GearTest.zombies(s).getFirst().hasEffect(MobEffects.SLOWNESS), "thorns hurt and slow down: " + GearTest.state(s)));
		context.waitTicks(60);
		server(s -> GearTest.zombies(s).getFirst().setHealth(GearTest.zombies(s).getFirst().getMaxHealth()));
		context.waitTicks(30);
		server(s -> check(GearTest.zombies(s).getFirst().getHealth() == GearTest.zombies(s).getFirst().getMaxHealth(), "and wither"));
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
