package io.github.crystalbound.guild.contract;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.Crystalbound;
import net.fabricmc.fabric.api.attachment.v1.AttachmentRegistry;
import net.fabricmc.fabric.api.attachment.v1.AttachmentSyncPredicate;
import net.fabricmc.fabric.api.attachment.v1.AttachmentType;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.world.entity.player.Player;

/**
 * What the guild knows about a player.
 *
 * @param saved hundredths of an emerald. Few goods cost enough that a twentieth of it would be a whole emerald, so the discount is put aside until it is one
 */
public record Standing(Rank rank, int renown, int saved) {
	public static final Standing NEW = new Standing(Rank.NOVICE, 0, 0);
	private static final Codec<Standing> CODEC = RecordCodecBuilder.create(i -> i.group(Rank.CODEC.fieldOf("rank").forGetter(Standing::rank),
			Codec.INT.fieldOf("renown").forGetter(Standing::renown), Codec.INT.optionalFieldOf("saved", 0).forGetter(Standing::saved)).apply(i, Standing::new));
	public static final AttachmentType<Standing> STANDING = AttachmentRegistry.create(Crystalbound.id("guild_standing"), b -> b.persistent(CODEC).copyOnDeath()
			.syncWith(ByteBufCodecs.fromCodec(CODEC), AttachmentSyncPredicate.targetOnly()));

	/** After a raid was beaten everything in the village costs less, as long as somebody stays there. */
	public static final AttachmentType<Integer> SALE = AttachmentRegistry.create(Crystalbound.id("village_sale"), b -> b.syncWith(ByteBufCodecs.VAR_INT, AttachmentSyncPredicate.targetOnly()));

	private static int discount(Player player) {
		return of(player).rank.discount + player.getAttachedOrElse(SALE, 0);
	}

	public static Standing of(Player player) {
		return player.getAttachedOrElse(STANDING, NEW);
	}

	public static Rank rank(Player player) {
		return of(player).rank;
	}

	public static void promote(ServerPlayer player, Rank rank) {
		Standing now = of(player);
		player.setAttached(STANDING, new Standing(rank, now.renown, now.saved));
	}

	public static void addRenown(ServerPlayer player, int amount) {
		Standing now = of(player);
		player.setAttached(STANDING, new Standing(now.rank, now.renown + amount, now.saved));
		Rank next = now.rank.next();
		if (next != null && now.renown < next.renown && now.renown + amount >= next.renown) {
			player.sendSystemMessage(Component.translatable("message.crystalbound.contract.enough_renown", Component.translatable("rank.crystalbound." + next.id()), next.level));
		}
	}

	/** What a good of the guild costs this player right now. */
	public static int price(Player player, int emeralds) {
		Standing now = of(player);
		return Math.max(1, emeralds - (now.saved + emeralds * discount(player)) / 100);
	}

	/** After they have paid {@link #price}. */
	public static void paid(ServerPlayer player, int emeralds) {
		Standing now = of(player);
		if (discount(player) > 0) {
			int rest = now.saved + emeralds * discount(player) - 100 * (emeralds - price(player, emeralds));
			player.setAttached(STANDING, new Standing(now.rank, now.renown, rest));
		}
	}
}
