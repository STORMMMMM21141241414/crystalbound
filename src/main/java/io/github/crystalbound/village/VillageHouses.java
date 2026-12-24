package io.github.crystalbound.village;

import io.github.crystalbound.Crystalbound;
import java.util.ArrayList;
import java.util.Collections;
import java.util.Comparator;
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
	private static final Pattern STREETS = Pattern.compile("village/(\\w+)/streets");
	/** One at each side of the square. */
	private static final int SAILS = 4;
	private static final Pattern CENTERS = Pattern.compile("village/(\\w+)/town_centers");

	/** Blocks above a street that houses may use. The watchtower needs all of them. */
	private static final int ROOM = 21;
	/** These need the widest gaps, so they choose first. */
	private static final Pattern LARGE = Pattern.compile("village/\\w+/(smithy|training_yard)\\b");

	/** Places that stay empty until the village grows, see {@code village.town.Lots}. */
	private static final Pattern LOTS = Pattern.compile("village/\\w+/lot_");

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
		StructureTemplatePool streets = own(pools, pool, STREETS, "_street");
		if (streets != null) {
			// Our streets have plots for all of our houses, many of Minecraft's have none.
			StructurePoolElement sail = streets.getRandomTemplate(random);
			if (pieces.stream().filter(piece -> piece instanceof PoolElementStructurePiece part && part.getElement() == sail).count() >= SAILS) {
				return usual;
			}
			List<StructurePoolElement> all = new ArrayList<>(usual);
			all.addFirst(sail);
			return all;
		}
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
		all.sort(Comparator.comparing(house -> !LARGE.matcher(house.toString()).find()));
		List<StructurePoolElement> lots = new ArrayList<>(all.stream().filter(house -> LOTS.matcher(house.toString()).find()).toList());
		lots.sort(Comparator.comparing(StructurePoolElement::toString));
		all.removeAll(lots);
		// Between the empty places somebody lives, too.
		boolean room = random.nextInt(5) < 3;
		all.addAll(room ? lots : usual);
		all.addAll(room ? usual : lots);
		return all;
	}

	/** Houses beside a street have to fit into its box, which the game makes only as high as its own houses. */
	public static int room(StructurePoolElement element, int usual) {
		return usual > 0 && element.toString().contains("village/") && element.toString().contains("/streets/") ? Math.max(usual, ROOM) : usual;
	}

	/** Our square in place of the usual one. Abandoned villages stay as they are. */
	public static StructurePoolElement square(Registry<StructureTemplatePool> pools, StructureTemplatePool pool, RandomSource random, StructurePoolElement usual) {
		StructureTemplatePool own = own(pools, pool, CENTERS, "_square");
		return own == null || usual.toString().contains("zombie") ? usual : own.getRandomTemplate(random);
	}
}
