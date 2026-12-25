package io.github.reiko45.reikoscooking.client;

import io.github.reiko45.reikoscooking.cooking.Meat;
import io.github.reiko45.reikoscooking.skillet.Frying;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.FastColor;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The colours of food: what it looks like as it cooks, and what it colours a soup, a batter or a sauce. */
final class FoodColors {
    private static final int BROWNED = 0xFFC48A52;
    private static final int DARK = 0xFF6E4326;
    static final int BURNT = 0xFF241C19;
    /** The average colour of each item's picture. */
    private static final Map<Item, Integer> AVERAGES = new HashMap<>();

    /** The colours of a ground meat, raw and cooked through. */
    record MeatColors(int raw, int done) {
    }

    private FoodColors() {
    }

    /** Forgets the colours of items, for when their pictures have changed. */
    static void forget() {
        AVERAGES.clear();
    }

    /** The average colour of the item's picture. */
    static int of(ItemStack stack) {
        return AVERAGES.computeIfAbsent(stack.getItem(), item -> average(Minecraft.getInstance().getItemRenderer()
                .getModel(stack, null, null, 0).getParticleIcon()));
    }

    private static int average(TextureAtlasSprite sprite) {
        long red = 0;
        long green = 0;
        long blue = 0;
        int count = 0;
        for (int x = 0; x < sprite.contents().width(); x++) {
            for (int y = 0; y < sprite.contents().height(); y++) {
                int pixel = sprite.getPixelRGBA(0, x, y); // ABGR, despite the name
                if (FastColor.ABGR32.alpha(pixel) > 127) {
                    red += FastColor.ABGR32.red(pixel);
                    green += FastColor.ABGR32.green(pixel);
                    blue += FastColor.ABGR32.blue(pixel);
                    count++;
                }
            }
        }
        return count == 0 ? FoodModels.WHITE : FastColor.ARGB32.color(255, (int) (red / count), (int) (green / count), (int) (blue / count));
    }

    /** The colour of all of {@code stacks} mixed together. */
    static int mix(List<ItemStack> stacks) {
        int red = 0;
        int green = 0;
        int blue = 0;
        for (ItemStack stack : stacks) {
            int color = of(stack);
            red += FastColor.ARGB32.red(color);
            green += FastColor.ARGB32.green(color);
            blue += FastColor.ARGB32.blue(color);
        }
        int count = Math.max(1, stacks.size());
        return FastColor.ARGB32.color(255, red / count, green / count, blue / count);
    }

    /** The tint of something in a pan or in the oven: none, then browned at {@code done}, darker, and black at {@code burnt}. */
    static int browning(float cooked, float done, float burnt) {
        return ramp(cooked, done, burnt, FoodModels.WHITE, 0xFFF0D8B0, BROWNED, DARK);
    }

    static MeatColors of(Meat meat) {
        return switch (meat) {
            case BEEF -> new MeatColors(0xFFD4706A, 0xFF8A5230);
            case PORK -> new MeatColors(0xFFEFA9A0, 0xFFB47C4C);
            case CHICKEN -> new MeatColors(0xFFF2C9B4, 0xFFCB9656);
            case FISH -> new MeatColors(0xFFEAC4B0, 0xFFD2A262);
            case MUTTON -> new MeatColors(0xFFC8605A, 0xFF7E4A2C);
            case RABBIT -> new MeatColors(0xFFE6A898, 0xFFA87246);
        };
    }

    /** The colour of one side of a patty that has been on the heat for {@code cooked} ticks: raw, greyish, brown, dark brown and black. */
    static int patty(Meat meat, float cooked, Frying frying) {
        MeatColors colors = of(meat);
        int grey = FastColor.ARGB32.lerp(0.35F, FastColor.ARGB32.lerp(0.5F, colors.raw(), colors.done()), 0xFFB0A090);
        return ramp(cooked, frying.sideTime(), frying.burnTime(), colors.raw(), grey, colors.done(), 0xFF4E2E1C);
    }

    private static int ramp(float cooked, float done, float burnt, int raw, int halfDone, int doneColor, int darkColor) {
        float dark = (done + burnt) / 2.0F;
        if (cooked < done / 2.0F) {
            return FastColor.ARGB32.lerp(cooked / (done / 2.0F), raw, halfDone);
        }
        if (cooked < done) {
            return FastColor.ARGB32.lerp((cooked - done / 2.0F) / (done / 2.0F), halfDone, doneColor);
        }
        if (cooked < dark) {
            return FastColor.ARGB32.lerp((cooked - done) / (dark - done), doneColor, darkColor);
        }
        return FastColor.ARGB32.lerp(Math.min(1.0F, (cooked - dark) / (burnt - dark)), darkColor, BURNT);
    }

    /** The colour of a sauce when it's spread. */
    static int sauce(ItemStack sauce) {
        String name = BuiltInRegistries.ITEM.getKey(sauce.getItem()).getPath();
        return name.contains("mayo") ? 0xFFF4EBC8
                : name.contains("mustard") ? 0xFFE0AC24
                : name.contains("ketchup") ? 0xFFB8281C
                : of(sauce);
    }
}
