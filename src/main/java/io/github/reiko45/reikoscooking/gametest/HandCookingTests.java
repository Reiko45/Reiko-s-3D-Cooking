package io.github.reiko45.reikoscooking.gametest;

import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.cooking.BakingTimes;
import io.github.reiko45.reikoscooking.cooking.BakingTins;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishBook;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.HandCooking;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.Random;
import java.util.Set;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for how dishes leave the crafting grid. Run with {@code ./gradlew runGameTestServer}. */
@GameTestHolder(ReikosCooking.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HandCookingTests {
    private HandCookingTests() {
    }

    @GameTest(template = "empty")
    public static void requiredModsAreLoaded(GameTestHelper helper) {
        for (String mod : List.of("reikosfarming", "pamhc2foodcore", "pamhc2crops", "pamhc2trees", "pamhc2foodextended")) {
            helper.assertTrue(ModList.get().isLoaded(mod), mod + " should be loaded");
        }
        helper.succeed();
    }

    /** Every tool is recognised in HarvestCraft's recipes, so its tag name is right. */
    @GameTest(template = "empty")
    public static void everyToolHasDishes(GameTestHelper helper) {
        for (CookingTool tool : CookingTool.values()) {
            helper.assertTrue(dishes(helper).stream().anyMatch(dish -> dish.value().tool() == tool), tool + " should make at least one dish");
        }
        helper.succeed();
    }

    /** Crafting recipes with a cooking tool become recipes for that tool, and leave the grid unless the setting keeps them. */
    @GameTest(template = "empty")
    public static void dishesLeaveTheGrid(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        Ingredient skillet = Ingredient.of(CookingTool.SKILLET.tag());
        RecipeHolder<?> dish = recipe("pamhc2foodextended", skillet, Items.APPLE, Items.COOKED_BEEF);
        List<RecipeHolder<?>> others = List.of(
                recipe("othermod", skillet, Items.APPLE, Items.COOKED_COD),
                recipe("pamhc2foodcore", Ingredient.of(Items.STICK), Items.APPLE, Items.COOKED_COD));

        List<RecipeHolder<?>> recipes = new ArrayList<>(others);
        recipes.addFirst(dish);
        recipes.add(recipe("reikosfarming", skillet, Items.APPLE, Items.COOKED_BEEF)); // the same dish again
        List<RecipeHolder<?>> converted = HandCooking.convert(recipes, registries, BakingTins.NONE, BakingTimes.NONE, false);
        helper.assertFalse(converted.contains(dish), "the dish should have left the grid");
        helper.assertTrue(converted.containsAll(others), "everything else should have stayed");
        helper.assertValueEqual(converted.size(), 3, "recipes");
        helper.assertTrue(converted.getFirst().value() instanceof DishRecipe made && made.tool() == CookingTool.SKILLET
                && made.ingredients().size() == 1 && made.result().is(Items.COOKED_BEEF), "the dish should be made in a skillet");

        converted = HandCooking.convert(recipes, registries, BakingTins.NONE, BakingTimes.NONE, true);
        helper.assertTrue(converted.contains(dish), "the setting should keep the dish in the grid");
        helper.assertValueEqual(converted.size(), 5, "recipes with the setting on");
        helper.succeed();
    }

    /** In the running game, nothing is left in the grid that takes a cooking tool, unless the setting keeps it. */
    @GameTest(template = "empty")
    public static void theGridIsEmptied(GameTestHelper helper) {
        List<RecipeHolder<?>> left = helper.getLevel().getRecipeManager().getRecipes().stream()
                .filter(recipe -> recipe.value().getType() == RecipeType.CRAFTING)
                .filter(recipe -> Set.of("pamhc2foodcore", "pamhc2foodextended", "reikosfarming").contains(recipe.id().getNamespace()))
                .filter(recipe -> CookingTool.of(recipe.value()).isPresent()).toList();
        helper.assertValueEqual(!left.isEmpty(), Config.CRAFTING_GRID_COOKING.get(), "dishes in the grid");
        helper.assertTrue(dishes(helper).size() > 1000, "there should be over a thousand dishes to make by hand");
        helper.succeed();
    }

    /** Every dish can be made from some items, as one of the first few choices that those give. */
    @GameTest(template = "empty")
    public static void everyDishCanBeMade(GameTestHelper helper) {
        Random random = new Random(45);
        List<String> unmakeable = new ArrayList<>();
        for (RecipeHolder<DishRecipe> holder : dishes(helper)) {
            DishRecipe dish = holder.value();
            int best = Integer.MAX_VALUE;
            for (int attempt = 0; attempt < 100 && best > 0 && dish.ingredients().stream().noneMatch(Ingredient::hasNoItems); attempt++) {
                List<ItemStack> items = new ArrayList<>();
                for (Ingredient ingredient : dish.ingredients()) {
                    items.add(ingredient.getItems()[random.nextInt(ingredient.getItems().length)]);
                }
                best = Math.min(best, DishBook.find(helper.getLevel(), dish.tool(), items).indexOf(dish));
            }
            if (best > 1) {
                unmakeable.add(holder.id().getPath() + (best == Integer.MAX_VALUE ? " (an ingredient doesn't exist)" : " (choice " + best + ")"));
            }
        }
        helper.assertTrue(unmakeable.isEmpty(), unmakeable.size() + " dishes can't be made: " + unmakeable);
        helper.succeed();
    }

    private static List<RecipeHolder<DishRecipe>> dishes(GameTestHelper helper) {
        return helper.getLevel().getRecipeManager().getAllRecipesFor(ModRegistries.DISH.get());
    }

    private static RecipeHolder<?> recipe(String modId, Ingredient tool, Item ingredient, Item result) {
        return new RecipeHolder<>(ResourceLocation.fromNamespaceAndPath(modId, "test_dish_" + BuiltInRegistries.ITEM.getKey(result).getPath()), new ShapelessRecipe("",
                CraftingBookCategory.MISC, new ItemStack(result), NonNullList.of(Ingredient.EMPTY, tool, Ingredient.of(ingredient))));
    }
}
