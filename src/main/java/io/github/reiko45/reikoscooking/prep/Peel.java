package io.github.reiko45.reikoscooking.prep;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** What a food looks like once it's peeled. */
public enum Peel implements StringRepresentable {
    /** Like a potato or an onion. */
    ROUND,
    /** Like a carrot. */
    LONG,
    /** A banana, with its skin hanging down. */
    BANANA,
    /** A cob of corn without its husk. */
    COB;

    public static final Codec<Peel> CODEC = StringRepresentable.fromEnum(Peel::values);
    public static final StreamCodec<ByteBuf, Peel> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Peel::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Peel::ordinal);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
