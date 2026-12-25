package io.github.crystalbound.test;

import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.gear.Accessories;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.pack.Backpack;
import io.github.crystalbound.pack.Backpacks;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.protocol.game.ServerboundPlayerActionPacket;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EquipmentSlot;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

import static io.github.crystalbound.test.PlayTest.check;

/** Graves in places where nobody could reach them: lava, deep water, below the world. */
public class GraveTest implements FabricClientGameTest {
	private ClientGameTestContext context;
	private TestSingleplayerContext game;

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		this.context = context;
		try (TestSingleplayerContext world = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(ui -> ui.setSeed("7")).create()) {
			game = world;
			BlockPos spawn = game.getServer().computeOnServer(s -> player(s).blockPosition());
			game.getServer().runOnServer(s -> {
				ServerLevel level = s.overworld();
				for (BlockPos pos : BlockPos.betweenClosed(spawn.offset(-3, 40, -3), spawn.offset(3, 47, 3))) {
					boolean wall = Math.abs(pos.getX() - spawn.getX()) == 3 || Math.abs(pos.getZ() - spawn.getZ()) == 3 || pos.getY() == spawn.getY() + 40;
					level.setBlock(pos, (wall ? Blocks.STONE : Blocks.LAVA).defaultBlockState(), 2);
					level.setBlock(pos.offset(20, 0, 0), (wall ? Blocks.STONE : Blocks.WATER).defaultBlockState(), 2);
				}
			});
			die("lava", Level.OVERWORLD, Vec3.atBottomCenterOf(spawn.above(42)));
			die("water", Level.OVERWORLD, Vec3.atBottomCenterOf(spawn.offset(20, 42, 0)));
			die("void", Level.OVERWORLD, new Vec3(spawn.getX(), -90, spawn.getZ()));
			game.getServer().runOnServer(s -> net.minecraft.world.level.levelgen.feature.EndPlatformFeature.createEndPlatform(s.getLevel(Level.END), ServerLevel.END_SPAWN_POINT.below(), true));
			die("end", Level.END, new Vec3(300, -20, 300));
			game.getServer().runOnServer(s -> {
				PlayerProgress old = ModAttachments.PROGRESS.persistenceCodec().parse(com.mojang.serialization.JsonOps.INSTANCE, com.google.gson.JsonParser.parseString("""
						{"version": 1, "level": 50, "experience": 5, "recipe_points": 1, "stat_points": 2, "stats": [3, 0, 0, 0, 0],
						 "packs": ["wood", "bog_sigil", "dragon_sigils"], "caught_species": []}""")).getOrThrow();
				check(old.recipePoints() == 6 && old.packs().equals(java.util.Set.of("wood")), "points spent on sigils come back: " + old);
				check(s.getRecipeManager().getRecipes().stream().noneMatch(r -> r.id().identifier().getPath().endsWith("_sigil") && !r.id().identifier().getPath().startsWith("heartwood")), "no recipes for sigils");
			});
		}
	}

	private static ServerPlayer player(MinecraftServer server) {
		return server.getPlayerList().getPlayers().getFirst();
	}

	private void die(String place, net.minecraft.resources.ResourceKey<Level> dimension, Vec3 at) {
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.setGameMode(GameType.CREATIVE);
			p.getAbilities().flying = true;
			p.onUpdateAbilities();
			p.teleportTo(s.getLevel(dimension), at.x, at.y, at.z, java.util.Set.of(), 0, 0, true);
		});
		context.waitTicks(40);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			p.getInventory().clearContent();
			p.getInventory().setItem(5, new ItemStack(Items.DIAMOND, 40));
			p.getInventory().setItem(30, new ItemStack(Items.BREAD, 3));
			p.setItemSlot(EquipmentSlot.HEAD, new ItemStack(Items.IRON_HELMET));
			p.setItemSlot(EquipmentSlot.OFFHAND, new ItemStack(Items.SHIELD));
			Backpacks.wear(p, Backpacks.item(Backpack.SATCHEL).copy());
			Accessories.set(p, 0, new ItemStack(ModItems.byName("heartwood_sigil")));
			p.teleportTo(at.x, at.y, at.z);
			p.setGameMode(GameType.SURVIVAL);
			p.kill(p.level());
		});
		context.waitTicks(20);
		context.runOnClient(mc -> mc.player.respawn());
		context.waitTicks(20);
		game.getServer().runOnServer(s -> {
			ServerPlayer p = player(s);
			ServerLevel level = s.getLevel(dimension);
			BlockPos grave = p.getLastDeathLocation().orElseThrow().pos();
			System.out.println("[grave] " + place + " " + at + " -> " + grave + " on " + level.getBlockState(grave.below()));
			check(p.getLastDeathLocation().orElseThrow().dimension() == dimension && level.getBlockState(grave).toString().contains("grave=true"), place + ": there is a grave");
			check(level.getFluidState(grave).isEmpty() && !level.getBlockState(grave.below()).isAir(), place + ": somebody can reach it");
			check(level.getEntitiesOfClass(ItemEntity.class, new AABB(BlockPos.containing(at)).inflate(30, 90, 30), i -> i.getItem().is(Items.DIAMOND)).isEmpty(), place + ": nothing lies around");
			check(Accessories.get(p, 0).is(ModItems.byName("heartwood_sigil")), place + ": what somebody wears as an accessory stays there");
			p.teleportTo(level, grave.getX() + 0.5, grave.getY() + 1.2, grave.getZ() + 0.5, java.util.Set.of(), 0, 0, true);
			p.getInventory().setItem(5, new ItemStack(Items.DIRT));
			p.gameMode.handleBlockBreakAction(grave, ServerboundPlayerActionPacket.Action.START_DESTROY_BLOCK, Direction.UP, level.getMaxY(), 0);
			check(p.getInventory().getItem(5).getCount() == 40 && p.getInventory().getItem(30).is(Items.BREAD) && p.getItemBySlot(EquipmentSlot.HEAD).is(Items.IRON_HELMET) && p.getItemBySlot(EquipmentSlot.OFFHAND).is(Items.SHIELD)
					&& !Backpacks.worn(p).isEmpty() && p.getInventory().countItem(Items.DIRT) == 1 && level.getBlockState(grave).isAir(), place + ": a hit gives everything back to its place");
		});
	}
}
