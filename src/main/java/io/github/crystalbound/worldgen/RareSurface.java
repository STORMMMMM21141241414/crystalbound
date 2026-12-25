package io.github.crystalbound.worldgen;

import io.github.crystalbound.realm.Realms;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.Identifier;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.levelgen.Noises;
import net.minecraft.world.level.levelgen.SurfaceRules;
import net.minecraft.world.level.levelgen.SurfaceRules.ConditionSource;
import net.minecraft.world.level.levelgen.SurfaceRules.RuleSource;
import net.minecraft.world.level.levelgen.VerticalAnchor;

/** The ground of the rare and the new biomes, tried before the normal rules. */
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
		List<RuleSource> caves = new ArrayList<>();
		ConditionSource patches = SurfaceRules.noiseCondition(Noises.SURFACE, 0.18);
		for (RareBiome biome : RareBiome.values()) {
			RuleSource top = SurfaceRules.sequence(
					SurfaceRules.ifTrue(patches, SurfaceRules.state(biome.patch.defaultBlockState())),
					SurfaceRules.state(biome.top.defaultBlockState()));
			all.add(SurfaceRules.ifTrue(SurfaceRules.isBiome(biome.key), SurfaceRules.sequence(
					SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, biome.sea ? top : SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(-1, 0), top)),
					SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, SurfaceRules.state(biome.under.defaultBlockState())))));
		}
		for (Realms.Realm realm : Realms.ALL) {
			Realms.Ground ground = realm.ground();
			List<RuleSource> rules = new ArrayList<>();
			if (ground.pools()) {
				// Like the pools of a swamp: water instead of ground right at the height of the sea.
				rules.add(SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(62), 0),
						SurfaceRules.ifTrue(SurfaceRules.not(SurfaceRules.yBlockCheck(VerticalAnchor.absolute(63), 0)),
								SurfaceRules.ifTrue(SurfaceRules.noiseCondition(Noises.SWAMP, 0), SurfaceRules.state(Blocks.WATER.defaultBlockState()))))));
			}
			RuleSource top = SurfaceRules.sequence(SurfaceRules.ifTrue(patches, state(ground.patch())), state(ground.top()));
			if (ground.cave()) {
				// Not down to the bedrock, which comes later.
				caves.add(SurfaceRules.ifTrue(SurfaceRules.isBiome(realm.biome()), SurfaceRules.ifTrue(SurfaceRules.yBlockCheck(VerticalAnchor.aboveBottom(6), 0), SurfaceRules.sequence(
						SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(-1, 0), top)),
						SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, state(ground.under())),
						SurfaceRules.ifTrue(SurfaceRules.ON_CEILING, state(ground.ceiling()))))));
				continue;
			}
			rules.add(SurfaceRules.ifTrue(SurfaceRules.ON_FLOOR, ground.sea() ? top : SurfaceRules.ifTrue(SurfaceRules.waterBlockCheck(-1, 0), top)));
			rules.add(SurfaceRules.ifTrue(SurfaceRules.UNDER_FLOOR, state(ground.under())));
			all.add(SurfaceRules.ifTrue(SurfaceRules.isBiome(realm.biome()), SurfaceRules.sequence(rules.toArray(RuleSource[]::new))));
		}
		caves.addFirst(SurfaceRules.ifTrue(SurfaceRules.abovePreliminarySurface(), SurfaceRules.sequence(all.toArray(RuleSource[]::new))));
		return SurfaceRules.sequence(caves.toArray(RuleSource[]::new));
	}

	private static RuleSource state(String block) {
		return SurfaceRules.state(BuiltInRegistries.BLOCK.getValue(Identifier.parse(block)).defaultBlockState());
	}
}
