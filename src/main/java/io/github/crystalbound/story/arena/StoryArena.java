package io.github.crystalbound.story.arena;

import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.worldgen.arena.Shapes;
import io.github.crystalbound.worldgen.arena.Shapes.Paint;
import io.github.crystalbound.worldgen.arena.Shapes.Vec;
import java.util.EnumMap;
import java.util.Map;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.Vec3;

/** One of the twelve arenas between the stars: a round piece of land of about 100 blocks, torn out of its world. */
public abstract class StoryArena {
	/** Nothing of an arena is further out, not even the rubble around it. */
	public static final int REACH = 88;
	/** Where the land ends, more or less. */
	protected static final int EDGE = 50;
	private static final Map<StoryBoss, StoryArena> ALL = new EnumMap<>(StoryBoss.class);

	public static synchronized StoryArena of(StoryBoss boss) {
		return ALL.computeIfAbsent(boss, StoryArena::create);
	}

	private static StoryArena create(StoryBoss boss) {
		return switch (boss) {
			case MORROWICK -> new LanternArena();
			case CALLIGRAVE -> new PaperArena();
			case CERVANE -> new AntlerArena();
			case MOURNHILD -> new GraveArena();
			case TZAKURU -> new JadeArena();
			case SKAELOR -> new SkyArena();
			case HOROLITH -> new ClockArena();
			case VIPRESSA -> new SerpentArena();
			case ROSMARROW -> new RoseArena();
			case LETHEWYN -> new SoulArena();
			case VHOOR -> new SilenceArena();
			case ORREVANE -> new StarArena();
			default -> new StoryArena() {
				@Override
				public void build(Land land) {
					island(land, Shapes.blend(Blocks.GRASS_BLOCK, Blocks.MOSS_BLOCK), Shapes.blend(Blocks.DIRT), Shapes.blend(Blocks.STONE, Blocks.ANDESITE), 26);
				}
			};
		};
	}

	/** Builds what lies in one chunk. */
	public abstract void build(Land land);

	/** Before every fight, everything a former one has changed is as it was. */
	public void prepare(ServerLevel level, Vec3 center) {
	}

	/** Distance from the middle to the torn edge in a direction. */
	protected static double edge(double angle) {
		double x = Math.cos(angle);
		double z = Math.sin(angle);
		return EDGE - 3 + Shapes.noise(x * 3 + 9, 1, z * 3 + 9) * 6 + Shapes.noise(x * 11 + 40, 2, z * 11 + 40) * 3;
	}

	/** Flat above, below a mountain that hangs upside down. {@code deep}: its height in the middle. */
	protected static void island(Land land, Paint top, Paint soil, Paint rock, double deep) {
		for (int x = land.minX; x <= land.maxX; x++) {
			for (int z = land.minZ; z <= land.maxZ; z++) {
				double radius = Math.hypot(x, z);
				double edge = edge(Math.atan2(z, x));
				if (radius >= edge) {
					continue;
				}
				double in = 1 - radius / edge;
				double depth = 3 + deep * Math.pow(in, 0.55) * (0.65 + 0.5 * Shapes.noise(x / 9.0, 5, z / 9.0)) + Shapes.noise(x / 2.5, 7, z / 2.5) * 4;
				// Long teeth hang from it.
				double tooth = Shapes.noise(x / 5.0 + 60, 9, z / 5.0);
				if (tooth > 0.72) {
					depth += (tooth - 0.72) * 55 * Math.min(1, in * 6);
				}
				int bottom = (int) -depth;
				land.column(x, z, bottom, Math.min(-1, -4), rock);
				land.column(x, z, Math.max(bottom, -3), -1, soil);
				land.set(x, 0, z, top.at(x, 0, z));
			}
		}
		rubble(land, soil, rock);
	}

	/** Pieces that were torn off and still float around the land. */
	protected static void rubble(Land land, Paint soil, Paint rock) {
		for (int i = 0; i < 26; i++) {
			double angle = i * 2.399963;
			double radius = 59 + Shapes.chance(i, 1, 0) * 23;
			double y = -24 + Shapes.chance(i, 2, 0) * 42;
			double size = 1.2 + Shapes.chance(i, 3, 0) * 3.2;
			Vec at = Vec.polar(radius, angle, y);
			land.blob(at, size * 1.2, size, size * 1.2, 0.5, (x, by, z) -> by > at.y() + size * 0.35 ? soil.at(x, by, z) : rock.at(x, by, z));
		}
	}

	/** A large round disc behind the boss, seen from where players arrive. */
	protected static void moon(Land land, int radius, Paint light, BlockState shade) {
		int middle = radius + 2;
		for (int x = Math.max(land.minX, -radius); x <= Math.min(land.maxX, radius); x++) {
			for (int y = middle - radius; y <= middle + radius; y++) {
				double r = Math.hypot(x, y - middle);
				if (r < radius + 0.4) {
					land.set(x, y, -74, r > radius - 1.2 || Shapes.noise(x / 6.0, y / 6.0, 4) > 0.66 ? shade : light.at(x, y, 0));
				}
			}
		}
	}

	/** Calls something for each of {@code count} places on a circle. */
	protected static void ring(int count, double radius, double first, java.util.function.BiConsumer<Integer, Vec> each) {
		for (int i = 0; i < count; i++) {
			each.accept(i, Vec.polar(radius, first + i * Math.PI * 2 / count, 0));
		}
	}
}
