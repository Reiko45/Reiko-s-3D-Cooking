package io.github.reiko45.reikoscooking.gametest;

import static io.github.reiko45.reikoscooking.gametest.Kitchen.BASE;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.TOP;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.PlacedToolBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.CraftingInput;
import net.minecraft.world.item.crafting.CraftingRecipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.ShapedRecipe;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Tests for the cooking tools as items. Run with {@code ./gradlew runGameTestServer}. */
@GameTestHolder(ReikosCooking.MOD_ID)
@PrefixGameTestTemplate(false)
public final class ToolTests {
    private ToolTests() {
    }

    /** Each tool has a recipe that no other mod's gets in the way of, and HarvestCraft's own can't be made any more. */
    @GameTest(template = "empty")
    public static void toolsAreCrafted(GameTestHelper helper) {
        RecipeManager recipes = helper.getLevel().getRecipeManager();
        for (CookingTool tool : CookingTool.values()) {
            RecipeHolder<?> holder = recipes.byKey(ReikosCooking.id(tool.getSerializedName())).orElseThrow();
            if (!(holder.value() instanceof ShapedRecipe recipe)) {
                helper.fail(tool + " should have a shaped recipe");
                return;
            }
            CraftingInput grid = CraftingInput.of(recipe.getWidth(), recipe.getHeight(), recipe.getIngredients().stream()
                    .map(ingredient -> ingredient.isEmpty() ? ItemStack.EMPTY : ingredient.getItems()[0].copy()).toList());
            List<RecipeHolder<CraftingRecipe>> found = recipes.getRecipesFor(RecipeType.CRAFTING, grid, helper.getLevel());
            helper.assertTrue(found.size() == 1, tool + " should be all that its ingredients make, not " + found);
            helper.assertTrue(found.getFirst().value().assemble(grid, helper.getLevel().registryAccess()).is(tool.item()), "the recipe should make " + tool);
        }
        helper.assertFalse(recipes.getRecipes().stream().anyMatch(recipe -> CookingTool.ofHarvestCraft(
                recipe.value().getResultItem(helper.getLevel().registryAccess())).isPresent()), "HarvestCraft's tools shouldn't have recipes");
        helper.succeed();
    }

    /** Dishes accept every tool by its tag, and crafting with one gives it back. */
    @GameTest(template = "empty")
    public static void toolsStandInForHarvestCrafts(GameTestHelper helper) {
        for (CookingTool tool : CookingTool.values()) {
            ItemStack stack = new ItemStack(tool.item());
            helper.assertTrue(stack.is(tool.tag()), tool + " should be in the tag for it");
            helper.assertTrue(stack.getCraftingRemainingItem().is(tool.item()), tool + " shouldn't be used up");
            helper.assertValueEqual(BuiltInRegistries.ITEM.stream().map(ItemStack::new).filter(item -> CookingTool.ofHarvestCraft(item).equals(
                    CookingTool.of(stack))).count(), tool.isTin() && tool != CookingTool.BAKEWARE ? 0L : 1L, "HarvestCraft tools that became a " + tool);
        }
        helper.succeed();
    }

    /** One of HarvestCraft's tools, from before this mod had its own, turns into this mod's when it's set down. */
    @GameTest(template = "empty")
    public static void harvestCraftsToolsAreReplaced(GameTestHelper helper) {
        for (Item item : BuiltInRegistries.ITEM) {
            CookingTool.ofHarvestCraft(new ItemStack(item)).ifPresent(tool -> {
                ItemStack old = new ItemStack(item);
                old.set(DataComponents.CUSTOM_NAME, Component.literal("Reiko's"));
                helper.setBlock(TOP, Blocks.AIR);
                helper.setBlock(BASE, Blocks.STONE);
                Kitchen.click(helper, helper.makeMockPlayer(GameType.SURVIVAL), BASE, old);
                helper.assertBlockPresent(ModRegistries.TOOLS.get(tool).get(), TOP);
                ItemStack placed = helper.<PlacedToolBlockEntity>getBlockEntity(TOP).tool();
                helper.assertTrue(placed.is(tool.item()) && placed.getHoverName().getString().equals("Reiko's"),
                        tool + " should have become this mod's, with the name it had, not " + placed);
            });
        }
        helper.succeed();
    }
}
