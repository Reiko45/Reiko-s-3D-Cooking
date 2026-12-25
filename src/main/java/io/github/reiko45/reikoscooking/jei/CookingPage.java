package io.github.reiko45.reikoscooking.jei;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.cooking.BakingTime;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.dough.Dough;
import io.github.reiko45.reikoscooking.dough.Rising;
import io.github.reiko45.reikoscooking.prep.Prepping;
import io.github.reiko45.reikoscooking.prep.Step;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Locale;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Something a cooking tool makes, as it's shown in Just Enough Items.
 *
 * @param how how it's made: the end of the language key for that
 * @param baking how it's baked, if it is
 */
record CookingPage(ResourceLocation id, List<Ingredient> ingredients, ItemStack result, String how, Optional<BakingTime> baking) {
    CookingPage(ResourceLocation id, List<Ingredient> ingredients, ItemStack result, String how) {
        this(id, ingredients, result, how, Optional.empty());
    }

    static CookingPage of(CookingTool tool, ResourceLocation id, List<Ingredient> ingredients, ItemStack result) {
        return new CookingPage(id, ingredients, result, tool.getSerializedName());
    }

    /** One for a dish. If it's cooked in a pot or a pan, its ingredients are shown peeled, cut, kneaded or rolled out. */
    static CookingPage ofDish(ResourceLocation id, DishRecipe dish) {
        List<Ingredient> ingredients = dish.ingredients().stream().map(ingredient -> ready(dish.tool(), ingredient)).toList();
        if (dish.tool() == CookingTool.ROLLER && Dough.isByHand() && ingredients.size() == 1
                && Arrays.stream(ingredients.getFirst().getItems()).allMatch(Dough::isRolled)) {
            return new CookingPage(id, ingredients, dish.result(), "cut_pasta");
        }
        return new CookingPage(id, ingredients, dish.result(), dish.tool().getSerializedName(), dish.baking());
    }

    private static Ingredient ready(CookingTool tool, Ingredient ingredient) {
        boolean prepped = tool.isHeated() && Prepping.isRequired();
        boolean dough = Dough.isByHand() && Arrays.stream(ingredient.getItems()).anyMatch(Dough::is);
        return !prepped && !dough ? ingredient : Ingredient.of(Arrays.stream(ingredient.getItems())
                .map(food -> prepped ? Prepping.finished(food) : food)
                .map(food -> dough && Dough.is(food) ? tool == CookingTool.ROLLER ? Dough.rolledOut(Dough.kneaded(food)) : Dough.readyFor(tool, food) : food));
    }

    /** One for each thing that's done to {@code dough} by hand: it's kneaded, and then rolled out or left to rise. */
    static Map<CookingPage, CookingTool> ofDough(ItemStack dough) {
        ItemStack kneaded = Dough.kneaded(dough);
        Map<CookingPage, CookingTool> pages = new LinkedHashMap<>();
        pages.put(ofWork("knead", dough, kneaded), CookingTool.ROLLER);
        pages.put(ofWork("roll_out", kneaded, Dough.rolledOut(kneaded)), CookingTool.ROLLER);
        pages.put(ofWork("rise", kneaded, Dough.readyFor(CookingTool.LOAF_TIN, dough)), CookingTool.MIXING_BOWL);
        return pages;
    }

    private static CookingPage ofWork(String how, ItemStack before, ItemStack after) {
        ResourceLocation item = BuiltInRegistries.ITEM.getKey(before.getItem());
        return new CookingPage(ReikosCooking.id(how + "/" + item.getNamespace() + "/" + item.getPath()), List.of(Ingredient.of(before)), after, how);
    }

    /** How it's made, in words. */
    Component text() {
        return Component.translatable("reikoscooking.jei." + how, Math.max(1, Math.round(Rising.needed() / 1200.0F)));
    }

    /** One for each thing that has to be done to {@code food}: peeling, cutting or both. */
    static List<CookingPage> ofPrepping(ItemStack food) {
        List<CookingPage> pages = new ArrayList<>();
        ItemStack before = food;
        for (Optional<Step> step = Prepping.next(before); step.isPresent(); step = Prepping.next(before)) {
            ItemStack after = Prepping.after(before, step.get());
            pages.add(ofWork(step.get().name().toLowerCase(Locale.ROOT), before, after));
            before = after;
        }
        return pages;
    }
}
