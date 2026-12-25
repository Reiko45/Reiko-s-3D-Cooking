package io.github.reiko45.reikoscooking.network;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.custom.CustomDish;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;

/** A player writes a dish down on the recipe card they hold: the one in the tool at {@code tool}, or else in their other hand. */
public record WriteCardPayload(String name, Optional<BlockPos> tool) implements CustomPacketPayload {
    public static final Type<WriteCardPayload> TYPE = new Type<>(ReikosCooking.id("write_card"));
    public static final StreamCodec<RegistryFriendlyByteBuf, WriteCardPayload> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.stringUtf8(CustomDish.MAX_NAME_LENGTH), WriteCardPayload::name,
            ByteBufCodecs.optional(BlockPos.STREAM_CODEC), WriteCardPayload::tool, WriteCardPayload::new);

    @Override
    public Type<WriteCardPayload> type() {
        return TYPE;
    }
}
