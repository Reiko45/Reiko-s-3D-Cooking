package io.github.reiko45.reikoscooking.gametest;

import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.HandCooking;
import java.util.List;
import java.util.Set;
import net.minecraft.core.NonNullList;
import net.minecraft.core.RegistryAccess;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.CraftingBookCategory;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.ShapelessRecipe;
import net.neoforged.fml.ModList;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for which dishes leave the crafting grid. Run with {@code ./gradlew runGameTestServer}. */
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
            helper.assertTrue(helper.getLevel().getRecipeManager().getRecipes().stream()
                            .filter(recipe -> recipe.id().getNamespace().equals("pamhc2foodcore"))
                            .anyMatch(recipe -> CookingTool.of(recipe.value()).filter(tool::equals).isPresent()),
                    tool + " should be used by at least one dish");
        }
        helper.succeed();
    }

    /** Only HarvestCraft's own recipes, with a cooking tool, for a dish that's made by hand, count. */
    @GameTest(template = "empty")
    public static void onlyHandMadeDishesLeaveTheGrid(GameTestHelper helper) {
        RegistryAccess registries = helper.getLevel().registryAccess();
        Set<Item> dishes = Set.of(Items.COOKED_BEEF);
        Ingredient tool = Ingredient.of(CookingTool.SKILLET.tag());
        helper.assertTrue(HandCooking.isGridDish(recipe("pamhc2foodextended", tool, Items.COOKED_BEEF), dishes, registries),
                "a hand-made dish should leave the grid");
        helper.assertFalse(HandCooking.isGridDish(recipe("pamhc2foodextended", tool, Items.COOKED_COD), dishes, registries),
                "a dish that can't be made by hand should stay");
        helper.assertFalse(HandCooking.isGridDish(recipe("reikosfarming", tool, Items.COOKED_BEEF), dishes, registries),
                "another mod's recipe should stay");
        helper.assertFalse(HandCooking.isGridDish(recipe("pamhc2foodcore", Ingredient.of(Items.STICK), Items.COOKED_BEEF), dishes, registries),
                "a recipe without a cooking tool should stay");
        helper.succeed();
    }

    /** In the running game the hamburger has left the grid (unless the setting puts it back) and the rest has not. */
    @GameTest(template = "empty")
    public static void theHamburgerLeftTheGrid(GameTestHelper helper) {
        helper.assertValueEqual(has(helper, "basichamburgeritem"), Config.CRAFTING_GRID_COOKING.get(), "hamburger in the grid");
        helper.assertTrue(has(helper, "friedeggitem"), "the fried egg should still be in the grid");
        helper.assertTrue(has(helper, "tool_skillet"), "the skillet itself should still be craftable");
        helper.succeed();
    }

    private static boolean has(GameTestHelper helper, String foodCoreRecipe) {
        return helper.getLevel().getRecipeManager().byKey(ResourceLocation.fromNamespaceAndPath("pamhc2foodcore", foodCoreRecipe)).isPresent();
    }

    private static RecipeHolder<?> recipe(String modId, Ingredient ingredient, Item result) {
        return new RecipeHolder<>(ResourceLocation.fromNamespaceAndPath(modId, "test_dish"), new ShapelessRecipe("",
                CraftingBookCategory.MISC, new ItemStack(result), NonNullList.of(Ingredient.EMPTY, ingredient, Ingredient.of(Items.APPLE))));
    }
}
