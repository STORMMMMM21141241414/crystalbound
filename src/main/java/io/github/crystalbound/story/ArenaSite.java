package io.github.crystalbound.story;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Locale;
import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * An arena and the way from its temple. All its chunks know it.
 *
 * @param center where the feet of the boss stand in the middle
 * @param exit where somebody stands in the hall who comes back
 * @param cave whether the arena lies behind the hall and not below it
 */
public record ArenaSite(StoryBoss boss, BlockPos center, BlockPos exit, boolean cave) {
	public static final Codec<ArenaSite> CODEC = RecordCodecBuilder.create(i -> i.group(
			Codec.STRING.xmap(s -> StoryBoss.valueOf(s.toUpperCase(Locale.ROOT)), StoryBoss::id).fieldOf("boss").forGetter(ArenaSite::boss),
			BlockPos.CODEC.fieldOf("center").forGetter(ArenaSite::center),
			BlockPos.CODEC.fieldOf("exit").forGetter(ArenaSite::exit),
			Codec.BOOL.fieldOf("cave").forGetter(ArenaSite::cave)).apply(i, ArenaSite::new));

	/** The stairs go down so far in the south of the middle. */
	public static final int STAIRS = 53;
	/** From their middle to the outside of their wall. */
	public static final int TOWER = 5;
	/** The gate stands here, or a little further out if a passage leads to the hall. */
	private static final int PASSAGE_GATE = 55;
	/** The wall of the hall with the way to the arena. */
	public static final int PASSAGE = 66;

	/** On the ground in the middle. */
	public Vec3 middle() {
		return Vec3.atBottomCenterOf(center);
	}

	public int depth() {
		return Chamber.depth(center.getY());
	}

	/** Whether a place is in the hollow. */
	public boolean contains(Vec3 at) {
		return Chamber.inside(at.x - center.getX() - 0.5, at.y - center.getY() + 1, at.z - center.getZ() - 0.5, depth(), Chamber.NEAR);
	}

	/** From the middle of the arena, without the height. */
	public double distance(Vec3 at) {
		return Math.hypot(at.x - center.getX() - 0.5, at.z - center.getZ() - 0.5);
	}

	/** Whether somebody is between the stairs. */
	public boolean onStairs(Vec3 at) {
		return !cave && at.y >= center.getY() - 1 && at.y < exit.getY() + 1 && Math.hypot(at.x - center.getX() - 0.5, at.z - center.getZ() - 0.5 - STAIRS) < TOWER - 0.4;
	}

	/** Whether a block belongs to the arena, its wall or the way to it. */
	public boolean covers(BlockPos pos) {
		int x = pos.getX() - center.getX();
		int y = pos.getY() - center.getY() + 1;
		int z = pos.getZ() - center.getZ();
		return Chamber.inside(x, y, z, depth(), Chamber.WALL)
				|| (cave ? Math.abs(x) <= 6 && y >= -1 && y <= 10 && z > 0 && z <= PASSAGE : y >= 0 && pos.getY() <= exit.getY() && Math.hypot(x, z - STAIRS) < TOWER + 0.6);
	}

	/** The lower western corner of the gate. */
	public BlockPos gate() {
		return cave ? center.offset(-2, 0, PASSAGE_GATE) : center.offset(-1, 0, STAIRS - TOWER);
	}

	public int gateWide() {
		return cave ? 5 : 3;
	}

	public int gateHigh() {
		return cave ? 5 : 4;
	}

	/** Everything in which a fight takes place. */
	public AABB box() {
		return new AABB(center).inflate(Chamber.REACH, 0, Chamber.REACH).expandTowards(0, Chamber.UP, 0).expandTowards(0, -depth(), 0);
	}
}
