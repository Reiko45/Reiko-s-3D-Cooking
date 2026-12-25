package io.github.reiko45.reikoscooking.custom;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.registry.ModTags;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.ItemStack;

/**
 * The kinds of dish that players can make up themselves: one for each cooking tool, burgers besides salads for the cutting
 * board, and cookies besides roasted food for the baking sheet.
 */
public enum DishKind implements StringRepresentable {
    SALAD(CookingTool.CUTTING_BOARD),
    BURGER(CookingTool.CUTTING_BOARD),
    STIR_FRY(CookingTool.SKILLET),
    SOUP(CookingTool.SAUCEPAN),
    STEW(CookingTool.POT),
    BAKE(CookingTool.BAKEWARE),
    PIE(CookingTool.PIE_DISH),
    CAKE(CookingTool.CAKE_TIN),
    MUFFIN(CookingTool.MUFFIN_TIN),
    LOAF(CookingTool.LOAF_TIN),
    ROAST(CookingTool.BAKING_SHEET),
    COOKIE(CookingTool.BAKING_SHEET),
    PIZZA(CookingTool.PIZZA_PAN),
    MIX(CookingTool.MIXING_BOWL),
    JUICE(CookingTool.JUICER),
    SPREAD(CookingTool.GRINDER),
    ROLL(CookingTool.ROLLER);

    public static final Codec<DishKind> CODEC = StringRepresentable.fromEnum(DishKind::values);
    public static final StreamCodec<ByteBuf, DishKind> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(DishKind::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), DishKind::ordinal);

    private final CookingTool tool;

    DishKind(CookingTool tool) {
        this.tool = tool;
    }

    /** What {@code tool} makes of ingredients that aren't stacked on a bun. */
    public static DishKind of(CookingTool tool) {
        return Arrays.stream(values()).filter(kind -> kind.tool == tool).findFirst().orElseThrow();
    }

    /** What {@code items} bake into in {@code tin}: on a baking sheet, anything with dough, batter or flour in it makes cookies. */
    public static DishKind baked(CookingTool tin, List<ItemStack> items) {
        return tin == CookingTool.BAKING_SHEET && items.stream().anyMatch(stack -> stack.is(ModTags.FLOURS)) ? COOKIE : of(tin);
    }

    /** Whether it's nothing without dough, batter or flour. */
    public boolean needsFlour() {
        return this == PIE || this == CAKE || this == MUFFIN || this == PIZZA;
    }

    /** Whether it's named after what goes in or on its dough or batter, not after that itself. */
    public boolean hasBase() {
        return tool.isTin() && this != BAKE && this != ROAST;
    }

    public CookingTool tool() {
        return tool;
    }

    /** Whether making it cooks raw ingredients through. */
    public boolean isHeated() {
        return tool.isHeated();
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
