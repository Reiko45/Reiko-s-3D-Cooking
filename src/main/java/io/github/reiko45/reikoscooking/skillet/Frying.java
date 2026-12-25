package io.github.reiko45.reikoscooking.skillet;

import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.FryingRecipe;
import net.minecraft.world.item.ItemStack;

/** How long each side of what's in a skillet takes to cook and to burn, in ticks, and what comes out. */
public record Frying(int sideTime, int burnTime, ItemStack result) {
    static Frying of(FryingRecipe recipe) {
        return new Frying(recipe.sideTime(), recipe.burnTime(), recipe.result());
    }

    /** Everything that isn't a thick piece of meat: a little quicker, and it burns a little sooner. */
    static Frying of(DishRecipe dish) {
        return new Frying(140, 400, dish.result());
    }
}
