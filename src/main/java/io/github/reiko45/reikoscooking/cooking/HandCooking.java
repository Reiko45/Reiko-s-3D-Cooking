package io.github.reiko45.reikoscooking.cooking;

import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.custom.SavedDishes;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Collection;
import java.util.HashSet;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.Set;
import java.util.function.Function;
import java.util.stream.Collectors;
import net.minecraft.core.HolderLookup;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.server.packs.resources.ResourceManagerReloadListener;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.neoforged.neoforge.event.AddReloadListenerEvent;
import net.neoforged.neoforge.event.server.ServerStartedEvent;
import net.neoforged.neoforge.server.ServerLifecycleHooks;

/**
 * Takes the dishes of HarvestCraft and Reiko's Farming out of the crafting grid, so they have to be cooked by hand.
 *
 * <p>Each crafting recipe with a cooking tool becomes a {@link DishRecipe} for that tool, unless one of this mod's own
 * slicing, frying or stacking recipes already makes the dish. {@link Config#CRAFTING_GRID_COOKING} keeps the crafting
 * recipes as well.
 */
public final class HandCooking {
    private static final Set<String> DISH_MODS = Set.of("pamhc2foodcore", "pamhc2foodextended", "reikosfarming");

    private HandCooking() {
    }

    /** Mods' listeners run after vanilla's, so the recipes have been read by the time this one runs. */
    public static void onAddReloadListeners(AddReloadListenerEvent event) {
        RecipeManager recipeManager = event.getServerResources().getRecipeManager();
        HolderLookup.Provider registries = event.getRegistryAccess();
        event.addListener((ResourceManagerReloadListener) resourceManager ->
                recipeManager.replaceRecipes(convert(recipeManager.getRecipes(), registries, BakingTins.read(resourceManager),
                        BakingTimes.read(resourceManager), Config.CRAFTING_GRID_COOKING.get())));
        // While a world is still being opened there's no telling yet what its players have saved: see onServerStarted.
        event.addListener((ResourceManagerReloadListener) resourceManager -> {
            MinecraftServer server = ServerLifecycleHooks.getCurrentServer();
            if (server != null && server.isReady()) {
                SavedDishes.addTo(recipeManager, server);
            }
        });
    }

    public static void onServerStarted(ServerStartedEvent event) {
        SavedDishes.addTo(event.getServer().getRecipeManager(), event.getServer());
    }

    /** {@code recipes} with the dishes made by hand, and also in the crafting grid if {@code keepGrid} is set. */
    public static List<RecipeHolder<?>> convert(Collection<RecipeHolder<?>> recipes, HolderLookup.Provider registries, BakingTins tins,
            BakingTimes times, boolean keepGrid) {
        Set<Item> alreadyByHand = madeByHand(recipes, registries);
        Set<Object> seen = new HashSet<>();
        List<RecipeHolder<?>> converted = new ArrayList<>(recipes.size());
        for (RecipeHolder<?> recipe : recipes) {
            Optional<CookingTool> tool = gridTool(recipe);
            if (tool.isEmpty()) {
                converted.add(recipe);
                continue;
            }
            ItemStack result = recipe.value().getResultItem(registries);
            if (!alreadyByHand.contains(result.getItem())) {
                DishRecipe dish = new DishRecipe(tins.refine(tool.get(), result), recipe.value().getIngredients().stream()
                        .filter(ingredient -> CookingTool.of(ingredient).isEmpty()).toList(), result, times.of(result));
                // HarvestCraft has a few recipes twice.
                if (seen.add(List.of(dish.tool(), counts(dish.ingredients()), result.getItem(), result.getCount()))) {
                    converted.add(new RecipeHolder<>(handMadeId(recipe.id()), dish));
                }
            }
            if (keepGrid) {
                converted.add(recipe);
            }
        }
        ReikosCooking.LOGGER.info("{} dishes are cooked by hand{}",
                seen.size(), keepGrid ? ", or made in the crafting grid" : "");
        return converted;
    }

    /** The ID of the hand-cooking recipe made from the crafting recipe {@code id}. */
    public static ResourceLocation handMadeId(ResourceLocation id) {
        return ReikosCooking.id("by_hand/" + id.getNamespace() + "/" + id.getPath());
    }

    /** The cooking tool in a crafting recipe of one of the mods whose dishes are made by hand, or nothing for any other recipe. */
    private static Optional<CookingTool> gridTool(RecipeHolder<?> recipe) {
        return recipe.value().getType() == RecipeType.CRAFTING && DISH_MODS.contains(recipe.id().getNamespace())
                ? CookingTool.of(recipe.value()) : Optional.empty();
    }

    /** Everything that this mod's own recipe files make. */
    private static Set<Item> madeByHand(Collection<RecipeHolder<?>> recipes, HolderLookup.Provider registries) {
        Set<RecipeType<?>> types = Set.of(ModRegistries.SLICING.get(), ModRegistries.FRYING.get(), ModRegistries.STACKING.get(),
                ModRegistries.DISH.get());
        return recipes.stream()
                .filter(recipe -> types.contains(recipe.value().getType()))
                .map(recipe -> recipe.value().getResultItem(registries).getItem())
                .collect(Collectors.toSet());
    }

    private static Map<Ingredient, Long> counts(List<Ingredient> ingredients) {
        return ingredients.stream().collect(Collectors.groupingBy(Function.identity(), Collectors.counting()));
    }
}
