package io.github.crystalbound;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.ArrayList;
import java.util.List;
import java.util.UUID;
import java.util.function.UnaryOperator;

public record PalTeam(List<PalData> members, int selected) {
	public static final int SIZE = 5;
	public static final PalTeam EMPTY = new PalTeam(List.of(), 0);
	public static final Codec<PalTeam> CODEC = RecordCodecBuilder.create(i -> i.group(
			PalData.CODEC.listOf().fieldOf("members").forGetter(PalTeam::members),
			Codec.INT.fieldOf("selected").forGetter(PalTeam::selected)).apply(i, PalTeam::new));

	public PalTeam {
		members = List.copyOf(members);
		selected = Math.clamp(selected, 0, Math.max(0, members.size() - 1));
	}

	public boolean full() {
		return members.size() >= SIZE;
	}

	public PalTeam add(PalData data) {
		List<PalData> next = new ArrayList<>(members);
		next.add(data);
		return new PalTeam(next, selected);
	}

	public PalTeam remove(int slot) {
		List<PalData> next = new ArrayList<>(members);
		next.remove(slot);
		return new PalTeam(next, selected);
	}

	public PalTeam select(int slot) {
		return new PalTeam(members, slot);
	}

	public PalTeam update(UUID id, UnaryOperator<PalData> change) {
		return new PalTeam(members.stream().map(m -> m.id().equals(id) ? change.apply(m) : m).toList(), selected);
	}
}
