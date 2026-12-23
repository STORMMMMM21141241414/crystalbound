package io.github.crystalbound.story.temple;

/**
 * The building of one temple. All of them share only what others count on, in the coordinates of a {@link TemplePlan}:
 * <ul>
 * <li>Everything stands on the ground of {@link TemplePlan#WIDE} x {@link TemplePlan#DEEP}, which is solid at height 0. Nothing is null there.</li>
 * <li>A way three blocks wide and four high leads from the north to the middle, with steps of one block at most.</li>
 * <li>Around {@link TemplePlan#MIDDLE} the floor of the hall lies at height 2 and is free six blocks far and eight high. The stairs go down there.</li>
 * <li>Below the ground the wall at z = {@link TemplePlan#HALL_Z} is whole from x = -4 to 4 and up to height 8. The passage to the arena goes through it.</li>
 * <li>{@link TemplePlan#beam} is as high as the light may be: up to the ceiling, or far more below an open roof.</li>
 * </ul>
 */
@FunctionalInterface
interface TempleDesign {
	void build(TemplePlan plan, TemplePalette look);
}
