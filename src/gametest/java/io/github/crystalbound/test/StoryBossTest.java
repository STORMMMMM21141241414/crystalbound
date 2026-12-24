package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossMove;
import io.github.crystalbound.boss.BossPart;
import io.github.crystalbound.boss.PaperCopy;
import io.github.crystalbound.boss.ShedSkin;
import io.github.crystalbound.boss.StoryFight;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Element;
import io.github.crystalbound.story.ArenaLanternBlock;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.KeystoneItem;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.last.StarGateBlock;
import io.github.crystalbound.story.arena.LanternArena;
import io.github.crystalbound.story.arena.SkyArena;
import io.github.crystalbound.story.arena.SoulArena;
import java.util.List;
import java.util.UUID;
import com.mojang.authlib.GameProfile;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.gametest.v1.world.TestWorldSave;
import net.fabricmc.fabric.api.entity.FakePlayer;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.projectile.arrow.Arrow;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.entity.EntityTypeTest;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * The bosses of the story: the same checks as for the {@link BeastTest beasts}, and the way through the gate into the arena and back.
 * BEAST=morrowick chooses one, PART=attacks, dodge, fight, pictures or journey only a part.
 */
public class StoryBossTest extends BeastTest {
	private StoryBoss story;

	@Override
	protected boolean story() {
		return true;
	}

	@Override
	protected void journey() {
		story = StoryBoss.of(kind);
		TestWorldSave save;
		try (TestSingleplayerContext world = context.worldBuilder().create()) {
			game = world;
			world.getClientLevel().waitForChunksRender();
			prepare();
			travel();
			rules();
			hitboxes();
			if (kind == io.github.crystalbound.boss.BossKind.MORROWICK) {
				light();
			}
			if (kind == io.github.crystalbound.boss.BossKind.CALLIGRAVE) {
				copies();
			}
			if (kind == io.github.crystalbound.boss.BossKind.TZAKURU) {
				masks();
			}
			if (kind == io.github.crystalbound.boss.BossKind.HOROLITH) {
				echoes();
			}
			if (kind == io.github.crystalbound.boss.BossKind.SKAELOR) {
				platforms();
			}
			if (kind == io.github.crystalbound.boss.BossKind.VIPRESSA) {
				skins();
			}
			if (kind == io.github.crystalbound.boss.BossKind.ROSMARROW) {
				duel();
			}
			if (kind == io.github.crystalbound.boss.BossKind.LETHEWYN) {
				water();
			}
			if (kind == io.github.crystalbound.boss.BossKind.VHOOR) {
				silence();
			}
			if (kind == io.github.crystalbound.boss.BossKind.ORREVANE) {
				night();
			}
			views();
			leave();
			travel();
			win();
			save = world.getWorldSave();
		}
		try (TestSingleplayerContext world = save.open()) {
			game = world;
			context.waitTicks(40);
			server(s -> check(Story.progress(player(s)).hasBeaten(story) && Story.progress(player(s)).count() == 1, story.id() + " still counts after a restart"));
			crumble();
		}
	}

	private ServerLevel cosmos(MinecraftServer server) {
		return server.overworld();
	}

	private boolean inside(MinecraftServer server) {
		return Cosmos.at(server.overworld(), player(server).position()) != null;
	}

	private boolean open(MinecraftServer server) {
		return server.overworld().getBlockState(Arenas.site(story).gate()).getValue(StarGateBlock.OPEN);
	}

	/** Goes through the gate, which awakens the boss. */
	private void travel() {
		server(s -> {
			if (Cosmos.near(s.overworld(), Arenas.site(story).center()) == null) {
				Arenas.build(s.overworld(), story);
			}
			middle = Arenas.site(story).center();
			player(s).setHealth(1024);
			stand(player(s), new Vec3(0, 0, 47));
		});
		context.waitTicks(20);
		server(s -> {
			check(Cosmos.waiting(s.overworld(), Arenas.site(story)) != null, "it stands there already");
			check(Cosmos.fighting(s.overworld(), Arenas.site(story)) == null && open(s), "it sleeps until somebody comes closer, and the gate is open");
			stand(player(s), new Vec3(0, 0, 38));
		});
		context.takeScreenshot(story.id() + "_waits");
		for (int t = 0; t < 40 && !game.getServer().computeOnServer(s -> Cosmos.fighting(s.overworld(), Arenas.site(story)) != null); t++) {
			context.waitTick();
		}
		server(s -> {
			boss = Cosmos.fighting(s.overworld(), Arenas.site(story));
			check(inside(s) && boss != null, "then the boss stands there");
		});
		context.waitTicks(3);
		check(!game.getServer().computeOnServer(this::open), "and the gate is closed");
		context.waitTicks(20);
		check(game.getServer().computeOnServer(s -> boss.move().ordinal() == BossMove.AWAKEN && boss.moveTime(0) < StoryFight.STILL), "it stands still at first");
		context.takeScreenshot(story.id() + "_arrival");
		for (int tick : new int[] {75, 110, 135}) {
			until("awakens " + tick, 150, () -> boss.moveTime(0) >= tick);
			context.takeScreenshot(story.id() + "_awaken_" + tick);
		}
	}

