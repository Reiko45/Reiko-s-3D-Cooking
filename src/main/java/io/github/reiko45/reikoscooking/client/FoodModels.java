package io.github.reiko45.reikoscooking.client;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.math.Axis;
import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.cooking.PlacedToolBlock;
import java.util.ArrayList;
import java.util.List;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.Sheets;
import net.minecraft.client.resources.model.ModelResourceLocation;
import net.minecraft.util.FastColor;
import net.minecraft.world.level.block.state.BlockState;
import net.neoforged.neoforge.client.event.ModelEvent;

/** The models of food as it lies on or in a cooking tool, and of the utensils that move. Each stands on y = 0, in the middle of its block. */
public final class FoodModels {
    /** One pixel of a block, in blocks. */
    static final float PIXEL = 1.0F / 16.0F;
    static final int WHITE = 0xFFFFFFFF;

    private static final List<ModelResourceLocation> ALL = new ArrayList<>();

    // The textures of the ones marked "grey" are, so that they can be coloured.
    public static final ModelResourceLocation BUN_BOTTOM = model("food/bun_bottom");
    public static final ModelResourceLocation BUN_TOP = model("food/bun_top");
    /** Grey. Half of a patty, split across its thickness. */
    public static final ModelResourceLocation PATTY_HALF = model("food/patty_half");
    /** Grey. A spread of sauce. */
    public static final ModelResourceLocation SAUCE = model("food/sauce");
    public static final ModelResourceLocation CHEESE = model("food/cheese");
    /** Grey. */
    public static final ModelResourceLocation LETTUCE = model("food/lettuce");
    /** Grey. Three round slices of some vegetable. */
    public static final ModelResourceLocation SLICES = model("food/slices");
    public static final ModelResourceLocation BACON = model("food/bacon");
    /** Grey. The surface of whatever fills a pot or a bowl, 8 pixels across. */
    public static final ModelResourceLocation FILLING = model("food/filling");

    public static final ModelResourceLocation SPOON = model("utensil/spoon");
    public static final ModelResourceLocation WHISK = model("utensil/whisk");
    public static final ModelResourceLocation PESTLE = model("utensil/pestle");
    public static final ModelResourceLocation ROLLING_PIN = model("utensil/rolling_pin");
    /** The baking dish, as it's seen in the oven. */
    public static final ModelResourceLocation BAKEWARE = model("block/bakeware");

    private FoodModels() {
    }

    private static ModelResourceLocation model(String path) {
        ModelResourceLocation model = ModelResourceLocation.standalone(ReikosCooking.id(path));
        ALL.add(model);
        return model;
    }

    static void register(ModelEvent.RegisterAdditional event) {
        ALL.forEach(event::register);
    }

    /** Moves the pose's origin to the middle of the bottom of a tool, turned to where the tool faces. */
    static void center(PoseStack pose, BlockState state) {
        pose.translate(0.5F, 0.0F, 0.5F);
        pose.mulPose(Axis.YP.rotationDegrees(180.0F - state.getValue(PlacedToolBlock.FACING).toYRot()));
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
        draw(model, WHITE, pose, buffers, light, overlay);
    }

    /** Draws the surface of a filling at {@code height}, {@code radius} wide. */
    static void drawFilling(int color, float height, float radius, PoseStack pose, MultiBufferSource buffers, int light, int overlay) {
        pose.pushPose();
        pose.translate(0.0F, height, 0.0F);
        pose.scale(radius / (4.0F * PIXEL), 1.0F, radius / (4.0F * PIXEL));
        draw(FILLING, color, pose, buffers, light, overlay);
        pose.popPose();
    }
}
