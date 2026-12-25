package io.github.crystalbound.city;

import io.github.crystalbound.Crystalbound;
import java.util.List;
import java.util.Set;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;

/** What is saved about the cities. */
public final class CityAttachments {
	/** On the Overworld: where the cities stand. Written once. */
	public static final AttachmentType<List<CitySite>> SITES = AttachmentRegistry.createPersistent(Crystalbound.id("cities"), CitySite.CODEC.listOf());

	/** On chunks of a city: what players have put there. */
	public static final AttachmentType<Set<BlockPos>> BUILT = AttachmentRegistry.createPersistent(Crystalbound.id("city_built"), BlockPos.CODEC.listOf().xmap(Set::copyOf, List::copyOf));

	private CityAttachments() {
	}

	public static void register() {
	}
}
