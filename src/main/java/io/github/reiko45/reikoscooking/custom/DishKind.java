package io.github.reiko45.reikoscooking.custom;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** The kinds of dish that players can make up themselves: one for each cooking tool, and burgers besides salads for the cutting board. */
public enum DishKind implements StringRepresentable {
    SALAD(CookingTool.CUTTING_BOARD, false),
    BURGER(CookingTool.CUTTING_BOARD, false),
    STIR_FRY(CookingTool.SKILLET, true),
    SOUP(CookingTool.SAUCEPAN, true),
    STEW(CookingTool.POT, true),
    BAKE(CookingTool.BAKEWARE, true),
    MIX(CookingTool.MIXING_BOWL, false),
    JUICE(CookingTool.JUICER, false),
    SPREAD(CookingTool.GRINDER, false),
    ROLL(CookingTool.ROLLER, false);

    public static final Codec<DishKind> CODEC = StringRepresentable.fromEnum(DishKind::values);
    public static final StreamCodec<ByteBuf, DishKind> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(DishKind::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), DishKind::ordinal);

    private final CookingTool tool;
    private final boolean heated;

    DishKind(CookingTool tool, boolean heated) {
        this.tool = tool;
        this.heated = heated;
    }

    /** What {@code tool} makes of ingredients that aren't stacked on a bun. */
    public static DishKind of(CookingTool tool) {
        return Arrays.stream(values()).filter(kind -> kind.tool == tool).findFirst().orElseThrow();
    }

    public CookingTool tool() {
        return tool;
    }

    /** Whether making it cooks raw ingredients through. */
    public boolean isHeated() {
        return heated;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
