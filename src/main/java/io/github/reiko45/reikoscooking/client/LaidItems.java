package io.github.reiko45.reikoscooking.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.mojang.math.Axis;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemDisplayContext;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.client.model.pipeline.VertexConsumerWrapper;

/** Draws items lying flat, for food that has no model of its own yet. */
final class LaidItems {
    private LaidItems() {
    }

    /** How thick an item is that's drawn {@code size} blocks wide. */
    static float thickness(float size) {
        return size / 16.0F;
    }

    /** Draws an item lying on the pose's origin, {@code size} blocks wide and tinted with {@code tint}. */
    static void draw(ItemStack stack, float size, int tint, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.0F, thickness(size) / 2.0F, 0.0F);
        pose.mulPose(Axis.XP.rotationDegrees(90.0F));
        pose.scale(size, size, size);
        MultiBufferSource tinted = tint == FoodModels.WHITE ? buffers : type -> new Tinting(buffers.getBuffer(type), tint);
        Minecraft minecraft = Minecraft.getInstance();
        minecraft.getItemRenderer().renderStatic(stack, ItemDisplayContext.FIXED, light, overlay, pose, tinted, minecraft.level, 0);
        pose.popPose();
    }

    /** Moves the pose to where the item number {@code index} of {@code count} lies: around the middle, each a little higher than the last. */
    static void spread(int index, int count, float radius, float size, PoseStack pose) {
        if (count > 1) {
            float angle = Mth.TWO_PI * index / count + 0.5F;
            pose.translate(Mth.cos(angle) * radius, index * thickness(size) * 0.35F, Mth.sin(angle) * radius);
        }
        pose.mulPose(Axis.YP.rotationDegrees(index * 67.0F));
    }

    /** Whether a finished dish is shown as what's in it rather than on its plate: players' own dishes look like what they put in. */
    static boolean showsIngredients(ItemStack dish) {
        return dish.has(ModRegistries.CUSTOM_DISH);
    }

    /** Draws items lying around the pose's origin. */
    static void drawAll(List<ItemStack> stacks, float radius, float size, int tint, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        for (int i = 0; i < stacks.size(); i++) {
            pose.pushPose();
            spread(i, stacks.size(), radius, size, pose);
            draw(stacks.get(i), size, tint, pose, buffers, light, overlay);
            pose.popPose();
        }
    }

    /** Multiplies everything's colour. */
    private static final class Tinting extends VertexConsumerWrapper {
        private final int tint;

        private Tinting(VertexConsumer parent, int tint) {
            super(parent);
            this.tint = tint;
        }

        @Override
        public VertexConsumer setColor(int red, int green, int blue, int alpha) {
            return super.setColor(red * FastColor.ARGB32.red(tint) / 255, green * FastColor.ARGB32.green(tint) / 255,
                    blue * FastColor.ARGB32.blue(tint) / 255, alpha);
        }
    }
}
