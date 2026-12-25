package io.github.reiko45.reikoscooking.client;

import io.github.reiko45.reikoscooking.custom.CustomDish;
import io.github.reiko45.reikoscooking.network.WriteCardPayload;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.components.Button;
import net.minecraft.client.gui.components.EditBox;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.CommonComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.network.PacketDistributor;
import org.lwjgl.glfw.GLFW;

/** A ruled card with what's in a dish, and a line to write the dish's name on. */
public class RecipeCardScreen extends Screen {
    private static final int WIDTH = 220;
    private static final int HEIGHT = 122;
    private static final int MARGIN = 10;
    private static final int RULE_TOP = 40;
    private static final int RULE_GAP = 20;
    private static final int COLUMNS = 7;
    private static final int PAPER = 0xFFFBF5E2;
    private static final int EDGE = 0xFFD8CBA6;
    private static final int RED_LINE = 0xFFCE463E;
    private static final int BLUE_LINE = 0xFFB4CCDE;
    private static final int INK = 0xFF4A3F36;

    private final ItemStack stack;
    private final CustomDish dish;
    private final Optional<BlockPos> tool;
    private EditBox name;
    private Button save;

    private RecipeCardScreen(ItemStack stack, CustomDish dish, Optional<BlockPos> tool) {
        super(Component.translatable("reikoscooking.recipe_card.title"));
        this.stack = stack.copyWithCount(1);
        this.dish = dish;
        this.tool = tool;
    }

    /** Asks what to call {@code stack}, a dish of the player's own. */
    static void open(ItemStack stack, Optional<BlockPos> tool) {
        CustomDish dish = stack.get(ModRegistries.CUSTOM_DISH);
        if (dish != null) {
            Minecraft.getInstance().setScreen(new RecipeCardScreen(stack, dish, tool));
        }
    }

    private int left() {
        return (width - WIDTH) / 2;
    }

    private int top() {
        return (height - HEIGHT) / 2 - 14;
    }

    @Override
    protected void init() {
        String written = name == null ? dish.name() : name.getValue();
        name = new EditBox(font, left() + MARGIN, top() + 16, WIDTH - 2 * MARGIN - 40, 18, title);
        name.setMaxLength(CustomDish.MAX_NAME_LENGTH);
        name.setHint(Component.translatable("reikoscooking.recipe_card.name"));
        name.setValue(written);
        name.setResponder(text -> save.active = !text.isBlank());
        addRenderableWidget(name);
        int buttons = top() + HEIGHT + 8;
        save = addRenderableWidget(Button.builder(Component.translatable("reikoscooking.recipe_card.save"), button -> save())
                .bounds(left(), buttons, WIDTH / 2 - 4, 20).build());
        save.active = !written.isBlank();
        addRenderableWidget(Button.builder(CommonComponents.GUI_CANCEL, button -> onClose())
                .bounds(left() + WIDTH / 2 + 4, buttons, WIDTH / 2 - 4, 20).build());
    }

    @Override
    protected void setInitialFocus() {
        setInitialFocus(name);
    }

    private void save() {
        if (save.active) {
            PacketDistributor.sendToServer(new WriteCardPayload(name.getValue().strip(), tool));
            onClose();
        }
    }

    @Override
    public boolean keyPressed(int key, int scanCode, int modifiers) {
        if (key == GLFW.GLFW_KEY_ENTER || key == GLFW.GLFW_KEY_KP_ENTER) {
            save();
            return true;
        }
        return super.keyPressed(key, scanCode, modifiers);
    }

    @Override
    public void renderBackground(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.renderBackground(graphics, mouseX, mouseY, partialTick);
        int left = left();
        int top = top();
        graphics.fill(left - 1, top - 1, left + WIDTH + 1, top + HEIGHT + 1, EDGE);
        graphics.fill(left, top, left + WIDTH, top + HEIGHT, PAPER);
        graphics.fill(left, top + RULE_TOP, left + WIDTH, top + RULE_TOP + 1, RED_LINE);
        for (int y = RULE_TOP + RULE_GAP; y < HEIGHT; y += RULE_GAP) {
            graphics.fill(left, top + y, left + WIDTH, top + y + 1, BLUE_LINE);
        }
    }

    @Override
    public void render(GuiGraphics graphics, int mouseX, int mouseY, float partialTick) {
        super.render(graphics, mouseX, mouseY, partialTick);
        int left = left() + MARGIN;
        int top = top();
        graphics.drawString(font, title, left, top + 5, INK, false);
        graphics.pose().pushPose();
        graphics.pose().translate(left() + WIDTH - MARGIN - 32, top + 4, 0.0F);
        graphics.pose().scale(2.0F, 2.0F, 1.0F);
        graphics.renderItem(stack, 0, 0);
        graphics.pose().popPose();
        graphics.drawString(font, Component.translatable("item.reikoscooking.recipe_card.tool",
                ModRegistries.TOOLS.get(dish.kind().tool()).get().getName()), left, top + RULE_TOP + 8, INK, false);
        List<ItemStack> ingredients = dish.stacks();
        ItemStack pointedAt = ItemStack.EMPTY;
        for (int i = 0; i < ingredients.size(); i++) {
            int x = left + i % COLUMNS * 28;
            int y = top + RULE_TOP + RULE_GAP + 3 + i / COLUMNS * RULE_GAP;
            graphics.renderItem(ingredients.get(i), x, y);
            graphics.renderItemDecorations(font, ingredients.get(i), x, y);
            if (mouseX >= x && mouseX < x + 16 && mouseY >= y && mouseY < y + 16) {
                pointedAt = ingredients.get(i);
            }
        }
        if (!pointedAt.isEmpty()) {
            graphics.renderTooltip(font, pointedAt, mouseX, mouseY);
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }
}
