package io.github.reiko45.reikoscooking.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikoscooking.board.CuttingBoardBlockEntity;
import io.github.reiko45.reikoscooking.cooking.PlacedToolBlock;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.registry.ModTags;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.renderer.entity.ItemRenderer;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;

/** Draws what lies on a cutting board: a bun being sliced, or a dish being stacked with the top of its bun beside it. */
public class CuttingBoardRenderer implements BlockEntityRenderer<CuttingBoardBlockEntity> {
    private static final float PIXEL = 1.0F / 16.0F;
    /** The top of the board. */
    private static final float BOARD_TOP = 1.02F * PIXEL;
    private static final float BUN_BOTTOM_HEIGHT = 1.3F * PIXEL;
    private static final float SAUCE_HEIGHT = 0.3F * PIXEL;
    private static final float ITEM_HEIGHT = 0.6F * PIXEL;
    /** How far to each side of the middle the two halves of a sliced bun lie. */
    private static final float APART = 3.0F * PIXEL;
    /** The middle of the board without its hand hole. */
    private static final float MIDDLE = -1.0F * PIXEL;

    private final ItemRenderer itemRenderer;

    public CuttingBoardRenderer(BlockEntityRendererProvider.Context context) {
        this.itemRenderer = context.getItemRenderer();
    }

    @Override
    public void render(CuttingBoardBlockEntity board, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        List<ItemStack> items = board.items();
        if (items.isEmpty()) {
            return;
        }
        pose.pushPose();
        pose.translate(0.5F, BOARD_TOP, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - board.getBlockState().getValue(PlacedToolBlock.FACING).toYRot()));
        pose.translate(MIDDLE, 0.0F, 0.0F);
        boolean sliced = items.getFirst().is(ModRegistries.SLICED_BUN);
        if (sliced && !board.isFinished()) {
            // The top half waits beside the stack, cut side up.
            pose.pushPose();
            pose.translate(APART, 2.95F * PIXEL, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(180.0F));
            FoodModels.draw(FoodModels.BUN_TOP, pose, buffers, light, overlay);
            pose.popPose();
            pose.translate(-APART, 0.0F, 0.0F);
        }
        for (ItemStack item : items) {
            pose.translate(0.0F, drawLayer(board, item, pose, buffers, light, overlay), 0.0F);
        }
        if (sliced && board.isFinished()) {
            FoodModels.draw(FoodModels.BUN_TOP, pose, buffers, light, overlay);
        }
        pose.popPose();
    }

    /** Draws one layer standing on the pose's origin, and returns how high it is. */
    private float drawLayer(CuttingBoardBlockEntity board, ItemStack item, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (item.is(ModRegistries.SLICED_BUN)) {
            FoodModels.draw(FoodModels.BUN_BOTTOM, pose, buffers, light, overlay);
            return BUN_BOTTOM_HEIGHT;
        }
        if (item.is(ModRegistries.BURGER_PATTY)) {
            pose.pushPose();
            pose.translate(0.0F, SkilletRenderer.HALF_PATTY, 0.0F);
            SkilletRenderer.drawPatty(PattyColors.DONE, PattyColors.DONE, pose, buffers, light, overlay);
            pose.popPose();
            return 2.0F * SkilletRenderer.HALF_PATTY;
        }
        if (item.is(ModTags.CONDIMENTS)) {
            FoodModels.draw(FoodModels.SAUCE, sauceColor(item), pose, buffers, light, overlay);
            return SAUCE_HEIGHT;
        }
        if (board.slicing().filter(recipe -> recipe.result().is(ModRegistries.SLICED_BUN)).isPresent()) {
            // Whole: the halves come apart a little with each stroke of the knife.
            FoodModels.draw(FoodModels.BUN_BOTTOM, pose, buffers, light, overlay);
            pose.pushPose();
            pose.translate(board.cuts() * 0.25F * PIXEL, BUN_BOTTOM_HEIGHT + board.cuts() * 0.12F * PIXEL, 0.0F);
            FoodModels.draw(FoodModels.BUN_TOP, pose, buffers, light, overlay);
            pose.popPose();
            return BUN_BOTTOM_HEIGHT;
        }
        pose.pushPose();
        pose.translate(0.0F, ITEM_HEIGHT / 2.0F, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.scale(0.45F, 0.45F, 0.45F);
        itemRenderer.renderStatic(item, ItemDisplayContext.FIXED, light, overlay, pose, buffers, board.getLevel(), 0);
        pose.popPose();
        return ITEM_HEIGHT;
    }

    private static int sauceColor(ItemStack sauce) {
        String name = BuiltInRegistries.ITEM.getKey(sauce.getItem()).getPath();
        if (name.contains("mayo")) {
            return 0xFFF4EBC8;
        }
        if (name.contains("mustard")) {
            return 0xFFE0AC24;
        }
        return name.contains("soy") ? 0xFF3A2014 : 0xFFB8281C;
    }
}
