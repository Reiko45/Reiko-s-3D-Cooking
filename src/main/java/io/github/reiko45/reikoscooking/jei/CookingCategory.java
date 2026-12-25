package io.github.reiko45.reikoscooking.jei;

import io.github.reiko45.reikoscooking.cooking.CookingTool;
import mezz.jei.api.gui.builder.IRecipeLayoutBuilder;
import mezz.jei.api.gui.drawable.IDrawable;
import mezz.jei.api.gui.ingredient.IRecipeSlotsView;
import mezz.jei.api.gui.widgets.IRecipeExtrasBuilder;
import mezz.jei.api.helpers.IGuiHelper;
import mezz.jei.api.recipe.IFocusGroup;
import mezz.jei.api.recipe.RecipeType;
import mezz.jei.api.recipe.category.AbstractRecipeCategory;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.crafting.Ingredient;

/** The page of one cooking tool in Just Enough Items: up to eight ingredients, the dish and what to do. */
final class CookingCategory extends AbstractRecipeCategory<CookingPage> {
    private static final int SLOT = 18;
    private static final int COLUMNS = 4;
    private static final int WIDTH = 142;
    private static final int TEXT_TOP = 2 * SLOT + 4;
    private static final int TEXT_HEIGHT = 20;

    private final CookingTool tool;
    private final IDrawable arrow;

    CookingCategory(CookingTool tool, RecipeType<CookingPage> type, IGuiHelper gui) {
        super(type, Component.translatable("block.reikoscooking." + tool.getSerializedName()),
                gui.createDrawableItemStack(Ingredient.of(tool.tag()).getItems()[0]), WIDTH, TEXT_TOP + TEXT_HEIGHT);
        this.tool = tool;
        this.arrow = gui.getRecipeArrow();
    }

    @Override
    public void setRecipe(IRecipeLayoutBuilder builder, CookingPage page, IFocusGroup focuses) {
        // Fewer than five ingredients stand in the middle.
        int top = page.ingredients().size() > COLUMNS ? 1 : 1 + SLOT / 2;
        for (int i = 0; i < page.ingredients().size(); i++) {
            builder.addInputSlot(1 + SLOT * (i % COLUMNS), top + SLOT * (i / COLUMNS)).setStandardSlotBackground().addIngredients(page.ingredients().get(i));
        }
        builder.addOutputSlot(WIDTH - SLOT - 4, 1 + SLOT / 2).setOutputSlotBackground().addItemStack(page.result());
    }

    @Override
    public void createRecipeExtras(IRecipeExtrasBuilder builder, CookingPage page, IFocusGroup focuses) {
        builder.addText(Component.translatable("reikoscooking.jei." + tool.getSerializedName()), WIDTH, TEXT_HEIGHT).setPosition(0, TEXT_TOP)
                .setColor(0xFF606060);
    }

    @Override
    public void draw(CookingPage page, IRecipeSlotsView slots, GuiGraphics graphics, double mouseX, double mouseY) {
        arrow.draw(graphics, COLUMNS * SLOT + 8, 1 + SLOT / 2);
    }

    @Override
    public ResourceLocation getRegistryName(CookingPage page) {
        return page.id();
    }
}
