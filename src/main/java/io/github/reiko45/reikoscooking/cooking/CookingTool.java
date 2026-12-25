package io.github.reiko45.reikoscooking.cooking;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/**
 * The cooking tools of Pam's HarvestCraft 2: Food Core. Nearly every HarvestCraft dish is a shapeless
 * crafting recipe with exactly one of these among its ingredients, which says how the dish is made.
 * Each can be set down as a block with the same name as here.
 */
public enum CookingTool implements StringRepresentable {
    CUTTING_BOARD("tool_cuttingboard"),
    SKILLET("tool_skillet"),
    SAUCEPAN("tool_saucepan"),
    POT("tool_pot"),
    BAKEWARE("tool_bakeware"),
    MIXING_BOWL("tool_mixingbowl"),
    JUICER("tool_juicer"),
    GRINDER("tool_grinder"),
    ROLLER("tool_roller");

    public static final Codec<CookingTool> CODEC = StringRepresentable.fromEnum(CookingTool::values);
    public static final StreamCodec<ByteBuf, CookingTool> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(CookingTool::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), CookingTool::ordinal);

    private final TagKey<Item> tag;

    CookingTool(String tagName) {
        this.tag = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", tagName));
    }

    /** The shared item tag that recipes ask for this tool by. */
    public TagKey<Item> tag() {
        return tag;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The tool that {@code stack} is, if any. */
    public static Optional<CookingTool> of(ItemStack stack) {
        for (CookingTool tool : values()) {
            if (stack.is(tool.tag)) {
                return Optional.of(tool);
            }
        }
        return Optional.empty();
    }

    /** The tool a recipe asks for, if any. */
    public static Optional<CookingTool> of(Recipe<?> recipe) {
        return recipe.getIngredients().stream().flatMap(ingredient -> of(ingredient).stream()).findFirst();
    }

    /**
     * The tool an ingredient asks for, if any. This compares tag names rather than testing items, so it
     * also works while data packs are still loading, before the tags have anything in them.
     */
    public static Optional<CookingTool> of(Ingredient ingredient) {
        if (!ingredient.isCustom()) {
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
