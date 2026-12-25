package io.github.reiko45.reikoscooking.cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikoscooking.custom.DishKind;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;

/**
 * How a dish is baked: a second in this mod's oven is about a minute in a real one.
 *
 * @param heat what the oven should be set to
 * @param seconds how long it takes at that heat
 */
public record BakingTime(OvenHeat heat, int seconds) {
    public static final Codec<BakingTime> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            OvenHeat.CODEC.fieldOf("heat").forGetter(BakingTime::heat),
            ExtraCodecs.POSITIVE_INT.fieldOf("seconds").forGetter(BakingTime::seconds)).apply(instance, BakingTime::new));
    public static final StreamCodec<ByteBuf, BakingTime> STREAM_CODEC = StreamCodec.composite(
            OvenHeat.STREAM_CODEC, BakingTime::heat, ByteBufCodecs.VAR_INT, BakingTime::seconds, BakingTime::new);

    /** For whatever {@link BakingTimes} doesn't have: dishes that players make up, and those of other mods. */
    public static BakingTime usual(DishKind kind) {
        return switch (kind) {
            case PIE -> new BakingTime(OvenHeat.HOT, 45);
            case CAKE -> new BakingTime(OvenHeat.MODERATE, 35);
            case MUFFIN -> new BakingTime(OvenHeat.HOT, 20);
            case LOAF -> new BakingTime(OvenHeat.MODERATE, 45);
            case COOKIE -> new BakingTime(OvenHeat.MODERATE, 12);
            case ROAST -> new BakingTime(OvenHeat.HOT, 30);
            case PIZZA -> new BakingTime(OvenHeat.VERY_HOT, 14);
            default -> new BakingTime(OvenHeat.MODERATE, 40);
        };
    }
}
