package io.github.reiko45.reikoscooking.client;

import io.github.reiko45.reikoscooking.bakeware.Baked;
import io.github.reiko45.reikoscooking.cooking.Meat;
import io.github.reiko45.reikoscooking.custom.CustomDish;
import io.github.reiko45.reikoscooking.prep.FoodPrep;
import io.github.reiko45.reikoscooking.prep.PreppedFood;
import io.github.reiko45.reikoscooking.prep.Prepping;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.registry.ModTags;
import io.github.reiko45.reikoscooking.skillet.Frying;
import java.util.Arrays;
import java.util.Comparator;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.texture.TextureAtlasSprite;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.FastColor;
import net.minecraft.util.Mth;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/** The colours of food: what it looks like as it cooks, and what it colours a soup, a batter or a sauce. */
final class FoodColors {
    private static final int BROWNED = 0xFFC48A52;
    private static final int DARK = 0xFF6E4326;
    static final int BURNT = 0xFF241C19;
    private static final int DOUGH = 0xFFF3E3C0;
    /** The main colour of each item's picture. */
    private static final Map<Item, Integer> COLORS = new HashMap<>();
    /** What each item is smoked into, or empty. */
    private static final Map<Item, ItemStack> COOKED = new HashMap<>();
    /** How many hues colours are sorted into. */
    private static final int HUES = 12;

    /** The colours of a ground meat, raw and cooked through. */
    record MeatColors(int raw, int done) {
    }

    private FoodColors() {
    }

    /** Forgets the colours of items, for when their pictures or the ways to cook them have changed. */
    static void forget() {
        COLORS.clear();
        COOKED.clear();
    }

    /** The main colour of the item's picture, or for a dish that a player made up, of what's in it. */
    static int of(ItemStack stack) {
        CustomDish dish = stack.get(ModRegistries.CUSTOM_DISH);
        if (dish != null) {
            return mix(dish.mains());
        }
        if (stack.has(ModRegistries.PREPPED)) {
            return of(Prepping.food(stack));
        }
        return COLORS.computeIfAbsent(stack.getItem(), item -> mainColor(Minecraft.getInstance().getItemRenderer()
                .getModel(stack, null, null, 0).getParticleIcon()));
    }

    /** What {@code stack} looks like once it has been on the heat: a steak for raw beef, or else as it is. */
    static ItemStack cooked(ItemStack stack) {
        Level level = Minecraft.getInstance().level;
        if (level == null || stack.has(ModRegistries.CUSTOM_DISH)) {
            return stack;
        }
        PreppedFood prepped = stack.get(ModRegistries.PREPPED);
        if (prepped != null) {
            ItemStack whole = cooked(new ItemStack(prepped.food()));
            ItemStack cooked = stack.copy();
            cooked.set(ModRegistries.PREPPED, new PreppedFood(whole.getItemHolder(), prepped.peel(), prepped.cut()));
            return cooked;
        }
        ItemStack cooked = COOKED.computeIfAbsent(stack.getItem(), item -> level.getRecipeManager()
                .getRecipeFor(RecipeType.SMOKING, new SingleRecipeInput(stack), level)
                .map(recipe -> recipe.value().getResultItem(level.registryAccess())).orElse(ItemStack.EMPTY));
        return cooked.isEmpty() ? stack : cooked;
    }

    /**
     * The colour of one part of a dish that a player made up. Part 0 is a sauce of everything in it, and parts 1 to 3
     * are pieces of the ingredients that matter most. A dish of fewer has the same ones in several shades.
     */
    static int ofPart(ItemStack stack, int part) {
        CustomDish dish = stack.get(ModRegistries.CUSTOM_DISH);
        if (dish == null || part < 0) {
            return FoodModels.WHITE;
        }
        List<ItemStack> mains = dish.mains();
        if (part == 0 || mains.isEmpty()) {
            return mix(mains);
        }
        ItemStack main = mains.get((part - 1) % mains.size());
        int color = dish.kind().isHeated() ? FastColor.ARGB32.lerp(0.08F, of(cooked(main)), BROWNED) : of(main);
        return part <= mains.size() ? color : FastColor.ARGB32.lerp(0.12F * part, color, part % 2 == 0 ? FoodModels.WHITE : DARK);
    }

