package io.github.crystalbound.boss;

import io.github.crystalbound.ModBlocks;
import io.github.crystalbound.ModItems;
import io.github.crystalbound.ModSounds;
import io.github.crystalbound.gear.GearEffects;
import io.github.crystalbound.nether.Halls;
import io.github.crystalbound.nether.NetherGear;
import io.github.crystalbound.story.ArenaSite;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.StoryText;
import io.github.crystalbound.story.last.Faithful;
import io.github.crystalbound.story.end.Ending;
import io.github.crystalbound.tier.Wins;
import io.github.crystalbound.trophy.StoryTrophy;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** The bosses between Gulgrath and the dragons, and those of the story. All that differs between them is in their {@link BeastFight}. */
public final class Beast extends Boss {
	private static final int SAINT_COLOR = 0x9FD4FF;

	private final BossBody body;

	public Beast(EntityType<? extends Beast> type, Level level, BossKind kind) {
		super(type, level, kind);
		List<String> limbs = ((BeastFight) fight()).limbs();
		body = limbs.isEmpty() ? null : new BossBody(this, limbs);
	}

	/** The hitboxes of its limbs, or null if it only has the one of its own. */
	@Override
	public BossBody body() {
		return body;
	}

	@Override
	public boolean isPickable() {
		return body == null && super.isPickable();
	}

	@Override
	public void setId(int id) {
		super.setId(id);
		if (body != null) {
			body.number(id);
		}
	}

	@Override
	public void tick() {
		super.tick();
		if (body != null) {
			body.follow();
		}
	}

	// ---- the story ----
	@Override
	protected void won(List<ServerPlayer> fighters) {
		if (bossKind() == BossKind.HERALD && level() instanceof ServerLevel level && level.dimension() == Level.END) {
			Ending.won(level);
		}
		if (bossKind() == BossKind.SAINT && level() instanceof ServerLevel level) {
			Faithful.won(level, this);
			StoryText.show(fighters, StoryText.Kind.LINE, SAINT_COLOR, "boss.crystalbound.saint.death");
		}
		if (bossKind().nether() && level() instanceof ServerLevel level) {
			Halls.won(level, position());
		}
		StoryBoss story = StoryBoss.of(bossKind());
		if (story != null) {
			Story.win(story, fighters);
		}
	}

	@Override
	protected void dropLoot(ServerLevel level, DamageSource source, List<ServerPlayer> fighters) {
		if (bossKind() == BossKind.HERALD) {
			// His Heart, see Reveal.
			return;
		}
		if (bossKind().nether()) {
			dropTable(level, source);
			for (ServerPlayer player : fighters) {
				NetherGear.drops(player, bossKind(), random).forEach(stack -> give(level, player, stack));
				Wins.won(player, bossKind().id());
			}
			return;
		}
		if (bossKind() == BossKind.SAINT) {
			for (ServerPlayer player : fighters) {
				give(level, player, ModItems.CULT_MEDALLION, 10 + random.nextInt(5));
				give(level, player, ModItems.MEMORY_SHARD, 5 + random.nextInt(4));
				give(level, player, ModBlocks.SAINT_HALO.asItem(), 1);
			}
			return;
		}
		StoryBoss story = StoryBoss.of(bossKind());
		if (story == null) {
			super.dropLoot(level, source, fighters);
			return;
		}
		dropTable(level, source);
		for (ServerPlayer player : fighters) {
			Story.loot(level.getServer(), story, random).forEach(stack -> give(level, player, stack));
			give(level, player, ModItems.byName(StoryTrophy.of(story).material), 3 + random.nextInt(3));
			if (GearEffects.lucky(player, false, story.id())) {
				give(level, player, ModItems.CROWN_FRAGMENT, 1);
			}
			Wins.won(player, story.id());
		}
		ArenaSite site = Cosmos.at(level, position());
		if (site != null) {
			Cosmos.won(level, site);
		}
	}

