package io.github.reiko45.reikoscooking.client;

import static io.github.reiko45.reikoscooking.client.FoodModels.PIXEL;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikoscooking.dough.Dough;
import io.github.reiko45.reikoscooking.dough.MixingBowlBlockEntity;
import io.github.reiko45.reikoscooking.dough.RollingPinBlockEntity;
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
        if (tool instanceof MixingBowlBlockEntity bowl && bowl.holdsDough()) {
            drawRisingDough(bowl, pose, buffers, light, overlay);
            pose.popPose();
            return;
        }
        if (tool instanceof RollingPinBlockEntity mat && Dough.isByHand() && !mat.items().isEmpty() && mat.items().stream().allMatch(Dough::is)) {
            drawDoughOnMat(mat, stroke, showDish, pose, buffers, light, overlay);
            pose.popPose();
            return;
        }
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

    /** Dough in a bowl gets wider and higher as it rises, until it stands above the rim. If it's left too long it sags. */
    private static void drawRisingDough(MixingBowlBlockEntity bowl, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        List<ItemStack> dough = bowl.contents();
        Dough.Look look = Dough.look(dough.getFirst());
        float size = 0.8F + 0.2F * Math.min(1.0F, (dough.size() - 1) / 5.0F);
        float risen = look == Dough.Look.RISEN ? 1.0F : bowl.holdsRisingDough() ? bowl.rising().progress() : 0.0F;
        float width = look == Dough.Look.SAGGED ? 1.05F : size * (0.74F + 0.31F * risen);
        float height = look == Dough.Look.SAGGED ? 0.5F : size * (0.62F + 0.88F * risen);
        pose.translate(0.0F, 0.9F * PIXEL, 0.0F);
        if (look == Dough.Look.ROUGH) {
            pose.scale(1.2F * size, 1.1F * size, 1.2F * size);
            FoodModels.draw(FoodModels.DOUGH_ROUGH, FoodColors.dough(0.0F), pose, buffers, light, overlay);
        } else {
            pose.scale(width, height, width);
            FoodModels.draw(FoodModels.DOUGH_DOME, FoodColors.dough(0.0F), pose, buffers, light, overlay);
        }
    }

    /** Dough is pushed out and folded back, a quarter turn further each time, then rolled out flat and cut into strips. */
    private static void drawDoughOnMat(RollingPinBlockEntity mat, float stroke, boolean showDish, PoseStack pose, MultiBufferSource buffers, int light,
            int overlay) {
        int color = FoodColors.dough(0.0F);
        RollingPinBlockEntity.Step step = mat.step();
        int worked = mat.worked();
        float lumps = (float) Math.cbrt(mat.items().size());
        // The last stroke of a step is still to be seen when the next step has come.
        boolean rolling = !mat.isFinished() && (step == RollingPinBlockEntity.Step.ROLL && worked > 0 || mat.isJustRolled() && worked == 0);
        pose.pushPose();
        pose.translate(0.0F, 0.25F * PIXEL, 0.0F);
        if (showDish) {
            LaidItems.draw(mat.dish(), 0.45F, FoodModels.WHITE, pose, buffers, light, overlay);
        } else if (step == RollingPinBlockEntity.Step.CUT) {
            float size = 0.72F + 0.09F * lumps;
            pose.scale(size, 1.0F, size);
            FoodModels.draw(worked == 0 ? FoodModels.DOUGH_SHEET : FoodModels.DOUGH_CUT.get(Math.min(worked, FoodModels.DOUGH_CUT.size()) - 1),
                    color, pose, buffers, light, overlay);
        } else if (rolling) {
            float flat = (worked - 1 + stroke) / RollingPinBlockEntity.Step.ROLL.strokes();
            float size = (0.45F + 0.55F * flat) * (0.72F + 0.09F * lumps);
            pose.scale(size, 1.0F + 4.0F * (1.0F - flat) * (1.0F - flat), size);
            FoodModels.draw(FoodModels.DOUGH_SHEET, color, pose, buffers, light, overlay);
        } else {
            boolean kneading = step == RollingPinBlockEntity.Step.KNEAD;
            float push = Mth.sin(stroke * Mth.PI);
            float size = 0.55F + 0.35F * lumps;
            pose.translate(0.0F, 0.0F, -0.9F * push * PIXEL);
            pose.scale(size * (1.0F - 0.08F * push), size * (1.0F - 0.38F * push), size * (1.0F + 0.42F * push));
            pose.mulPose(Axis.YP.rotationDegrees(90.0F * (worked - 1 + Mth.clamp(2.0F * stroke - 1.0F, 0.0F, 1.0F))));
            FoodModels.draw(kneading && worked < RollingPinBlockEntity.Step.KNEAD.strokes() / 2 ? FoodModels.DOUGH_ROUGH : FoodModels.DOUGH_BALL,
                    color, pose, buffers, light, overlay);
        }
        pose.popPose();
        drawPin(rolling ? Mth.sin(stroke * Mth.PI) : 0.0F, pose, buffers, light, overlay);
    }

    /** The ingredients turn with the whisk and sink into what they're becoming. */
    private static void drawBowl(HandToolBlockEntity tool, float stroke, float work, boolean showDish, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        List<ItemStack> items = tool.items();
        float turned = 360.0F * stroke;
        float surface = 2.2F + 0.25F * Math.min(items.size(), 5);
        boolean isDough = showDish && Dough.isByHand() && Dough.is(tool.dish());
        if (isDough) { // it has come together
            pose.pushPose();
            pose.translate(-0.4F * PIXEL, 0.9F * PIXEL, 0.0F);
            pose.scale(1.2F, 1.1F, 1.2F);
            FoodModels.draw(FoodModels.DOUGH_ROUGH, FoodColors.dough(0.0F), pose, buffers, light, overlay);
            pose.popPose();
        } else if (work > 0.0F) {
            FoodModels.drawFilling(FoodColors.mix(items), surface * PIXEL, 4.05F * PIXEL, pose, buffers, light, overlay);
        }
        if (isDough) {
            // That was it.
        } else if (showDish && !LaidItems.showsIngredients(tool.dish())) {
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
        drawPin(forward, pose, buffers, light, overlay);
    }

    /** The rolling pin, from the front of the mat at 0 to the back at 1. */
    private static void drawPin(float forward, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.translate(0.0F, 1.35F * PIXEL, (4.6F - 8.6F * forward) * PIXEL);
        pose.mulPose(Axis.XP.rotationDegrees(-360.0F * forward));
        pose.translate(0.0F, -8.0F * PIXEL, 0.0F);
        FoodModels.draw(FoodModels.ROLLING_PIN, pose, buffers, light, overlay);
    }
}
