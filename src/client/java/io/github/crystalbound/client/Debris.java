package io.github.crystalbound.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.crystalbound.boss.Boss;
import io.github.crystalbound.boss.BossKind;
import io.github.crystalbound.herald.Payloads;
import java.util.ArrayList;
import java.util.List;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.level.LevelRenderEvents;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.Vec3;

/** Pieces of blocks that fly when something breaks in the last fight, and the small chips of gold and white stone that float around during all of it. They are only effects. */
public final class Debris {
	/** Never more than this many, and none longer than three seconds. */
	public static final int MOST = 200;
	private static final int LIFE = 60;
	private static final int CHIPS = 90;
	/** The chips float in a box of this size, which moves with the camera without anybody noticing. */
	private static final float BOX = 34;
	private static final int LIGHT = 0xF000F0;

	private static final List<Piece> PIECES = new ArrayList<>();
	private static final RandomSource RANDOM = RandomSource.create();
	private static float chips;

	private static final class Piece {
		private Vec3 before;
		private Vec3 at;
		private Vec3 speed;
		private final float fall;
		private final float size;
		private final float turn;
		private final Axis axis;
		private final TextureAtlasSprite sprite;
		private final Vec3 goal;
		private int age;

		Piece(Vec3 at, Vec3 speed, float fall, float size, TextureAtlasSprite sprite, Vec3 goal) {
			this.at = before = at;
			this.speed = speed;
			this.fall = fall;
			this.size = size;
			this.sprite = sprite;
			this.goal = goal;
			turn = (RANDOM.nextFloat() - 0.5F) * 28;
			axis = RANDOM.nextInt(3) == 0 ? Axis.YP : RANDOM.nextBoolean() ? Axis.XP : Axis.ZP;
		}
	}

	private Debris() {
	}

