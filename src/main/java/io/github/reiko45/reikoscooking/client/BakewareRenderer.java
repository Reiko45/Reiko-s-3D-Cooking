package io.github.reiko45.reikoscooking.client;

import static io.github.reiko45.reikoscooking.client.FoodModels.PIXEL;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikoscooking.bakeware.BakewareBlockEntity;
import io.github.reiko45.reikoscooking.bakeware.PanContents;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.world.item.ItemStack;

/** Draws what's in a baking dish, browned by how long it has baked. */
public class BakewareRenderer implements BlockEntityRenderer<BakewareBlockEntity> {
    public BakewareRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(BakewareBlockEntity pan, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        FoodModels.center(pose, pan.getBlockState());
        drawContents(pan.items(), pan.dish(), pan.baked(), pose, buffers, light, overlay);
        pose.popPose();
    }

    /** Draws what's in a baking dish that stands on the pose's origin. */
    static void drawContents(List<ItemStack> items, ItemStack dish, int baked, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (items.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.0F, 1.0F * PIXEL, 0.0F);
        if (!dish.isEmpty() && baked < PanContents.BURN_TICKS && !LaidItems.showsIngredients(dish)) {
            LaidItems.draw(dish, 0.5F, FoodModels.WHITE, pose, buffers, light, overlay);
        } else {
            int tint = FoodColors.browning(baked, PanContents.BAKE_TICKS, PanContents.BURN_TICKS);
            pose.scale(1.35F, 1.0F, 1.0F); // the dish is longer than it is wide
            for (int i = 0; i < items.size(); i++) {
                pose.pushPose();
                LaidItems.spread(i, items.size(), 2.0F * PIXEL, 0.3F, pose);
                LaidItems.draw(items.get(i), 0.3F, tint, pose, buffers, light, overlay);
                pose.popPose();
            }
        }
        pose.popPose();
    }
}
