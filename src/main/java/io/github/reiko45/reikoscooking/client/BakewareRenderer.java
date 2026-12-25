package io.github.reiko45.reikoscooking.client;

import static io.github.reiko45.reikoscooking.client.FoodModels.PIXEL;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikoscooking.bakeware.Baked;
import io.github.reiko45.reikoscooking.bakeware.BakewareBlockEntity;
import io.github.reiko45.reikoscooking.bakeware.Shaping;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.custom.DishKind;
import io.github.reiko45.reikoscooking.prep.Prepping;
import io.github.reiko45.reikoscooking.registry.ModTags;
import java.util.List;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.blockentity.BlockEntityRenderer;
import net.minecraft.client.renderer.blockentity.BlockEntityRendererProvider;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** Draws what's in a baking dish or a tin: how far it has been shaped, risen and browned. */
public class BakewareRenderer implements BlockEntityRenderer<BakewareBlockEntity> {
    /** How many cups a muffin tin has, and how many cookies go on a baking sheet: two rows of three. */
    private static final int PIECES = 6;
    private static final TagKey<Item> CHEESE = ModTags.common("cheese");

    public BakewareRenderer(BlockEntityRendererProvider.Context context) {
    }

    @Override
    public void render(BakewareBlockEntity pan, float partialTick, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        FoodModels.center(pose, pan.getBlockState());
        new Food(pan.kind(), pan.items(), pan.dish(), pan.shaped(), pan.baked(), pose, buffers, light, overlay).draw();
        pose.popPose();
    }

