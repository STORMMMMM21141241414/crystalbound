package io.github.crystalbound.waypoint;

import com.mojang.serialization.Codec;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.util.StringRepresentable;

/** Of the crystal and the marker. The textures come from tools/packs.py. */
public enum WaypointColor implements StringRepresentable {
	AMETHYST(0xB46CF4), AZURE(0x4AA4FF), MINT(0x46DCA4), LEAF(0x94DC46), SUN(0xFFD042), EMBER(0xFF7C36), ROSE(0xFF6496), FROST(0xD4F0FF);

	static final Codec<WaypointColor> CODEC = StringRepresentable.fromEnum(WaypointColor::values);
	public final int rgb;

	WaypointColor(int rgb) {
		this.rgb = rgb;
	}

	@Override
	public String getSerializedName() {
		return name().toLowerCase(Locale.ROOT);
	}

	public Component label() {
		return Component.translatable("color.crystalbound." + getSerializedName());
	}
}
