package io.github.crystalbound.worldgen;

import java.util.ArrayList;
import java.util.List;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.SurfaceRules.ConditionSource;
import net.minecraft.world.level.levelgen.SurfaceRules.RuleSource;

/** The ground of the rare biomes, tried before the normal rules. */
public final class RareSurface {
	private static RuleSource rules;

	private RareSurface() {
	}

	public static synchronized RuleSource before(RuleSource normal) {
		if (rules == null) {
			rules = create();
		}
		return SurfaceRules.sequence(rules, normal);
	}

	private static RuleSource create() {
		List<RuleSource> all = new ArrayList<>();
		ConditionSource patches = SurfaceRules.noiseCondition(Noises.SURFACE, 0.18);
		for (RareBiome biome : RareBiome.values()) {
			RuleSource top = SurfaceRules.sequence(
					SurfaceRules.ifTrue(patches, SurfaceRules.state(biome.patch.defaultBlockState())),
					SurfaceRules.state(biome.top.defaultBlockState()));
			all.add(SurfaceRules.ifTrue(SurfaceRules.isBiome(biome.key), SurfaceRules.sequence(
					SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, biome.sea ? top : SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(-1, 0), top)),
					SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, SurfaceRules.state(biome.under.defaultBlockState())))));
		}
		return SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(), SurfaceRules.sequence(all.toArray(RuleSource[]::new)));
	}
}
