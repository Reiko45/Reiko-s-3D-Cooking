package io.github.reiko45.reikoscooking.dough;

import com.mojang.serialization.Codec;
import io.netty.buffer.ByteBuf;
import java.util.Locale;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;

/** What has been done to dough by hand. Dough without one of these has only been mixed. */
public enum DoughStage implements StringRepresentable {
    /** Smooth and springy, in a ball. */
    KNEADED,
    /** Rolled out flat. */
    ROLLED;

    public static final Codec<DoughStage> CODEC = StringRepresentable.fromEnum(DoughStage::values);
    public static final StreamCodec<ByteBuf, DoughStage> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(DoughStage::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), DoughStage::ordinal);

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }
}
