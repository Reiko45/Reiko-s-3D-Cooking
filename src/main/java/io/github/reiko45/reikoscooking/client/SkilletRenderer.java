package io.github.reiko45.reikoscooking.client;

import static io.github.reiko45.reikoscooking.client.FoodModels.PIXEL;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikoscooking.cooking.Meat;
import io.github.reiko45.reikoscooking.skillet.Frying;
import io.github.reiko45.reikoscooking.skillet.SkilletBlockEntity;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Draws what's frying in a skillet, each side in the colour it has cooked to, and its turn through the air when it's flipped. */
public class SkilletRenderer implements BlockEntityRenderer<SkilletBlockEntity> {
    /** The metal the food lies on. */
    private static final float FLOOR = 1.05F * PIXEL;
    /** How thick half a patty is. */
    static final float HALF_PATTY = 0.9F * PIXEL;
    private static final float FLIP_HEIGHT = 0.4F;

    public SkilletRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SkilletBlockEntity skillet, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        List<ItemStack> items = skillet.items();
        if (items.isEmpty()) {
            return;
        }
        Frying frying = skillet.frying().orElse(null);
        // 0 as the flip starts, 1 once the food lies still.
        float landed = 1.0F - Math.max(0.0F, skillet.flipTicks() - partialTick) / SkilletBlockEntity.FLIP_TICKS;
        pose.pushPose();
        FoodModels.center(pose, skillet.getBlockState());
        pose.translate(0.0F, FLOOR, 0.0F);
        Meat patty = items.size() == 1 && frying != null ? Meat.ofGround(items.getFirst()).orElse(null) : null;
        if (patty != null) {
            toss(landed, 1.0F, HALF_PATTY, pose);
            drawPatty(FoodColors.patty(patty, skillet.cookedAbove(), frying), FoodColors.patty(patty, skillet.cookedBelow(), frying),
                    pose, buffers, light, overlay);
        } else {
            float size = items.size() == 1 ? 0.45F : 0.34F;
            // In the air, first the side that was up can be seen, then the one that was down.
            int above = frying == null ? FoodModels.WHITE
                    : FoodColors.browning(landed < 0.5F ? skillet.cookedBelow() : skillet.cookedAbove(), frying.sideTime(), frying.burnTime());
            for (int i = 0; i < items.size(); i++) {
                pose.pushPose();
                LaidItems.spread(i, items.size(), 2.5F * PIXEL, size, pose);
                toss(landed, 0.8F + 0.1F * (i % 4), LaidItems.thickness(size) / 2.0F, pose);
                pose.translate(0.0F, -LaidItems.thickness(size) / 2.0F, 0.0F);
                LaidItems.draw(items.get(i), size, above, pose, buffers, light, overlay);
                pose.popPose();
            }
        }
        pose.popPose();
    }

    /** Moves the pose to the middle of something {@code half} high on each side, as it turns over in the air. */
    private static void toss(float landed, float height, float half, PoseStack pose) {
        pose.translate(0.0F, half + Mth.sin(landed * Mth.PI) * FLIP_HEIGHT * height, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(180.0F * (1.0F - landed)));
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
