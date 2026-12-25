package io.github.reiko45.reikoscooking.client;

import static io.github.reiko45.reikoscooking.client.FoodModels.PIXEL;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikoscooking.board.CuttingBoardBlockEntity;
import io.github.reiko45.reikoscooking.cooking.Meat;
import io.github.reiko45.reikoscooking.prep.Prepping;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.registry.ModTags;
import java.util.List;
import java.util.Map;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/**
 * Draws what lies on a cutting board: a bun being sliced, a dish being stacked with the top of its bun beside it, or
 * ingredients to chop.
 */
public class CuttingBoardRenderer implements BlockEntityRenderer<CuttingBoardBlockEntity> {
    /** The top of the board. */
    private static final float BOARD_TOP = 1.02F * PIXEL;
    private static final float BUN_BOTTOM_HEIGHT = 1.3F * PIXEL;
    private static final float ITEM_SIZE = 0.45F;
    /** How far to each side of the middle the two halves of a sliced bun lie. */
    private static final float APART = 3.0F * PIXEL;
    /** The middle of the board without its hand hole. */
    private static final float MIDDLE = -1.0F * PIXEL;

    /** How one layer of a stacked dish looks, and how high it is in pixels. */
    private record Layer(ModelResourceLocation model, int color, float height) {
    }

    /** Layers with a model, besides patties and sauces. The first tag that fits counts. */
    private static final List<Map.Entry<TagKey<Item>, Layer>> LAYERS = List.of(
            Map.entry(ModTags.common("cheese"), new Layer(FoodModels.CHEESE, FoodModels.WHITE, 0.35F)),
            Map.entry(ModTags.common("cookedpork"), new Layer(FoodModels.BACON, FoodModels.WHITE, 0.45F)),
            Map.entry(ModTags.common("crops/tomato"), new Layer(FoodModels.SLICES, 0xFFD23A28, 0.4F)),
            Map.entry(ModTags.common("crops/onion"), new Layer(FoodModels.SLICES, 0xFFF0E2EC, 0.4F)),
            Map.entry(ModTags.common("mushrooms"), new Layer(FoodModels.SLICES, 0xFFC8A888, 0.4F)),
            Map.entry(ModTags.common("leafyvegetables"), new Layer(FoodModels.LETTUCE, 0xFF7CBF3E, 0.4F)),
            Map.entry(ModTags.common("crops/lettuce"), new Layer(FoodModels.LETTUCE, 0xFF7CBF3E, 0.4F)));

    public CuttingBoardRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(CuttingBoardBlockEntity board, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        List<ItemStack> items = board.items();
        if (items.isEmpty()) {
            return;
        }
        pose.pushPose();
        FoodModels.center(pose, board.getBlockState());
        pose.translate(MIDDLE, BOARD_TOP, 0.0F);
        if (items.getFirst().is(ModRegistries.SLICED_BUN)) {
            drawStack(board, items, pose, buffers, light, overlay);
        } else if (board.slicing().filter(recipe -> recipe.result().is(ModRegistries.SLICED_BUN)).isPresent()) {
            // Whole: the halves come apart a little with each stroke of the knife.
            FoodModels.draw(FoodModels.BUN_BOTTOM, pose, buffers, light, overlay);
            pose.translate(board.cuts() * 0.25F * PIXEL, BUN_BOTTOM_HEIGHT + board.cuts() * 0.12F * PIXEL, 0.0F);
            FoodModels.draw(FoodModels.BUN_TOP, pose, buffers, light, overlay);
        } else if (board.isFinished()) {
            LaidItems.draw(board.dish(), ITEM_SIZE, FoodModels.WHITE, pose, buffers, light, overlay);
        } else {
            LaidItems.drawAll(board.shownItems(), 3.0F * PIXEL, items.size() == 1 ? ITEM_SIZE : 0.36F, FoodModels.WHITE, pose, buffers, light, overlay);
        }
        pose.popPose();
    }

    private static void drawStack(CuttingBoardBlockEntity board, List<ItemStack> items, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        if (!board.isFinished()) {
            // The top half waits beside the stack, cut side up.
            pose.pushPose();
            pose.translate(APART, 2.95F * PIXEL, 0.0F);
            pose.mulPose(Axis.XP.rotationDegrees(180.0F));
            FoodModels.draw(FoodModels.BUN_TOP, pose, buffers, light, overlay);
            pose.popPose();
            pose.translate(-APART, 0.0F, 0.0F);
        }
        FoodModels.draw(FoodModels.BUN_BOTTOM, pose, buffers, light, overlay);
        pose.translate(0.0F, BUN_BOTTOM_HEIGHT, 0.0F);
        for (int i = 1; i < items.size(); i++) {
            pose.translate(0.0F, drawLayer(items.get(i), pose, buffers, light, overlay), 0.0F);
            pose.mulPose(Axis.YP.rotationDegrees(30.0F)); // so corners don't line up
        }
        if (board.isFinished()) {
            FoodModels.draw(FoodModels.BUN_TOP, pose, buffers, light, overlay);
        }
    }

    /** Draws one layer standing on the pose's origin, and returns how high it is. */
    private static float drawLayer(ItemStack stack, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        ItemStack item = Prepping.food(stack);
        for (Meat meat : Meat.values()) {
            if (item.is(ModRegistries.PATTIES.get(meat))) {
                return drawPattyLayer(FoodColors.of(meat).done(), pose, buffers, light, overlay);
            }
        }
        if (item.is(ModTags.common("cookedbeef"))) {
            return drawPattyLayer(0xFF7A4830, pose, buffers, light, overlay);
        }
        if (item.is(ModTags.CONDIMENTS)) {
            FoodModels.draw(FoodModels.SAUCE, FoodColors.sauce(item), pose, buffers, light, overlay);
            return 0.3F * PIXEL;
        }
        for (Map.Entry<TagKey<Item>, Layer> entry : LAYERS) {
            if (item.is(entry.getKey())) {
                Layer layer = entry.getValue();
                FoodModels.draw(layer.model(), layer.color(), pose, buffers, light, overlay);
                return layer.height() * PIXEL;
            }
        }
        LaidItems.draw(stack, ITEM_SIZE, FoodModels.WHITE, pose, buffers, light, overlay);
        return LaidItems.thickness(ITEM_SIZE);
    }

    private static float drawPattyLayer(int color, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.0F, SkilletRenderer.HALF_PATTY, 0.0F);
        SkilletRenderer.drawPatty(color, color, pose, buffers, light, overlay);
        pose.popPose();
        return 2.0F * SkilletRenderer.HALF_PATTY;
    }
}