    /**
     * What's in a tin that stands on the pose's origin.
     *
     * @param dish what it has baked into, or empty
     * @param shaped how many of the tin's {@link Shaping}'s strokes have been done
     */
    record Food(CookingTool tin, List<ItemStack> items, ItemStack dish, int shaped, Baked baked, PoseStack pose, MultiBufferSource buffers,
            int light, int overlay) {
        void draw() {
            if (items.isEmpty()) {
                return;
            }
            switch (tin) {
                case PIE_DISH -> drawPie();
                case PIZZA_PAN -> drawPizza();
                case CAKE_TIN -> drawCake();
                case MUFFIN_TIN -> drawMuffins();
                case LOAF_TIN -> drawLoaf();
                case BAKING_SHEET -> drawSheet();
                default -> drawDish();
            }
        }

        private int tint() {
            return FoodColors.browning(baked.crust());
        }

        /** How far it has risen, from 0 to 1. That starts once it's warm, and is over well before it's done. */
        private float rise() {
            return (float) Mth.smoothstep(Mth.clamp((baked.inside() - 0.1F) / 0.55F, 0.0F, 1.0F));
        }

        /** Whether raw meat and such looks cooked by now. */
        private boolean isCooked() {
            return baked.inside() > 0.5F;
        }

        /** Whether it has baked into a dish that's worth showing. */
        private boolean showsDish() {
            return !dish.isEmpty() && !baked.isBurnt();
        }

        /** Draws a model {@code wide} times as wide and {@code high} times as high as it is. */
        private void model(ModelResourceLocation model, int color, float wide, float high) {
            pose.pushPose();
            pose.scale(wide, high, wide);
            model(model, color);
            pose.popPose();
        }

        private void model(ModelResourceLocation model, int color) {
            FoodModels.draw(model, color, pose, buffers, light, overlay);
        }

        /** Whatever is in a baking dish lies next to each other. It's longer than it is wide. */
        private void drawDish() {
            pose.pushPose();
            pose.translate(0.0F, 1.0F * PIXEL, 0.0F);
            if (showsDish() && !LaidItems.showsIngredients(dish)) {
                LaidItems.draw(dish, 0.5F, FoodColors.darkening(baked.crust()), pose, buffers, light, overlay);
            } else {
                pose.scale(1.35F, 1.0F, 1.0F);
                LaidItems.drawAll(items, 2.0F * PIXEL, 0.3F, tint(), pose, buffers, light, overlay);
            }
            pose.popPose();
        }

        private void drawPie() {
            int lining = Shaping.of(tin).lining();
            int crust = FoodColors.dough(baked.crust());
            model(FoodModels.PIE_DOUGH.get(Math.min(shaped, lining)), crust);
            List<ItemStack> filling = filling();
            if (!filling.isEmpty()) {
                float surface = Math.min(1.0F + 0.25F * filling.size(), 2.0F);
                FoodModels.drawFilling(fillingColor(filling), surface * PIXEL, 4.7F * PIXEL, pose, buffers, light, overlay);
                pose.pushPose();
                pose.translate(0.0F, (surface - 0.1F) * PIXEL, 0.0F);
                LaidItems.drawAll(filling, 2.3F * PIXEL, 0.24F, tint(), pose, buffers, light, overlay);
                pose.popPose();
            }
            for (int i = 0; i < shaped - lining; i++) {
                model(FoodModels.PIE_TOP.get(i), crust);
            }
        }

        /** Everything goes all over a pizza, a few pieces of each. The dough puffs up and cheese melts over the sauce as it bakes. */
        private void drawPizza() {
            float puff = 1.0F + 0.35F * rise();
            model(FoodModels.PIZZA_DOUGH.get(shaped), FoodColors.dough(baked.crust()), 1.0F, puff);
            List<ItemStack> toppings = filling();
            if (toppings.isEmpty()) {
                return;
            }
            int sauce = fillingColor(toppings);
            if (rise() > 0.0F && !baked.isBurnt()) {
                List<ItemStack> cheese = toppings.stream().filter(stack -> stack.is(CHEESE)).toList();
                sauce = cheese.isEmpty() ? sauce : FastColor.ARGB32.lerp(0.65F * rise(), sauce, FoodColors.mix(cheese));
                toppings = rise() < 0.5F || cheese.size() == toppings.size() ? toppings : toppings.stream().filter(stack -> !stack.is(CHEESE)).toList();
            }
            FoodModels.drawFilling(sauce, 0.98F * puff * PIXEL, 5.3F * PIXEL, pose, buffers, light, overlay);
            int pieces = Math.max(toppings.size() * 3, 9);
            for (int i = 0; i < pieces; i++) {
                float angle = i * 2.4F; // about the golden angle, which never lines up
                float radius = 4.6F * PIXEL * Mth.sqrt((i + 0.3F) / pieces);
                pose.pushPose();
                pose.translate(Mth.cos(angle) * radius, (0.95F * puff + 0.05F * (i % 4)) * PIXEL, Mth.sin(angle) * radius);
                pose.mulPose(Axis.YP.rotationDegrees(i * 67.0F));
                LaidItems.draw(toppings.get(i % toppings.size()), 0.16F, tint(), pose, buffers, light, overlay);
                pose.popPose();
            }
        }

        /** What went in on top of the dough. */
        private List<ItemStack> filling() {
            return items.subList(1, items.size());
        }

        private int fillingColor(List<ItemStack> filling) {
            return baked.isBurnt() ? FoodColors.BURNT
                    : FoodColors.mix(isCooked() ? filling.stream().map(FoodColors::cooked).toList() : filling);
        }

        /** How far the food has been shaped, from 0 to 1. */
        private float work() {
            return (float) shaped / Shaping.of(tin).topping();
        }

        /** The ingredients as they lie at {@code height}, getting smaller as they go into what's shaped of them. */
        private void drawUnshaped(float height, float radius) {
            float left = 1.0F - work();
            if (left > 0.0F) {
                pose.pushPose();
                pose.translate(0.0F, height * PIXEL, 0.0F);
                LaidItems.drawAll(items, radius * PIXEL, 0.12F + 0.17F * left, FoodModels.WHITE, pose, buffers, light, overlay);
                pose.popPose();
            }
        }

        /** The batter rises into a dome. */
        private void drawCake() {
            int color = FoodColors.sponge(items, baked.crust());
            float surface = 0.7F + 2.1F * work();
            if (shaped > 0 && rise() < 0.5F) {
                FoodModels.drawFilling(color, surface * PIXEL, 4.6F * PIXEL, pose, buffers, light, overlay);
            }
            if (rise() > 0.0F) {
                model(FoodModels.CAKE, color, 1.0F, 0.6F + 0.4F * rise());
            } else {
                drawUnshaped(surface, 2.2F);
            }
        }

        /** The batter rises over the edge of its paper case, and then outwards. */
        private void drawMuffins() {
            int color = FoodColors.sponge(items, baked.crust());
            int filled = PIECES * shaped / Shaping.of(tin).topping();
            for (int i = 0; i < filled; i++) {
                pose.pushPose();
                pose.translate((i % 3 - 1) * 4.4F * PIXEL, 0.0F, (i / 3 - 0.5F) * 4.4F * PIXEL);
                if (rise() < 1.0F) {
                    model(FoodModels.MUFFIN_BATTER, color);
                }
                if (rise() > 0.0F) {
                    model(FoodModels.MUFFIN, color, 0.72F + 0.28F * rise(), 0.55F + 0.45F * rise());
                }
                pose.popPose();
            }
            drawUnshaped(2.4F, 2.2F);
        }

        private void drawLoaf() {
            int color = FoodColors.sponge(items, baked.crust());
            if (rise() > 0.0F) {
                model(FoodModels.LOAF, color, 0.88F + 0.12F * rise(), 0.47F + 0.53F * rise());
                return;
            }
            if (shaped > 0) {
                model(FoodModels.LOAF_DOUGH.get(shaped - 1), color);
            }
            pose.pushPose();
            pose.scale(1.5F, 1.0F, 0.75F);
            drawUnshaped(0.6F + 2.4F * work(), 1.8F);
            pose.popPose();
        }

        /** Cookies in rows, which spread as they bake, or whatever is being roasted spread out over the sheet. */
        private void drawSheet() {
            if (DishKind.baked(tin, Prepping.foods(items)) == DishKind.COOKIE) {
                int color = FoodColors.sponge(items, baked.crust());
                int laid = PIECES * shaped / Shaping.of(tin).topping();
                for (int i = 0; i < laid; i++) {
                    pose.pushPose();
                    pose.translate((i % 3 - 1) * 4.5F * PIXEL, 0.35F * PIXEL, (i / 3 - 0.5F) * 4.6F * PIXEL);
                    if (showsDish()) {
                        pose.mulPose(Axis.YP.rotationDegrees(i * 40.0F));
                        LaidItems.draw(dish, 0.29F, FoodColors.darkening(baked.crust()), pose, buffers, light, overlay);
                    } else if (rise() < 1.0F) {
                        model(FoodModels.COOKIE_DOUGH, color, 1.0F + 0.6F * rise(), 1.0F - 0.55F * rise());
                    } else {
                        model(FoodModels.COOKIE, color);
                    }
                    pose.popPose();
                }
                drawUnshaped(0.4F, 2.0F);
                return;
            }
            // Each of the ingredients is spread out into a few pieces.
            int pieces = Math.max(items.size(), items.size() + shaped * Math.max(2, 5 - items.size()));
            float spread = 0.45F + 0.55F * work();
            for (int i = 0; i < pieces; i++) {
                float angle = i * 2.4F;
                float radius = Mth.sqrt((i + 0.3F) / pieces) * spread;
                pose.pushPose();
                pose.translate(Mth.cos(angle) * radius * 5.6F * PIXEL, (0.35F + 0.08F * (i % 4)) * PIXEL, Mth.sin(angle) * radius * 3.6F * PIXEL);
                pose.mulPose(Axis.YP.rotationDegrees(i * 67.0F));
                ItemStack item = items.get(i % items.size());
                LaidItems.draw(isCooked() ? FoodColors.cooked(item) : item, 0.27F, tint(), pose, buffers, light, overlay);
                pose.popPose();
            }
        }
    }
}
