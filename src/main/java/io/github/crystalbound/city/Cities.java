package io.github.crystalbound.city;

import com.google.common.hash.Hashing;
import io.github.crystalbound.city.plan.Canvas;
import io.github.crystalbound.city.plan.CityPlans;
import java.lang.ref.SoftReference;
import java.nio.file.Files;
import java.nio.file.Path;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Random;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerLifecycleEvents;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.BlockPos;
import net.minecraft.core.QuartPos;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.tags.BiomeTags;
import net.minecraft.util.Util;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.dimension.DimensionType;
import net.minecraft.world.level.levelgen.Heightmap;
import net.minecraft.world.level.storage.LevelResource;
import org.slf4j.Logger;
import org.slf4j.LoggerFactory;

/** Where the three cities stand: on a ring around the spawn, a third of a circle apart. The seed turns the ring. It is worked out once and then saved. */
public final class Cities {
	private static final Logger LOG = LoggerFactory.getLogger("crystalbound");
	private static final int[] RADII = {1500, 1430, 1570, 1360, 1640};
	/** Every city may stand a little beside its place on the ring if the land is better there. */
	private static final double[] TURNS = {0, 4, -4, 8, -8, 13, -13};
	/** Other buildings of the world stay further away than this from the edge of a city. */
	public static final int FREE = 300;
	/** Players so near to a city let its plan be drawn before the first chunk needs it. */
	private static final int SOON = 1100;
	private static final int LOWEST = 66;
	private static final int HIGHEST = 104;
	/** The cities of the world that is open right now. World generation asks from many threads. */
	private static volatile List<CitySite> sites = List.of();
	private static final Object[] LOCKS = {new Object(), new Object(), new Object()};
	private static final SoftReference<?>[] PLANS = new SoftReference<?>[3];

	private Cities() {
	}

