package io.github.reiko45.reikoscooking.skillet;

import io.github.reiko45.reikoscooking.cooking.FryingRecipe;
import java.util.Locale;
import net.minecraft.network.chat.Component;

/** How far one side of something in a skillet has cooked. */
public enum Doneness {
    RAW, BROWNING, DONE, DARK, BURNT;

    public static Doneness of(int cooked, FryingRecipe recipe) {
        if (cooked >= recipe.burnTime()) {
            return BURNT;
        }
        if (cooked >= (recipe.sideTime() + recipe.burnTime()) / 2) {
            return DARK;
        }
        if (cooked >= recipe.sideTime()) {
            return DONE;
        }
        return cooked >= recipe.sideTime() / 2 ? BROWNING : RAW;
    }

    /** What a cook would say about a side that looks like this. */
    public Component description() {
        return Component.translatable("block.reikoscooking.skillet.side." + name().toLowerCase(Locale.ROOT));
    }
}
