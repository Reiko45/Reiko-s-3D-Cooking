package io.github.reiko45.reikoscooking.cooking;

import com.google.gson.JsonParseException;
import com.google.gson.JsonParser;
import com.mojang.serialization.Codec;
import com.mojang.serialization.JsonOps;
import io.github.reiko45.reikoscooking.ReikosCooking;
import java.io.IOException;
import java.io.Reader;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.Resource;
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
        for (Resource file : resources.getResourceStack(FILE)) { // the last one goes first
            try (Reader reader = file.openAsReader()) {
                CODEC.parse(JsonOps.INSTANCE, JsonParser.parseReader(reader)).getOrThrow(JsonParseException::new)
                        .forEach((tin, dishes) -> dishes.forEach(dish -> tins.put(dish, tin)));
            } catch (IOException | JsonParseException e) {
                ReikosCooking.LOGGER.error("Couldn't read {} from {}", FILE, file.sourcePackId(), e);
            }
        }
        return new BakingTins(tins);
    }

    /** What {@code dish} is made with, if a recipe says that it's made with {@code tool}. */
    CookingTool refine(CookingTool tool, ItemStack dish) {
        return tool == CookingTool.BAKEWARE ? tins.getOrDefault(BuiltInRegistries.ITEM.getKey(dish.getItem()), tool) : tool;
    }
}
