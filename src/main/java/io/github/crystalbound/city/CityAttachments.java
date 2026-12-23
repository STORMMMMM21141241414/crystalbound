package io.github.crystalbound.city;

import io.github.crystalbound.Crystalbound;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;

/** What is saved about the cities. */
public final class CityAttachments {
	/** On the Overworld: where the cities stand. Written once. */
	public static final AttachmentType<List<CitySite>> SITES = AttachmentRegistry.createPersistent(Crystalbound.id("cities"), CitySite.CODEC.listOf());

	private CityAttachments() {
	}

	public static void register() {
	}
}
