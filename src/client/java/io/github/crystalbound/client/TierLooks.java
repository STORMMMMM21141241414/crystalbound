package io.github.crystalbound.client;

import com.mojang.blaze3d.platform.Transparency;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.client.mixin.ItemLayerAccessor;
import io.github.crystalbound.client.mixin.ItemStateAccessor;
import io.github.crystalbound.tier.Tier;
import java.util.ArrayList;
import java.util.IdentityHashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.resources.model.cuboid.ItemTransform;
import net.minecraft.client.model.geom.builders.UVPair;
import net.minecraft.client.renderer.item.ItemStackRenderState;
import net.minecraft.client.renderer.texture.TextureAtlas;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.client.resources.model.geometry.BakedQuad;
import net.minecraft.client.resources.model.sprite.Material;
import net.minecraft.core.Direction;
import net.minecraft.data.AtlasIds;
import net.minecraft.resources.Identifier;
import net.minecraft.util.ARGB;
import net.minecraft.util.Util;
import net.minecraft.world.item.ItemStack;
import org.joml.Matrix4f;
import org.joml.Vector3f;
import org.joml.Vector3fc;

/** What makes the tier of an item visible: a colored edge and a gleam for Rare, glowing parts for Epic, and shards of light on the way around it for Legendary. */
public final class TierLooks {
	/** How far the pictures lie in front of the item. */
	private static final float ABOVE = 0.0035F;
	private static final int FULL = 15;
	private static final int SHARDS = 3;

	/** The three pictures over one side of an item. */
	private record Over(BakedQuad edge, BakedQuad glow, BakedQuad[] bands) {
	}

	private static final Over NONE = new Over(null, null, null);
	private static final Map<BakedQuad, Over> KNOWN = new IdentityHashMap<>();
	private static List<BakedQuad> shard;
	private static TextureAtlasSprite shardOf;

	private TierLooks() {
	}

	private static TextureAtlas atlas() {
		return Minecraft.getInstance().getAtlasManager().getAtlasOrThrow(AtlasIds.ITEMS);
	}

	/** Tint number {@code tint}: 0 is replaced by the first free one of the layer. */
	private static BakedQuad over(BakedQuad quad, TextureAtlasSprite from, String part, int tint, boolean bright, float above) {
		Identifier id = TierSprites.id(part, from.contents().name());
		TextureAtlasSprite to = atlas().getSprite(id);
		if (!to.contents().name().equals(id)) {
			return null;
		}
		Vector3f out = quad.direction().getUnitVec3f().mul(above, new Vector3f());
		return new BakedQuad(quad.position0().add(out, new Vector3f()), quad.position1().add(out, new Vector3f()), quad.position2().add(out, new Vector3f()), quad.position3().add(out, new Vector3f()),
				moved(quad.packedUV0(), from, to), moved(quad.packedUV1(), from, to), moved(quad.packedUV2(), from, to), moved(quad.packedUV3(), from, to), quad.direction(),
				BakedQuad.MaterialInfo.of(new Material.Baked(to, false), Transparency.TRANSLUCENT, tint, quad.materialInfo().shade(), bright ? FULL : quad.materialInfo().lightEmission()));
	}

	private static long moved(long uv, TextureAtlasSprite from, TextureAtlasSprite to) {
		float u = (UVPair.unpackU(uv) - from.getU0()) / (from.getU1() - from.getU0());
		float v = (UVPair.unpackV(uv) - from.getV0()) / (from.getV1() - from.getV0());
		return UVPair.pack(to.getU(u), to.getV(v));
	}

	private static Over of(BakedQuad quad) {
		return KNOWN.computeIfAbsent(quad, key -> {
			TextureAtlasSprite sprite = key.materialInfo().sprite();
			if (key.direction().getAxis() != Direction.Axis.Z || !sprite.atlasLocation().equals(TextureAtlas.LOCATION_ITEMS)) {
				return NONE;
			}
			BakedQuad edge = over(key, sprite, "edge", 0, true, ABOVE);
			if (edge == null) {
				return NONE;
			}
			BakedQuad[] bands = new BakedQuad[TierSprites.BANDS];
			for (int i = 0; i < bands.length; i++) {
				bands[i] = over(key, sprite, "band" + i, 2, true, ABOVE * 3);
			}
			return new Over(edge, over(key, sprite, "glow", 1, true, ABOVE * 2), bands);
		});
	}

	private static BakedQuad tinted(BakedQuad quad, int first) {
		BakedQuad.MaterialInfo info = quad.materialInfo();
		return first == 0 ? quad : new BakedQuad(quad.position0(), quad.position1(), quad.position2(), quad.position3(), quad.packedUV0(), quad.packedUV1(), quad.packedUV2(), quad.packedUV3(), quad.direction(),
				new BakedQuad.MaterialInfo(info.sprite(), info.layer(), info.itemRenderType(), info.tintIndex() + first, info.shade(), info.lightEmission()));
	}

