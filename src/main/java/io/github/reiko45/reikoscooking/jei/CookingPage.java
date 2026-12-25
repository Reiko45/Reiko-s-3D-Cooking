package io.github.reiko45.reikoscooking.jei;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.prep.Prepping;
import io.github.reiko45.reikoscooking.prep.Step;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/**
 * Something a cooking tool makes, as it's shown in Just Enough Items.
 *
 * @param how how it's made: the end of the language key for that
 */
record CookingPage(ResourceLocation id, List<Ingredient> ingredients, ItemStack result, String how) {
    static CookingPage of(CookingTool tool, ResourceLocation id, List<Ingredient> ingredients, ItemStack result) {
        return new CookingPage(id, ingredients, result, tool.getSerializedName());
    }

    /** One for a dish. If it's cooked in a pot or a pan, its ingredients are shown peeled and cut. */
    static CookingPage ofDish(ResourceLocation id, DishRecipe dish) {
        return of(dish.tool(), id, dish.tool().isHeated() && Prepping.isRequired() ? dish.ingredients().stream().map(CookingPage::prepped).toList()
                : dish.ingredients(), dish.result());
    }

    private static Ingredient prepped(Ingredient ingredient) {
        return Ingredient.of(Arrays.stream(ingredient.getItems()).map(Prepping::finished));
    }

    /** One for each thing that has to be done to {@code food}: peeling, cutting or both. */
    static List<CookingPage> ofPrepping(ItemStack food) {
        List<CookingPage> pages = new ArrayList<>();
        ItemStack before = food;
        for (Optional<Step> step = Prepping.next(before); step.isPresent(); step = Prepping.next(before)) {
            ItemStack after = Prepping.after(before, step.get());
            String how = step.get().name().toLowerCase(Locale.ROOT);
            ResourceLocation item = BuiltInRegistries.ITEM.getKey(food.getItem());
            pages.add(new CookingPage(ReikosCooking.id(how + "/" + item.getNamespace() + "/" + item.getPath()), List.of(Ingredient.of(before)), after, how));
            before = after;
        }
        return pages;
    }
}
