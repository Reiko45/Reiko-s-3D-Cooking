package io.github.reiko45.reikoscooking.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikoscooking.cooking.FryingRecipe;
import io.github.reiko45.reikoscooking.cooking.PlacedToolBlock;
import io.github.reiko45.reikoscooking.registry.ModTags;
import io.github.reiko45.reikoscooking.skillet.SkilletBlockEntity;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;

/** Draws what's frying in a skillet, each side in the colour it has cooked to, and its turn through the air when it's flipped. */
public class SkilletRenderer implements BlockEntityRenderer<SkilletBlockEntity> {
    /** The metal the food lies on. */
    private static final float FLOOR = 1.05F / 16.0F;
    /** How thick half a patty is. */
    static final float HALF_PATTY = 0.9F / 16.0F;
    private static final float FLIP_HEIGHT = 0.4F;

    private final ItemRenderer itemRenderer;

    public SkilletRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(SkilletBlockEntity skillet, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        FryingRecipe recipe = skillet.recipeFor(skillet.food()).orElse(null);
        if (recipe == null) {
            return;
        }
        // 0 as the flip starts, 1 once the food lies still.
        float landed = 1.0F - Math.max(0.0F, skillet.flipTicks() - partialTick) / SkilletBlockEntity.FLIP_TICKS;
        pose.pushPose();
        pose.translate(0.5F, FLOOR + HALF_PATTY + Mth.sin(landed * Mth.PI) * FLIP_HEIGHT, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(-skillet.getBlockState().getValue(PlacedToolBlock.FACING).toYRot()));
        pose.mulPose(Axis.XP.rotationDegrees(180.0F * (1.0F - landed)));
        if (skillet.food().is(ModTags.GROUND_BEEF)) {
            drawPatty(PattyColors.of(skillet.cookedAbove(), recipe), PattyColors.of(skillet.cookedBelow(), recipe), pose, buffers, light, overlay);
        } else {
            pose.mulPose(Axis.XP.rotationDegrees(90.0F));
            pose.scale(0.45F, 0.45F, 0.45F);
            itemRenderer.renderStatic(skillet.food(), ItemDisplayContext.FIXED, light, overlay, pose, buffers, skillet.getLevel(), 0);
        }
        pose.popPose();
    }

    /** Draws a patty around the pose's origin, with a colour for each side. */
    static void drawPatty(int above, int below, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        FoodModels.draw(FoodModels.PATTY_HALF, above, pose, buffers, light, overlay);
        pose.pushPose();
        pose.mulPose(Axis.XP.rotationDegrees(180.0F));
        FoodModels.draw(FoodModels.PATTY_HALF, below, pose, buffers, light, overlay);
        pose.popPose();
    }
}
