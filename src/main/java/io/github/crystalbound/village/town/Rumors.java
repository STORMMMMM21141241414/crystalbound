package io.github.crystalbound.village.town;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.Maps;
import io.github.crystalbound.entity.PalEntity;
import io.github.crystalbound.guild.Guild;
import io.github.crystalbound.guild.contract.Alphas;
import java.util.ArrayList;
import java.util.HashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import java.util.UUID;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.Identifier;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.biome.Biome;

/** Once a day the keeper of a tavern has heard something: of an arena, a camp of the cult or an Alpha. The place stays on the map of the cities. */
public final class Rumors {
	private static final int KEPT = 6;
	/** An Alpha shows up when somebody comes this near to where it was seen. */
	private static final double LAIR = 64;

	private enum Kind {
		ARENA, ALPHA, CAMP;

		private String id() {
			return name().toLowerCase(Locale.ROOT);
		}
	}

	/** @param species of an Alpha that has not been met yet, else empty */
	private record Rumor(String kind, String species, BlockPos pos) {
		private static final Codec<Rumor> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("kind").forGetter(Rumor::kind), Codec.STRING.fieldOf("species").forGetter(Rumor::species),
				BlockPos.CODEC.fieldOf("pos").forGetter(Rumor::pos)).apply(i, Rumor::new));

		private Component name() {
			return kind.equals(Kind.ALPHA.id()) && !species.isEmpty() ? Component.translatable("entity.crystalbound." + species) : Component.translatable("screen.crystalbound.map." + kind);
		}
	}

	private static final AttachmentType<List<Rumor>> HEARD = AttachmentRegistry.create(Crystalbound.id("rumors"), b -> b.persistent(Rumor.CODEC.listOf()).copyOnDeath());
	/** Those who wait while the keeper remembers where it was. The search runs beside the game. */
	private static final Map<UUID, Kind> ASKED = new HashMap<>();

	private Rumors() {
	}

	static void forget() {
		ASKED.clear();
	}

	public static List<Maps.Mark> marks(ServerPlayer player) {
		return player.getAttachedOrElse(HEARD, List.of()).stream().map(rumor -> new Maps.Mark(Maps.Sign.RUMOR, rumor.pos.getX(), rumor.pos.getZ(), 0x9A4FC0, rumor.name())).toList();
	}

	static void tell(ServerPlayer player, Hamlet hamlet) {
		long today = Growth.day(player.level());
		HamletNotes.put(player, "rumor", hamlet, today);
		Kind kind = Kind.values()[(int) Math.floorMod(today + (hamlet.key() * 0x9E3779B97F4A7C15L >>> 40), 3L)];
		if (kind == Kind.ALPHA && !alpha(player)) {
			kind = Kind.CAMP;
		}
		if (kind != Kind.ALPHA) {
			player.sendOverlayMessage(Component.translatable("message.crystalbound.rumor.wait"));
			ASKED.put(player.getUUID(), kind);
		}
	}

	private static boolean alpha(ServerPlayer player) {
		ServerLevel level = player.level();
		for (int i = 0; i < 40; i++) {
			double angle = player.getRandom().nextDouble() * Math.PI * 2;
			double far = 220 + player.getRandom().nextDouble() * 380;
			BlockPos pos = BlockPos.containing(player.getX() + Math.cos(angle) * far, 80, player.getZ() + Math.sin(angle) * far);
			Holder<Biome> biome = level.getChunkSource().getGenerator().getBiomeSource().getNoiseBiome(pos.getX() >> 2, 20, pos.getZ() >> 2, level.getChunkSource().randomState().sampler());
			List<EntityType<?>> kinds = Alphas.kinds(biome.value(), true);
			if (!kinds.isEmpty() && !Cities.blocks(pos.getX(), pos.getZ())) {
				add(player, new Rumor(Kind.ALPHA.id(), BuiltInRegistries.ENTITY_TYPE.getKey(kinds.get(player.getRandom().nextInt(kinds.size()))).getPath(), pos));
				return true;
			}
		}
		return false;
	}

	private static void add(ServerPlayer player, Rumor rumor) {
		List<Rumor> all = new ArrayList<>(player.getAttachedOrElse(HEARD, List.of()));
		all.add(rumor);
		player.setAttached(HEARD, List.copyOf(all.subList(Math.max(0, all.size() - KEPT), all.size())));
		int far = (int) Math.sqrt(rumor.pos.distToCenterSqr(player.getX(), rumor.pos.getY(), player.getZ()));
		player.sendSystemMessage(Component.translatable("message.crystalbound.rumor." + rumor.kind, rumor.name(), far));
		Maps.show(player, "rumor", List.of());
	}

	static void tick(MinecraftServer server) {
		if (server.getTickCount() % 20 != 17) {
			return;
		}
		for (ServerPlayer player : server.getPlayerList().getPlayers()) {
			if (player.level().dimension() != Level.OVERWORLD) {
				continue;
			}
			Kind asked = ASKED.get(player.getUUID());
			if (asked != null) {
				List<Rumor> heard = player.getAttachedOrElse(HEARD, List.of());
				Optional<BlockPos> found = asked == Kind.CAMP ? Guild.nearestCamp(player.level(), player)
						: Guild.nearestArena(player.level(), player, pos -> heard.stream().noneMatch(rumor -> rumor.pos.closerThan(pos, 64)));
				if (found != null) {
					ASKED.remove(player.getUUID());
					found.ifPresentOrElse(pos -> add(player, new Rumor(asked.id(), "", pos)), () -> player.sendSystemMessage(Component.translatable("message.crystalbound.rumor.nothing")));
				}
			}
			lair(player);
		}
	}

	private static void lair(ServerPlayer player) {
		List<Rumor> heard = player.getAttachedOrElse(HEARD, List.of());
		for (Rumor rumor : heard) {
			if (!rumor.species.isEmpty() && Math.hypot(rumor.pos.getX() - player.getX(), rumor.pos.getZ() - player.getZ()) < LAIR) {
				EntityType<?> type = BuiltInRegistries.ENTITY_TYPE.getValue(Identifier.fromNamespaceAndPath(Crystalbound.MOD_ID, rumor.species));
				PalEntity alpha = Alphas.appear(player.level(), player, type, 24, 48);
				if (alpha != null) {
					player.setAttached(HEARD, heard.stream().filter(each -> each != rumor).toList());
					player.sendOverlayMessage(Component.translatable("message.crystalbound.rumor.near", rumor.name()));
				}
				return;
			}
		}
	}
}
