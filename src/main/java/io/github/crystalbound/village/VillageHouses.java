package io.github.crystalbound.village;

import io.github.crystalbound.Crystalbound;
import java.util.ArrayList;
import java.util.Collections;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Set;
import java.util.regex.Matcher;
import java.util.regex.Pattern;
import net.minecraft.core.Registry;
import net.minecraft.resources.Identifier;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.levelgen.structure.PoolElementStructurePiece;
import net.minecraft.world.level.levelgen.structure.pools.StructurePoolElement;
import net.minecraft.world.level.levelgen.structure.pools.StructureTemplatePool;

/** Puts one of each of our houses into every normal village, before all others. The houses themselves are built by tools/villages.py. */
public final class VillageHouses {
	private static final Pattern HOUSES = Pattern.compile("village/(\\w+)/houses");
	private static final Pattern CENTERS = Pattern.compile("village/(\\w+)/town_centers");

	private VillageHouses() {
	}

	private static StructureTemplatePool own(Registry<StructureTemplatePool> pools, StructureTemplatePool pool, Pattern pattern, String suffix) {
		Identifier id = pools.getKey(pool);
		if (id == null || !id.getNamespace().equals("minecraft")) {
			return null;
		}
		Matcher matcher = pattern.matcher(id.getPath());
		return matcher.matches() ? pools.getValue(Crystalbound.id("village/" + matcher.group(1) + suffix)) : null;
	}

	/** What may stand at the end of a street: first the special houses this village does not have yet. */
	public static List<StructurePoolElement> first(Registry<StructureTemplatePool> pools, StructureTemplatePool pool, List<?> pieces, RandomSource random, List<StructurePoolElement> usual) {
		StructureTemplatePool own = own(pools, pool, HOUSES, "");
		if (own == null) {
			return usual;
		}
		Set<StructurePoolElement> built = Collections.newSetFromMap(new IdentityHashMap<>());
		for (Object piece : pieces) {
			if (piece instanceof PoolElementStructurePiece part) {
				built.add(part.getElement());
			}
		}
		List<StructurePoolElement> all = new ArrayList<>(own.getShuffledTemplates(random));
		all.removeIf(built::contains);
		all.addAll(usual);
		return all;
	}

	/** Our square in place of the usual one. Abandoned villages stay as they are. */
	public static StructurePoolElement square(Registry<StructureTemplatePool> pools, StructureTemplatePool pool, RandomSource random, StructurePoolElement usual) {
		StructureTemplatePool own = own(pools, pool, CENTERS, "_square");
		return own == null || usual.toString().contains("zombie") ? usual : own.getRandomTemplate(random);
	}
}
