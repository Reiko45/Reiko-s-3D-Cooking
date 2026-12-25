package io.github.reiko45.reikoscooking.client;

import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.bakeware.PanContents;
import io.github.reiko45.reikoscooking.cooking.BakingTime;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishBook;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.ToolPlacing;
import io.github.reiko45.reikoscooking.custom.RecipeCardItem;
import io.github.reiko45.reikoscooking.dough.Dough;
import io.github.reiko45.reikoscooking.prep.PreppedFood;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.item.ItemProperties;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.client.event.ModelEvent;
import net.neoforged.neoforge.client.event.RecipesUpdatedEvent;
import net.neoforged.neoforge.client.event.RegisterColorHandlersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Registers what the client draws for this mod, and the hints on the tools. */
public final class CookingClient {
    private CookingClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(FoodModels::register);
        modEventBus.addListener(CookingClient::registerRenderers);
        modEventBus.addListener((ModelEvent.BakingCompleted event) -> FoodColors.forget());
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) ->
                ModRegistries.CUSTOM_DISHES.values().forEach(dish -> event.register(FoodColors::ofPart, dish)));
        modEventBus.addListener((RegisterColorHandlersEvent.Item event) -> event.register(FoodColors::ofPrepped, ModRegistries.PREPPED_FOOD));
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.register(ModRegistries.PREPPED_FOOD.get(),
                ReikosCooking.id("shape"), (stack, level, entity, seed) -> {
                    PreppedFood prepped = stack.get(ModRegistries.PREPPED);
                    return prepped == null ? 0.0F : prepped.model() / 100.0F;
                })));
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.register(ModRegistries.RECIPE_CARD.get(),
                ReikosCooking.id("written"), (stack, level, entity, seed) -> RecipeCardItem.isBlank(stack) ? 0.0F : 1.0F)));
        // For the models of whatever is dough: which Dough.Look it has, in tenths.
        modEventBus.addListener((FMLClientSetupEvent event) -> event.enqueueWork(() -> ItemProperties.registerGeneric(ReikosCooking.id("dough"),
                (stack, level, entity, seed) -> Dough.look(stack).ordinal() / 10.0F)));
        RecipeCardItem.askForName = RecipeCardScreen::open;
        NeoForge.EVENT_BUS.addListener(CookingClient::addToolHints);
        NeoForge.EVENT_BUS.addListener((RecipesUpdatedEvent event) -> {
            DishBook.reopen();
            FoodColors.forget();
        });
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModRegistries.CUTTING_BOARD_BLOCK_ENTITY.get(), CuttingBoardRenderer::new);
        event.registerBlockEntityRenderer(ModRegistries.SKILLET_BLOCK_ENTITY.get(), SkilletRenderer::new);
        event.registerBlockEntityRenderer(ModRegistries.SIMMER_BLOCK_ENTITY.get(), SimmerRenderer::new);
        event.registerBlockEntityRenderer(ModRegistries.HAND_TOOL_BLOCK_ENTITY.get(), HandToolRenderer::new);
        event.registerBlockEntityRenderer(ModRegistries.BAKEWARE_BLOCK_ENTITY.get(), BakewareRenderer::new);
        event.registerBlockEntityRenderer(ModRegistries.STOVE_BLOCK_ENTITY.get(), StoveRenderer::new);
    }

    /** At what heat and for how long, or only for how long if players have turned temperatures off. */
    public static Component howToBake(BakingTime time, boolean brief) {
        return Config.OVEN_TEMPERATURES.get()
                ? Component.translatable("reikoscooking.bake_at" + (brief ? ".brief" : ""), time.heat().text(), time.seconds())
                : Component.translatable("reikoscooking.bake_for", time.seconds());
    }

    private static void addToolHints(ItemTooltipEvent event) {
        ItemStack stack = event.getItemStack();
        if (Dough.isByHand() && Dough.is(stack)) {
            event.getToolTip().add(Dough.use(stack).copy().withStyle(ChatFormatting.GRAY));
        }
        if (!ToolPlacing.isPlaceable(stack)) {
            return;
        }
        CookingTool.of(stack).ifPresent(tool -> event.getToolTip().add(
                Component.translatable("block.reikoscooking." + tool.getSerializedName() + ".hint").withStyle(ChatFormatting.GRAY)));
        PanContents contents = stack.get(ModRegistries.PAN_CONTENTS);
        if (contents != null) {
            ItemStack dish = contents.dishStack();
            List<ItemStack> inside = dish.isEmpty() ? contents.itemList() : List.of(dish);
            event.getToolTip().add(Component.translatable("block.reikoscooking.bakeware.holds",
                    ComponentUtils.formatList(inside, ItemStack::getHoverName)).withStyle(ChatFormatting.GOLD));
            Level level = Minecraft.getInstance().level;
            if (dish.isEmpty() && level != null) {
                contents.recipe(CookingTool.of(stack).orElse(CookingTool.BAKEWARE), level).flatMap(DishRecipe::baking)
                        .ifPresent(time -> event.getToolTip().add(howToBake(time, false).copy().withStyle(ChatFormatting.GOLD)));
            }
        }
    }
}
