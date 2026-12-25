package io.github.reiko45.reikoscooking.network;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Tells players that the recipe {@code id} was written down or renamed, or without a {@code recipe}, that it's gone. */
public record SavedDishPayload(ResourceLocation id, Optional<DishRecipe> recipe) implements CustomPacketPayload {
    /** Runs on clients after a recipe was saved, renamed or deleted. For Just Enough Items, which doesn't look by itself. */
    public static BiConsumer<ResourceLocation, Optional<DishRecipe>> onClient = (id, recipe) -> {
    };

    public static final Type<SavedDishPayload> TYPE = new Type<>(ReikosCooking.id("saved_dish"));
    public static final StreamCodec<RegistryFriendlyByteBuf, SavedDishPayload> STREAM_CODEC = StreamCodec.composite(
            ResourceLocation.STREAM_CODEC, SavedDishPayload::id,
            ByteBufCodecs.optional(DishRecipe.Serializer.STREAM_CODEC), SavedDishPayload::recipe, SavedDishPayload::new);

    @Override
    public Type<SavedDishPayload> type() {
        return TYPE;
    }
}
