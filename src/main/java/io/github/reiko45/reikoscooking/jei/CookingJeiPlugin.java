package io.github.reiko45.reikoscooking.jei;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.network.SavedDishPayload;
import io.github.reiko45.reikoscooking.prep.FoodPrep;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.registry.ModTags;
import java.util.ArrayList;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.stream.Stream;
import mezz.jei.api.IModPlugin;
import mezz.jei.api.JeiPlugin;
import mezz.jei.api.ingredients.subtypes.ISubtypeInterpreter;
import mezz.jei.api.ingredients.subtypes.UidContext;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.registration.IExtraIngredientRegistration;
import mezz.jei.api.registration.IRecipeCatalystRegistration;
import mezz.jei.api.registration.IRecipeCategoryRegistration;
import mezz.jei.api.registration.IRecipeRegistration;
import mezz.jei.api.registration.ISubtypeRegistration;
import mezz.jei.api.runtime.IJeiRuntime;
import net.minecraft.client.Minecraft;
import net.minecraft.core.component.DataComponentType;
import net.minecraft.core.registries.BuiltInRegistries;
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
        return saved.computeIfAbsent(id, added -> CookingPage.ofDish(id, recipe));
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

    /** Players' dishes are only the same if the same is in them, and prepped food if it's of the same food. */
    @Override
    public void registerItemSubtypes(ISubtypeRegistration registration) {
        ModRegistries.CUSTOM_DISHES.values().forEach(dish -> registration.registerSubtypeInterpreter(dish.get(), by(ModRegistries.CUSTOM_DISH.get())));
        registration.registerSubtypeInterpreter(ModRegistries.PREPPED_FOOD.get(), by(ModRegistries.PREPPED.get()));
    }

    private static ISubtypeInterpreter<ItemStack> by(DataComponentType<?> component) {
        return new ISubtypeInterpreter<>() {
            @Override
            public @Nullable Object getSubtypeData(ItemStack stack, UidContext context) {
                return stack.get(component);
            }

            @Override
            public String getLegacyStringSubtypeInfo(ItemStack stack, UidContext context) {
                return String.valueOf(stack.get(component));
            }
        };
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
        add(recipes.getAllRecipesFor(ModRegistries.SLICING.get()), CookingTool.CUTTING_BOARD, pages);
        add(recipes.getAllRecipesFor(ModRegistries.STACKING.get()), CookingTool.CUTTING_BOARD, pages);
        add(recipes.getAllRecipesFor(ModRegistries.FRYING.get()), CookingTool.SKILLET, pages);
        preppable().forEach(food -> pages.get(CookingTool.CUTTING_BOARD).addAll(CookingPage.ofPrepping(food)));
        recipes.getAllRecipesFor(ModRegistries.DISH.get()).forEach(dish -> pages.get(dish.value().tool()).add(savedPage(dish.id(), dish.value())));
        TYPES.forEach((tool, type) -> registration.addRecipes(type, pages.get(tool)));
    }

    /** Every food that has to be peeled or cut. */
    private static Stream<ItemStack> preppable() {
        return BuiltInRegistries.ITEM.getDataMap(FoodPrep.DATA_MAP).keySet().stream().map(BuiltInRegistries.ITEM::getOrThrow).map(ItemStack::new);
    }

    /** Lists prepped food too, which isn't in the creative inventory. */
    @Override
    public void registerExtraIngredients(IExtraIngredientRegistration registration) {
        registration.addExtraItemStacks(preppable().flatMap(food -> CookingPage.ofPrepping(food).stream()).map(CookingPage::result).toList());
    }

    private static <T extends Recipe<?>> void add(List<RecipeHolder<T>> recipes, CookingTool tool, Map<CookingTool, List<CookingPage>> pages) {
        for (RecipeHolder<T> recipe : recipes) {
            pages.get(tool).add(CookingPage.of(tool, recipe.id(), recipe.value().getIngredients(),
                    recipe.value().getResultItem(Minecraft.getInstance().level.registryAccess())));
        }
    }

    /** What else to click for each tool's page: the tool itself, and the knife, peeler or stove it's used with. */
    @Override
    public void registerRecipeCatalysts(IRecipeCatalystRegistration registration) {
        TYPES.forEach((tool, type) -> {
            registration.addRecipeCatalysts(type, tool.item());
            switch (tool) {
                case CUTTING_BOARD -> {
                    registration.addRecipeCatalysts(type, Ingredient.of(ModTags.KNIVES).getItems());
                    registration.addRecipeCatalysts(type, Ingredient.of(ModTags.PEELERS).getItems());
                }
                case SKILLET, SAUCEPAN, POT, BAKEWARE -> registration.addRecipeCatalysts(type, ModRegistries.KITCHEN_STOVE_ITEM);
                default -> {
                }
            }
        });
    }
}