	@Override
	protected BossFight createFight() {
		return switch (bossKind()) {
			case VESPERGONG -> new VespergongFight(this);
			case CINDRAK -> new CindrakFight(this);
			case MYCELIA -> new MyceliaFight(this);
			case PRISMARA -> new PrismaraFight(this);
			case OSSURON -> new OssuronFight(this);
			case KARKATHEL -> new KarkathelFight(this);
			case HRIMGARD -> new HrimgardFight(this);
			case NIHILEX -> new NihilexFight(this);
			case MORROWICK -> new MorrowickFight(this);
			case CALLIGRAVE -> new CalligraveFight(this);
			case CERVANE -> new CervaneFight(this);
			case MOURNHILD -> new MournhildFight(this);
			case TZAKURU -> new TzakuruFight(this);
			case SKAELOR -> new SkaelorFight(this);
			case HOROLITH -> new HorolithFight(this);
			case VIPRESSA -> new VipressaFight(this);
			case ROSMARROW -> new RosmarrowFight(this);
			case LETHEWYN -> new LethewynFight(this);
			case VHOOR -> new VhoorFight(this);
			case ORREVANE -> new OrrevaneFight(this);
			case SAINT -> new SaintFight(this);
			case HERALD -> new HeraldFight(this);
			case VATMOTHER -> new VatmotherFight(this);
			case ACHROMA -> new AchromaFight(this);
			case MORTHANE -> new MorthaneFight(this);
			case PYRRHEX -> new PyrrhexFight(this);
			case NADIRRA -> new NadirraFight(this);
			case SOLARETH, NOCTYRR, GULGRATH -> throw new IllegalArgumentException("No beast: " + bossKind());
		};
	}

	private record Voice(SoundEvent roar, SoundEvent hurt, SoundEvent death) {
	}

	private Voice voice() {
		return switch (bossKind()) {
			case VESPERGONG -> new Voice(ModSounds.VESPERGONG_ROAR, ModSounds.VESPERGONG_HURT, ModSounds.VESPERGONG_DEATH);
			case MYCELIA -> new Voice(ModSounds.MYCELIA_ROAR, ModSounds.MYCELIA_HURT, ModSounds.MYCELIA_DEATH);
			case PRISMARA -> new Voice(ModSounds.PRISMARA_ROAR, ModSounds.PRISMARA_HURT, ModSounds.PRISMARA_DEATH);
			case OSSURON -> new Voice(ModSounds.OSSURON_ROAR, ModSounds.OSSURON_HURT, ModSounds.OSSURON_DEATH);
			case KARKATHEL -> new Voice(ModSounds.KARKATHEL_ROAR, ModSounds.KARKATHEL_HURT, ModSounds.KARKATHEL_DEATH);
			case HRIMGARD -> new Voice(ModSounds.HRIMGARD_ROAR, ModSounds.HRIMGARD_HURT, ModSounds.HRIMGARD_DEATH);
			case NIHILEX -> new Voice(ModSounds.NIHILEX_ROAR, ModSounds.NIHILEX_HURT, ModSounds.NIHILEX_DEATH);
			case MORROWICK -> new Voice(ModSounds.MORROWICK_ROAR, ModSounds.MORROWICK_HURT, ModSounds.MORROWICK_DEATH);
			case CALLIGRAVE -> new Voice(ModSounds.CALLIGRAVE_ROAR, ModSounds.CALLIGRAVE_HURT, ModSounds.CALLIGRAVE_DEATH);
			case CERVANE -> new Voice(ModSounds.CERVANE_ROAR, ModSounds.CERVANE_HURT, ModSounds.CERVANE_DEATH);
			case MOURNHILD -> new Voice(ModSounds.MOURNHILD_ROAR, ModSounds.MOURNHILD_HURT, ModSounds.MOURNHILD_DEATH);
			case TZAKURU -> new Voice(ModSounds.TZAKURU_ROAR, ModSounds.TZAKURU_HURT, ModSounds.TZAKURU_DEATH);
			case SKAELOR -> new Voice(ModSounds.SKAELOR_ROAR, ModSounds.SKAELOR_HURT, ModSounds.SKAELOR_DEATH);
			case HOROLITH -> new Voice(ModSounds.HOROLITH_ROAR, ModSounds.HOROLITH_HURT, ModSounds.HOROLITH_DEATH);
			case VIPRESSA -> new Voice(ModSounds.VIPRESSA_ROAR, ModSounds.VIPRESSA_HURT, ModSounds.VIPRESSA_DEATH);
			case ROSMARROW -> new Voice(ModSounds.ROSMARROW_ROAR, ModSounds.ROSMARROW_HURT, ModSounds.ROSMARROW_DEATH);
			case LETHEWYN -> new Voice(ModSounds.LETHEWYN_ROAR, ModSounds.LETHEWYN_HURT, ModSounds.LETHEWYN_DEATH);
			case VHOOR -> new Voice(SoundEvents.EMPTY, SoundEvents.EMPTY, SoundEvents.EMPTY);
			case ORREVANE -> new Voice(ModSounds.ORREVANE_ROAR, ModSounds.ORREVANE_HURT, ModSounds.ORREVANE_DEATH);
			case SAINT -> new Voice(ModSounds.SAINT_ROAR, ModSounds.SAINT_HURT, ModSounds.SAINT_DEATH);
			// The last hit makes no sound.
			case HERALD -> new Voice(ModSounds.HERALD_ROAR, ModSounds.HERALD_HURT, SoundEvents.EMPTY);
			case VATMOTHER -> new Voice(ModSounds.VATMOTHER_ROAR, ModSounds.VATMOTHER_HURT, ModSounds.VATMOTHER_DEATH);
			case ACHROMA -> new Voice(ModSounds.ACHROMA_ROAR, ModSounds.ACHROMA_HURT, ModSounds.ACHROMA_DEATH);
			case MORTHANE -> new Voice(ModSounds.MORTHANE_ROAR, ModSounds.MORTHANE_HURT, ModSounds.MORTHANE_DEATH);
			case PYRRHEX -> new Voice(ModSounds.PYRRHEX_ROAR, ModSounds.PYRRHEX_HURT, ModSounds.PYRRHEX_DEATH);
			case NADIRRA -> new Voice(ModSounds.NADIRRA_ROAR, ModSounds.NADIRRA_HURT, ModSounds.NADIRRA_DEATH);
			default -> new Voice(ModSounds.CINDRAK_ROAR, ModSounds.CINDRAK_HURT, ModSounds.CINDRAK_DEATH);
		};
	}

