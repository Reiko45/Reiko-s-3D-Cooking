package io.github.reiko45.reikoscooking.client;

import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.client.event.EntityRenderersEvent;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.entity.player.ItemTooltipEvent;

/** Registers what the client draws for this mod, and the hints on HarvestCraft's tools. */
public final class CookingClient {
    private CookingClient() {
    }

    public static void register(IEventBus modEventBus) {
        modEventBus.addListener(FoodModels::register);
        modEventBus.addListener(CookingClient::registerRenderers);
        NeoForge.EVENT_BUS.addListener(CookingClient::addToolHints);
    }

    private static void registerRenderers(EntityRenderersEvent.RegisterRenderers event) {
        event.registerBlockEntityRenderer(ModRegistries.CUTTING_BOARD_BLOCK_ENTITY.get(), CuttingBoardRenderer::new);
        event.registerBlockEntityRenderer(ModRegistries.SKILLET_BLOCK_ENTITY.get(), SkilletRenderer::new);
    }

    private static void addToolHints(ItemTooltipEvent event) {
        if (event.getItemStack().is(CookingTool.CUTTING_BOARD.tag())) {
            event.getToolTip().add(Component.translatable("block.reikoscooking.cutting_board.hint").withStyle(ChatFormatting.GRAY));
        } else if (event.getItemStack().is(CookingTool.SKILLET.tag())) {
            event.getToolTip().add(Component.translatable("block.reikoscooking.skillet.hint").withStyle(ChatFormatting.GRAY));
        }
    }
}
