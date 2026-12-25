package io.github.reiko45.reikoscooking.client;

import io.github.reiko45.reikoscooking.cooking.FryingRecipe;
import net.minecraft.util.FastColor;

/** The colour of ground meat as it fries: pink, then grey-brown, brown, dark brown and black. */
final class PattyColors {
    private static final int RAW = 0xFFD4706A;
    private static final int GREY = 0xFFB08468;
    static final int DONE = 0xFF8A5230;
    private static final int DARK = 0xFF4E2E1C;
    private static final int BURNT = 0xFF1E1816;

    private PattyColors() {
    }

    /** The colour of a side that has been on the heat for {@code cooked} ticks. */
    static int of(float cooked, FryingRecipe recipe) {
        float done = recipe.sideTime();
        float burnt = recipe.burnTime();
        float dark = (done + burnt) / 2.0F;
        if (cooked < done / 2.0F) {
            return FastColor.ARGB32.lerp(cooked / (done / 2.0F), RAW, GREY);
        }
        if (cooked < done) {
            return FastColor.ARGB32.lerp((cooked - done / 2.0F) / (done / 2.0F), GREY, DONE);
        }
        if (cooked < dark) {
            return FastColor.ARGB32.lerp((cooked - done) / (dark - done), DONE, DARK);
        }
        return FastColor.ARGB32.lerp(Math.min(1.0F, (cooked - dark) / (burnt - dark)), DARK, BURNT);
    }
}
