package io.github.reiko45.reikoscooking.cooking;

import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/**
 * The cooking tools of Pam's HarvestCraft 2: Food Core. Nearly every HarvestCraft dish is a shapeless
 * crafting recipe with exactly one of these among its ingredients, which says how the dish is made.
 */
public enum CookingTool {
    CUTTING_BOARD("tool_cuttingboard"),
    SKILLET("tool_skillet"),
    SAUCEPAN("tool_saucepan"),
    POT("tool_pot"),
    BAKEWARE("tool_bakeware"),
    MIXING_BOWL("tool_mixingbowl"),
    JUICER("tool_juicer"),
    GRINDER("tool_grinder"),
    ROLLER("tool_roller");

    private final TagKey<Item> tag;

    CookingTool(String tagName) {
        this.tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", tagName));
    }

    /** The shared item tag that recipes ask for this tool by. */
    public TagKey<Item> tag() {
        return tag;
    }

    /**
     * The tool a recipe asks for, if any. This compares tag names rather than testing items, so it
     * also works while data packs are still loading, before the tags have anything in them.
     */
    public static Optional<CookingTool> of(Recipe<?> recipe) {
        for (Ingredient ingredient : recipe.getIngredients()) {
            if (ingredient.isCustom()) {
                continue;
            }
            for (Ingredient.Value value : ingredient.getValues()) {
                if (value instanceof Ingredient.TagValue tagValue) {
                    for (CookingTool tool : values()) {
                        if (tool.tag.equals(tagValue.tag())) {
                            return Optional.of(tool);
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }
}
