package io.github.crystalbound.herald;

import io.github.crystalbound.story.end.HeraldStage;
import io.github.crystalbound.worldgen.arena.Shapes;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.network.syncher.EntityDataAccessor;
import net.minecraft.network.syncher.EntityDataSerializers;
import net.minecraft.network.syncher.SynchedEntityData;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.util.Mth;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.entity.EntityInLevelCallback;
import net.minecraft.world.level.storage.ValueInput;
import net.minecraft.world.level.storage.ValueOutput;
import net.minecraft.world.phys.AABB;
import net.minecraft.world.phys.Vec3;

/**
 * A piece of the island that floats around the middle. The entity itself always stays in the middle: where the piece is and how it looks follows
 * from the synced numbers and the time, so every computer knows it exactly and nobody has to be told. Place 0 of a piece is the middle of its top.
 */
public final class FloatingPiece extends Entity {
	/** So many are left when the island is gone, and after the second time. */
	public static final int COUNT = 7;
	public static final int FEW = 4;
	private static final float RADIUS = 4.6F;
	/** Two and two of them float close to each other: the way from one to the next is an easy jump. */
	private static final double[] ANGLES = {0, 43, 104, 147, 208, 251, 307};
	private static final double[] FAR = {16, 16, 17.5, 17.5, 16, 16, 19};
	private static final double[] UP = {0.2, 0.5, -1.1, -0.8, 0.9, 0.7, -0.3};
	/** Radians in a tick. */
	private static final double SPIN = 0.0011;
	/** Ticks from the place where it breaks out to the place where it floats, and back. */
	private static final int LEAVING = 220;
	public static final int RETURNING = 110;
	private static final int PARTING = 30;
	/** Between the two halves of a piece that was split. */
	private static final double APART = 2.4;
	private static final int CRUMBLING = 60;
	/** Bone feathers that can stick in one piece. */
	static final int SPIKES = 5;

