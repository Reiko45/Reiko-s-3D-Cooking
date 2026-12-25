package io.github.reiko45.reikoscooking.jei;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.network.SavedDishPayload;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.registry.ModTags;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import org.jetbrains.annotations.Nullable;

/** Shows in Just Enough Items what each cooking tool makes. Only loaded if that mod is there. */
@JeiPlugin
public final class CookingJeiPlugin implements IModPlugin {
    /** The page of each tool. */
    private static final Map<CookingTool, RecipeType<CookingPage>> TYPES = new EnumMap<>(CookingTool.class);

    static {
        for (CookingTool tool : CookingTool.values()) {
            TYPES.put(tool, RecipeType.create(ReikosCooking.MOD_ID, tool.getSerializedName(), CookingPage.class));
        }
    }

    /** The pages of dishes that players saved. JEI needs the same ones again to hide them. */
    private final Map<ResourceLocation, CookingPage> saved = new HashMap<>();
    private @Nullable IJeiRuntime jei;

    public CookingJeiPlugin() {
        SavedDishPayload.onClient = this::showSaved;
    }

    /** Shows a dish that was saved or renamed while the game was running, and hides one that's gone. */
    private void showSaved(ResourceLocation id, Optional<DishRecipe> dish) {
        if (jei == null) {
            return;
        }
        CookingPage old = saved.remove(id);
        if (old != null) {
            TYPES.values().forEach(type -> jei.getRecipeManager().hideRecipes(type, List.of(old)));
        }
        dish.ifPresent(recipe -> jei.getRecipeManager().addRecipes(TYPES.get(recipe.tool()), List.of(savedPage(id, recipe))));
    }

    private CookingPage savedPage(ResourceLocation id, DishRecipe recipe) {
        return saved.computeIfAbsent(id, added -> new CookingPage(id, recipe.ingredients(), recipe.result()));
    }

    @Override
    public void onRuntimeAvailable(IJeiRuntime runtime) {
        jei = runtime;
    }

    @Override
    public void onRuntimeUnavailable() {
        jei = null;
        saved.clear();
    }

    /** Players' dishes are only the same if the same is in them. */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        ISubtypeInterpreter<ItemStack> byContents = new ISubtypeInterpreter<>() {
            @Override
            public @Nullable Object getSubtypeData(ItemStack stack, UidContext context) {
                return stack.get(ModRegistries.CUSTOM_DISH);
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                return String.valueOf(stack.get(ModRegistries.CUSTOM_DISH));
            }
        };
        ModRegistries.CUSTOM_DISHES.values().forEach(dish -> registration.registerSubtypeInterpreter(dish.get(), byContents));
    }

    @Override
    public ResourceLocation getPluginUid() {
        return ReikosCooking.id("cooking");
    }

    @Override
    public void registerCategories(IRecipeCategoryRegistration registration) {
        TYPES.forEach((tool, type) -> registration.addRecipeCategories(new CookingCategory(tool, type, registration.getJeiHelpers().getGuiHelper())));
    }

    @Override
    public void registerRecipes(IRecipeRegistration registration) {
        RecipeManager recipes = Minecraft.getInstance().level.getRecipeManager();
        Map<CookingTool, List<CookingPage>> pages = new EnumMap<>(CookingTool.class);
        for (CookingTool tool : CookingTool.values()) {
            pages.put(tool, new ArrayList<>());
        }
        // The dishes that this mod has a recipe file for come first.
        add(recipes.getAllRecipesFor(ModRegistries.SLICING.get()), pages.get(CookingTool.CUTTING_BOARD));
        add(recipes.getAllRecipesFor(ModRegistries.STACKING.get()), pages.get(CookingTool.CUTTING_BOARD));
        add(recipes.getAllRecipesFor(ModRegistries.FRYING.get()), pages.get(CookingTool.SKILLET));
        recipes.getAllRecipesFor(ModRegistries.DISH.get()).forEach(dish -> pages.get(dish.value().tool()).add(savedPage(dish.id(), dish.value())));
        TYPES.forEach((tool, type) -> registration.addRecipes(type, pages.get(tool)));
    }

    private static <T extends Recipe<?>> void add(List<RecipeHolder<T>> recipes, List<CookingPage> pages) {
        for (RecipeHolder<T> recipe : recipes) {
            pages.add(new CookingPage(recipe.id(), recipe.value().getIngredients(),
                    recipe.value().getResultItem(Minecraft.getInstance().level.registryAccess())));
        }
    }

    /** What else to click for each tool's page: the tool itself, and the knife or stove it's used with. */
    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        TYPES.forEach((tool, type) -> {
            registration.addRecipeCatalysts(type, tool.item());
            switch (tool) {
                case CUTTING_BOARD -> registration.addRecipeCatalysts(type, Ingredient.of(ModTags.KNIVES).getItems());
                case SKILLET, SAUCEPAN, POT, BAKEWARE -> registration.addRecipeCatalysts(type, ModRegistries.KITCHEN_STOVE_ITEM);
                default -> {
                }
            }
        });
    }
}
