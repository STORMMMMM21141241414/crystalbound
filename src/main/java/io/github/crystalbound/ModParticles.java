package io.github.crystalbound;

import net.fabricmc.fabric.api.particle.v1.FabricParticleTypes;
import net.minecraft.core.Registry;
import net.minecraft.core.particles.SimpleParticleType;
import net.minecraft.core.registries.BuiltInRegistries;

public final class ModParticles {
	/** The particle of the ender chest in the colours of the dragons, for the marks of their attacks. */
	public static final SimpleParticleType MARK = Registry.register(BuiltInRegistries.PARTICLE_TYPE, Crystalbound.id("mark"), FabricParticleTypes.simple(true));

	private ModParticles() {
	}

	static void register() {
	}
}
