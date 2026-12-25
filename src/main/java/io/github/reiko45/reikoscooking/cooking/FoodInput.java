package io.github.reiko45.reikoscooking.cooking;

import io.github.reiko45.reikoscooking.prep.Prepping;
import java.util.List;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeInput;

/** What lies in or on a cooking tool, in the order it was put there. Recipes see what prepped food was before it was peeled and cut. */
public record FoodInput(List<ItemStack> items) implements RecipeInput {
    public FoodInput {
        items = Prepping.foods(items);
    }

    @Override
    public ItemStack getItem(int index) {
        return items.get(index);
    }

    @Override
    public int size() {
        return items.size();
    }
}
