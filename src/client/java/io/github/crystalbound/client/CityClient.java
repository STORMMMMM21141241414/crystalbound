package io.github.crystalbound.client;

import io.github.crystalbound.Crystalbound;
import io.github.crystalbound.city.Maps;
import io.github.crystalbound.city.life.CityEntities;
import io.github.crystalbound.city.life.CityPerson;
import io.github.crystalbound.city.life.Job;
import io.github.crystalbound.city.shop.Counter;
import io.github.crystalbound.guild.contract.Caravaner;
import net.fabricmc.fabric.api.client.networking.v1.ClientPlayNetworking;
import net.fabricmc.fabric.api.client.rendering.v1.EntityRendererRegistry;
import net.fabricmc.fabric.api.client.rendering.v1.ModelLayerRegistry;
import net.minecraft.client.model.HumanoidModel;
import net.minecraft.client.model.geom.ModelLayerLocation;
import net.minecraft.client.model.geom.builders.CubeDeformation;
import net.minecraft.client.model.geom.builders.LayerDefinition;
import net.minecraft.client.renderer.entity.EntityRendererProvider;
import net.minecraft.client.renderer.entity.HumanoidMobRenderer;
import net.minecraft.client.renderer.entity.ThrownItemRenderer;
import net.minecraft.client.renderer.entity.state.HumanoidRenderState;
import net.minecraft.resources.Identifier;
import net.minecraft.world.entity.EntityAttachment;
import net.minecraft.world.entity.HumanoidArm;
import net.minecraft.world.entity.Mob;

/** The people of the cities, their screens and their maps. */
final class CityClient {
	private static final ModelLayerLocation PERSON = new ModelLayerLocation(Crystalbound.id("city_person"), "main");

	private CityClient() {
	}

	static void register() {
		ModelLayerRegistry.registerModelLayer(PERSON, () -> LayerDefinition.create(HumanoidModel.createMesh(CubeDeformation.NONE, 0), 64, 64));
		EntityRendererRegistry.register(CityEntities.PERSON, PersonRenderer<CityPerson>::new);
		EntityRendererRegistry.register(CityEntities.GUARD, PersonRenderer::new);
		EntityRendererRegistry.register(CityEntities.CARAVANER, PersonRenderer<Caravaner>::new);
		EntityRendererRegistry.register(CityEntities.NET, context -> new ThrownItemRenderer<>(context, 1.4F, false));
		ClientPlayNetworking.registerGlobalReceiver(Counter.PagePayload.TYPE, (payload, context) -> CounterScreen.show(context.client(), payload));
		ClientPlayNetworking.registerGlobalReceiver(Counter.ClosePayload.TYPE, (payload, context) -> {
			if (context.client().screen instanceof CounterScreen) {
				context.client().setScreen(null);
			}
		});
		ClientPlayNetworking.registerGlobalReceiver(Maps.MapPayload.TYPE, (payload, context) -> context.client().setScreen(new DrawnMapScreen(payload)));
	}

	private static final class PersonState extends HumanoidRenderState {
		private Identifier skin;
	}

	/** Citizens have eight faces in each city, guards wear the colors of theirs, and every trade has its own dress. */
	private static Identifier skin(Mob mob) {
		String name = "caravan";
		if (mob instanceof CityPerson person) {
			Job job = person.job();
			name = switch (job) {
				case CITIZEN, CHILD -> "citizen_" + person.city().id + "_" + Math.floorMod(person.skin(), 8);
				case GUARD, ARCHER, CAPTAIN -> job.id() + "_" + person.city().id;
				case BARD -> "tavern";
				case STALL -> "citizen_bellmere_" + Math.floorMod(person.stall(), 8);
				default -> job.id();
			};
		}
		return Crystalbound.id("textures/entity/city/" + name + ".png");
	}

	/** From how far away the words above a head can be read. */
	private static final double HEARD = 14;

	private static final class PersonRenderer<T extends Mob> extends HumanoidMobRenderer<T, PersonState, HumanoidModel<PersonState>> {
		PersonRenderer(EntityRendererProvider.Context context) {
			super(context, new HumanoidModel<>(context.bakeLayer(PERSON)), 0.5F);
		}

		@Override
		public PersonState createRenderState() {
			return new PersonState();
		}

		@Override
		public void extractRenderState(T mob, PersonState state, float partialTick) {
			super.extractRenderState(mob, state, partialTick);
			state.skin = skin(mob);
			if (mob instanceof CityPerson person && !person.speech().getString().isEmpty() && state.distanceToCameraSq < HEARD * HEARD) {
				state.nameTag = person.speech();
				state.nameTagAttachment = mob.getAttachments().getNullable(EntityAttachment.NAME_TAG, 0, mob.getYRot(partialTick));
			}
		}

		@Override
		protected HumanoidModel.ArmPose getArmPose(T mob, HumanoidArm arm) {
			return mob.isAggressive() && arm == mob.getMainArm() && mob instanceof CityPerson person && person.job() == Job.ARCHER ? HumanoidModel.ArmPose.BOW_AND_ARROW : super.getArmPose(mob, arm);
		}

		@Override
		public Identifier getTextureLocation(PersonState state) {
			return state.skin;
		}
	}
}
