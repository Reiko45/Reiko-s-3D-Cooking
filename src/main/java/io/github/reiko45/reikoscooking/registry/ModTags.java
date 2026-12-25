package io.github.reiko45.reikoscooking.registry;

import io.github.reiko45.reikoscooking.ReikosCooking;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** The tags the mod's code reads. */
public final class ModTags {
    /** What a skillet cooks over. Blocks that can be lit only count while they are. */
    public static final TagKey<Block> SKILLET_HEAT_SOURCES = TagKey.create(Registries.BLOCK, ReikosCooking.id("skillet_heat_sources"));
    /** Ground beef, which lies in a skillet as a patty. */
    public static final TagKey<Item> GROUND_BEEF = TagKey.create(Registries.ITEM,
            ResourceLocation.fromNamespaceAndPath("c", "groundmeats/groundbeef"));
    /** Sauces, which are spread on as a layer. */
    public static final TagKey<Item> CONDIMENTS = TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "condiments"));

    private ModTags() {
    }
}
