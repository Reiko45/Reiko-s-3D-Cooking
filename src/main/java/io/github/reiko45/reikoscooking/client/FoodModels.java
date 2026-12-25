package io.github.reiko45.reikoscooking.client;

import com.mojang.blaze3d.vertex.PoseStack;
import io.github.reiko45.reikoscooking.ReikosCooking;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.FastColor;
import net.neoforged.neoforge.client.event.ModelEvent;

/** The models of food as it lies on a board or in a skillet. Each stands on y = 0, in the middle of its block. */
public final class FoodModels {
    private static final List<ModelResourceLocation> ALL = new ArrayList<>();

    public static final ModelResourceLocation BUN_BOTTOM = model("bun_bottom");
    public static final ModelResourceLocation BUN_TOP = model("bun_top");
    /** Half of a patty, split across its thickness. Its texture is grey, to be coloured by how cooked it is. */
    public static final ModelResourceLocation PATTY_HALF = model("patty_half");
    /** A spread of sauce. Its texture is grey too. */
    public static final ModelResourceLocation SAUCE = model("sauce");

    private FoodModels() {
    }

    private static ModelResourceLocation model(String name) {
        ModelResourceLocation model = ModelResourceLocation.standalone(ReikosCooking.id("food/" + name));
        ALL.add(model);
        return model;
    }

    static void register(ModelEvent.RegisterAdditional event) {
        ALL.forEach(event::register);
    }

    /** Draws a model with its middle at the pose's origin, its grey parts coloured with {@code color}. */
    static void draw(ModelResourceLocation model, int color, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        Minecraft minecraft = Minecraft.getInstance();
        pose.pushPose();
        pose.translate(-0.5F, 0.0F, -0.5F);
        minecraft.getBlockRenderer().getModelRenderer().renderModel(pose.last(), buffers.getBuffer(Sheets.cutoutBlockSheet()), null,
                minecraft.getModelManager().getModel(model), FastColor.ARGB32.red(color) / 255.0F, FastColor.ARGB32.green(color) / 255.0F,
                FastColor.ARGB32.blue(color) / 255.0F, light, overlay);
        pose.popPose();
    }

    static void draw(ModelResourceLocation model, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        draw(model, 0xFFFFFFFF, pose, buffers, light, overlay);
    }
}
