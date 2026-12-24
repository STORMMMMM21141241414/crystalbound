package io.github.crystalbound.guild.contract;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.Maps;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.guild.Guild;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.fabricmc.fabric.api.event.lifecycle.v1.ServerTickEvents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.phys.AABB;

/** Which Alphas were seen today. The great map in the Hall of the Hunt shows them. */
public final class Sightings {
	private static final int EYES = 64;
	/** The same Alpha a little further on is not a new one. */
	private static final int SAME = 200;

	private record Sighting(long day, String species, int x, int z) {
		private static final Codec<Sighting> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("day").forGetter(Sighting::day), Codec.STRING.fieldOf("species").forGetter(Sighting::species),
				Codec.INT.fieldOf("x").forGetter(Sighting::x), Codec.INT.fieldOf("z").forGetter(Sighting::z)).apply(i, Sighting::new));
	}

	private static final AttachmentType<List<Sighting>> SEEN = AttachmentRegistry.createPersistent(Crystalbound.id("alphas_seen"), Sighting.CODEC.listOf());

	private Sightings() {
	}

	public static void register() {
		ServerTickEvents.END_SERVER_TICK.register(server -> {
			if (server.getTickCount() % 100 == 51) {
				look(server);
			}
		});
	}

	private static void look(MinecraftServer server) {
		ServerLevel level = server.overworld();
		long today = level.getGameTime() / Guild.DAY;
		List<Sighting> before = level.getAttachedOrElse(SEEN, List.of());
		List<Sighting> seen = new ArrayList<>(before.stream().filter(each -> each.day == today).toList());
		for (ServerPlayer player : level.players()) {
			for (PalEntity alpha : level.getEntitiesOfClass(PalEntity.class, AABB.ofSize(player.position(), EYES * 2, EYES, EYES * 2), pal -> pal.species().alpha())) {
				String species = BuiltInRegistries.ENTITY_TYPE.getKey(alpha.getType()).getPath();
				seen.removeIf(each -> each.species.equals(species) && Math.hypot(each.x - alpha.getX(), each.z - alpha.getZ()) < SAME);
				seen.add(new Sighting(today, species, alpha.getBlockX(), alpha.getBlockZ()));
			}
		}
		if (!seen.equals(before)) {
			level.setAttached(SEEN, List.copyOf(seen));
		}
	}

	public static void show(ServerPlayer player) {
		ServerLevel level = player.level().getServer().overworld();
		long today = level.getGameTime() / Guild.DAY;
		Maps.show(player, "alphas", level.getAttachedOrElse(SEEN, List.of()).stream().filter(each -> each.day == today)
				.map(each -> new Maps.Mark(Maps.Sign.ALPHA, each.x, each.z, 0xE0503C, Component.translatable("entity.crystalbound." + each.species))).toList());
	}
}
