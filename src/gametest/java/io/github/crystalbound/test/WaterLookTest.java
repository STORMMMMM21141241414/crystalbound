package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.ModBlocks;
import java.awt.image.BufferedImage;
import java.io.IOException;
import java.io.UncheckedIOException;
import java.nio.file.Path;
import java.util.Set;
import javax.imageio.ImageIO;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.fabricmc.fabric.api.client.gametest.v1.context.TestSingleplayerContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;

/** Hanging water looks like the water of the game at the same place, by day and by night. */
public class WaterLookTest implements FabricClientGameTest {
	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		try (TestSingleplayerContext game = context.worldBuilder().create()) {
			GearTest.prepare(context, game);
			game.getServer().runCommand("gamemode spectator @a");
			game.getServer().runCommand("gamerule minecraft:advance_time false");
			game.getServer().runCommand("gamerule minecraft:advance_weather false");
			game.getServer().runCommand("tick freeze");
			game.getServer().runOnServer(s -> {
				ServerPlayer p = s.getPlayerList().getPlayers().getFirst();
				p.teleportTo(p.level(), 0.5, 200, 0.5, Set.of(), 0, 0, true);
				BlockState ours = ModBlocks.HANGING_WATER.defaultBlockState();
				BlockState real = Blocks.WATER.defaultBlockState();
				check(ours.getFluidState() == real.getFluidState(), "the same fluid");
				check(ours.getLightDampening() == real.getLightDampening() && ours.getLightEmission() == real.getLightEmission() && ours.propagatesSkylightDown() == real.propagatesSkylightDown()
						&& ours.canOcclude() == real.canOcclude() && ours.useShapeForLightOcclusion() == real.useShapeForLightOcclusion(), "the same light");
				check(ours.getShadeBrightness(p.level(), p.blockPosition()) == real.getShadeBrightness(p.level(), p.blockPosition())
						&& ours.isFaceSturdy(p.level(), p.blockPosition(), Direction.UP) == real.isFaceSturdy(p.level(), p.blockPosition(), Direction.UP), "the same shade");
			});
			context.runOnClient(mc -> mc.options.hideGui = true);
			for (String time : new String[] {"noon", "midnight"}) {
				game.getServer().runCommand("time set " + time);
				context.waitTicks(80);
				Path without = picture(context, game, Blocks.AIR, "water_none_" + time);
				Path ours = picture(context, game, ModBlocks.HANGING_WATER, "water_hanging_" + time);
				Path real = picture(context, game, Blocks.WATER, "water_real_" + time);
				double same = distance(ours, real);
				double seen = distance(ours, without);
				check(seen > 5 && same < 1, "hanging water looks like water at " + time + ": " + same + " apart, " + seen + " from no water");
			}
		}
	}

	private static Path picture(ClientGameTestContext context, TestSingleplayerContext game, Block block, String name) {
		game.getServer().runOnServer(s -> {
			var level = s.overworld();
			for (BlockPos pos : BlockPos.betweenClosed(-6, 200, 8, 6, 203, 10)) {
				// Nobody is told, and the world stands still: the real water stays where it is, too.
				level.setBlock(pos, block.defaultBlockState(), Block.UPDATE_CLIENTS | Block.UPDATE_KNOWN_SHAPE);
			}
		});
		context.waitTicks(40);
		return context.takeScreenshot(name);
	}

	/** Between the mean colours of the middle of the water. Its waves move, so no two pictures are quite the same. */
	private static double distance(Path one, Path two) {
		try {
			BufferedImage a = ImageIO.read(one.toFile());
			BufferedImage b = ImageIO.read(two.toFile());
			double most = 0;
			for (int shift = 0; shift <= 16; shift += 8) {
				long sum = 0;
				int count = 0;
				for (int x = a.getWidth() * 2 / 5; x < a.getWidth() * 3 / 5; x++) {
					for (int y = a.getHeight() * 2 / 5; y < a.getHeight() / 2; y++) {
						sum += (a.getRGB(x, y) >> shift & 255) - (b.getRGB(x, y) >> shift & 255);
						count++;
					}
				}
				most = Math.max(most, Math.abs((double) sum / count));
			}
			return most;
		} catch (IOException e) {
			throw new UncheckedIOException(e);
		}
	}
}
