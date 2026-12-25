package io.github.reiko45.reikoscooking.cooking;

import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.chat.Component;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.Mth;
import net.minecraft.util.StringRepresentable;

/** What an oven's knob can be set to. Each setting is as much hotter than the one before. */
public enum OvenHeat implements StringRepresentable {
    LOW(300),
    MODERATE(350),
    HOT(400),
    VERY_HOT(450);

    public static final StringRepresentable.EnumCodec<OvenHeat> CODEC = StringRepresentable.fromEnum(OvenHeat::values);
    public static final StreamCodec<ByteBuf, OvenHeat> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(OvenHeat::ordinal, values(), ByIdMap.OutOfBoundsStrategy.CLAMP), OvenHeat::ordinal);

    /** How many degrees Fahrenheit there are between two settings. */
    public static final int STEP = 50;

    private final int degrees;

    OvenHeat(int degrees) {
        this.degrees = degrees;
    }

    /** In Fahrenheit, like everything about temperatures in the code. */
    public int degrees() {
        return degrees;
    }

    /** The setting that's {@code steps} further around the knob. After the hottest comes the coolest again. */
    public OvenHeat turned(int steps) {
        return values()[Math.floorMod(ordinal() + steps, values().length)];
    }

    /** The temperature in words, as recipes have it. */
    public Component text() {
        return text(degrees);
    }

    /** {@code degrees} Fahrenheit in words, in both units and rounded to five degrees, as on an oven. */
    public static Component text(float degrees) {
        return Component.translatable("reikoscooking.degrees", round(degrees), round((degrees - 32.0F) / 1.8F));
    }

    private static int round(float degrees) {
        return 5 * Mth.floor(degrees / 5.0F + 0.5F);
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
