package io.github.crystalbound.test;

import static io.github.crystalbound.test.PlayTest.check;

import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.last.LastTemple;
import io.github.crystalbound.story.StoryBoss;
import java.util.List;
import net.fabricmc.fabric.api.client.gametest.v1.FabricClientGameTest;
import net.fabricmc.fabric.api.client.gametest.v1.context.ClientGameTestContext;
import net.minecraft.core.BlockPos;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.QuartPos;
import net.minecraft.core.component.DataComponents;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.world.level.levelgen.Heightmap;

/** Where the last temple stands in five worlds, and when the compass comes. SEEDS=0/5 only plays one of them. */
public class LastTemplePlaceTest implements FabricClientGameTest {
	private static final String[] SEEDS = {"1", "42", "crystal", "-77", "2024"};

	@Override
	public void runTest(ClientGameTestContext context) {
		PlayTest.awake(context);
		String only = System.getenv().getOrDefault("SEEDS", "");
		for (int i = 0; i < SEEDS.length; i++) {
			if (!only.isEmpty() && Integer.parseInt(only.split("/")[0]) != i) {
				continue;
			}
			String seed = SEEDS[i];
			try (var game = context.worldBuilder().setUseConsistentSettings(false).adjustSettings(settings -> settings.setSeed(seed)).create()) {
				context.waitTicks(40);
				game.getServer().runOnServer(s -> {
					ServerLevel level = s.overworld();
					ServerPlayer player = s.getPlayerList().getPlayers().getFirst();
					BlockPos at = LastTemple.place();
					BlockPos spawn = level.getRespawnData().pos();
					double centre = Math.hypot(at.getX(), at.getZ());
					double far = Math.hypot(at.getX() - spawn.getX(), at.getZ() - spawn.getZ());
					check(far >= 10_100 && far <= 20_000, "seed " + seed + ": " + at + " is far enough away: " + centre + " and " + far + " from the start");
					check(Story.world(s).temple().orElseThrow().equals(at), "and saved");
					var generator = level.getChunkSource().getGenerator();
					var random = level.getChunkSource().randomState();
					int wet = 0;
					for (int x = -90; x <= 90; x += 30) {
						for (int z = -90; z <= 90; z += 30) {
							var biome = generator.getBiomeSource().getNoiseBiome(QuartPos.fromBlock(at.getX() + x), QuartPos.fromBlock(at.getY()), QuartPos.fromBlock(at.getZ() + z), random.sampler());
							wet += biome.is(BiomeTags.IS_OCEAN) || generator.getFirstOccupiedHeight(at.getX() + x, at.getZ() + z, Heightmap.Types.OCEAN_FLOOR_WG, level, random) < 60 ? 1 : 0;
						}
					}
					check(wet <= 3, "seed " + seed + ": on dry ground, wet corners: " + wet);
					// Eleven wins give nothing, the twelfth gives the compass.
					for (StoryBoss boss : StoryBoss.values()) {
						check(compass(player) == null, "no compass before the twelfth win");
						Story.win(boss, List.of(player));
					}
					check(GlobalPos.of(level.dimension(), at).equals(compass(player)), "the compass points to the temple: " + compass(player));
					player.getInventory().clearContent();
					Story.win(StoryBoss.MORROWICK, List.of(player));
					Story.win(StoryBoss.CERVANE, List.of(player));
					check(compass(player) != null && player.getInventory().countItem(io.github.crystalbound.ModItems.UNKNOWN_COMPASS) == 1, "a lost one comes back once");
				});
			}
		}
	}

	private static GlobalPos compass(ServerPlayer player) {
		for (var stack : player.getInventory()) {
			if (stack.is(io.github.crystalbound.ModItems.UNKNOWN_COMPASS)) {
				return stack.get(DataComponents.LODESTONE_TRACKER).target().orElse(null);
			}
		}
		return null;
	}
}
