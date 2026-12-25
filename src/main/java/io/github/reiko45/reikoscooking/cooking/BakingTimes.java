package io.github.reiko45.reikoscooking.cooking;

import com.mojang.serialization.Codec;
import com.mojang.serialization.DataResult;
import io.github.reiko45.reikoscooking.ReikosCooking;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.packs.resources.ResourceManager;
import net.minecraft.world.item.ItemStack;

/**
 * How hot and how long each dish is baked, by its ID. It's read from {@code data/reikoscooking/baking_times.json}, where
 * dishes are listed by the oven's heat and then by how many seconds they take. Data packs can have that file too: theirs
 * is added to this mod's, and goes first where both have the same dish.
 */
public record BakingTimes(Map<ResourceLocation, BakingTime> times) {
    public static final BakingTimes NONE = new BakingTimes(Map.of());
    private static final ResourceLocation FILE = ReikosCooking.id("baking_times.json");
    private static final Codec<Integer> SECONDS = Codec.STRING.comapFlatMap(BakingTimes::parseSeconds, String::valueOf);
    private static final Codec<Map<OvenHeat, Map<Integer, List<ResourceLocation>>>> CODEC =
            Codec.unboundedMap(OvenHeat.CODEC, Codec.unboundedMap(SECONDS, ResourceLocation.CODEC.listOf()));

    private static DataResult<Integer> parseSeconds(String text) {
        return text.matches("[1-9][0-9]{0,4}") ? DataResult.success(Integer.valueOf(text)) : DataResult.error(() -> "Not a number of seconds: " + text);
    }

    static BakingTimes read(ResourceManager resources) {
        Map<ResourceLocation, BakingTime> times = new HashMap<>();
        DishFiles.read(resources, FILE, CODEC, file -> file.forEach((heat, bakes) -> bakes.forEach((seconds, dishes) ->
                dishes.forEach(dish -> times.put(dish, new BakingTime(heat, seconds))))));
        return new BakingTimes(times);
    }

    /** How {@code dish} is baked, or nothing if it's baked like anything else in its tin. */
    Optional<BakingTime> of(ItemStack dish) {
        return Optional.ofNullable(times.get(BuiltInRegistries.ITEM.getKey(dish.getItem())));
    }
}
