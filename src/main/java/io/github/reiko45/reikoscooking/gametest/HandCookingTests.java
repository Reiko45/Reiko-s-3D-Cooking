package io.github.reiko45.reikoscooking.gametest;

import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.HandCooking;
import java.util.Collection;
import java.util.List;
import java.util.Set;
import net.minecraft.core.NonNullList;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** In-game tests, run with {@code ./gradlew runGameTestServer}. */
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
            if (HandCooking.TOOLS_WITH_STATIONS.contains(tool) && !Config.CRAFTING_GRID_COOKING.get()) {
                continue; // its dishes have already left the grid
            }
            long dishes = recipes(helper).stream().filter(recipe -> HandCooking.isGridDish(recipe, Set.of(tool))).count();
            ReikosCooking.LOGGER.info("{} makes {} dishes", tool, dishes);
            helper.assertTrue(dishes > 0, tool + " should make at least one HarvestCraft dish");
        }
        helper.succeed();
    }

    /** Taking out one tool's dishes leaves other tools' dishes, other mods' recipes and the tool's own recipe alone. */
    @GameTest(template = "empty")
    public static void onlyTheToolsDishesLeaveTheGrid(GameTestHelper helper) {
        RecipeHolder<?> boardDish = dish("pamhc2foodcore", CookingTool.CUTTING_BOARD);
        RecipeHolder<?> potDish = dish("pamhc2foodextended", CookingTool.POT);
        RecipeHolder<?> otherModsDish = dish("reikosfarming", CookingTool.CUTTING_BOARD);
        RecipeHolder<?> boardItself = helper.getLevel().getRecipeManager()
                .byKey(ResourceLocation.fromNamespaceAndPath("pamhc2foodcore", "tool_cuttingboard")).orElseThrow();
        helper.assertValueEqual(
                HandCooking.withoutGridDishes(List.of(boardDish, potDish, otherModsDish, boardItself), Set.of(CookingTool.CUTTING_BOARD)),
                List.of(potDish, otherModsDish, boardItself), "recipes left in the grid");
        helper.succeed();
    }

    /** The running game matches the setting: with it off, no dish of a tool that has a station is left in the grid. */
    @GameTest(template = "empty")
    public static void gridMatchesTheSetting(GameTestHelper helper) {
        boolean anyLeft = recipes(helper).stream().anyMatch(recipe -> HandCooking.isGridDish(recipe, HandCooking.TOOLS_WITH_STATIONS));
        helper.assertTrue(Config.CRAFTING_GRID_COOKING.get() || !anyLeft, "dishes with a station should not be in the grid");
        helper.succeed();
    }

    private static Collection<RecipeHolder<?>> recipes(GameTestHelper helper) {
        return helper.getLevel().getRecipeManager().getRecipes();
    }

    /** A made-up dish of the given mod: the tool and an apple. */
    private static RecipeHolder<?> dish(String modId, CookingTool tool) {
        return new RecipeHolder<>(ResourceLocation.fromNamespaceAndPath(modId, "test_dish"),
                new ShapelessRecipe("", CraftingBookCategory.MISC, new ItemStack(Items.APPLE),
                        NonNullList.of(Ingredient.EMPTY, Ingredient.of(tool.tag()), Ingredient.of(Items.APPLE))));
    }
}
