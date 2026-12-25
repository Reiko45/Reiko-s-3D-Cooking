package io.github.reiko45.reikoscooking.client;

import static io.github.reiko45.reikoscooking.client.FoodModels.PIXEL;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.simmer.SimmerBlock;
import io.github.reiko45.reikoscooking.simmer.SimmerBlockEntity;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;

/** Draws what's in a pot or a saucepan: the broth, in the colour of its ingredients, those bobbing in it, and the spoon. */
public class SimmerRenderer implements BlockEntityRenderer<SimmerBlockEntity> {
    private static final int WATER = 0xFFA8C8D8;

    public SimmerRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(SimmerBlockEntity pot, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        List<ItemStack> items = pot.items();
        if (items.isEmpty() || pot.getLevel() == null) {
            return;
        }
        boolean deep = pot.kind() == CookingTool.POT;
        float radius = (deep ? 4.7F : 4.1F) * PIXEL;
        float full = (deep ? 6.0F : 3.7F) * PIXEL;
        float surface = full * (0.45F + 0.55F * Math.min(1.0F, items.size() / 5.0F));
        boolean simmering = pot.getBlockState().getValue(SimmerBlock.COOKING);
        float time = pot.getLevel().getGameTime() % 72000 + partialTick;
        // How far round the spoon has gone, slowing down at the end.
        float left = Math.max(0.0F, pot.stirTicks() - partialTick) / SimmerBlockEntity.STIR_TICKS;
        float stirred = 360.0F * (1.0F - left * left);

        pose.pushPose();
        FoodModels.center(pose, pot.getBlockState());
        FoodModels.drawFilling(brothColor(pot), surface, radius, pose, buffers, light, overlay);
        if (pot.isFinished() && !pot.isBurnt() && !LaidItems.showsIngredients(pot.dish())) {
            pose.translate(0.0F, surface + 0.05F * PIXEL, 0.0F);
            LaidItems.draw(pot.dish(), 0.38F, FoodModels.WHITE, pose, buffers, light, overlay);
        } else {
            int tint = pot.isBurnt() ? FoodColors.BURNT : FoodModels.WHITE;
            for (int i = 0; i < items.size(); i++) {
                pose.pushPose();
                pose.mulPose(Axis.YP.rotationDegrees(-stirred));
                // They sink in as they cook, and bob while it's simmering.
                float bob = simmering ? Mth.sin(time * 0.25F + i * 2.1F) * 0.25F : 0.0F;
                pose.translate(0.0F, surface + (bob - 0.1F - 0.15F * pot.progress()) * PIXEL, 0.0F);
                LaidItems.spread(i, items.size(), radius * 0.5F, 0.26F, pose);
                LaidItems.draw(pot.progress() > 0.5F ? FoodColors.cooked(items.get(i)) : items.get(i), 0.26F, tint, pose, buffers, light, overlay);
                pose.popPose();
            }
        }
        if (!pot.isFinished()) {
            pose.pushPose();
            pose.mulPose(Axis.YP.rotationDegrees(-35.0F - stirred));
            pose.translate(radius * 0.45F, 0.7F * PIXEL, 0.0F);
            pose.mulPose(Axis.ZP.rotationDegrees(-16.0F));
            FoodModels.draw(FoodModels.SPOON, pose, buffers, light, overlay);
            pose.popPose();
        }
        pose.popPose();
    }

    /** Water that takes on the colour of what's in it, and of the dish as it comes together. */
    private static int brothColor(SimmerBlockEntity pot) {
        if (pot.isBurnt()) {
            return FoodColors.BURNT;
        }
        int raw = FastColor.ARGB32.lerp(0.45F, WATER, FoodColors.mix(pot.items()));
        return pot.recipe().map(recipe -> FastColor.ARGB32.lerp(pot.progress(), raw,
                FastColor.ARGB32.lerp(0.5F, FoodColors.mix(pot.items()), FoodColors.of(recipe.result())))).orElse(raw);
    }
}