	static void register() {
		ClientPlayNetworking.registerGlobalReceiver(Payloads.Debris.TYPE, (payload, context) -> add(payload));
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			if (client.level == null) {
				PIECES.clear();
				chips = 0;
			} else if (!client.isPaused()) {
				tick(client);
			}
		});
		LevelRenderEvents.COLLECT_SUBMITS.register(context -> {
			if (PIECES.isEmpty() && chips <= 0) {
				return;
			}
			Vec3 camera = context.levelState().cameraRenderState.pos;
			float partial = Minecraft.getInstance().getDeltaTracker().getGameTimeDeltaPartialTick(false);
			PoseStack pose = context.poseStack();
			List<Piece> pieces = List.copyOf(PIECES);
			float time = Minecraft.getInstance().level.getGameTime() % 100_000 + partial;
			context.submitNodeCollector().submitCustomGeometry(pose, PieceRenderer.type(), (last, buffer) -> {
				PoseStack own = new PoseStack();
				own.last().set(last);
				pieces.forEach(piece -> draw(own, buffer, piece, camera, partial));
				chips(own, buffer, camera, time);
			});
		});
	}

	/** How many fly right now, for tests. */
	public static int count() {
		return PIECES.size();
	}

	private static void add(Payloads.Debris payload) {
		int count = ClientSettings.fewerEffects() ? payload.count() / 3 : payload.count();
		List<TextureAtlasSprite> sprites = payload.blocks().stream().map(PieceRenderer::sprite).toList();
		for (int i = 0; i < count; i++) {
			if (PIECES.size() >= MOST) {
				PIECES.removeFirst();
			}
			double angle = RANDOM.nextDouble() * Math.PI * 2;
			double far = Math.sqrt(RANDOM.nextDouble()) * payload.wide();
			Vec3 at = payload.at().add(Math.cos(angle) * far, RANDOM.nextDouble() * 0.6, Math.sin(angle) * far);
			TextureAtlasSprite sprite = sprites.get(RANDOM.nextInt(sprites.size()));
			float size = 0.18F + RANDOM.nextFloat() * RANDOM.nextFloat() * 0.75F;
			double force = payload.force() * (0.5 + RANDOM.nextDouble());
			switch (payload.way()) {
				case 1 -> PIECES.add(new Piece(at, new Vec3(0, 0.02 + RANDOM.nextDouble() * 0.09, 0), 0, size * 0.7F, sprite, null));
				case 2 -> PIECES.add(new Piece(at.add(0, RANDOM.nextDouble() * 3 - 2, 0), Vec3.ZERO, 0, size, sprite, payload.to()));
				default -> PIECES.add(new Piece(at, new Vec3(Math.cos(angle) * force * 0.6, 0.25 + RANDOM.nextDouble() * force * 1.1, Math.sin(angle) * force * 0.6), 0.032F, size, sprite, null));
			}
		}
	}

	private static void tick(Minecraft client) {
		for (Piece piece : PIECES) {
			piece.age++;
			piece.before = piece.at;
			if (piece.goal != null) {
				Vec3 way = piece.goal.subtract(piece.at);
				piece.speed = piece.speed.scale(0.9).add(way.normalize().scale(0.09));
				if (way.length() < 1.2) {
					piece.age = LIFE;
				}
			} else {
				piece.speed = piece.speed.scale(0.985).add(0, -piece.fall, 0);
			}
			piece.at = piece.at.add(piece.speed);
		}
		PIECES.removeIf(piece -> piece.age >= LIFE);
		boolean fight = false;
		if (client.level.dimension() == Level.END && EndSky.black()) {
			for (var entity : client.level.entitiesForRendering()) {
				fight |= entity instanceof Boss boss && boss.bossKind() == BossKind.HERALD;
			}
		}
		chips = Mth.approach(chips, fight ? 1 : 0, 0.02F);
	}

	private static void draw(PoseStack pose, VertexConsumer buffer, Piece piece, Vec3 camera, float partial) {
		Vec3 at = piece.before.lerp(piece.at, partial).subtract(camera);
		if (at.lengthSqr() < 6) {
			// It would fill the whole picture.
			return;
		}
		float age = piece.age + partial;
		// Small at the end instead of gone at once.
		float size = piece.size * Mth.clamp((LIFE - age) / 12, 0, 1);
		pose.pushPose();
		pose.translate(at.x, at.y, at.z);
		pose.mulPose(piece.axis.rotationDegrees(piece.turn * age));
		pose.mulPose(Axis.YP.rotationDegrees(piece.turn * 40));
		PieceRenderer.box(pose.last(), buffer, -size / 2, -size / 2, -size / 2, size, size, size, piece.sprite, -1, 0xF000C0);
		pose.popPose();
	}

	private static void chips(PoseStack pose, VertexConsumer buffer, Vec3 camera, float time) {
		if (chips <= 0) {
			return;
		}
		TextureAtlasSprite gold = PieceRenderer.sprite(Blocks.GOLD_BLOCK.defaultBlockState());
		TextureAtlasSprite white = PieceRenderer.sprite(Blocks.CALCITE.defaultBlockState());
		int count = Math.round((ClientSettings.fewerEffects() ? CHIPS / 3F : CHIPS) * chips);
		for (int i = 0; i < count; i++) {
			int seed = Mth.murmurHash3Mixer(i * 7919 + 13);
			float a = (seed & 1023) / 1023F;
			float b = (seed >> 10 & 1023) / 1023F;
			float c = (seed >> 20 & 1023) / 1023F;
			float x = wrap(a * BOX + time * (b - 0.5F) * 0.02F - (float) (camera.x % BOX));
			float y = wrap(b * BOX + time * (0.006F + c * 0.012F) - (float) (camera.y % BOX));
			float z = wrap(c * BOX + time * (a - 0.5F) * 0.02F - (float) (camera.z % BOX));
			float far = Mth.sqrt(x * x + y * y + z * z);
			// Nothing right in front of the eyes, and nothing that appears out of nowhere.
			float size = (0.07F + 0.09F * a) * Mth.clamp((far - 2) / 2, 0, 1) * Mth.clamp((BOX / 2 - far) / 3, 0, 1);
			if (size <= 0.01F) {
				continue;
			}
			pose.pushPose();
			pose.translate(x, y, z);
			pose.mulPose(Axis.YP.rotationDegrees(time * (1 + b * 2) + a * 360));
			pose.mulPose(Axis.XP.rotationDegrees(time * (0.8F + c * 2) + b * 360));
			PieceRenderer.box(pose.last(), buffer, -size, -size * 0.22F, -size * 0.7F, size * 2, size * 0.44F, size * 1.4F, i % 2 == 0 ? gold : white, -1, LIGHT);
			pose.popPose();
		}
	}

	private static float wrap(float x) {
		return Mth.positiveModulo(x + BOX / 2, BOX) - BOX / 2;
	}
}
