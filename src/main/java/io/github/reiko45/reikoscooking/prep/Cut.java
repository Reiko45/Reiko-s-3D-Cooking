package io.github.reiko45.reikoscooking.prep;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** What a food is cut into. */
public enum Cut implements StringRepresentable {
    SLICES, CUBES, STRIPS, WEDGES, HALVES, SHREDS, FLORETS, MINCE, MUSHROOM, FILLET;

    public static final Codec<Cut> CODEC = StringRepresentable.fromEnum(Cut::values);
    public static final StreamCodec<ByteBuf, Cut> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(Cut::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), Cut::ordinal);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
