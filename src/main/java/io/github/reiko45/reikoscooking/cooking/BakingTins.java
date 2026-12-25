package io.github.reiko45.reikoscooking.cooking;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikoscooking.ReikosCooking;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;

/**
 * Which tin each baked dish is made in, by the ID of the dish. It's read from {@code data/reikoscooking/baking_tins.json}.
 * Data packs can have that file too: theirs is added to this mod's, and goes first where both have the same dish. Anything
 * that isn't in there is made in the baking dish.
 */
public record BakingTins(Map<ResourceLocation, CookingTool> tins) {
    public static final BakingTins NONE = new BakingTins(Map.of());
    private static final ResourceLocation FILE = ReikosCooking.id("baking_tins.json");
    private static final Codec<Map<CookingTool, List<ResourceLocation>>> CODEC =
            Codec.unboundedMap(CookingTool.CODEC, ResourceLocation.CODEC.listOf());

    static BakingTins read(ResourceManager resources) {
        Map<ResourceLocation, CookingTool> tins = new HashMap<>();
        DishFiles.read(resources, FILE, CODEC, file -> file.forEach((tin, dishes) -> dishes.forEach(dish -> tins.put(dish, tin))));
        return new BakingTins(tins);
    }

    /** What {@code dish} is made with, if a recipe says that it's made with {@code tool}. */
    CookingTool refine(CookingTool tool, ItemStack dish) {
        return tool == CookingTool.BAKEWARE ? tins.getOrDefault(BuiltInRegistries.ITEM.getKey(dish.getItem()), tool) : tool;
    }
}