    /**
     * The colour of one part of a peeled or cut food: 0 is its outside, 1 its flesh, 2 its core, seeds or
     * fat, and 3 skin that hangs on to it. Without its skin, the outside is nearly the colour of the flesh.
     */
    static int ofPrepped(ItemStack stack, int part) {
        PreppedFood prepped = stack.get(ModRegistries.PREPPED);
        if (prepped == null || part < 0) {
            return FoodModels.WHITE;
        }
        FoodPrep prep = prepped.food().getData(FoodPrep.DATA_MAP);
        int skin = Optional.ofNullable(prep).flatMap(FoodPrep::skin).orElseGet(() -> of(stack));
        int flesh = Optional.ofNullable(prep).flatMap(FoodPrep::flesh).orElseGet(() -> FastColor.ARGB32.lerp(0.35F, skin, FoodModels.WHITE));
        return switch (part) {
            case 0 -> prepped.peel().isPresent() ? FastColor.ARGB32.lerp(0.12F, flesh, skin) : skin;
            case 1 -> flesh;
            case 3 -> skin;
            default -> Optional.ofNullable(prep).flatMap(FoodPrep::core).orElseGet(() -> FastColor.ARGB32.lerp(0.35F, flesh, FoodModels.WHITE));
        };
    }

    /**
     * The colour that stands out in a picture: the average of its pixels of the hue that there's most of. That leaves out
     * a carrot's leaves and a melon's rind, which would make everything they're mixed into brown.
     */
    private static int mainColor(TextureAtlasSprite sprite) {
        double[][] sums = new double[HUES + 1][4]; // of red, green, blue and weight for each hue, and for greys at the end
        for (int x = 0; x < sprite.contents().width(); x++) {
            for (int y = 0; y < sprite.contents().height(); y++) {
                int pixel = sprite.getPixelRGBA(0, x, y); // ABGR, despite the name
                if (FastColor.ABGR32.alpha(pixel) > 127) {
                    int red = FastColor.ABGR32.red(pixel);
                    int green = FastColor.ABGR32.green(pixel);
                    int blue = FastColor.ABGR32.blue(pixel);
                    int brightest = Math.max(red, Math.max(green, blue));
                    int range = brightest - Math.min(red, Math.min(green, blue));
                    double weight = 0.1 + range / 255.0;
                    double[] sum = sums[range * 5 < brightest ? HUES : hue(red, green, blue, brightest, range)];
                    sum[0] += red * weight;
                    sum[1] += green * weight;
                    sum[2] += blue * weight;
                    sum[3] += weight;
                }
            }
        }
        double[] most = Arrays.stream(sums).max(Comparator.comparingDouble(sum -> sum[3])).orElseThrow();
        if (most[3] == 0.0) {
            return FoodModels.WHITE;
        }
        // A little brighter, to make up for outlines and shadows.
        double scale = Math.min(1.15 / most[3], 255.0 / Math.max(most[0], Math.max(most[1], most[2])));
        return FastColor.ARGB32.color(255, (int) (most[0] * scale), (int) (most[1] * scale), (int) (most[2] * scale));
    }

    /** Which of the {@link #HUES} a colour has, starting from red. */
    private static int hue(int red, int green, int blue, int brightest, int range) {
        double hue = brightest == red ? (double) (green - blue) / range
                : brightest == green ? 2.0 + (double) (blue - red) / range : 4.0 + (double) (red - green) / range;
        return Math.floorMod((int) Math.round(hue * HUES / 6.0), HUES);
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

    /** The tint of something in a pan: none, then browned at {@code done}, darker, and black at {@code burnt}. */
    static int browning(float cooked, float done, float burnt) {
        return ramp(cooked, done, burnt, FoodModels.WHITE, 0xFFF0D8B0, BROWNED, DARK);
    }

    /** The tint of something in the oven whose {@link Baked#crust} is {@code crust}. */
    static int browning(float crust) {
        return browning(crust, 1.0F, Baked.BURNT);
    }

    /** The tint of a finished dish that's still in the oven: none, unless it gets too dark. */
    static int darkening(float crust) {
        return FastColor.ARGB32.lerp(Mth.clamp(crust - 1.0F, 0.0F, 1.0F), FoodModels.WHITE, DARK);
    }

    /** The colour of dough with a {@code crust}. */
    static int dough(float crust) {
        return ramp(crust, 1.0F, Baked.BURNT, DOUGH, 0xFFEDCF98, 0xFFDBA055, DARK);
    }

    /** The colour of a cake or a loaf of {@code items} with a {@code crust}: batter with some of the colour of its flavours. */
    static int sponge(List<ItemStack> items, float crust) {
        List<ItemStack> flavours = Prepping.foods(items).stream()
                .filter(stack -> !stack.is(ModTags.SEASONINGS) && !stack.is(ModTags.BAKING_BASES)).toList();
        int raw = flavours.isEmpty() ? DOUGH : FastColor.ARGB32.lerp(0.35F, DOUGH, mix(flavours));
        int done = FastColor.ARGB32.lerp(0.65F, raw, 0xFFD68C3A);
        return ramp(crust, 1.0F, Baked.BURNT, raw, FastColor.ARGB32.lerp(0.35F, raw, done), done, DARK);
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
