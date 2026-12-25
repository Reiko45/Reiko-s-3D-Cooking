package io.github.reiko45.reikoscooking.jei;

import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Something a cooking tool makes, as it's shown in Just Enough Items. */
record CookingPage(ResourceLocation id, List<Ingredient> ingredients, ItemStack result) {
}