	private static final EntityDataAccessor<Integer> SLOT = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> HOME_X = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> HOME_Z = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.INT);
	/** Angle at which the ring of all pieces began. */
	private static final EntityDataAccessor<Float> OFFSET = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Integer> START = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.INT);
	/** Tick at which it goes back, or 0. */
	private static final EntityDataAccessor<Integer> BACK = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.INT);
	/** Direction of the cut in degrees, or -1, and its tick. */
	private static final EntityDataAccessor<Integer> CUT = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Integer> CUT_AT = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Long> SPIKE = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.LONG);
	private static final EntityDataAccessor<Boolean> ROCK = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.BOOLEAN);
	/** Tick at which it falls, or 0. */
	private static final EntityDataAccessor<Integer> DOOM = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.INT);
	/** Blocks to its goal and ticks of the flight, for one that is thrown. 0 for all others. */
	private static final EntityDataAccessor<Integer> FLIGHT = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.INT);
	private static final EntityDataAccessor<Float> GOAL_X = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.FLOAT);
	private static final EntityDataAccessor<Float> GOAL_Z = SynchedEntityData.defineId(FloatingPiece.class, EntityDataSerializers.FLOAT);

	/** A block of it, from the block under its middle. {@code half}: on which side of the cut it is, 1 or -1, or 0. */
	public record Cell(int x, int y, int z, BlockState state, int half) {
	}

	private List<Cell> cells;
	private final List<PiecePart> parts = new ArrayList<>();
	private final List<Integer> halves = new ArrayList<>();
	/** Its place in this tick and in the one before. */
	private Vec3 now;
	private Vec3 before;
	private double nowApart;
	private double beforeApart;

	public FloatingPiece(EntityType<? extends FloatingPiece> type, Level level) {
		super(type, level);
		noPhysics = true;
		setNoGravity(true);
	}

	static FloatingPiece floating(ServerLevel level, Vec3 middle, int slot, int homeX, int homeZ, double offset) {
		FloatingPiece piece = new FloatingPiece(HeraldEnd.FLOATING_PIECE, level);
		piece.setPos(middle);
		piece.entityData.set(SLOT, slot);
		piece.entityData.set(HOME_X, homeX);
		piece.entityData.set(HOME_Z, homeZ);
		piece.entityData.set(OFFSET, (float) offset);
		piece.entityData.set(START, (int) level.getGameTime());
		level.addFreshEntity(piece);
		return piece;
	}

	/** A small one without anything to stand on, for the hand that throws it. */
	static FloatingPiece thrown(ServerLevel level, Vec3 middle, int homeX, int homeZ, Vec3 goal, int flight) {
		FloatingPiece piece = new FloatingPiece(HeraldEnd.FLOATING_PIECE, level);
		piece.setPos(middle);
		piece.entityData.set(HOME_X, homeX);
		piece.entityData.set(HOME_Z, homeZ);
		piece.entityData.set(GOAL_X, (float) goal.x);
		piece.entityData.set(GOAL_Z, (float) goal.z);
		piece.entityData.set(FLIGHT, flight);
		piece.entityData.set(START, (int) level.getGameTime());
		level.addFreshEntity(piece);
		return piece;
	}

	@Override
	protected void defineSynchedData(SynchedEntityData.Builder data) {
		data.define(SLOT, 0);
		data.define(HOME_X, 0);
		data.define(HOME_Z, 0);
		data.define(OFFSET, 0F);
		data.define(START, 0);
		data.define(BACK, 0);
		data.define(CUT, -1);
		data.define(CUT_AT, 0);
		data.define(SPIKE, 0L);
		data.define(ROCK, false);
		data.define(DOOM, 0);
		data.define(FLIGHT, 0);
		data.define(GOAL_X, 0F);
		data.define(GOAL_Z, 0F);
	}

	@Override
	public void onSyncedDataUpdated(EntityDataAccessor<?> accessor) {
		super.onSyncedDataUpdated(accessor);
		if (accessor == CUT || accessor == SPIKE || accessor == ROCK || accessor == HOME_X || accessor == HOME_Z || accessor == FLIGHT) {
			cells = null;
		}
		if (accessor == START || accessor == HOME_X || accessor == HOME_Z || accessor == SLOT || accessor == OFFSET) {
			now = null;
		}
	}

	public int slot() {
		return entityData.get(SLOT);
	}

	public boolean isThrown() {
		return entityData.get(FLIGHT) > 0;
	}

	public boolean isCut() {
		return entityData.get(CUT) >= 0;
	}

	public boolean falls() {
		return entityData.get(DOOM) > 0;
	}

	public boolean hasRock() {
		return entityData.get(ROCK);
	}

	// ---- where it is ----
	static double angle(int slot) {
		return Math.toRadians(ANGLES[slot]);
	}

	private static double smooth(double t) {
		double x = Math.clamp(t, 0, 1);
		return x * x * (3 - 2 * x);
	}

	/** The middle of the top. */
	public Vec3 at(double time) {
		Vec3 home = position().add(entityData.get(HOME_X), 0, entityData.get(HOME_Z));
		double age = time - entityData.get(START);
		if (isThrown()) {
			double t = Math.clamp(age / entityData.get(FLIGHT), 0, 1);
			Vec3 goal = new Vec3(entityData.get(GOAL_X), getY(), entityData.get(GOAL_Z));
			// First up into the hand, then down.
			return home.lerp(goal, t * t).add(0, Math.sin(Math.PI * Math.pow(t, 0.8)) * 17 + (1 - t) * 1.5, 0);
		}
		int slot = slot();
		double turn = angle(slot) + entityData.get(OFFSET) + age * SPIN;
		Vec3 floating = position().add(Math.cos(turn) * FAR[slot], UP[slot] + Math.sin(age * 0.028 + slot / 2 * 1.7) * 0.35, Math.sin(turn) * FAR[slot]);
		Vec3 place = home.lerp(floating, smooth(age / LEAVING));
		int back = entityData.get(BACK);
		if (back > 0) {
			place = place.lerp(home, smooth((time - back) / RETURNING));
		}
		int doom = entityData.get(DOOM);
		if (doom > 0 && time > doom) {
			double fall = time - doom;
			place = place.add(0, -0.018 * fall * fall, 0);
		} else if (doom > 0) {
			place = place.add(Math.sin(time * 2.1) * 0.04, 0, Math.cos(time * 2.7) * 0.04);
		}
		return place;
	}

	/** How far each half has moved away from the cut. */
	private double apart(double time) {
		return isCut() ? APART / 2 * smooth((time - entityData.get(CUT_AT)) / PARTING) * (entityData.get(BACK) > 0 ? 1 - smooth((time - entityData.get(BACK)) / RETURNING) : 1) : 0;
	}

	public Vec3 place(double partial) {
		return before == null || now == null ? at(level().getGameTime()) : before.lerp(now, partial);
	}

	public Vec3 moved() {
		return before == null || now == null ? Vec3.ZERO : now.subtract(before);
	}

	/** From the middle to one of its halves. */
	public Vec3 shift(int half, double partial) {
		if (half == 0) {
			return Vec3.ZERO;
		}
		double angle = Math.toRadians(entityData.get(CUT) + 90);
		return new Vec3(Math.cos(angle), 0, Math.sin(angle)).scale(half * Mth.lerp(partial, beforeApart, nowApart));
	}

	/** Takes its place for this moment. Called once in every tick, before anybody moves. */
	public void move(double time) {
		if (cells == null) {
			cells = build();
			boxes();
		}
		before = now == null ? at(time - 1) : now;
		beforeApart = now == null ? apart(time - 1) : nowApart;
		now = at(time);
		nowApart = apart(time);
		for (int i = 0; i < parts.size(); i++) {
			parts.get(i).follow(now.add(shift(halves.get(i), 1)));
		}
	}

	/** How far the box with this number has moved in this tick. */
	Vec3 moved(int part) {
		return moved().add(shift(halves.get(part), 1)).subtract(shift(halves.get(part), 0));
	}

	List<PiecePart> parts() {
		return parts;
	}

	/** Whether one can stand on it at this place, seen from above. */
	public boolean below(Vec3 spot, double wide) {
		return top(spot, wide) > Double.NEGATIVE_INFINITY;
	}

	/** Height of its highest box at this place, or negative infinity. */
	double top(Vec3 spot, double wide) {
		double top = Double.NEGATIVE_INFINITY;
		for (PiecePart part : parts) {
			AABB box = part.getBoundingBox();
			if (spot.x > box.minX - wide && spot.x < box.maxX + wide && spot.z > box.minZ - wide && spot.z < box.maxZ + wide && box.maxY < spot.y + 1.3) {
				top = Math.max(top, box.maxY);
			}
		}
		return top;
	}

	/** A place on it where somebody can stand, as near to {@code spot} as possible. */
	public Vec3 stand(Vec3 spot) {
		Vec3 best = stand(spot, 1.01);
		best = best == null ? stand(spot, 0) : best;
		return best == null ? now.add(0, 4, 0) : best;
	}

	/** Only on parts that are this wide, or null. */
	private Vec3 stand(Vec3 spot, double wide) {
		Vec3 best = null;
		for (int i = 0; i < parts.size(); i++) {
			AABB box = parts.get(i).getBoundingBox();
			if (parts.get(i).box.maxY != 0 || Math.min(box.getXsize(), box.getZsize()) < wide) {
				continue;
			}
			Vec3 at = new Vec3(between(spot.x, box.minX, box.maxX), box.maxY, between(spot.z, box.minZ, box.maxZ));
			boolean free = parts.stream().noneMatch(part -> part.box.maxY > 0 && part.getBoundingBox().inflate(0.35, 0, 0.35).contains(at.add(0, 0.5, 0)));
			if (free && (best == null || at.distanceToSqr(spot) < best.distanceToSqr(spot))) {
				best = at;
			}
		}
		return best;
	}

	/** Half a block away from both edges, or in the middle of a narrow part. */
	private static double between(double at, double from, double to) {
		return to - from <= 1.01 ? (from + to) / 2 : Math.clamp(at, from + 0.5, to - 0.5);
	}

	// ---- what it is made of ----
	public List<Cell> cells() {
		if (cells == null) {
			cells = build();
			boxes();
		}
		return cells;
	}

	private List<Cell> build() {
		List<Cell> all = new ArrayList<>();
		int homeX = entityData.get(HOME_X);
		int homeZ = entityData.get(HOME_Z);
		float radius = isThrown() ? 3.1F : RADIUS;
		int cut = entityData.get(CUT);
		double angle = Math.toRadians(cut + 90);
		for (int x = -6; x <= 6; x++) {
			for (int z = -6; z <= 6; z++) {
				double far = Math.hypot(x, z);
				double edge = radius + (Shapes.noise((x + homeX) / 2.3, 7, (z + homeZ) / 2.3) - 0.5) * 1.6;
				if (far > edge) {
					continue;
				}
				int half = cut < 0 ? 0 : x * Math.cos(angle) + z * Math.sin(angle) >= 0 ? 1 : -1;
				int deep = 1 + (int) Math.round((1 - far / (edge + 0.4)) * (isThrown() ? 3 : 5) + Shapes.noise(x / 1.7 + homeX, 3, z / 1.7 + homeZ) * 1.6);
				for (int y = 0; y < deep; y++) {
					all.add(new Cell(x, -y, z, y == 0 ? HeraldStage.tile(homeX + x, homeZ + z) : stone(x + homeX, y, z + homeZ), half));
				}
				if (entityData.get(ROCK) && Math.abs(x) <= 1 && Math.abs(z) <= 1) {
					int high = 2 + Shapes.hash(x + homeX, 2, z + homeZ) % 2;
					for (int y = 1; y <= high; y++) {
						all.add(new Cell(x, y, z, stone(x + homeX, -y, z + homeZ), half));
					}
				}
			}
		}
		return all;
	}

	private static BlockState stone(int x, int y, int z) {
		return Shapes.noise(x / 2.6, y / 2.6, z / 2.6) > 0.66 ? Blocks.OBSIDIAN.defaultBlockState() : Blocks.END_STONE.defaultBlockState();
	}

	/** One box for each row of the top, one for each column of its rock and one for each feather. */
	private void boxes() {
		parts.clear();
		halves.clear();
		if (isThrown()) {
			return;
		}
		for (int half = -1; half <= 1; half++) {
			for (int z = -6; z <= 6; z++) {
				int row = z;
				int side = half;
				// A row without gaps, because its edge is round.
				var xs = cells.stream().filter(cell -> cell.z == row && cell.y == 0 && cell.half == side).mapToInt(Cell::x).summaryStatistics();
				if (xs.getCount() > 0) {
					part(new AABB(xs.getMin() - 0.5, -1.6, z - 0.5, xs.getMax() + 0.5, 0, z + 0.5), half);
				}
			}
		}
		for (Cell cell : cells) {
			if (cell.y > 0 && cells.stream().noneMatch(other -> other.x == cell.x && other.z == cell.z && other.y == cell.y + 1)) {
				part(new AABB(cell.x - 0.5, 0, cell.z - 0.5, cell.x + 0.5, cell.y, cell.z + 0.5), cell.half);
			}
		}
		for (int[] spike : spikes()) {
			part(new AABB(spike[0] - 0.4, 0, spike[1] - 0.4, spike[0] + 0.4, 2.3, spike[1] + 0.4), half(spike[0], spike[1]));
		}
	}

	private void part(AABB box, int half) {
		parts.add(new PiecePart(this, box));
		halves.add(half);
		if (now != null) {
			parts.getLast().follow(now.add(shift(half, 1)));
		}
	}

	public int half(int x, int z) {
		return cells.stream().filter(cell -> cell.x == x && cell.z == z).findFirst().map(Cell::half).orElse(0);
	}

	/** Where the feathers of bone stick. */
	public List<int[]> spikes() {
		List<int[]> all = new ArrayList<>();
		long packed = entityData.get(SPIKE);
		for (int i = 0; i < SPIKES; i++, packed >>= 11) {
			if ((packed & 1) == 1) {
				all.add(new int[] {(int) (packed >> 1 & 31) - 16, (int) (packed >> 6 & 31) - 16});
			}
		}
		return all;
	}

	// ---- what happens to it ----
	/** A feather sticks at this place of the world. The oldest one breaks if there are too many. */
	void spike(Vec3 spot) {
		Vec3 at = spot.subtract(now);
		int x = Mth.floor(at.x + 0.5);
		int z = Mth.floor(at.z + 0.5);
		if (cells().stream().anyMatch(cell -> cell.x == x && cell.z == z && cell.y == 0) && spikes().stream().noneMatch(old -> old[0] == x && old[1] == z)) {
			long packed = entityData.get(SPIKE) << 11 & (1L << SPIKES * 11) - 1;
			entityData.set(SPIKE, packed | 1 | (long) (x + 16) << 1 | (long) (z + 16) << 6);
		}
	}

	/** {@code yaw}: direction of the cut. */
	void cut(float yaw) {
		// From the direction one looks at to the angle on the map.
		entityData.set(CUT, Math.floorMod(Math.round(yaw + 90), 180));
		entityData.set(CUT_AT, (int) level().getGameTime());
	}

	void rock() {
		entityData.set(ROCK, true);
	}

	/** Falls so many ticks from now. */
	void doom(int ticks) {
		entityData.set(DOOM, (int) level().getGameTime() + ticks);
	}

	/** Goes back to where it came from. */
	public void goBack() {
		if (entityData.get(BACK) == 0) {
			entityData.set(BACK, (int) level().getGameTime());
		}
	}

	@Override
	public void setLevelCallback(EntityInLevelCallback callback) {
		super.setLevelCallback(callback);
		if (callback != EntityInLevelCallback.NULL) {
			((Pieces.Holder) level()).crystalbound$add(this);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (level() instanceof ServerLevel level) {
			int age = (int) level.getGameTime() - entityData.get(START);
			if (isThrown() && age > entityData.get(FLIGHT) || falls() && level.getGameTime() > entityData.get(DOOM) + CRUMBLING) {
				discard();
			}
		}
	}

	@Override
	public boolean hurtServer(ServerLevel level, DamageSource source, float damage) {
		return false;
	}

	@Override
	public boolean shouldBeSaved() {
		return false;
	}

	@Override
	protected void readAdditionalSaveData(ValueInput input) {
	}

	@Override
	protected void addAdditionalSaveData(ValueOutput output) {
	}
}
