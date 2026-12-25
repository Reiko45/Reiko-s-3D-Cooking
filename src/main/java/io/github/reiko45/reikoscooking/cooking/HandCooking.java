package io.github.reiko45.reikoscooking.cooking;

import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import java.util.stream.Collectors;
import net.minecraft.core.HolderLookup;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * Takes HarvestCraft's dishes out of the crafting grid, so they have to be cooked by hand.
 *
 * <p>Only dishes that one of this mod's own recipes makes leave the grid, so there is always some way to
 * make every dish. {@link Config#CRAFTING_GRID_COOKING} puts them back.
 */
public final class HandCooking {
    private static final Set<String> HARVESTCRAFT_FOOD_MODS = Set.of("pamhc2foodcore", "pamhc2foodextended");

    private HandCooking() {
    }

    /** Everything that this mod's recipes make: what comes off the cutting board and out of the skillet. */
    public static Set<Item> madeByHand(Collection<RecipeHolder<?>> recipes, HolderLookup.Provider registries) {
        Set<RecipeType<?>> types = Set.of(ModRegistries.SLICING.get(), ModRegistries.FRYING.get(), ModRegistries.STACKING.get());
        return recipes.stream()
                .filter(recipe -> types.contains(recipe.value().getType()))
                .map(recipe -> recipe.value().getResultItem(registries).getItem())
                .collect(Collectors.toSet());
    }

    /** True for a HarvestCraft recipe that makes one of {@code dishes} in the crafting grid with a cooking tool. */
    public static boolean isGridDish(RecipeHolder<?> recipe, Set<Item> dishes, HolderLookup.Provider registries) {
        return recipe.value().getType() == RecipeType.CRAFTING
                && HARVESTCRAFT_FOOD_MODS.contains(recipe.id().getNamespace())
                && CookingTool.of(recipe.value()).isPresent()
                && dishes.contains(recipe.value().getResultItem(registries).getItem());
    }

    /** Mods' listeners run after vanilla's, so the recipes have been read by the time this one runs. */
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        RecipeManager recipeManager = event.getServerResources().getRecipeManager();
        HolderLookup.Provider registries = event.getRegistryAccess();
        event.addListener((ResourceManagerReloadListener) resourceManager -> removeGridDishes(recipeManager, registries));
    }

    private static void removeGridDishes(RecipeManager recipeManager, HolderLookup.Provider registries) {
        if (Config.CRAFTING_GRID_COOKING.get()) {
            ReikosCooking.LOGGER.info("HarvestCraft dishes can be made in the crafting grid (craftingGridCooking is on)");
            return;
        }
        Collection<RecipeHolder<?>> all = recipeManager.getRecipes();
        Set<Item> dishes = madeByHand(all, registries);
        List<RecipeHolder<?>> kept = all.stream()
                .<RecipeHolder<?>>filter(recipe -> !isGridDish(recipe, dishes, registries))
                .toList();
        if (kept.size() < all.size()) {
            recipeManager.replaceRecipes(kept);
        }
        ReikosCooking.LOGGER.info("Took {} HarvestCraft dishes out of the crafting grid", all.size() - kept.size());
    }
}