	public static void register() {
		ServerLifecycleEvents.SERVER_STARTED.register(Cities::settle);
		ServerLifecycleEvents.SERVER_STOPPED.register(server -> sites = List.of());
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 7) {
				for (ServerPlayer player : server.overworld().players()) {
					CitySite site = near(player.getX(), player.getZ(), SOON);
					if (site != null && loaded(site.city()) == null) {
						Util.backgroundExecutor().execute(() -> plan(site.city()));
					}
				}
			}
		});
	}

	private static void settle(MinecraftServer server) {
		ServerLevel level = server.overworld();
		List<CitySite> saved = level.getAttached(CityAttachments.SITES);
		if (saved == null) {
			long start = System.nanoTime();
			saved = search(level);
			level.setAttached(CityAttachments.SITES, saved);
			LOG.info("The cities stand at {}, found in {} ms", saved, (System.nanoTime() - start) / 1_000_000);
		}
		sites = List.copyOf(saved);
	}

	// ---- questions ----
	/** The cities of this world: three, or fewer if an old world has no unexplored land left on the ring. Empty in other dimensions. */
	public static List<CitySite> sites(ServerLevel level) {
		return level.dimension() == Level.OVERWORLD ? sites : List.of();
	}

	public static CitySite site(City city) {
		for (CitySite site : sites) {
			if (site.city() == city) {
				return site;
			}
		}
		return null;
	}

	/** The city whose walls are at most this far away on the map, or null. Only for places in the Overworld. */
	public static CitySite near(double x, double z, double blocks) {
		for (CitySite site : sites) {
			if (site.distance(x, z) <= CitySite.WALLS + blocks) {
				return site;
			}
		}
		return null;
	}

	public static CitySite near(Level level, double x, double z, double blocks) {
		return level.dimension() == Level.OVERWORLD ? near(x, z, blocks) : null;
	}

	/** The city around this block, or null. */
	public static CitySite at(Level level, BlockPos pos) {
		CitySite site = near(level, pos.getX(), pos.getZ(), 0);
		return site != null && site.holds(pos) ? site : null;
	}

	/** The major city that looks after this place, or null if there is none. */
	public static CitySite nearest(BlockPos pos) {
		CitySite best = null;
		for (CitySite site : sites) {
			if (best == null || site.distance(pos.getX(), pos.getZ()) < best.distance(pos.getX(), pos.getZ())) {
				best = site;
			}
		}
		return best;
	}

	/** Whether another building of the world would come too close to a city if it started here. */
	public static boolean blocks(int x, int z) {
		return near(x, z, FREE) != null;
	}

	// ---- plans ----
	private static Canvas loaded(City city) {
		synchronized (PLANS) {
			return PLANS[city.ordinal()] == null ? null : (Canvas) PLANS[city.ordinal()].get();
		}
	}

	/** The plan if it is there already, without waiting for it. */
	public static Canvas planned(City city) {
		return loaded(city);
	}

	/** The plan of a city. Drawn when somebody asks for the first time, and again if the memory was needed for something else. */
	public static Canvas plan(City city) {
		Canvas plan = loaded(city);
		if (plan != null) {
			return plan;
		}
		synchronized (LOCKS[city.ordinal()]) {
			plan = loaded(city);
			if (plan == null) {
				long start = System.nanoTime();
				plan = CityPlans.draw(city);
				synchronized (PLANS) {
					PLANS[city.ordinal()] = new SoftReference<>(plan);
				}
				LOG.info("Drew the plan of {} in {} ms", city.id, (System.nanoTime() - start) / 1_000_000);
			}
			return plan;
		}
	}

	// ---- where they stand ----
	private static List<CitySite> search(ServerLevel level) {
		Random random = new Random(Hashing.sha256().hashLong(level.getSeed() ^ 0xC17135L).asLong());
		double turn = random.nextDouble() * Math.PI * 2;
		BlockPos spawn = level.getRespawnData().pos();
		List<CitySite> found = new ArrayList<>();
		// Which city lies where on the ring is a matter of the seed, too.
		List<City> order = new ArrayList<>(List.of(City.values()));
		java.util.Collections.shuffle(order, random);
		for (int i = 0; i < 3; i++) {
			double best = Double.MAX_VALUE;
			BlockPos place = null;
			for (double beside : TURNS) {
				for (int radius : RADII) {
					double angle = turn + i * Math.PI * 2 / 3 + Math.toRadians(beside);
					int x = spawn.getX() + (int) (Math.cos(angle) * radius) & ~15;
					int z = spawn.getZ() + (int) (Math.sin(angle) * radius) & ~15;
					double cost = wet(level, x, z) * 6;
					if (cost < best && !explored(level, x, z)) {
						int[] heights = heights(level, x, z);
						int ground = Math.clamp(heights[heights.length / 2] + 1, LOWEST, HIGHEST);
						for (int height : heights) {
							cost += Math.pow(Math.abs(height - ground) / 10.0, 1.5);
						}
						if (cost < best) {
							best = cost;
							place = new BlockPos(x, ground, z);
						}
					}
				}
			}
			if (place != null) {
				found.add(new CitySite(order.get(i), place));
			} else {
				LOG.info("The land for {} was explored before there were cities", order.get(i).id);
			}
		}
		return found;
	}

	/** How many of the places that are looked at lie in the sea. */
	private static int wet(ServerLevel level, int x, int z) {
		var source = level.getChunkSource().getGenerator().getBiomeSource();
		var sampler = level.getChunkSource().randomState().sampler();
		int wet = 0;
		for (int i = -2; i <= 2; i++) {
			for (int j = -2; j <= 2; j++) {
				var biome = source.getNoiseBiome(QuartPos.fromBlock(x + i * 110), QuartPos.fromBlock(68), QuartPos.fromBlock(z + j * 110), sampler);
				wet += biome.is(BiomeTags.IS_OCEAN) ? 1 : 0;
			}
		}
		return wet;
	}

	/** The land around the city and a little of the middle, sorted. */
	private static int[] heights(ServerLevel level, int x, int z) {
		int[] heights = new int[20];
		for (int i = 0; i < heights.length; i++) {
			double angle = i * Math.PI / 8;
			int far = i < 16 ? CitySite.EDGE : 100;
			heights[i] = level.getChunkSource().getGenerator().getFirstOccupiedHeight(x + (int) (Math.cos(i < 16 ? angle : angle * 4) * far), z + (int) (Math.sin(i < 16 ? angle : angle * 4) * far), Heightmap.Types.OCEAN_FLOOR_WG,
					level, level.getChunkSource().randomState());
		}
		Arrays.sort(heights);
		return heights;
	}

	/** Whether somebody has been here before: then the chunks are saved without a city. */
	private static boolean explored(ServerLevel level, int x, int z) {
		Path folder = DimensionType.getStorageFolder(level.dimension(), level.getServer().getWorldPath(LevelResource.ROOT)).resolve("region");
		int reach = CitySite.EDGE + 16;
		for (int rx = x - reach >> 9; rx <= x + reach >> 9; rx++) {
			for (int rz = z - reach >> 9; rz <= z + reach >> 9; rz++) {
				if (Files.exists(folder.resolve("r." + rx + "." + rz + ".mca"))) {
					return true;
				}
			}
		}
		return false;
	}
}
