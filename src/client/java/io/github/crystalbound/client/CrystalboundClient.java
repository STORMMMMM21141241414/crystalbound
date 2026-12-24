package io.github.crystalbound.client;

import com.mojang.blaze3d.platform.InputConstants;
import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.ModAttachments;
import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModEntities;
import io.github.crystalbound.Network;
import io.github.crystalbound.Network.Action;
import io.github.crystalbound.core.PlayerProgress;
import io.github.crystalbound.guild.Guild;
import java.util.List;
import net.fabricmc.api.ClientModInitializer;
import net.fabricmc.fabric.api.client.event.lifecycle.v1.ClientTickEvents;
import net.fabricmc.fabric.api.client.keymapping.v1.KeyMappingHelper;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.hud.HudElementRegistry;
import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.screens.MenuScreens;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import org.lwjgl.glfw.GLFW;

public class CrystalboundClient implements ClientModInitializer {
	private static final KeyMapping.Category CATEGORY = KeyMapping.Category.register(Crystalbound.id("main"));
	public static final KeyMapping MENU = key("menu", GLFW.GLFW_KEY_K);

	public static final KeyMapping DODGE = key("dodge", GLFW.GLFW_KEY_LEFT_ALT);

	private static List<Network.PackInfo> packs = List.of();

	static KeyMapping key(String name, int code) {
		return KeyMappingHelper.registerKeyMapping(new KeyMapping("key.crystalbound." + name, InputConstants.Type.KEYSYM, code, CATEGORY));
	}

	@Override
	public void onInitializeClient() {
		PalRenderers.register();
		CultRenderer.register();
		BossRenderer.register();
		TownRenderers.register();
		Marks.register();
		Telegraphs.register();
		Attacking.register();
		Moving.register();
		SkillKeys.register();
		EntityRendererRegistry.register(ModEntities.BOLT, context -> new ThrownItemRenderer<>(context, 0.8F, true));
		EntityRendererRegistry.register(ModEntities.BOSS_EFFECT, BossEffectRenderer::new);
		MenuScreens.register(ModBlocks.FORGE_MENU, ForgeScreen::new);
		InventoryButton.register();
		BackpackSlots.register();
		BackpackLayer.register();
		WaypointHud.register();
		WaypointStars.register();
		LevelBar.register();
		BossIntro.register();
		HudElementRegistry.addLast(Crystalbound.id("danger"), new DangerHud());
		HudElementRegistry.addLast(Crystalbound.id("combat"), new CombatHud());
		StoryHud.register();
		StoryHud.registerEnd();
		CosmosSky.register();
		ArenaView.register();
		EndSky.register();
		HeraldSky.register();
		PieceRenderer.register();
		Debris.register();
		HeraldScene.register();
		HeraldView.register();
		NetherView.register();
		ClientPlayNetworking.registerGlobalReceiver(Network.PacksPayload.TYPE, (payload, context) -> packs = payload.packs());
		ClientPlayNetworking.registerGlobalReceiver(Network.DangerPayload.TYPE, (payload, context) -> DangerHud.show(payload));
		ClientPlayNetworking.registerGlobalReceiver(Network.CooldownPayload.TYPE, (payload, context) -> SkillKeys.start(payload));
		ClientPlayNetworking.registerGlobalReceiver(Network.BoardPayload.TYPE, (payload, context) -> context.client().setScreen(new QuestScreen()));
		ClientPlayNetworking.registerGlobalReceiver(Guild.ShopPayload.TYPE, (payload, context) -> context.client().setScreen(new GuildScreen(payload)));
		ClientPlayNetworking.registerGlobalReceiver(Guild.NotesPayload.TYPE, (payload, context) -> context.client().setScreen(new NotesScreen(payload.boss())));
		ClientTickEvents.END_CLIENT_TICK.register(Blackness::tick);
		ClientTickEvents.END_CLIENT_TICK.register(client -> {
			while (MENU.consumeClick()) {
				client.setScreen(new SkillScreen(false));
			}
		});
	}

	public static void send(Action action, String argument) {
		if (ClientPlayNetworking.canSend(Network.ActionPayload.TYPE)) {
			ClientPlayNetworking.send(new Network.ActionPayload(action, argument));
		}
	}

	public static List<Network.PackInfo> packs() {
		return packs;
	}

	public static PlayerProgress progress() {
		return Minecraft.getInstance().player.getAttachedOrElse(ModAttachments.PROGRESS, PlayerProgress.EMPTY);
	}
}
