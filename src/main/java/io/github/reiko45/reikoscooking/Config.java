package io.github.reiko45.reikoscooking;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Common config, saved to {@code config/reikoscooking-common.toml}. */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue CRAFTING_GRID_COOKING = BUILDER
            .comment("Let players make Pam's HarvestCraft 2 dishes in the crafting grid again.",
                    "They can always be cooked by hand. When false, that's the only way.",
                    "Reopen the world or run /reload after changing this.")
            .define("craftingGridCooking", false);

    public static final ModConfigSpec.BooleanValue REQUIRE_PREP = BUILDER
            .comment("Vegetables, fruit and meat have to be peeled and cut before they go in a pot, a pan or a baking dish.",
                    "When false, those take whole food too.")
            .define("requirePrep", true);

    public static final ModConfigSpec.BooleanValue DOUGH_BY_HAND = BUILDER
            .comment("Dough has to be kneaded, and then rolled out or left to rise, before it's baked.",
                    "When false, dough is ready as soon as it's mixed, and a rolling pin makes pasta of it right away.")
            .define("doughByHand", true);

    public static final ModConfigSpec.BooleanValue OVEN_TEMPERATURES = BUILDER
            .comment("Ovens have to heat up, and food burns in one that's too hot and takes longer in one that's too cool.",
                    "When false, everything bakes as it should in any stove that's lit.")
            .define("ovenTemperatures", true);

    public static final ModConfigSpec.BooleanValue CUSTOM_DISHES = BUILDER
            .comment("Let players cook any mix of food into a dish of their own, and save it with a recipe card.",
                    "When false, cooking tools only take what some recipe asks for.")
            .define("customDishes", true);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
