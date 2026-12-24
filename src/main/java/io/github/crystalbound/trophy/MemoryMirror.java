package io.github.crystalbound.trophy;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.Network;
import java.util.UUID;
import net.fabricmc.fabric.api.networking.v1.PayloadTypeRegistry;
import net.minecraft.core.GlobalPos;
import net.minecraft.core.Registry;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;

/** Of Lethewyn. The picture itself is a file of the client, the item only knows its name and the place. */
public final class MemoryMirror extends Item {
	public record Memory(String picture, GlobalPos at) {
		private static final Codec<Memory> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("picture").forGetter(Memory::picture), GlobalPos.CODEC.fieldOf("at").forGetter(Memory::at)).apply(i, Memory::new));
		private static final StreamCodec<RegistryFriendlyByteBuf, Memory> STREAM_CODEC = StreamCodec.composite(ByteBufCodecs.STRING_UTF8, Memory::picture, GlobalPos.STREAM_CODEC, Memory::at, Memory::new);
	}

	/** Tells the client to keep what it sees, or to show it. */
	public record MirrorPayload(Memory memory, boolean keep) implements CustomPacketPayload {
		public static final Type<MirrorPayload> TYPE = new Type<>(Crystalbound.id("mirror"));
		private static final StreamCodec<RegistryFriendlyByteBuf, MirrorPayload> CODEC = StreamCodec.composite(Memory.STREAM_CODEC, MirrorPayload::memory, ByteBufCodecs.BOOL, MirrorPayload::keep, MirrorPayload::new);

		@Override
		public Type<MirrorPayload> type() {
			return TYPE;
		}
	}

	private static final DataComponentType<Memory> MEMORY = Registry.register(BuiltInRegistries.DATA_COMPONENT_TYPE, Crystalbound.id("memory"),
			DataComponentType.<Memory>builder().persistent(Memory.CODEC).networkSynchronized(Memory.STREAM_CODEC).build());

	MemoryMirror(Properties properties) {
		super(properties);
	}

	static void register() {
		PayloadTypeRegistry.clientboundPlay().register(MirrorPayload.TYPE, MirrorPayload.CODEC);
	}

	@Override
	public InteractionResult use(Level level, Player player, InteractionHand hand) {
		if (player instanceof ServerPlayer user) {
			ItemStack stack = user.getItemInHand(hand);
			boolean keep = user.isShiftKeyDown();
			if (keep) {
				stack.set(MEMORY, new Memory(UUID.randomUUID().toString(), GlobalPos.of(level.dimension(), user.blockPosition())));
			}
			Memory memory = stack.get(MEMORY);
			if (memory == null) {
				user.sendOverlayMessage(Component.translatable("message.crystalbound.trophy.mirror_empty"));
				return InteractionResult.SUCCESS;
			}
			Network.send(user, new MirrorPayload(memory, keep));
			level.playSound(null, user, SoundEvents.AMETHYST_BLOCK_CHIME, SoundSource.PLAYERS, 1, keep ? 0.8F : 1.3F);
			if (keep) {
				user.sendOverlayMessage(Component.translatable("message.crystalbound.trophy.mirror_kept"));
			}
		}
		return InteractionResult.SUCCESS;
	}
}
