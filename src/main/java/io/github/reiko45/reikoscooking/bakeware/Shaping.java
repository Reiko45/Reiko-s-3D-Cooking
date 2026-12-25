package io.github.reiko45.reikoscooking.bakeware;

import io.github.reiko45.reikoscooking.cooking.CookingTool;

/**
 * How food is shaped by hand in a tin before it goes in the oven.
 *
 * @param lining how many strokes it takes to press out the dough that everything else goes on. If there are any, the dough goes in first
 * @param topping how many strokes it takes once everything is in: laying the top of a pie, or filling the cups of a muffin tin
 */
public record Shaping(int lining, int topping) {
    private static final Shaping NONE = new Shaping(0, 0);
    private static final Shaping PIE = new Shaping(3, 2);
    private static final Shaping PIZZA = new Shaping(3, 0);
    private static final Shaping FILLED = new Shaping(0, 3);

    public static Shaping of(CookingTool tin) {
        return switch (tin) {
            case PIE_DISH -> PIE;
            case PIZZA_PAN -> PIZZA;
            case CAKE_TIN, MUFFIN_TIN, LOAF_TIN, BAKING_SHEET -> FILLED;
            default -> NONE;
        };
    }

    public boolean isLined() {
        return lining > 0;
    }

    public int strokes() {
        return lining + topping;
    }
}
