package io.github.reiko45.reikoscooking.client;

import static io.github.reiko45.reikoscooking.client.FoodModels.PIXEL;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikoscooking.bakeware.PanContents;
import io.github.reiko45.reikoscooking.bakeware.Shaping;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.stove.StoveBlock;
import io.github.reiko45.reikoscooking.stove.StoveBlockEntity;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;

/** Draws the baking dish or tin in a stove's oven, behind the window in its door. */
public class StoveRenderer implements BlockEntityRenderer<StoveBlockEntity> {
    /** The bottom of the oven. */
    private static final float OVEN_FLOOR = 6.05F * PIXEL;

    public StoveRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(StoveBlockEntity stove, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack pan = stove.pan();
        if (pan.isEmpty()) {
            return;
        }
        CookingTool tin = stove.tin();
        PanContents contents = pan.getOrDefault(ModRegistries.PAN_CONTENTS, PanContents.EMPTY);
        int inOven = stove.getBlockState().getValue(StoveBlock.LIT) ? LightTexture.pack(13, 0) : light;
        // Clients don't hear about every tick, but do hear when it's done and when it's burnt.
        ItemStack dish = stove.getLevel() == null ? ItemStack.EMPTY : contents.bakedFor(tin, stove.baked(), stove.getLevel()).dishStack();
        float scale = tin == CookingTool.BAKING_SHEET || tin == CookingTool.PIZZA_PAN || tin == CookingTool.MUFFIN_TIN ? 0.52F : 0.6F;
        pose.pushPose();
        FoodModels.center(pose, stove.getBlockState());
        pose.translate(0.0F, OVEN_FLOOR, -2.0F * PIXEL);
        pose.scale(scale, scale, scale);
        FoodModels.draw(FoodModels.TINS.get(tin), pose, buffers, inOven, overlay);
        if (tin == CookingTool.BAKEWARE) {
            // Tipped towards the window, or the walls of the dish would hide it, and small enough not to poke through them.
            pose.translate(0.0F, 1.9F * PIXEL, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(-14.0F));
            pose.scale(0.8F, 0.8F, 0.8F);
        }
        new BakewareRenderer.Food(tin, contents.itemList(), dish, Shaping.of(tin).strokes(), stove.baked(), pose, buffers, inOven, overlay).draw();
        pose.popPose();
    }
}
