package io.github.crystalbound.boss;

import io.github.crystalbound.ModSounds;
import io.github.crystalbound.story.Cosmos;
import io.github.crystalbound.story.Story;
import io.github.crystalbound.story.StoryBoss;
import io.github.crystalbound.story.end.Ending;
import java.util.List;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.server.level.ServerPlayer;
import net.minecraft.sounds.SoundEvent;
import net.minecraft.world.damagesource.DamageSource;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.level.Level;

/** The bosses between Gulgrath and the dragons, and those of the story. All that differs between them is in their {@link BeastFight}. */
public final class Beast extends Boss {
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
		StoryBoss story = StoryBoss.of(bossKind());
		if (story == null) {
			super.dropLoot(level, source, fighters);
			return;
		}
		dropTable(level, source);
		for (ServerPlayer player : fighters) {
			Story.loot(level.getServer(), story, random).forEach(stack -> give(level, player, stack));
		}
		if (Cosmos.is(level)) {
			Cosmos.openLight(level, story);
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
			case HERALD -> new HeraldFight(this);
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
			case HERALD -> new Voice(ModSounds.HERALD_ROAR, ModSounds.HERALD_HURT, ModSounds.HERALD_DEATH);
			default -> new Voice(ModSounds.CINDRAK_ROAR, ModSounds.CINDRAK_HURT, ModSounds.CINDRAK_DEATH);
		};
	}

	@Override
	protected int fallTick() {
		// He only kneels down.
		return bossKind() == BossKind.HERALD ? -1 : BeastFight.FALL;
	}

	@Override
	protected void vanish(ServerLevel level) {
		if (bossKind() == BossKind.HERALD) {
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
