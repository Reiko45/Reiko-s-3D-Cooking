package io.github.reiko45.reikoscooking.client;

import static io.github.reiko45.reikoscooking.client.FoodModels.PIXEL;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikoscooking.handtool.HandToolBlockEntity;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Draws what's in a mixing bowl, juicer or mortar or under a rolling pin, and the stroke that works it. */
public class HandToolRenderer implements BlockEntityRenderer<HandToolBlockEntity> {
    public HandToolRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(HandToolBlockEntity tool, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        // 0 as a stroke starts, 1 once it's over.
        float stroke = 1.0F - Math.max(0.0F, tool.strokeTicks() - partialTick) / HandToolBlockEntity.STROKE_TICKS;
        // How far the work has come, from 0 to 1.
        float work = tool.isFinished() ? 1.0F : (float) tool.strokes() / tool.strokesNeeded();
        boolean showDish = tool.isFinished() && stroke >= 1.0F;
        pose.pushPose();
        FoodModels.center(pose, tool.getBlockState());
        switch (tool.kind()) {
            case MIXING_BOWL -> drawBowl(tool, stroke, work, showDish, pose, buffers, light, overlay);
            case GRINDER -> drawMortar(tool, stroke, work, showDish, pose, buffers, light, overlay);
            case JUICER -> drawJuicer(tool, stroke, work, showDish, pose, buffers, light, overlay);
            default -> drawRollingPin(tool, stroke, work, showDish, pose, buffers, light, overlay);
        }
        pose.popPose();
    }

    private static void drawDish(HandToolBlockEntity tool, float height, float size, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.0F, height * PIXEL, 0.0F);
        LaidItems.draw(tool.dish(), size, FoodModels.WHITE, pose, buffers, light, overlay);
        pose.popPose();
    }

    /** The ingredients turn with the whisk and sink into what they're becoming. */
    private static void drawBowl(HandToolBlockEntity tool, float stroke, float work, boolean showDish, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        List<ItemStack> items = tool.items();
        float turned = 360.0F * stroke;
        float surface = 2.2F + 0.25F * Math.min(items.size(), 5);
        if (work > 0.0F) {
            FoodModels.drawFilling(FoodColors.mix(items), surface * PIXEL, 4.05F * PIXEL, pose, buffers, light, overlay);
        }
        if (showDish && !LaidItems.showsIngredients(tool.dish())) {
            drawDish(tool, surface + 0.05F, 0.36F, pose, buffers, light, overlay);
        } else if (!items.isEmpty()) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-turned));
            pose.translate(0.0F, (surface + 0.1F - 0.5F * work) * PIXEL, 0.0F);
            LaidItems.drawAll(items, 2.2F * PIXEL, 0.27F, FoodModels.WHITE, pose, buffers, light, overlay);
            pose.popPose();
        }
        pose.mulPose(Axis.YP.rotationDegrees(-40.0F - turned));
        pose.translate(1.6F * PIXEL, 1.0F * PIXEL, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(-32.0F));
        FoodModels.draw(FoodModels.WHISK, pose, buffers, light, overlay);
    }

    private static void drawMortar(HandToolBlockEntity tool, float stroke, float work, boolean showDish, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        List<ItemStack> items = tool.items();
        if (work > 0.0F) {
            FoodModels.drawFilling(FoodColors.mix(items), (1.6F + 1.2F * work) * PIXEL, 3.3F * PIXEL, pose, buffers, light, overlay);
        }
        if (showDish) {
            if (!LaidItems.showsIngredients(tool.dish())) { // what has been ground up is all there is to see
                drawDish(tool, 2.85F, 0.3F, pose, buffers, light, overlay);
            }
        } else if (!items.isEmpty()) {
            pose.pushPose();
            pose.translate(0.0F, 2.6F * PIXEL, 0.0F);
            LaidItems.drawAll(items, 1.4F * PIXEL, 0.25F * (1.0F - 0.4F * work), FoodModels.WHITE, pose, buffers, light, overlay);
            pose.popPose();
        }
        // Down hard, then once round the bottom.
        pose.mulPose(Axis.YP.rotationDegrees(-50.0F - 360.0F * stroke));
        pose.translate(1.0F * PIXEL, (1.5F + 1.6F * Math.max(0.0F, 0.3F - stroke)) * PIXEL, 0.0F);
        pose.mulPose(Axis.ZP.rotationDegrees(-22.0F));
        FoodModels.draw(FoodModels.PESTLE, pose, buffers, light, overlay);
    }

    /** One ingredient at a time is pressed onto the cone and twisted, while the others wait around it. */
    private static void drawJuicer(HandToolBlockEntity tool, float stroke, float work, boolean showDish, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        List<ItemStack> items = tool.items();
        if (work > 0.0F) {
            FoodModels.drawFilling(FoodColors.mix(items), (0.8F + 1.2F * work) * PIXEL, 4.4F * PIXEL, pose, buffers, light, overlay);
        }
        if (showDish) {
            drawDish(tool, 4.3F, 0.34F, pose, buffers, light, overlay);
            return;
        }
        int pressed = items.isEmpty() ? 0 : Math.max(0, tool.strokes() - (stroke < 1.0F ? 1 : 0)) % items.size();
        for (int i = 0; i < items.size(); i++) {
            pose.pushPose();
            if (i == pressed) {
                pose.translate(0.0F, (4.1F - 1.1F * Mth.sin(stroke * Mth.PI)) * PIXEL, 0.0F);
                pose.mulPose(Axis.YP.rotationDegrees(120.0F * Mth.sin(stroke * Mth.PI)));
                LaidItems.draw(items.get(i), 0.32F, FoodModels.WHITE, pose, buffers, light, overlay);
            } else {
                pose.translate(0.0F, (0.85F + 1.2F * work) * PIXEL, 0.0F);
                LaidItems.spread(i, items.size(), 3.4F * PIXEL, 0.2F, pose);
                LaidItems.draw(items.get(i), 0.2F, FoodModels.WHITE, pose, buffers, light, overlay);
            }
            pose.popPose();
        }
    }

    /** The pin rolls to the front and back, and what's under it gets wider and flatter. */
    private static void drawRollingPin(HandToolBlockEntity tool, float stroke, float work, boolean showDish, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        List<ItemStack> items = tool.items();
        float forward = Mth.sin(stroke * Mth.PI);
        if (showDish) {
            drawDish(tool, 0.3F, 0.45F, pose, buffers, light, overlay);
        } else if (!items.isEmpty()) {
            pose.pushPose();
            pose.translate(0.0F, 0.3F * PIXEL, 0.0F);
            pose.scale(1.0F + 0.25F * work, 1.0F - 0.6F * work, 1.0F + 0.5F * work);
            LaidItems.drawAll(items, 2.6F * PIXEL, items.size() == 1 ? 0.4F : 0.32F, FoodModels.WHITE, pose, buffers, light, overlay);
            pose.popPose();
        }
        pose.translate(0.0F, 1.35F * PIXEL, (4.6F - 8.6F * forward) * PIXEL);
        pose.mulPose(Axis.XP.rotationDegrees(-360.0F * forward));
        pose.translate(0.0F, -8.0F * PIXEL, 0.0F);
        FoodModels.draw(FoodModels.ROLLING_PIN, pose, buffers, light, overlay);
    }
}
