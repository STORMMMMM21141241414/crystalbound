package io.github.crystalbound;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import java.util.UUID;
import net.minecraft.core.UUIDUtil;
import net.minecraft.network.chat.Component;

/** Everything that survives while a companion is not in the world. */
public record PalData(UUID id, String species, int level, int experience, float health, float maxHealth, Optional<String> name) {
	public static final Codec<PalData> CODEC = RecordCodecBuilder.create(i -> i.group(
			UUIDUtil.CODEC.fieldOf("id").forGetter(PalData::id),
			Codec.STRING.fieldOf("species").forGetter(PalData::species),
			Codec.INT.fieldOf("level").forGetter(PalData::level),
			Codec.INT.fieldOf("experience").forGetter(PalData::experience),
			Codec.FLOAT.fieldOf("health").forGetter(PalData::health),
			Codec.FLOAT.fieldOf("max_health").forGetter(PalData::maxHealth),
			Codec.STRING.optionalFieldOf("name").forGetter(PalData::name)).apply(i, PalData::new));

	/** After fainting a companion has to recover to this share of its health. */
	public static final float READY_SHARE = 0.25F;

	public PalData withHealth(float value) {
		return new PalData(id, species, level, experience, Math.clamp(value, 0, maxHealth), maxHealth, name);
	}

	public boolean ready() {
		return health >= maxHealth * READY_SHARE;
	}

	public Component displayName() {
		return name.<Component>map(Component::literal).orElseGet(() -> Component.translatable("entity.crystalbound." + species));
	}
}
