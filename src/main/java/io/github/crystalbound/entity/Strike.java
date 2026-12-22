package io.github.crystalbound.entity;

import java.util.List;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.LivingEntity;
import net.minecraft.world.phys.Vec3;

/** One attack of a companion: where it was announced and who is still there when it lands. {@code way} points along a line. */
public record Strike(PalEntity pal, ServerLevel level, LivingEntity target, Vec3 at, Vec3 way, List<LivingEntity> hits) {
	public double x() {
		return at.x;
	}

	public double y(double up) {
		return at.y + up;
	}

	public double z() {
		return at.z;
	}
}
