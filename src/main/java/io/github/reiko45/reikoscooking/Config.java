package io.github.reiko45.reikoscooking;

import net.neoforged.neoforge.common.ModConfigSpec;

/** Common config, saved to {@code config/reikoscooking-common.toml}. */
public final class Config {
    private static final ModConfigSpec.Builder BUILDER = new ModConfigSpec.Builder();

    public static final ModConfigSpec.BooleanValue CRAFTING_GRID_COOKING = BUILDER
            .comment("Let players make Pam's HarvestCraft 2 dishes in the crafting grid again.",
                    "When false, every dish that this mod can cook by hand leaves the crafting grid. Other dishes stay in it.",
                    "Reopen the world or run /reload after changing this.")
            .define("craftingGridCooking", false);

    public static final ModConfigSpec SPEC = BUILDER.build();

    private Config() {
    }
}