	/** Called after the layers of an item are there. */
	public static void add(ItemStackRenderState output, ItemStack stack) {
		Tier tier = Tier.of(stack);
		if (tier == Tier.COMMON || output.isEmpty()) {
			return;
		}
		if (KNOWN.size() > 8000 || shardOf != null && shardOf != atlas().getSprite(shardOf.contents().name())) {
			// The resources were loaded again.
			KNOWN.clear();
			shard = null;
		}
		ItemStateAccessor state = (ItemStateAccessor) output;
		ItemStackRenderState.LayerRenderState[] layers = state.crystalbound$layers();
		int count = state.crystalbound$count();
		double time = Util.getMillis() / 1000.0;
		double pulse = 0.5 + 0.5 * Math.sin(time * 2.6);
		double pause = switch (tier) {
			case RARE -> 4.5;
			case EPIC -> 3;
			default -> 1.9;
		};
		int band = (int) (time % pause / 0.07);
		int edge = ARGB.color((int) (tier == Tier.RARE ? 215 : 235 + 20 * pulse), tier.color);
		int glow = tier == Tier.RARE ? 0 : ARGB.color((int) (tier == Tier.EPIC ? 60 + 170 * pulse : 40 + 90 * pulse), tier == Tier.EPIC ? 0xE08CFF : 0xFFE27A);
		int gleam = ARGB.color(tier == Tier.RARE ? 130 : 200, tier == Tier.LEGENDARY ? 0xFFFBE0 : 0xFFFFFF);
		for (int i = 0; i < count; i++) {
			List<BakedQuad> quads = layers[i].prepareQuadList();
			List<BakedQuad> more = new ArrayList<>();
			int first = -1;
			for (BakedQuad quad : quads) {
				Over over = of(quad);
				if (over == NONE) {
					continue;
				}
				if (first < 0) {
					first = layers[i].tintLayers().size();
				}
				more.add(tinted(over.edge, first));
				if (glow != 0 && over.glow != null) {
					more.add(tinted(over.glow, first));
				}
				if (band < TierSprites.BANDS) {
					more.add(tinted(over.bands[band], first));
				}
			}
			if (first >= 0) {
				quads.addAll(more);
				layers[i].tintLayers().add(edge);
				layers[i].tintLayers().add(glow);
				layers[i].tintLayers().add(gleam);
			}
		}
		output.appendModelIdentityElement(tier);
		output.setAnimated();
		if (tier == Tier.LEGENDARY) {
			shards(output, ((ItemLayerAccessor) layers[0]).crystalbound$transform(), time);
		}
	}

	private static List<BakedQuad> shard() {
		if (shard == null) {
			shardOf = atlas().getSprite(Crystalbound.id("item/tier_shard"));
			var info = BakedQuad.MaterialInfo.of(new Material.Baked(shardOf, false), Transparency.TRANSLUCENT, -1, false, FULL);
			long a = uv(0, 0);
			long b = uv(0, 1);
			long c = uv(1, 1);
			long d = uv(1, 0);
			Vector3fc p0 = new Vector3f(-0.5F, 0.5F, 0);
			Vector3fc p1 = new Vector3f(-0.5F, -0.5F, 0);
			Vector3fc p2 = new Vector3f(0.5F, -0.5F, 0);
			Vector3fc p3 = new Vector3f(0.5F, 0.5F, 0);
			shard = List.of(new BakedQuad(p0, p1, p2, p3, a, b, c, d, Direction.SOUTH, info), new BakedQuad(p3, p2, p1, p0, d, c, b, a, Direction.NORTH, info));
		}
		return shard;
	}

	private static long uv(float u, float v) {
		return UVPair.pack(shardOf.getU(u), shardOf.getV(v));
	}

	/** They circle the item on a tilted ring, half of the way behind it. */
	private static void shards(ItemStackRenderState output, ItemTransform transform, double time) {
		for (int i = 0; i < SHARDS; i++) {
			double angle = time * 1.9 + i * Math.PI * 2 / SHARDS;
			float size = (float) (0.2 + 0.05 * Math.sin(time * 3 + i));
			Matrix4f place = new Matrix4f().translate(0.5F, 0.5F, 0.5F).rotateZ(-0.6F).translate((float) Math.cos(angle) * 0.46F, (float) Math.sin(time * 1.3 + i * 2) * 0.1F, (float) Math.sin(angle) * 0.36F)
					.rotateZ(0.6F).scale(size, size, size);
			ItemStackRenderState.LayerRenderState layer = output.newLayer();
			layer.setItemTransform(transform);
			layer.setLocalTransform(place);
			layer.prepareQuadList().addAll(shard());
		}
	}
}
