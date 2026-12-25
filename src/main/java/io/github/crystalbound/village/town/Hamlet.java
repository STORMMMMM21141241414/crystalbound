package io.github.crystalbound.village.town;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.crystalbound.city.Cities;
import io.github.crystalbound.city.City;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.server.level.ServerLevel;

/**
 * What the world knows about a village that somebody has visited.
 *
 * @param key the chunk its structure starts in
 * @param done finished contracts for it
 */
public record Hamlet(long key, BlockPos center, int done, State state) {
	private static final String[] FIRST = {"Oak", "Ash", "Fern", "Stone", "Mill", "Honey", "Brook", "Hazel", "Raven", "Wheat", "Elder", "Marsh", "Fox", "Copper", "Willow", "Thistle"};
	private static final String[] LAST = {"ford", "field", "wick", "hollow", "ham", "stead", "bridge", "well", "croft", "den", "gate", "brook", "ridge", "mead", "barrow", "ton"};

	/** Somebody or something with a fixed place in the village. */
	public record Post(String what, BlockPos pos, float yaw) {
		private static final Codec<Post> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.fieldOf("what").forGetter(Post::what), BlockPos.CODEC.fieldOf("pos").forGetter(Post::pos),
				Codec.FLOAT.optionalFieldOf("yaw", 0F).forGetter(Post::yaw)).apply(i, Post::new));
	}

	/**
	 * How it has grown and what happened to it.
	 *
	 * @param built what stands already
	 * @param grown the last day on which something could be built
	 * @param closed until when all shops are closed after a lost raid
	 * @param cheap until when all shops are cheaper after a raid was beaten
	 * @param raided the day of the last raid, or -1
	 * @param owner who has bought the home, or an empty text
	 */
	public record State(List<String> built, List<Post> posts, long grown, long closed, long cheap, long raided, String owner) {
		public static final State NEW = new State(List.of(), List.of(), -1, 0, 0, -1, "");

		State withDay(long day) {
			return new State(built, posts, day, closed, cheap, raided, owner);
		}

		private static final Codec<State> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.STRING.listOf().fieldOf("built").forGetter(State::built), Post.CODEC.listOf().fieldOf("posts").forGetter(State::posts),
				Codec.LONG.fieldOf("grown").forGetter(State::grown), Codec.LONG.fieldOf("closed").forGetter(State::closed), Codec.LONG.fieldOf("cheap").forGetter(State::cheap),
				Codec.LONG.fieldOf("raided").forGetter(State::raided), Codec.STRING.fieldOf("owner").forGetter(State::owner)).apply(i, State::new));
	}

	static final Codec<Hamlet> CODEC = RecordCodecBuilder.create(i -> i.group(Codec.LONG.fieldOf("key").forGetter(Hamlet::key),
			BlockPos.CODEC.fieldOf("center").forGetter(Hamlet::center), Codec.INT.optionalFieldOf("done", 0).forGetter(Hamlet::done),
			State.CODEC.optionalFieldOf("state", State.NEW).forGetter(Hamlet::state)).apply(i, Hamlet::new));

	/** Always the same for the same place. */
	public String name() {
		int hash = Long.hashCode(key * 0x9E3779B97F4A7C15L);
		return FIRST[hash >>> 8 & 15] + LAST[hash >>> 16 & 15];
	}

	/** Every village belongs to the nearest city. */
	public City city() {
		return Cities.nearest(center).city();
	}

	/** Percent off after a raid was beaten. */
	public static final int SALE = 20;

	public boolean isClosed(ServerLevel level) {
		return state.closed > level.getGameTime();
	}

	public boolean isCheap(ServerLevel level) {
		return state.cheap > level.getGameTime();
	}

	public Stage stage() {
		return Stage.of(done);
	}

	public boolean has(Building building) {
		return state.built.contains(building.id());
	}

	public Post post(String what) {
		return state.posts.stream().filter(post -> post.what.equals(what)).findFirst().orElse(null);
	}

	Hamlet with(State next) {
		return new Hamlet(key, center, done, next);
	}

	Hamlet built(String what, List<Post> more) {
		List<String> all = new ArrayList<>(state.built);
		all.add(what);
		List<Post> posts = new ArrayList<>(state.posts);
		posts.addAll(more);
		return with(new State(List.copyOf(all), List.copyOf(posts), state.grown, state.closed, state.cheap, state.raided, state.owner));
	}

	/** A guard has died here. Another one comes in the morning. */
	Hamlet fallen(BlockPos pos) {
		List<Post> posts = new ArrayList<>(state.posts);
		posts.add(new Post("fallen", pos, 0));
		return with(new State(state.built, List.copyOf(posts), state.grown, state.closed, state.cheap, state.raided, state.owner));
	}

	/** Puts a post in, or takes it away if the place is null. */
	Hamlet mark(String what, BlockPos pos, float yaw) {
		List<Post> posts = new ArrayList<>(state.posts);
		posts.removeIf(post -> post.what.equals(what));
		if (pos != null) {
			posts.add(new Post(what, pos, yaw));
		}
		return with(new State(state.built, List.copyOf(posts), state.grown, state.closed, state.cheap, state.raided, state.owner));
	}

	Hamlet grown(long day) {
		return with(new State(state.built, state.posts, day, state.closed, state.cheap, state.raided, state.owner));
	}

	/** After a raid. */
	Hamlet after(long closed, long cheap) {
		return with(new State(state.built, state.posts, state.grown, closed, cheap, state.raided, state.owner));
	}

	Hamlet raided(long day) {
		return with(new State(state.built, state.posts, state.grown, state.closed, state.cheap, day, state.owner));
	}

	Hamlet sold(String owner) {
		return with(new State(state.built, state.posts, state.grown, state.closed, state.cheap, state.raided, owner));
	}
}
