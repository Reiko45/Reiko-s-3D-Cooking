package io.github.reiko45.reikoscooking.prep;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.Item;

/**
 * What a piece of prepped food is, and what has been done to it so far.
 *
 * @param food the food it was before
 * @param peel what peeling it made of it, if it's peeled
 * @param cut what it's cut into, if it's cut
 */
public record PreppedFood(Holder<Item> food, Optional<Peel> peel, Optional<Cut> cut) {
    public static final Codec<PreppedFood> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            BuiltInRegistries.ITEM.holderByNameCodec().fieldOf("food").forGetter(PreppedFood::food),
            Peel.CODEC.optionalFieldOf("peel").forGetter(PreppedFood::peel),
            Cut.CODEC.optionalFieldOf("cut").forGetter(PreppedFood::cut)).apply(instance, PreppedFood::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, PreppedFood> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.holderRegistry(Registries.ITEM), PreppedFood::food,
            ByteBufCodecs.optional(Peel.STREAM_CODEC), PreppedFood::peel,
            ByteBufCodecs.optional(Cut.STREAM_CODEC), PreppedFood::cut, PreppedFood::new);

    /** Which of the item's models shows this: the peeled ones first, in the order of {@link Peel}, and then those of {@link Cut}. */
    public int model() {
        return cut.map(cut -> Peel.values().length + cut.ordinal()).or(() -> peel.map(Peel::ordinal)).orElse(0);
    }
}
