package io.github.reiko45.reikoscooking.prep;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikoscooking.ReikosCooking;
import java.util.Optional;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.TextColor;
import net.minecraft.world.item.Item;
import net.neoforged.neoforge.registries.datamaps.DataMapType;

/**
 * How a food is prepped before it goes in a pot or a pan. Data packs say so in {@code data_maps/item/prep.json}.
 *
 * @param peel what it looks like when it's peeled, if it has to be
 * @param cut what it's cut into, if it has to be
 * @param skin the colour of its outside. By default that's the main colour of the item's picture
 * @param flesh the colour of its inside, by default a lighter {@code skin}
 * @param core the colour of its middle, seeds or fat, by default a lighter {@code flesh}
 */
public record FoodPrep(Optional<Peel> peel, Optional<Cut> cut, Optional<Integer> skin, Optional<Integer> flesh, Optional<Integer> core) {
    private static final Codec<Integer> COLOR = TextColor.CODEC.xmap(color -> 0xFF000000 | color.getValue(), color -> TextColor.fromRgb(color & 0xFFFFFF));

    public static final Codec<FoodPrep> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Peel.CODEC.optionalFieldOf("peel").forGetter(FoodPrep::peel),
            Cut.CODEC.optionalFieldOf("cut").forGetter(FoodPrep::cut),
            COLOR.optionalFieldOf("skin").forGetter(FoodPrep::skin),
            COLOR.optionalFieldOf("flesh").forGetter(FoodPrep::flesh),
            COLOR.optionalFieldOf("core").forGetter(FoodPrep::core)).apply(instance, FoodPrep::new));

    public static final DataMapType<Item, FoodPrep> DATA_MAP = DataMapType.builder(ReikosCooking.id("prep"), Registries.ITEM, CODEC)
            .synced(CODEC, true).build();
}