	private void rules() {
		server(s -> {
			ServerPlayer player = player(s);
			BlockPos ground = player.blockPosition().below();
			check(!player.gameMode.destroyBlock(ground) && !cosmos(s).getBlockState(ground).isAir(), "nothing can be broken here");
			check(!open(s), "the gate is closed during the fight");
			player.setHealth(20);
			player.teleportTo(cosmos(s), middle.getX() + 52, Arenas.FLOOR - 26, middle.getZ(), java.util.Set.of(), 0, 0, true);
		});
		context.waitTicks(5);
		server(s -> {
			ServerPlayer player = player(s);
			check(player.isAlive() && player.getHealth() < 20 && player.getY() > Arenas.FLOOR - 1 && player.position().distanceTo(Arenas.site(story).middle()) < Cosmos.EDGE,
					"whoever falls comes back to the edge a little hurt: " + player.getHealth() + " at " + player.position());
			player.setHealth(1024);
		});
	}

	/** Arrows and the hand reach its limbs, but not the air between them. */
	private void hitboxes() {
		until("is awake", 200, () -> boss.move().ordinal() > BossMove.AWAKEN);
		server(s -> {
			boss.fight().order(kind.move(BossMove.IDLE));
			boss.snapTo(Arenas.site(story).middle(), 0, 0);
			boss.setHealth(boss.getMaxHealth());
			// Right in front of it, so that it neither turns nor walks out of the way of the arrow.
			stand(player(s), new Vec3(0, 0, 8.5));
		});
		context.waitTicks(4);
		server(s -> {
			for (BossPart part : boss.body().parts()) {
				check(part.getBoundingBox().getSize() > 0.2, "a box for " + part.name + ": " + part.getBoundingBox());
			}
			check(boss.body().parts().stream().anyMatch(part -> part.getBoundingBox().minY < Arenas.FLOOR + 1.5), "its feet can be reached from the ground");
			BossPart top = boss.body().parts().stream().max(java.util.Comparator.comparingDouble(part -> part.getBoundingBox().maxY)).orElseThrow();
			check(top.getBoundingBox().maxY > Arenas.FLOOR + 9, "its head is far above: " + top.getBoundingBox().maxY);
			boss.invulnerableTime = 0;
			Arrow arrow = EntityType.ARROW.create(cosmos(s), EntitySpawnReason.COMMAND);
			Vec3 aim = top.getBoundingBox().getCenter();
			arrow.setOwner(player(s));
			arrow.setNoGravity(true);
			arrow.setPos(aim.add(0, 0, 14));
			arrow.setDeltaMovement(0, 0, -2);
			cosmos(s).addFreshEntity(arrow);
		});
		context.waitTicks(12);
		check(game.getServer().computeOnServer(s -> boss.getHealth() < boss.getMaxHealth()), "an arrow hits its " + "highest part");
		float before = game.getServer().computeOnServer(s -> {
			boss.fight().order(kind.move(BossMove.IDLE));
			boss.snapTo(Arenas.site(story).middle(), 0, 0);
			boss.invulnerableTime = 0;
			player(s).setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(Items.IRON_SWORD));
			return boss.getHealth();
		});
		context.waitTicks(3);
		server(s -> {
			BossPart foot = boss.body().parts().stream().filter(part -> part.getBoundingBox().minY < Arenas.FLOOR + 1.5).findFirst().orElseThrow();
			Vec3 at = foot.getBoundingBox().getCenter();
			Vec3 spot = new Vec3(at.x, Arenas.FLOOR, foot.getBoundingBox().maxZ + 1.6);
			Vec3 way = at.subtract(spot.add(0, 1.62, 0));
			player(s).teleportTo(cosmos(s), spot.x, spot.y, spot.z, java.util.Set.of(), 180, (float) -Math.toDegrees(Math.atan2(way.y, way.horizontalDistance())), true);
		});
		context.waitTicks(3);
		String target = context.computeOnClient(mc -> String.valueOf(mc.hitResult instanceof net.minecraft.world.phys.EntityHitResult hit ? hit.getEntity().getClass().getSimpleName() : mc.hitResult));
		check(target.equals("BossPart") || target.equals("Beast"), "the crosshair finds a foot: " + target);
		context.getInput().pressMouse(0);
		context.waitTicks(6);
		check(game.getServer().computeOnServer(s -> boss.getHealth()) < before, "and a blow hurts the boss");
	}

	/** Only for Morrowick. */
	private void light() {
		server(s -> {
			boss.fight().order(kind.move(BossMove.IDLE));
			stand(player(s), new Vec3(0, 0, 8));
			// Dark in the middle, bright next to a lantern.
			boss.snapTo(Arenas.site(story).middle(), 0, 0);
		});
		float dark = game.getServer().computeOnServer(this::damage);
		float bright = game.getServer().computeOnServer(s -> {
			Vec3 lantern = LanternArena.lantern(Arenas.site(story).middle(), 0);
			player(s).teleportTo(cosmos(s), lantern.x, Arenas.FLOOR, lantern.z + 4, java.util.Set.of(), 0, 0, true);
			return damage(s);
		});
		check(bright > dark * 2, "hits count in the light: " + bright + ", in the dark " + dark);
		server(s -> boss.fight().order(kind.moves().stream().filter(m -> m.id().equals("snuff")).findFirst().orElseThrow()));
		context.waitTicks(40);
		int burning = game.getServer().computeOnServer(this::burning);
		check(burning == LanternArena.LANTERNS - 1, "it puts one lantern out: " + burning);
		context.takeScreenshot("morrowick_snuffed");
		server(s -> {
			ServerPlayer player = player(s);
			for (int i = 0; i < LanternArena.LANTERNS; i++) {
				BlockPos pos = BlockPos.containing(LanternArena.lantern(Arenas.site(story).middle(), i)).below();
				if (!cosmos(s).getBlockState(pos).getValue(ArenaLanternBlock.LIT)) {
					player.teleportTo(cosmos(s), pos.getX() + 0.5, Arenas.FLOOR, pos.getZ() + 2.5, java.util.Set.of(), 180, 0, true);
					player.gameMode.useItemOn(player, cosmos(s), player.getMainHandItem(), InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(pos), Direction.SOUTH, pos, false));
				}
			}
			check(burning(s) == LanternArena.LANTERNS, "a touch lights it again: " + burning(s));
			boss.fight().order(kind.moves().stream().filter(m -> m.id().equals("steal")).findFirst().orElseThrow());
			stand(player(s), new Vec3(0, 0, 32));
		});
		context.waitTicks(60);
		context.takeScreenshot("morrowick_steal");
		context.waitTicks(20);
		check(game.getServer().computeOnServer(this::burning) == 0, "it steals all light");
		context.takeScreenshot("morrowick_carries");
		server(s -> LanternArena.of(story).prepare(cosmos(s), Arenas.site(story).middle()));
	}

	private int burning(MinecraftServer server) {
		int burning = 0;
		for (int i = 0; i < LanternArena.LANTERNS; i++) {
			burning += cosmos(server).getBlockState(BlockPos.containing(LanternArena.lantern(Arenas.site(story).middle(), i))).getValue(ArenaLanternBlock.LIT) ? 1 : 0;
		}
		return burning;
	}

	/** Only for Calligrave. */
	private void copies() {
		server(s -> {
			boss.snapTo(Arenas.site(story).middle(), 0, 0);
			stand(player(s), new Vec3(0, 0, 14));
			player(s).setHealth(1024);
			boss.fight().order(kind.moves().stream().filter(m -> m.id().equals("copies")).findFirst().orElseThrow());
		});
		context.waitTicks(50);
		context.takeScreenshot("calligrave_copies");
		server(s -> {
			List<PaperCopy> copies = List.copyOf(cosmos(s).getEntities(EntityTypeTest.forClass(PaperCopy.class), copy -> true));
			check(copies.size() == 3, "three copies: " + copies.size());
			copies.getFirst().hurtServer(cosmos(s), boss.damageSources().playerAttack(player(s)), 1);
			check(copies.getFirst().isRemoved(), "one hit tears a copy");
		});
		context.waitTicks(40);
		check(game.getServer().computeOnServer(s -> player(s).getHealth()) < 1024, "the others cut whoever stands still");
		server(s -> boss.fight().order(kind.moves().stream().filter(BossMove::helpless).findFirst().orElseThrow()));
		context.waitTicks(5);
		server(s -> {
			check(cosmos(s).getEntities(EntityTypeTest.forClass(PaperCopy.class), copy -> true).isEmpty(), "they tear when he is dazed");
		});
	}

	/** Only for Tzakuru. */
	private void masks() {
		BossMove change = kind.moves().stream().filter(m -> m.id().equals("change")).findFirst().orElseThrow();
		int[] form = new int[1];
		server(s -> {
			boss.snapTo(Arenas.site(story).middle(), 0, 0);
			stand(player(s), new Vec3(0, 0, 14));
			player(s).setHealth(1024);
			form[0] = boss.form();
			check((form[0] & 7) == form[0] >> 3 && form[0] > 0, "one whole mask at first: " + form[0]);
			boss.fight().order(change);
		});
		context.waitTicks(30);
		context.takeScreenshot("tzakuru_change");
		server(s -> {
			check(boss.form() != form[0], "another mask: " + form[0] + ", " + boss.form());
			form[0] = boss.form();
		});
		Element mask = Element.values()[(form[0] & 7) - 1];
		float right = 0;
		float worst = Float.MAX_VALUE;
		for (Element element : Element.values()) {
			float damage = spell(element);
			if (element.beats(mask)) {
				right = damage;
			} else {
				check(damage < 10, element + " is weak against " + mask + ": " + damage);
				worst = Math.min(worst, damage);
			}
		}
		check(right > worst * 3, "the right element hurts far more: " + right + ", the worst " + worst);
		Element best = java.util.Arrays.stream(Element.values()).filter(e -> e.beats(mask)).findFirst().orElseThrow();
		int hits = 1;
		while (!game.getServer().computeOnServer(s -> boss.move().helpless()) && hits < 20) {
			spell(best);
			hits++;
		}
		check(hits > 3 && hits < 20, "the mask breaks after some hits: " + hits);
		context.waitTicks(20);
		context.takeScreenshot("tzakuru_broken");
	}

	/** What an ability of this element takes from the boss, asked for 10. */
	private float spell(Element element) {
		context.waitTicks(11);
		return game.getServer().computeOnServer(s -> {
			boss.fight().order(kind.move(BossMove.IDLE));
			stand(player(s), new Vec3(0, 0, 14));
			boss.setHealth(boss.getMaxHealth());
			var fighter = Combat.fighter(player(s));
			fighter.spell = element;
			boss.hurtServer(cosmos(s), boss.damageSources().indirectMagic(player(s), player(s)), 10);
			fighter.spell = null;
			return boss.getMaxHealth() - boss.getHealth();
		});
	}

	private BossMove named(String name) {
		return kind.moves().stream().filter(m -> m.id().equals(name)).findFirst().orElseThrow();
	}

	private static int solid(ServerLevel level, Vec3 center) {
		int solid = 0;
		for (int i = 0; i < SkyArena.PLATFORMS; i++) {
			Vec3 at = center.add(SkyArena.middle(i));
			// A blow may have left a hole in the middle, so look at some places of it.
			boolean there = false;
			for (int side = -4; side <= 4; side += 4) {
				there |= !level.getBlockState(BlockPos.containing(at.x + side, Arenas.FLOOR - 1, at.z + side)).isAir();
			}
			solid += there ? 1 : 0;
		}
		return solid;
	}

	/** Only for Skaelor. */
	private void platforms() {
		Vec3 center = Arenas.site(story).middle();
		for (int round = 1; round <= 4; round++) {
			server(s -> {
				Vec3 on = SkyArena.middle(0);
				for (int i = 0; i < SkyArena.PLATFORMS; i++) {
					Vec3 at = center.add(SkyArena.middle(i));
					if (!cosmos(s).getBlockState(BlockPos.containing(at.x, Arenas.FLOOR - 1, at.z)).isAir()) {
						on = SkyArena.middle(i);
					}
				}
				boss.snapTo(center, 0, 0);
				boss.setHealth(boss.getMaxHealth() * 0.45F);
				boss.setEnraged(true);
				player(s).setHealth(1024);
				stand(player(s), new Vec3(on.x, 0, on.z));
				boss.fight().order(named("sunder"));
			});
			context.waitTicks(30);
			context.takeScreenshot("skaelor_crack_" + round);
			context.waitTicks(22);
			context.takeScreenshot("skaelor_broken_" + round);
			int left = game.getServer().computeOnServer(s -> solid(cosmos(s), center));
			check(left >= SkyArena.PLATFORMS / 2 && left < SkyArena.PLATFORMS, "some platforms fall, half of them always stay: " + left);
			server(s -> check(player(s).isAlive(), "a fall does not kill"));
		}
		server(s -> {
			boss.fight().order(kind.move(BossMove.IDLE));
			stand(player(s), new Vec3(0, 0, 9));
		});
		context.waitTicks(330);
		check(game.getServer().computeOnServer(s -> solid(cosmos(s), center)) == SkyArena.PLATFORMS, "they all come back");
	}

	private List<ShedSkin> skinsThere(MinecraftServer server) {
		return List.copyOf(cosmos(server).getEntities(EntityTypeTest.forClass(ShedSkin.class), skin -> skin.isAlive()));
	}

	/** Only for Vipressa. */
	private void skins() {
		for (boolean enraged : new boolean[] {false, true}) {
			server(s -> {
				boss.snapTo(Arenas.site(story).middle(), 0, 0);
				boss.setHealth(boss.getMaxHealth() * (enraged ? 0.45F : 1));
				boss.setEnraged(enraged);
				player(s).setHealth(1024);
				stand(player(s), new Vec3(0, 0, 14));
				boss.fight().order(named("shed"));
			});
			context.waitTicks(55);
			context.takeScreenshot("vipressa_skin" + (enraged ? "_enraged" : ""));
			Vec3[] first = new Vec3[1];
			server(s -> {
				check(skinsThere(s).size() == 1, "she leaves a skin: " + skinsThere(s).size());
				first[0] = skinsThere(s).getFirst().position();
			});
			context.waitTicks(50);
			server(s -> {
				boss.fight().order(kind.move(BossMove.IDLE));
				ShedSkin skin = skinsThere(s).getFirst();
				check(skin.moves() == enraged && (skin.position().distanceTo(first[0]) > 0.5) == enraged, "it moves only when she is enraged: " + skin.position().distanceTo(first[0]));
				Vec3 at = skin.position().subtract(Arenas.site(story).middle());
				stand(player(s), new Vec3(at.x, 0, at.z + 2));
				player(s).setHealth(1024);
				skin.hurtServer(cosmos(s), boss.damageSources().playerAttack(player(s)), 1);
				check(skin.isRemoved(), "one hit bursts it");
			});
			context.waitTicks(30);
			context.takeScreenshot("vipressa_burst" + (enraged ? "_enraged" : ""));
			server(s -> check(player(s).getHealth() < 1024 && player(s).hasEffect(net.minecraft.world.effect.MobEffects.POISON), "and poisons whoever stays there: " + player(s).getHealth()));
		}
		server(s -> player(s).removeAllEffects());
	}

	/** How many of the places around the middle are under water in a layer. */
	private int wet(ServerLevel level, int layer) {
		int wet = 0;
		for (int i = 0; i < 40; i++) {
			Vec3 at = Arenas.site(story).middle().add(Math.cos(i * 2.4) * (4 + i), layer + 0.5, Math.sin(i * 2.4) * (4 + i));
			wet += level.getFluidState(BlockPos.containing(at)).isEmpty() ? 0 : 1;
		}
		return wet;
	}

	/** Only for Lethewyn. */
	private void water() {
		server(s -> {
			var book = io.github.crystalbound.core.SkillBook.EMPTY.learn(io.github.crystalbound.core.Skill.FIRE_BOLT).assign(0, io.github.crystalbound.core.Skill.FIRE_BOLT);
			io.github.crystalbound.Progression.set(player(s), io.github.crystalbound.Progression.get(player(s)).withSkills(book));
			boss.snapTo(Arenas.site(story).middle(), 0, 0);
			boss.setHealth(boss.getMaxHealth());
			player(s).setHealth(1024);
			stand(player(s), new Vec3(0, 0, 14));
			boss.fight().order(named("forget"));
		});
		context.waitTicks(62);
		server(s -> check(Combat.fighter(player(s)).forgotten(player(s).tickCount) == io.github.crystalbound.core.Skill.FIRE_BOLT, "whoever she reaches forgets an ability"));
		context.waitTicks(3);
		context.takeScreenshot("lethewyn_forgotten");
		context.waitTicks(150);
		server(s -> check(Combat.fighter(player(s)).forgotten(player(s).tickCount) == null, "and remembers it after a while"));
		for (boolean enraged : new boolean[] {false, true}) {
			server(s -> {
				check(wet(cosmos(s), 0) == 0, "dry at first");
				boss.setHealth(boss.getMaxHealth() * (enraged ? 0.45F : 1));
				boss.setEnraged(enraged);
				player(s).setHealth(1024);
				boss.fight().order(named("tide"));
			});
			context.waitTicks(52);
			context.takeScreenshot("lethewyn_rising" + (enraged ? "_deep" : ""));
			context.waitTicks(38);
			server(s -> {
				check(wet(cosmos(s), 0) == 40 && (wet(cosmos(s), 1) > 25) == enraged && wet(cosmos(s), 2) == 0, "the water has risen: " + wet(cosmos(s), 0) + ", " + wet(cosmos(s), 1));
				boss.fight().order(named("gaze"));
			});
			context.waitTicks(30);
			context.takeScreenshot("lethewyn_water" + (enraged ? "_deep" : ""));
			if (enraged) {
				server(s -> {
					Vec3 pad = SoulArena.pad(Arenas.site(story).middle(), 0).subtract(Arenas.site(story).middle());
					boss.fight().order(kind.move(BossMove.IDLE));
					stand(player(s), pad.add(0, 0.1, 0));
					player(s).setHealth(1024);
				});
				// The last attack may still land.
				context.waitTicks(50);
				server(s -> player(s).setHealth(1024));
				context.waitTicks(80);
				context.takeScreenshot("lethewyn_leaf");
				server(s -> {
					check(!player(s).isInWater() && player(s).getHealth() == 1024 && player(s).getY() > Arenas.FLOOR + 1.9, "a leaf stays dry: " + player(s).position() + ", " + player(s).getHealth());
					stand(player(s), new Vec3(0, 1, 21));
				});
				context.waitTicks(110);
				server(s -> check(player(s).getHealth() < 1024 && Combat.fighter(player(s)).forgotten(player(s).tickCount) != null, "whoever swims too long forgets: " + player(s).getHealth()));
			}
			server(s -> {
				boss.fight().order(kind.move(BossMove.IDLE));
				stand(player(s), new Vec3(0, 0, 14));
			});
			context.waitTicks(enraged ? 200 : 320);
			server(s -> check(wet(cosmos(s), 0) == 0 && wet(cosmos(s), 1) == 0 && cosmos(s).getBlockState(BlockPos.containing(SoulArena.pad(Arenas.site(story).middle(), 4).add(0, -0.5, 0))).isAir(), "and it runs off again"));
		}
	}

	/** Only for Orrevane. */
	private void night() {
		for (boolean enraged : new boolean[] {false, true}) {
			server(s -> {
				boss.snapTo(Arenas.site(story).middle(), 0, 0);
				boss.setHealth(boss.getMaxHealth() * (enraged ? 0.45F : 1));
				boss.setEnraged(enraged);
				player(s).setHealth(1024);
				stand(player(s), new Vec3(0, 0, 22));
				boss.fight().order(kind.move(BossMove.IDLE));
			});
			context.waitTicks(60);
			float light = context.computeOnClient(mc -> io.github.crystalbound.client.Blackness.light(1));
			check(enraged ? light < 0.1F : light == 1, "its arena is dark only when it is enraged: " + light);
			server(s -> boss.fight().order(named("stars")));
			context.waitTicks(56);
			context.takeScreenshot("orrevane_night" + (enraged ? "_enraged" : ""));
		}
		server(s -> {
			stand(player(s), new Vec3(0, 0, 14));
			boss.fight().order(named("pull"));
		});
		context.waitTicks(70);
		server(s -> {
			double far = player(s).position().subtract(boss.position()).horizontalDistance();
			check(far < 12.5, "it pulls the player in: " + far);
			player(s).setHealth(1024);
		});
		context.waitTicks(60);
	}

	/** Only for Vhoor. What it does itself makes no sound, and it hides only when it is enraged and between its attacks. */
	private void silence() {
		for (boolean enraged : new boolean[] {false, true}) {
			server(s -> {
				boss.snapTo(Arenas.site(story).middle(), 0, 0);
				boss.setHealth(boss.getMaxHealth() * (enraged ? 0.45F : 1));
				boss.setEnraged(enraged);
				player(s).setHealth(1024);
				stand(player(s), new Vec3(0, 0, 14));
			});
			server(s -> boss.fight().order(kind.move(BossMove.IDLE)));
			context.waitTicks(20);
			context.takeScreenshot("vhoor_between" + (enraged ? "_enraged" : ""));
			server(s -> {
				check((boss.form() == io.github.crystalbound.boss.VhoorFight.HIDDEN) == enraged, "hidden between its attacks only when it is enraged: " + boss.form());
				check(boss.isSilent(), "it makes no sound");
				boss.fight().order(named("cage"));
			});
			context.waitTicks(24);
			context.takeScreenshot("vhoor_dust" + (enraged ? "_enraged" : ""));
			check(game.getServer().computeOnServer(s -> boss.form()) == 0, "it can be seen while it attacks");
		}
		server(s -> {
			stand(player(s), new Vec3(0, 0, 14));
			boss.fight().order(named("vanish"));
		});
		context.waitTicks(40);
		check(game.getServer().computeOnServer(s -> boss.form()) == io.github.crystalbound.boss.VhoorFight.HIDDEN, "it is gone");
		context.waitTicks(18);
		server(s -> check(boss.form() == 0 && boss.position().subtract(Arenas.site(story).middle()).z > 16, "and stands behind the player: " + boss.position().subtract(Arenas.site(story).middle())));
		context.waitTicks(40);
	}

	/** Only for Rosmarrow. */
	private void duel() {
		server(s -> {
			boss.snapTo(Arenas.site(story).middle(), 0, 0);
			boss.setHealth(boss.getMaxHealth() * 0.8F);
			stand(player(s), new Vec3(0, 0, 7));
			player(s).setHealth(1024);
			boss.fight().order(kind.move(BossMove.IDLE));
			float before = boss.getHealth();
			check(boss.strike(cosmos(s), player(s), 10, 0) && boss.getHealth() > before, "a hit heals the knight: " + before + ", " + boss.getHealth());
			ItemStack shield = new ItemStack(net.minecraft.world.item.Items.SHIELD);
			var buckler = io.github.crystalbound.core.ShieldKind.BUCKLER;
			shield.set(io.github.crystalbound.ModComponents.SHIELD, buckler);
			shield.set(net.minecraft.core.component.DataComponents.BLOCKS_ATTACKS, io.github.crystalbound.ModComponents.blocking(buckler));
			player(s).setItemInHand(InteractionHand.OFF_HAND, shield);
		});
		int parries = 0;
		while (!game.getServer().computeOnServer(s -> boss.move().helpless()) && parries < 9) {
			context.waitTicks(28);
			server(s -> {
				boss.fight().order(kind.move(BossMove.IDLE));
				boss.snapTo(Arenas.site(story).middle(), 0, 0);
				stand(player(s), new Vec3(0, 0, 7));
			});
			context.getInput().holdKey(options -> options.keyUse);
			context.waitTicks(3);
			server(s -> {
				float health = boss.getHealth();
				player(s).setHealth(1024);
				boss.strike(cosmos(s), player(s), 10, 0);
				check(player(s).getHealth() == 1024 && boss.getHealth() <= health, "a perfect block stops the hit, and nothing heals the knight");
			});
			context.getInput().releaseKey(options -> options.keyUse);
			parries++;
			context.waitTick();
		}
		check(parries == 5, "five perfect blocks bring the knight to its knees: " + parries);
		context.waitTicks(20);
		context.takeScreenshot("rosmarrow_beaten_guard");
		server(s -> player(s).setItemInHand(InteractionHand.OFF_HAND, ItemStack.EMPTY));
	}

	/** Only for Horolith. */
	private void echoes() {
		for (boolean enraged : new boolean[] {false, true}) {
			server(s -> {
				boss.snapTo(Arenas.site(story).middle(), 0, 0);
				boss.setHealth(boss.getMaxHealth() * (enraged ? 0.45F : 1));
				boss.setEnraged(enraged);
				boss.fight().order(kind.move(BossMove.IDLE));
				boss.fight().resume();
			});
			java.util.List<String> moves = new java.util.ArrayList<>();
			java.util.List<Integer> ticks = new java.util.ArrayList<>();
			BossMove[] now = {null};
			int back = -1;
			for (int t = 0; t < 3000 && (back < 0 || moves.size() < back + 5); t++) {
				context.waitTick();
				server(s -> {
					player(s).setHealth(1024);
					BossMove move = boss.move();
					if (move != now[0]) {
						now[0] = move;
						if (move.ordinal() > BossMove.DEATH) {
							moves.add(move.id());
							ticks.add(0);
						}
					}
					if (move.ordinal() > BossMove.DEATH) {
						ticks.set(ticks.size() - 1, ticks.getLast() + 1);
					}
				});
				if (back < 0 && !moves.isEmpty() && moves.getLast().equals("rewind") && moves.size() > 3) {
					back = moves.size() - 1;
					context.waitTicks(30);
					context.takeScreenshot("horolith_rewind" + (enraged ? "_enraged" : ""));
				}
			}
			check(back >= 3 && moves.size() > back + 4, "turns its hands back" + (enraged ? " when enraged: " : ": ") + moves);
			check(moves.subList(back - 3, back).equals(moves.subList(back + 1, back + 4)), "the same three attacks in the same order: " + moves);
			for (int i = 1; i <= 3; i++) {
				check(enraged == ticks.get(back + i) < ticks.get(back - 4 + i) * 0.85, "repeats " + moves.get(back + i) + " in " + ticks.get(back + i) + " ticks instead of " + ticks.get(back - 4 + i));
			}
		}
	}

	private void views() {
		server(s -> {
			player(s).setGameMode(GameType.CREATIVE);
			boss.fight().order(kind.move(BossMove.IDLE));
			boss.snapTo(Arenas.site(story).middle(), 0, 0);
			look(player(s), new Vec3(0, 34, 74), new Vec3(0, 0, 0));
		});
		context.waitTicks(40);
		context.takeScreenshot(story.id() + "_arena_above");
		server(s -> look(player(s), new Vec3(22, 1, 30), new Vec3(-4, 8, 0)));
		context.waitTicks(20);
		context.takeScreenshot(story.id() + "_arena_ground");
		server(s -> look(player(s), new Vec3(-60, -12, 60), new Vec3(0, -6, 0)));
		context.waitTicks(20);
		context.takeScreenshot(story.id() + "_arena_below");
		server(s -> {
			player(s).getAbilities().flying = false;
			player(s).setGameMode(GameType.SURVIVAL);
			player(s).onUpdateAbilities();
			stand(player(s), new Vec3(0, 0, 35));
		});
		context.waitTicks(5);
	}

	/** Everybody has died: ten seconds later the boss is gone and the gate open. */
	private void leave() {
		server(s -> player(s).setGameMode(GameType.SPECTATOR));
		until("leaves when nobody is there", 260, () -> boss.isRemoved());
		server(s -> {
			check(!Story.progress(player(s)).hasBeaten(story), "which is no win");
			player(s).setGameMode(GameType.SURVIVAL);
			stand(player(s), new Vec3(0, 0, 49));
		});
		context.waitTicks(5);
		server(s -> check(open(s), "and the gate opens"));
	}

	/** Two players, each with a Keystone of their own. */
	private void win() {
		FakePlayer[] friend = new FakePlayer[1];
		until("fights", 200, () -> boss.move().ordinal() > BossMove.AWAKEN);
		server(s -> {
			friend[0] = FakePlayer.get(cosmos(s), new GameProfile(UUID.nameUUIDFromBytes("friend".getBytes()), "Friend"));
			friend[0].setGameMode(GameType.SURVIVAL);
			Vec3 spot = Arenas.site(story).middle().add(12, 0, 20);
			friend[0].snapTo(spot.x, spot.y, spot.z);
			cosmos(s).addNewPlayer(friend[0]);
			player(s).getInventory().clearContent();
			stand(player(s), new Vec3(-6, 0, 20));
			boss.invulnerableTime = 0;
			boss.hurtServer(cosmos(s), boss.damageSources().playerAttack(friend[0]), 10);
		});
		context.waitTicks(15);
		server(s -> check(hit(s, 100_000), "a deadly blow"));
		until("vanishes", 200, () -> boss.isRemoved());
		context.waitTicks(2);
		server(s -> {
			check(Story.progress(player(s)).hasBeaten(story) && Story.progress(friend[0]).hasBeaten(story), "the win counts for both");
			String keystone = story.keystone();
			var item = ModItems.byName(keystone);
			List<ItemEntity> lying = List.copyOf(cosmos(s).getEntities(EntityTypeTest.forClass(ItemEntity.class), e -> e.getItem().is(item)));
			int all = player(s).getInventory().countItem(item) + friend[0].getInventory().countItem(item) + lying.stream().mapToInt(e -> e.getItem().getCount()).sum();
			check(all == 2, "a Keystone for each of them: " + all);
			// Else it would be picked up on the way.
			lying.forEach(Entity::discard);
			check(cosmos(s).getBlockState(middle).is(ModBlocks.COSMOS_LIGHT), "a light in the middle");
			cosmos(s).removePlayerImmediately(friend[0], Entity.RemovalReason.DISCARDED);
			player(s).getInventory().clearContent();
			player(s).getInventory().add(Story.keystone(s, story));
			stand(player(s), new Vec3(0, 0, 10));
		});
		context.waitTicks(20);
		context.takeScreenshot(story.id() + "_light");
		server(s -> stand(player(s), Vec3.ZERO));
		context.waitTicks(20);
		server(s -> {
			check(!inside(s) && player(s).blockPosition().closerThan(Arenas.site(story).exit(), 3), "which leads home");
			stand(player(s), new Vec3(0, 0, 30));
		});
		context.waitTicks(20);
		server(s -> {
			check(Cosmos.fighting(s.overworld(), Arenas.site(story)) == null && open(s), "the boss rests now");
			check(Cosmos.rest(s.overworld(), Arenas.site(story)) > Cosmos.REST - 2000, "for three days");
			player(s).teleportTo(s.overworld(), 0.5, -60, 0.5, java.util.Set.of(), 0, 0, true);
		});
		context.waitTicks(20);
	}

	/** When the cycle begins again, its Keystones are worth nothing any more. */
	private void crumble() {
		var item = ModItems.byName(story.keystone());
		context.waitTicks(25);
		server(s -> {
			check(player(s).getInventory().countItem(item) == 1, "a Keystone of this cycle stays: " + player(s).getInventory().countItem(item));
			ItemStack old = Story.keystone(s, story);
			Story.repeat(s);
			check(!KeystoneItem.fits(old, player(s).level()) && KeystoneItem.fits(Story.keystone(s, story), player(s).level()), "only new ones fit");
			check(Story.progress(player(s)).count() == 0 && Story.progress(player(s)).loops() == 1, "the story begins again");
		});
		context.waitTicks(25);
		server(s -> {
			check(player(s).getInventory().countItem(item) == 0, "the old one crumbles");
			check(Cosmos.rest(s.overworld(), Arenas.site(story)) == 0, "and the boss is back at once");
		});
	}
}
