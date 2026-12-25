package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModEntities;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.Network;
import io.github.crystalbound.combat.Combat;
import io.github.crystalbound.core.Quest;
import io.github.crystalbound.city.shop.Counter;
import io.github.crystalbound.guild.Good;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryProgress;
import io.github.crystalbound.story.temple.StoryTempleStructure;
import io.github.crystalbound.village.Townsman;
import java.util.List;
import java.util.Set;
import java.util.concurrent.atomic.AtomicInteger;
import java.util.concurrent.atomic.AtomicReference;
import java.util.function.Predicate;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.client.CameraType;
import net.minecraft.client.gui.screens.inventory.InventoryScreen;
import net.minecraft.client.resources.language.I18n;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.StructureTags;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.EntitySpawnReason;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.inventory.ClickAction;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.levelgen.structure.Structure;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** The Hunter Guild in a real world: its shop, the two searches and what every good does. */
public class GuildTest implements FabricClientGameTest {
	/** The longest tick of the server in microseconds while a search was running. */
	private static final AtomicInteger LONGEST = new AtomicInteger();
	private static long began;
	private BlockPos home;
	private int master;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		ServerTickEvents.START_SERVER_TICK.register(s -> began = System.nanoTime());
		ServerTickEvents.END_SERVER_TICK.register(s -> LONGEST.accumulateAndGet((int) ((System.nanoTime() - began) / 1000), Math::max));
		String seed = System.getenv().getOrDefault("SEED", "4711");
		try (TestSingleplayerContext game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(s -> s.setSeed(seed)).create()) {
			game.getServer().runCommand("gamerule minecraft:spawn_mobs false");
			game.getServer().runCommand("gamerule minecraft:advance_time false");
			game.getServer().runCommand("time set 3000");
			game.getServer().runCommand("gamemode survival @a");
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				ServerLevel level = s.overworld();
				home = new BlockPos(p.blockPosition().getX(), 160, p.blockPosition().getZ());
				BlockPos.betweenClosed(home.offset(-9, -1, -9), home.offset(9, -1, 9)).forEach(pos -> level.setBlockAndUpdate(pos, net.minecraft.world.level.block.Blocks.SPRUCE_PLANKS.defaultBlockState()));
				home(p);
				p.getInventory().add(new ItemStack(Items.EMERALD, 64));
				p.getInventory().add(new ItemStack(Items.EMERALD, 64));
				p.getInventory().add(new ItemStack(ModItems.CULT_MEDALLION, 40));
			});
			context.waitTicks(100);
			if ("notes".equals(System.getenv("PART"))) {
				notes(context, game);
				return;
			}
			shop(context, game);
			limits(context, game);
			map(context, game);
			compass(context, game);
			small(context, game);
			camp(context, game);
			cloak(context, game);
			scroll(context, game);
			notes(context, game);
		}
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private void home(ServerPlayer p) {
		p.teleportTo(p.level().getServer().overworld(), home.getX() + 0.5, home.getY(), home.getZ() + 0.5, Set.of(), 0, 5, true);
	}

	private static Item item(Good good) {
		return ModItems.byName(good.id());
	}

	private static ItemStack find(ServerPlayer p, Item item) {
		for (int i = 0; i < p.getInventory().getContainerSize(); i++) {
			if (p.getInventory().getItem(i).is(item)) {
				return p.getInventory().getItem(i);
			}
		}
		return ItemStack.EMPTY;
	}

	/** Opens the shop as a click on the guild master does. */
	private void open(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.level().getEntities(ModEntities.TOWNSMAN, t -> true).forEach(net.minecraft.world.entity.Entity::discard);
			Townsman person = ModEntities.TOWNSMAN.create(p.level(), EntitySpawnReason.COMMAND);
			person.setRole(Townsman.Role.HUNTER);
			person.snapTo(p.getX(), p.getY(), p.getZ() + 2.5, 180, 0);
			person.setYHeadRot(180);
			p.level().addFreshEntity(person);
			master = person.getId();
		});
		context.waitTicks(15);
		game.getServer().runOnServer(s -> ((Townsman) s.overworld().getEntity(master)).mobInteract(player(s), InteractionHand.MAIN_HAND));
		context.waitTicks(5);
		check(context.computeOnClient(mc -> mc.screen != null && mc.screen.getClass().getSimpleName().equals("GuildScreen")), "the guild master shows his goods");
	}

	/** Where the mouse is over a good, from the upper left corner of its field. */
	private static void mouse(ClientGameTestContext context, int number, int dx, int dy) {
		double[] at = context.computeOnClient(mc -> {
			double scale = mc.getWindow().getGuiScale();
			return new double[] {(mc.screen.width / 2 - 128 + 8 + number % 2 * 121 + dx) * scale, (mc.screen.height / 2 - 103 + 25 + number / 2 * 23 + dy) * scale};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(2);
	}

	private static void click(ClientGameTestContext context, int number, int dx, int dy) {
		mouse(context, number, dx, dy);
		context.getInput().pressMouse(0);
		context.waitTicks(5);
	}

	private void deal(ClientGameTestContext context, String what, boolean medallions) {
		context.runOnClient(mc -> ClientPlayNetworking.send(new Guild.DealPayload(master, what, medallions)));
		context.waitTicks(4);
	}

	private static void on(TestSingleplayerContext game, Predicate<ServerPlayer> test, String what) {
		game.getServer().runOnServer(s -> check(test.test(player(s)), what));
	}

	private static void until(ClientGameTestContext context, TestSingleplayerContext game, Predicate<ServerPlayer> test, int seconds, String what) {
		for (int i = 0; i < seconds * 4; i++) {
			if (game.getServer().computeOnServer(s -> test.test(player(s)))) {
				check(true, what + " after " + i / 4.0 + " s");
				return;
			}
			context.waitTicks(5);
		}
		System.out.println("[guild] inventory: " + game.getServer().computeOnServer(s -> player(s).getInventory().getNonEquipmentItems().toString()));
		check(false, what);
	}

	private static int money(ServerPlayer p) {
		return p.getInventory().countItem(Items.EMERALD);
	}

	private void shop(ClientGameTestContext context, TestSingleplayerContext game) {
		open(context, game);
		context.takeScreenshot("guild_shop");
		mouse(context, Good.HUNTERS_COMPASS.ordinal(), 40, 6);
		context.takeScreenshot("guild_shop_compass");
		LONGEST.set(0);
		click(context, Good.HUNTERS_COMPASS.ordinal(), 40, 6);
		on(game, p -> money(p) == 120 && find(p, item(Good.HUNTERS_COMPASS)).has(Guild.QUARRY), "a click buys the compass for 8 emeralds");
		System.out.println("[guild] found at once: " + game.getServer().computeOnServer(s -> find(player(s), item(Good.HUNTERS_COMPASS)).has(DataComponents.LODESTONE_TRACKER)));
		context.takeScreenshot("guild_shop_owned");
		deal(context, "hunters_compass", false);
		on(game, p -> money(p) == 120 && p.getInventory().countItem(item(Good.HUNTERS_COMPASS)) == 1, "no second compass to the same boss");
		tooltip(context, Good.HUNTERS_COMPASS, "guild_compass_searching");
		until(context, game, p -> find(p, item(Good.HUNTERS_COMPASS)).has(DataComponents.LODESTONE_TRACKER), 90, "the compass finds a temple");
		System.out.println("[guild] longest tick during the search: " + LONGEST.get() / 1000 + " ms");
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos at = find(player(s), item(Good.HUNTERS_COMPASS)).get(DataComponents.LODESTONE_TRACKER).target().orElseThrow().pos();
			var temple = level.structureManager().getStructureWithPieceAt(at, holder -> holder.value() instanceof StoryTempleStructure);
			check(temple.isValid() && ((StoryTempleStructure) temple.getStructure()).boss() == StoryBoss.MORROWICK, "a temple of Morrowick stands there: " + at);
			var structures = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE);
			Structure morrowick = temple.getStructure();
			long time = System.nanoTime();
			var other = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(structures.wrapAsHolder(morrowick)), home, 40, false);
			System.out.println("[guild] Minecraft needs " + (System.nanoTime() - time) / 1000000 + " ms");
			check(other != null && Math.hypot(at.getX() - home.getX(), at.getZ() - home.getZ()) <= Math.hypot(other.getFirst().getX() - home.getX(), other.getFirst().getZ() - home.getZ()) + 90,
					"and none is nearer: " + (other == null ? null : other.getFirst()));
		});
		tooltip(context, Good.HUNTERS_COMPASS, "guild_compass_found");
	}

	/** Shows the inventory with the mouse on an item. */
	private static void tooltip(ClientGameTestContext context, Good good, String picture) {
		context.runOnClient(mc -> mc.setScreen(new InventoryScreen(mc.player)));
		context.waitTicks(3);
		double[] at = context.computeOnClient(mc -> {
			double scale = mc.getWindow().getGuiScale();
			for (var slot : mc.player.inventoryMenu.slots) {
				if (slot.getItem().is(item(good))) {
					return new double[] {(mc.screen.width / 2 - 88 + slot.x + 8) * scale, (mc.screen.height / 2 - 83 + slot.y + 8) * scale};
				}
			}
			return new double[] {0, 0};
		});
		context.getInput().setCursorPos(at[0], at[1]);
		context.waitTicks(3);
		context.takeScreenshot(picture);
		context.runOnClient(mc -> mc.setScreen(null));
	}

	private void limits(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> player(s).getInventory().add(new ItemStack(ModItems.byName("hide"), 64)));
		open(context, game);
		for (int i = 0; i < 5; i++) {
			click(context, Good.RATIONS.ordinal(), 40, 6);
		}
		on(game, p -> money(p) == 108 && p.getInventory().countItem(item(Good.RATIONS)) == 16, "rations four times a day, four pieces each");
		for (Good good : List.of(Good.BOSS_NOTES, Good.FOCUS_TONIC, Good.REPAIR_KIT, Good.RETURN_SCROLL, Good.HUNTERS_CAMPFIRE, Good.HUNTERS_CAMPFIRE, Good.ALPHA_TRAIL)) {
			deal(context, good.id(), false);
		}
		on(game, p -> money(p) == 108 - 4 - 4 - 5 - 6 - 10 - 6 && p.getInventory().countItem(item(Good.HUNTERS_CAMPFIRE)) == 1, "every good has its price, and one campfire is enough for a day");
		deal(context, "hunters_cloak", false);
		on(game, p -> p.getInventory().countItem(item(Good.HUNTERS_CLOAK)) == 0, "no cloak for emeralds");
		click(context, Good.HUNTERS_CLOAK.ordinal(), 40, 6);
		on(game, p -> p.getInventory().countItem(item(Good.HUNTERS_CLOAK)) == 1 && p.getInventory().countItem(ModItems.CULT_MEDALLION) == 20, "but for 20 medallions");
		mouse(context, Good.RATIONS.ordinal(), 40, 6);
		context.takeScreenshot("guild_shop_sold_out");
		// The other page
		double[] tab = context.computeOnClient(mc -> new double[] {(mc.screen.width / 2 - 128 + 228) * mc.getWindow().getGuiScale(), (mc.screen.height / 2 - 103 + 13) * mc.getWindow().getGuiScale()});
		context.getInput().setCursorPos(tab[0], tab[1]);
		context.getInput().pressMouse(0);
		context.waitTicks(3);
		int before = game.getServer().computeOnServer(s -> money(player(s)));
		click(context, Quest.MATERIALS.indexOf("hide"), 40, 6);
		context.takeScreenshot("guild_sell");
		for (int i = 0; i < 13; i++) {
			deal(context, "hide", false);
		}
		on(game, p -> money(p) == before + 12 && p.getInventory().countItem(ModItems.byName("hide")) == 4, "the guild buys 12 times 5 hides");
		// What single monsters leave
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(Counter.names(p).isEmpty(), "no other page is open yet");
			for (Object[] loot : new Object[][] {{"drift_parasol", 11}, {"pristine_drift_parasol", 2}, {"whisper_seed", 2}}) {
				p.getInventory().add(new ItemStack(ModItems.byName((String) loot[0]), (int) loot[1]));
			}
		});
		double[] tab2 = context.computeOnClient(mc -> new double[] {(mc.screen.width / 2 - 128 + 8 + mc.font.width(net.minecraft.network.chat.Component.translatable("screen.crystalbound.contracts")) + 16 + 20) * mc.getWindow().getGuiScale(),
				(mc.screen.height / 2 - 103 - 7) * mc.getWindow().getGuiScale()});
		context.getInput().setCursorPos(tab2[0], tab2[1]);
		context.waitTicks(3);
		context.takeScreenshot("guild_tabs");
		context.getInput().pressMouse(0);
		context.waitTicks(6);
		context.takeScreenshot("guild_monster_loot");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			check(Counter.names(p).size() == 3, "the guild buys what the player carries: " + Counter.names(p));
			int money = money(p);
			for (int i = 0; i < 4; i++) {
				Counter.choose(p, 0);
			}
			check(money(p) == money + 2 && p.getInventory().countItem(ModItems.byName("drift_parasol")) == 1, "1 emerald for 5 parts, and nothing for the last one");
			for (int i = 0; i < 4; i++) {
				Counter.choose(p, 1);
			}
			check(money(p) == money + 6 && p.getInventory().countItem(ModItems.byName("pristine_drift_parasol")) == 0, "2 emeralds for a pristine one");
			Counter.choose(p, 2);
			check(money(p) == money + 6 && p.getInventory().countItem(ModItems.byName("whisper_seed")) == 2 && Counter.names(p).size() == 3, "nothing moves up and nothing is sold by mistake");
			p.getInventory().add(new ItemStack(ModItems.byName("drift_parasol"), 64));
			for (int i = 0; i < 14; i++) {
				Counter.choose(p, 0);
			}
			check(money(p) == money + 16 && p.getInventory().countItem(ModItems.byName("drift_parasol")) == 15, "12 times a day");
			p.getInventory().clearOrCountMatchingItems(stack -> stack.is(ModItems.byName("drift_parasol")), -1, p.inventoryMenu.getCraftSlots());
			p.getInventory().clearOrCountMatchingItems(stack -> stack.is(Items.EMERALD), 16, p.inventoryMenu.getCraftSlots());
		});
		context.waitTicks(4);
		context.takeScreenshot("guild_monster_loot_sold");
		// Too far away
		game.getServer().runOnServer(s -> s.overworld().getEntity(master).snapTo(home.getX() + 0.5, home.getY() + 30, home.getZ(), 0, 0));
		deal(context, "boss_notes", false);
		on(game, p -> p.getInventory().countItem(item(Good.BOSS_NOTES)) == 1, "nobody buys from far away");
		context.runOnClient(mc -> mc.setScreen(null));

		// Tonic and kit
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			ItemStack tonic = find(p, item(Good.FOCUS_TONIC));
			tonic.getItem().finishUsingItem(tonic, p.level(), p);
			check(Combat.focus(p) == 50, "the tonic gives 50 focus: " + Combat.focus(p));
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item(Good.FOCUS_TONIC)));
			check(!p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND).consumesAction(), "and is not wasted at 50");
			ItemStack sword = new ItemStack(Items.IRON_SWORD);
			sword.setDamageValue(200);
			p.setItemInHand(InteractionHand.MAIN_HAND, sword);
			ItemStack kit = new ItemStack(item(Good.REPAIR_KIT), 2);
			var slot = p.inventoryMenu.slots.stream().filter(other -> other.getItem() == sword).findFirst().orElseThrow();
			check(kit.getItem().overrideStackedOnOther(kit, slot, ClickAction.SECONDARY, p) && slot.getItem().getDamageValue() == 200 - 63 && kit.getCount() == 1,
					"a kit repairs 25 % in the inventory: " + slot.getItem().getDamageValue());
			p.setItemInHand(InteractionHand.OFF_HAND, kit);
			kit.use(p.level(), p, InteractionHand.OFF_HAND);
			check(p.getMainHandItem().getDamageValue() == 200 - 126 && p.getOffhandItem().isEmpty(), "and in the other hand");
			p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		});
	}

	private void map(ClientGameTestContext context, TestSingleplayerContext game) {
		open(context, game);
		LONGEST.set(0);
		deal(context, "camp_map", false);
		context.runOnClient(mc -> mc.setScreen(null));
		until(context, game, p -> p.getInventory().contains(stack -> stack.is(Items.FILLED_MAP)), 90, "the camp map finds a camp");
		System.out.println("[guild] longest tick during the search: " + LONGEST.get() / 1000 + " ms");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			ItemStack map = find(p, Items.FILLED_MAP).copy();
			check(map.get(DataComponents.MAP_DECORATIONS) != null && !map.get(DataComponents.MAP_DECORATIONS).decorations().isEmpty(), "with a mark on it");
			var mark = map.get(DataComponents.MAP_DECORATIONS).decorations().values().iterator().next();
			BlockPos at = BlockPos.containing(mark.x(), 0, mark.z());
			boolean camp = false;
			for (int x = -1; x <= 1; x++) {
				for (int z = -1; z <= 1; z++) {
					camp |= !s.overworld().structureManager().startsForStructure(new net.minecraft.world.level.ChunkPos((at.getX() >> 4) + x, (at.getZ() >> 4) + z),
							structure -> structure instanceof io.github.crystalbound.cult.CampStructure).isEmpty();
				}
			}
			check(camp, "and a camp stands there: " + at);
			p.setItemInHand(InteractionHand.MAIN_HAND, map);
			p.teleportTo(p.level(), p.getX(), p.getY(), p.getZ(), Set.of(), 0, 60, true);
		});
		context.waitTicks(30);
		context.takeScreenshot("guild_camp_map");
		game.getServer().runOnServer(s -> player(s).setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY));
	}

	/** Used up after the win, and the next one leads to the next boss. */
	private void compass(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			ItemStack compass = find(p, item(Good.HUNTERS_COMPASS));
			p.setItemInHand(InteractionHand.MAIN_HAND, compass.copy());
			compass.setCount(0);
		});
		context.waitTicks(20);
		context.takeScreenshot("guild_compass_hand");
		game.getServer().runOnServer(s -> Story.win(StoryBoss.MORROWICK, List.of(player(s))));
		context.waitTicks(15);
		on(game, p -> p.getInventory().countItem(item(Good.HUNTERS_COMPASS)) == 0, "the compass is used up after the win");
		context.takeScreenshot("guild_compass_done");
		open(context, game);
		click(context, Good.HUNTERS_COMPASS.ordinal(), 100, 17);
		on(game, p -> p.getInventory().countItem(ModItems.CULT_MEDALLION) == 15 && find(p, item(Good.HUNTERS_COMPASS)).get(Guild.QUARRY).boss() == StoryBoss.CALLIGRAVE,
				"the next one is for Calligrave, for 5 medallions");
		mouse(context, Good.BOSS_NOTES.ordinal(), 40, 6);
		context.takeScreenshot("guild_shop_next");
		context.runOnClient(mc -> mc.setScreen(null));
		until(context, game, p -> find(p, item(Good.HUNTERS_COMPASS)).has(DataComponents.LODESTONE_TRACKER) || p.getInventory().countItem(item(Good.HUNTERS_COMPASS)) == 0, 120, "and its search ends");
		System.out.println("[guild] Calligrave: " + game.getServer().computeOnServer(s -> String.valueOf(find(player(s), item(Good.HUNTERS_COMPASS)).get(DataComponents.LODESTONE_TRACKER))));
		StoryProgress before = game.getServer().computeOnServer(s -> Story.progress(player(s)));
		game.getServer().runOnServer(s -> {
			for (StoryBoss boss : StoryBoss.values()) {
				Story.setProgress(player(s), Story.progress(player(s)).beat(boss));
			}
		});
		context.waitTicks(15);
		open(context, game);
		mouse(context, 0, 40, 6);
		context.takeScreenshot("guild_shop_all_beaten");
		deal(context, "hunters_compass", false);
		on(game, p -> p.getInventory().countItem(item(Good.HUNTERS_COMPASS)) == 0, "no compass after all bosses");
		game.getServer().runOnServer(s -> Story.setProgress(player(s), before));
		context.runOnClient(mc -> mc.setScreen(null));
	}

	private void small(ClientGameTestContext context, TestSingleplayerContext game) {
		context.getInput().resizeWindow(640, 480);
		open(context, game);
		mouse(context, Good.REPAIR_KIT.ordinal(), 40, 6);
		context.takeScreenshot("guild_shop_small_window");
		context.runOnClient(mc -> mc.setScreen(null));
		game.getServer().runOnServer(s -> Network.send(player(s), new Guild.NotesPayload("calligrave")));
		context.waitTicks(5);
		context.takeScreenshot("guild_notes_small_window");
		context.runOnClient(mc -> mc.setScreen(null));
		context.getInput().resizeWindow(854, 480);
	}

	private static void die(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> player(s).kill(s.overworld()));
		context.waitTicks(10);
		context.runOnClient(mc -> mc.player.respawn());
		context.waitTicks(40);
		context.runOnClient(mc -> mc.setScreen(null));
	}

	private static boolean light(ServerPlayer p, BlockPos ground) {
		ItemStack fire = new ItemStack(item(Good.HUNTERS_CAMPFIRE));
		p.setItemInHand(InteractionHand.MAIN_HAND, fire);
		p.gameMode.useItemOn(p, p.level(), fire, InteractionHand.MAIN_HAND, new BlockHitResult(Vec3.atCenterOf(ground).add(0, 0.5, 0), Direction.UP, ground, false));
		return p.level().getBlockState(ground.above()).is(Guild.CAMPFIRE);
	}

	private void camp(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runCommand("gamerule minecraft:keep_inventory true");
		BlockPos fire = home.offset(0, 0, 4);
		AtomicReference<ServerPlayer.RespawnConfig> before = new AtomicReference<>();
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.level().getEntities(ModEntities.TOWNSMAN, t -> true).forEach(net.minecraft.world.entity.Entity::discard);
			home(p);
			before.set(p.getRespawnConfig());
			check(light(p, fire.below()), "the campfire burns");
			check(p.getRespawnConfig() != null && !p.getRespawnConfig().equals(before.get()), "and is where the player wakes up");
			p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		});
		context.waitTicks(30);
		context.takeScreenshot("guild_campfire");
		game.getServer().runOnServer(s -> System.out.println("[guild] will wake up at " + player(s).getRespawnConfig()));
		game.getServer().runOnServer(s -> player(s).teleportTo(s.overworld(), home.getX() - 7, home.getY(), home.getZ() - 7, Set.of(), 0, 0, true));
		context.waitTicks(5);
		die(context, game);
		context.takeScreenshot("guild_campfire_out");
		game.getServer().runOnServer(s -> System.out.println("[guild] awake at " + player(s).position() + ", fire at " + fire + " is " + s.overworld().getBlockState(fire) + ", now " + player(s).getRespawnConfig() + ", before " + before.get()));
		on(game, p -> p.position().distanceTo(Vec3.atBottomCenterOf(fire)) < 2 && !p.level().getBlockState(fire).is(Guild.CAMPFIRE), "after a death the player wakes up there, and the fire is out");
		on(game, p -> java.util.Objects.equals(p.getRespawnConfig(), before.get()), "then everything is as before");
		// Somebody takes the campfire away.
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			home(p);
			check(light(p, fire.below()), "a second campfire");
			p.level().destroyBlock(fire, true);
			p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		});
		context.waitTicks(5);
		on(game, p -> !p.level().getEntitiesOfClass(net.minecraft.world.entity.item.ItemEntity.class, p.getBoundingBox().inflate(12), e -> e.getItem().is(item(Good.HUNTERS_CAMPFIRE))).isEmpty()
				|| p.getInventory().countItem(item(Good.HUNTERS_CAMPFIRE)) > 1, "a broken campfire can be taken along");
		die(context, game);
		// The spawn of the world lies on the same platform, so the distance says nothing.
		on(game, p -> java.util.Objects.equals(p.getRespawnConfig(), before.get()), "but nobody wakes up where none burns");
		game.getServer().runOnServer(this::forbidden);
		context.waitTicks(20);
	}

	/** In a temple no campfire can be lit. */
	private void forbidden(MinecraftServer s) {
		ServerPlayer p = player(s);
		ServerLevel level = s.overworld();
		var holder = level.registryAccess().lookupOrThrow(net.minecraft.core.registries.Registries.STRUCTURE).listElements().filter(h -> h.value() instanceof StoryTempleStructure t && t.boss() == StoryBoss.MORROWICK).findFirst().orElseThrow();
		// Only the chunk where it starts.
		BlockPos near = level.getChunkSource().getGenerator().findNearestMapStructure(level, net.minecraft.core.HolderSet.direct(holder), home, 40, false).getFirst();
		BlockPos temple = level.getChunk(near).getStartForStructure(holder.value()).getPieces().getFirst().getLocatorPosition().above(8);
		level.getChunk(temple);
		p.teleportTo(level, temple.getX() + 0.5, 200, temple.getZ() + 0.5, Set.of(), 0, 0, true);
		int y = temple.getY() + 3;
		level.setBlockAndUpdate(new BlockPos(temple.getX(), y, temple.getZ()), net.minecraft.world.level.block.Blocks.STONE.defaultBlockState());
		level.setBlockAndUpdate(new BlockPos(temple.getX(), y + 1, temple.getZ()), net.minecraft.world.level.block.Blocks.AIR.defaultBlockState());
		p.teleportTo(level, temple.getX() + 2.5, y + 1, temple.getZ() + 0.5, Set.of(), 0, 0, true);
		check(!light(p, new BlockPos(temple.getX(), y, temple.getZ())) && p.getMainHandItem().getCount() == 1, "no campfire in a temple");
		check(level.structureManager().getStructureWithPieceAt(new BlockPos(temple.getX(), y + 1, temple.getZ()), h -> h.value() instanceof StoryTempleStructure).isValid(), "because it is one: " + temple);
		p.setItemInHand(InteractionHand.MAIN_HAND, ItemStack.EMPTY);
		home(p);
	}

	private void cloak(ClientGameTestContext context, TestSingleplayerContext game) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			home(p);
			ItemStack cloak = find(p, item(Good.HUNTERS_CLOAK));
			p.setItemInHand(InteractionHand.MAIN_HAND, cloak.copy());
			cloak.setCount(0);
			p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
		});
		context.waitTicks(20);
		check(context.computeOnClient(mc -> mc.player.getAttachedOrElse(Guild.CLOAKED, false)), "everybody sees the cloak");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.THIRD_PERSON_BACK));
		context.waitTicks(10);
		context.takeScreenshot("guild_cloak");
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, new ItemStack(Items.DIAMOND_CHESTPLATE));
		});
		context.waitTicks(10);
		context.takeScreenshot("guild_cloak_armor");
		context.runOnClient(mc -> mc.options.setCameraType(CameraType.FIRST_PERSON));
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setItemSlot(net.minecraft.world.entity.EquipmentSlot.CHEST, ItemStack.EMPTY);
			p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND);
		});
		context.waitTicks(15);
		check(!context.computeOnClient(mc -> mc.player.getAttachedOrElse(Guild.CLOAKED, false)), "and it can be taken off");
	}

	/** Walks into a real village, goes away and comes back with a scroll. */
	private void scroll(ClientGameTestContext context, TestSingleplayerContext game) {
		AtomicReference<BlockPos> town = new AtomicReference<>();
		game.getServer().runOnServer(s -> {
			ServerLevel level = s.overworld();
			BlockPos village = level.findNearestMapStructure(StructureTags.VILLAGE, home, 60, false);
			level.getChunk(village);
			town.set(level.getHeightmapPos(Heightmap.Types.MOTION_BLOCKING_NO_LEAVES, village.offset(1, 0, 1)));
			player(s).teleportTo(level, town.get().getX() + 0.5, town.get().getY(), town.get().getZ() + 0.5, Set.of(), 0, 0, true);
		});
		context.waitTicks(120);
		game.getServer().runOnServer(s -> home(player(s)));
		// Until the chunks are there again, nobody finds the zombie.
		context.waitTicks(40);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setItemInHand(InteractionHand.MAIN_HAND, new ItemStack(item(Good.RETURN_SCROLL), 2));
			var zombie = EntityType.ZOMBIE.create(p.level(), EntitySpawnReason.COMMAND);
			zombie.setNoAi(true);
			zombie.snapTo(home.getX() + 5, home.getY(), home.getZ() + 5, 0, 0);
			p.level().addFreshEntity(zombie);
			zombie.setTarget(p);
			check(!p.getMainHandItem().use(p.level(), p, InteractionHand.MAIN_HAND).consumesAction() && !p.isUsingItem(), "no scroll during a fight");
			zombie.discard();
		});
		context.waitTicks(130);
		context.getInput().holdMouse(1);
		context.waitTicks(35);
		context.takeScreenshot("guild_scroll");
		context.waitTicks(40);
		context.getInput().releaseMouse(1);
		context.waitTicks(20);
		on(game, p -> p.blockPosition().closerThan(town.get(), 12), "the scroll leads back to the village");
		on(game, p -> p.getMainHandItem().getCount() == 1, "and is used up");
		context.waitTicks(40);
		context.takeScreenshot("guild_scroll_town");
	}

	private void notes(ClientGameTestContext context, TestSingleplayerContext game) {
		for (StoryBoss boss : StoryBoss.values()) {
			if (boss.kind() == null) {
				continue;
			}
			long missing = boss.kind().moves().stream().filter(move -> !Set.of("IDLE", "AWAKEN", "ROAR", "DEATH", "DAZED").contains(move.name()))
					.filter(move -> !context.computeOnClient(mc -> I18n.exists("notes.crystalbound." + boss.id() + "." + move.name().toLowerCase(java.util.Locale.ROOT) + ".text"))).count();
			check(missing == 0, "notes about every attack of " + boss.id() + ", missing " + missing);
			game.getServer().runOnServer(s -> {
				ServerPlayer p = player(s);
				ItemStack notes = new ItemStack(item(Good.BOSS_NOTES));
				notes.set(Guild.SUBJECT, boss);
				p.setItemInHand(InteractionHand.MAIN_HAND, notes);
				notes.use(p.level(), p, InteractionHand.MAIN_HAND);
			});
			context.waitTicks(5);
			context.takeScreenshot("guild_notes_" + boss.id());
			context.getInput().scroll(-1);
			context.waitTicks(2);
			context.takeScreenshot("guild_notes_" + boss.id() + "_turned");
			context.runOnClient(mc -> mc.setScreen(null));
			context.waitTicks(2);
		}
	}
}