	@Override
	protected int fallTick() {
		// They only kneel down.
		return bossKind().human() ? -1 : BeastFight.FALL;
	}

	@Override
	protected void vanish(ServerLevel level) {
		if (bossKind().human()) {
			level.sendParticles(ParticleTypes.END_ROD, true, true, getX(), getY() + 0.8, getZ(), 60, 0.3, 0.5, 0.3, 0.03);
			return;
		}
		Theme theme = Theme.of(bossKind());
		sound(theme.strike(), 0.7F);
		sound(ModSounds.COLLAPSE, 1.1F);
		level.sendParticles(ParticleTypes.EXPLOSION, true, true, getX(), getY() + 1.5, getZ(), 14, 2.5, 1, 2.5, 0);
		level.sendParticles(theme.spark(), true, true, getX(), getY() + 1.5, getZ(), 160, 2.5, 1.2, 2.5, 0.2);
		level.sendParticles(theme.other(), true, true, getX(), getY() + 1.5, getZ(), 60, 2.5, 1.2, 2.5, 0.2);
		fight().wreckage(level).crater(position(), 6, 1, 40);
	}

	@Override
	protected double stride(BossMove move) {
		return move.ordinal() == BossMove.IDLE ? ((BeastFight) fight()).stride() : 0;
	}

	@Override
	protected void feelMove(BossMove move, int age) {
		switch (move.ordinal()) {
			case BossMove.AWAKEN -> {
				int rise = ((BeastFight) fight()).rise();
				if (age == rise) {
					quake(2.6F, 90, 0.6);
				} else if (age > rise - 40 && age < rise - 8 && age % 5 == 0 || age > rise && age < rise + 22 && age % 3 == 0) {
					quake(0.6F, 12, 0.25);
				}
			}
			case BossMove.ROAR -> {
				if (age >= 24 && age < 48 && age % 3 == 0) {
					quake(1.2F, 14, 0.4);
				}
			}
			case BossMove.DEATH -> {
				if (age == fallTick()) {
					quake(2.8F, 90, 0.5);
				}
			}
			default -> {
				float strength = ((BeastFight) fight()).weight(move, age);
				if (strength > 0) {
					quake(strength, (int) (strength * 30), 0.15 + strength * 0.2);
				}
			}
		}
	}

	@Override
	protected ParticleOptions cloud() {
		return bossKind() == BossKind.CINDRAK || bossKind() == BossKind.OSSURON || bossKind() == BossKind.VESPERGONG ? ParticleTypes.CAMPFIRE_COSY_SMOKE : Theme.of(bossKind()).spark();
	}

	@Override
	protected void roar(float pitch) {
		sound(voice().roar(), pitch);
	}

	@Override
	protected SoundEvent getAmbientSound() {
		return null;
	}

	@Override
	protected float getSoundVolume() {
		return 3;
	}

	@Override
	protected SoundEvent getHurtSound(DamageSource source) {
		return voice().hurt();
	}

	@Override
	protected SoundEvent getDeathSound() {
		return voice().death();
	}
}
