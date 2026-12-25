package io.github.reiko45.reikoscooking.cooking;

import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.ReikosCooking;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.event.AddReloadListenerEvent;

/**
 * Takes HarvestCraft's dishes out of the crafting grid, so they have to be cooked by hand.
 *
 * <p>A dish only leaves the grid once its tool is in {@link #TOOLS_WITH_STATIONS}, so there is always
 * some way to make it. {@link Config#CRAFTING_GRID_COOKING} puts every dish back in the grid.
 */
public final class HandCooking {
    /** The tools that have a station in this mod. Add a tool here when its station can cook its dishes. */
    public static final Set<CookingTool> TOOLS_WITH_STATIONS = Set.of();

    private static final Set<String> HARVESTCRAFT_FOOD_MODS = Set.of("pamhc2foodcore", "pamhc2foodextended");

    private HandCooking() {
    }

    /** True for a HarvestCraft dish that is made in the crafting grid with one of the given tools. */
    public static boolean isGridDish(RecipeHolder<?> recipe, Set<CookingTool> tools) {
        return recipe.value().getType() == RecipeType.CRAFTING
                && HARVESTCRAFT_FOOD_MODS.contains(recipe.id().getNamespace())
                && CookingTool.of(recipe.value()).filter(tools::contains).isPresent();
    }

    /** The given recipes without the HarvestCraft dishes that are made with one of the given tools. */
    public static List<RecipeHolder<?>> withoutGridDishes(Collection<RecipeHolder<?>> recipes, Set<CookingTool> tools) {
        return recipes.stream().<RecipeHolder<?>>filter(recipe -> !isGridDish(recipe, tools)).toList();
    }

    /** Mods' listeners run after vanilla's, so the recipes have been read by the time this one runs. */
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        RecipeManager recipeManager = event.getServerResources().getRecipeManager();
        event.addListener((ResourceManagerReloadListener) resourceManager -> removeGridDishes(recipeManager));
    }

    private static void removeGridDishes(RecipeManager recipeManager) {
        if (Config.CRAFTING_GRID_COOKING.get()) {
            ReikosCooking.LOGGER.info("HarvestCraft dishes can be made in the crafting grid (craftingGridCooking is on)");
            return;
        }
        Collection<RecipeHolder<?>> all = recipeManager.getRecipes();
        List<RecipeHolder<?>> kept = withoutGridDishes(all, TOOLS_WITH_STATIONS);
        if (kept.size() < all.size()) {
            recipeManager.replaceRecipes(kept);
        }
        ReikosCooking.LOGGER.info("Took {} HarvestCraft dishes out of the crafting grid", all.size() - kept.size());
    }
}
