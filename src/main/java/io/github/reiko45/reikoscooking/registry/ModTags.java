package io.github.reiko45.reikoscooking.registry;

import io.github.reiko45.reikoscooking.ReikosCooking;
import net.minecraft.core.registries.Registries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.level.block.Block;

/** The tags the mod's code reads. */
public final class ModTags {
    /** What pans cook over. Blocks that can be lit only count while they are. */
    public static final TagKey<Block> HEAT_SOURCES = TagKey.create(Registries.BLOCK, ReikosCooking.id("heat_sources"));
    /** What chops on a cutting board. */
    public static final TagKey<Item> KNIVES = common("tools/knife");
    /** What peels food on a cutting board. */
    public static final TagKey<Item> PEELERS = common("tools/peeler");
    /** What a pie or a pizza is made on. */
    public static final TagKey<Item> DOUGHS = TagKey.create(Registries.ITEM, ReikosCooking.id("doughs"));
    /** What bakes into bread, cake or cookies: dough, batter and flour. */
    public static final TagKey<Item> FLOURS = TagKey.create(Registries.ITEM, ReikosCooking.id("flours"));
    /** What pies, cakes, cookies and such aren't named after: dough, batter and what goes into them. */
    public static final TagKey<Item> BAKING_BASES = TagKey.create(Registries.ITEM, ReikosCooking.id("baking_bases"));
    /** Sauces, which are spread on as a layer. */
    public static final TagKey<Item> CONDIMENTS = common("condiments");

    /** Ingredients that a dish isn't named after, unless there's nothing else in it: water, oil, salt and spices. */
    public static final TagKey<Item> SEASONINGS = TagKey.create(Registries.ITEM, ReikosCooking.id("seasonings"));
    /** Dishes of nothing but these have the names of desserts. */
    public static final TagKey<Item> SWEETS = TagKey.create(Registries.ITEM, ReikosCooking.id("sweets"));
    /** Things that recipes or players use like food, but that don't go in a dish that a player makes up. */
    public static final TagKey<Item> NOT_INGREDIENTS = TagKey.create(Registries.ITEM, ReikosCooking.id("not_ingredients"));

    private ModTags() {
    }

    /** One of the item tags that mods share. */
    public static TagKey<Item> common(String path) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", path));
    }
}
