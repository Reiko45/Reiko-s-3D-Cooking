package io.github.reiko45.reikoscooking.client;

import static io.github.reiko45.reikoscooking.client.FoodModels.PIXEL;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikoscooking.bakeware.PanContents;
import io.github.reiko45.reikoscooking.bakeware.Shaping;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.OvenHeat;
import io.github.reiko45.reikoscooking.stove.StoveBlock;
import io.github.reiko45.reikoscooking.stove.StoveBlockEntity;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Draws what's in a stove's oven, behind the window in its door, and what the oven's knob and its thermometer point at. */
public class StoveRenderer implements BlockEntityRenderer<StoveBlockEntity> {
    /** The top of each of the oven's racks. */
    private static final float UPPER_RACK = 8.52F;
    private static final float LOWER_RACK = 5.27F;
    /** How far the knob's settings are apart, and how far the thermometer's needle goes to each side, in degrees. */
    private static final float SETTING = 60.0F;
    private static final float NEEDLE = 130.0F;
    /** The highest temperature on the thermometer. */
    private static final float HOTTEST = 500.0F;

    public StoveRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(StoveBlockEntity stove, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        int inFront = stove.getLevel() == null ? light
                : LevelRenderer.getLightColor(stove.getLevel(), stove.getBlockPos().relative(stove.getBlockState().getValue(StoveBlock.FACING)));
        int inOven = stove.getBlockState().getValue(StoveBlock.LIT) ? LightTexture.pack(13, 0) : inFront;
        pose.pushPose();
        FoodModels.center(pose, stove.getBlockState());
        drawRack(stove.upperRack(), UPPER_RACK, stove, pose, buffers, inOven, overlay);
        drawRack(stove.lowerRack(), LOWER_RACK, stove, pose, buffers, inOven, overlay);
        drawPointer(FoodModels.OVEN_KNOB, -4.2F, SETTING * (stove.heat().ordinal() - (OvenHeat.values().length - 1) / 2.0F), pose, buffers, inFront, overlay);
        float warmth = (stove.temperature() - StoveBlockEntity.ROOM_TEMPERATURE) / (HOTTEST - StoveBlockEntity.ROOM_TEMPERATURE);
        drawPointer(FoodModels.OVEN_NEEDLE, 0.0F, NEEDLE * (2.0F * Mth.clamp(warmth, 0.0F, 1.0F) - 1.0F), pose, buffers, inFront, overlay);
        pose.popPose();
    }

    /** Draws something that turns on the panel over the oven, {@code x} pixels from its middle. At 0 degrees it points up, and more turns it clockwise. */
    private static void drawPointer(ModelResourceLocation model, float x, float degrees, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(x * PIXEL, 13.0F * PIXEL, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(degrees));
        FoodModels.draw(model, pose, buffers, light, overlay);
        pose.popPose();
    }

    private static void drawRack(StoveBlockEntity.Rack rack, float height, StoveBlockEntity stove, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        if (rack.isEmpty() || stove.getLevel() == null) {
            return;
        }
        CookingTool tin = rack.tin();
        PanContents contents = rack.contents();
        ItemStack dish = contents.bakedTo(rack.baked(), tin, stove.getLevel()).dishStack();
        pose.pushPose();
        pose.translate(0.0F, height * PIXEL, -2.6F * PIXEL);
        pose.scale(0.52F, 0.52F, 0.52F);
        FoodModels.draw(FoodModels.TINS.get(tin), pose, buffers, light, overlay);
        if (tin == CookingTool.BAKEWARE) {
            // Tipped towards the window, or the walls of the dish would hide it, and small enough not to poke through them.
            pose.translate(0.0F, 1.9F * PIXEL, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(-14.0F));
            pose.scale(0.8F, 0.8F, 0.8F);
        }
        new BakewareRenderer.Food(tin, contents.itemList(), dish, Shaping.of(tin).strokes(), rack.baked(), pose, buffers, light, overlay).draw();
        pose.popPose();
    }
}
