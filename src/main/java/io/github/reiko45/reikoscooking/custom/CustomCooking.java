package io.github.reiko45.reikoscooking.custom;

import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.cooking.DishBook;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.dough.Dough;
import io.github.reiko45.reikoscooking.prep.Prepping;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.registry.ModTags;
import java.util.ArrayList;
import java.util.Comparator;
import java.util.LinkedHashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.util.Mth;
import net.minecraft.world.effect.MobEffect;
import net.minecraft.world.effect.MobEffectInstance;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.neoforged.neoforge.common.crafting.DataComponentIngredient;

/**
 * Makes a dish of any ingredients, for when no recipe has them. Nothing that goes in is lost: a dish feeds as much as
 * its ingredients do once they're cooked, and a tenth more for each different one, shared out over a few portions.
 */
public final class CustomCooking {
    /** The most basic ingredients in a dish, counting those of dishes that went into it. */
    public static final int MAX_SIZE = 24;
    /** About how much hunger one portion takes away. */
    private static final int PORTION = 10;
    private static final double VARIETY_BONUS = 0.1;
    /** The most saturation for each point of hunger, a golden carrot's. */
    private static final float MAX_SATURATION = 2.4F;
    private static final FoodProperties NOTHING = new FoodProperties.Builder().build();
    /** For ingredients that can't be eaten as they are, like eggs. */
    private static final FoodProperties A_LITTLE = new FoodProperties.Builder().nutrition(2).saturationModifier(0.3F).build();

    private CustomCooking() {
    }

    /** Whether players can cook with {@code stack}: it's food, or some recipe for a cooking tool asks for it. */
    public static boolean isIngredient(Level level, ItemStack stack) {
        ItemStack food = Prepping.food(stack);
        return !food.is(ModTags.NOT_INGREDIENTS) && (food.has(DataComponents.FOOD) || DishBook.isIngredient(level, food));
    }

    /** Whether {@code stack} can go in with {@code items}, whatever they make. */
    public static boolean canAdd(Level level, List<ItemStack> items, ItemStack stack) {
        return Config.CUSTOM_DISHES.get() && items.size() < DishRecipe.MAX_INGREDIENTS && isIngredient(level, stack)
                && items.stream().mapToInt(CustomDish::sizeOf).sum() + CustomDish.sizeOf(stack.copyWithCount(1)) <= MAX_SIZE;
    }

    /** The dish that a player makes of {@code ingredients}, or nothing if some of them can't be cooked with. */
    public static Optional<DishRecipe> recipe(Level level, DishKind kind, List<ItemStack> ingredients) {
        List<ItemStack> items = Prepping.foods(ingredients).stream().map(Dough::plain).toList();
        if (!Config.CUSTOM_DISHES.get() || items.isEmpty() || !items.stream().allMatch(stack -> isIngredient(level, stack))
                || kind.needsFlour() && items.stream().noneMatch(stack -> stack.is(ModTags.FLOURS))) {
            return Optional.empty();
        }
        return Optional.of(new DishRecipe(kind.tool(), items.stream().map(CustomCooking::exactly).toList(), dish(level, kind, items),
                Optional.empty()));
    }

    /** Only {@code stack}'s item, and if that's a dish somebody made up, only that dish. */
    private static Ingredient exactly(ItemStack stack) {
        CustomDish dish = stack.get(ModRegistries.CUSTOM_DISH);
        return dish == null ? Ingredient.of(stack.getItem()) : DataComponentIngredient.of(false, ModRegistries.CUSTOM_DISH, dish, stack.getItem());
    }

    private static ItemStack dish(Level level, DishKind kind, List<ItemStack> items) {
        List<ItemStack> ingredients = new ArrayList<>();
        for (ItemStack item : items) {
            ingredients.stream().filter(stack -> ItemStack.isSameItemSameComponents(stack, item)).findFirst()
                    .ifPresentOrElse(stack -> stack.grow(1), () -> ingredients.add(item.copyWithCount(1)));
        }
        double variety = 1.0 + VARIETY_BONUS * (ingredients.stream().filter(stack -> !stack.has(ModRegistries.CUSTOM_DISH)).count() - 1);
        double nutrition = 0.0;
        double saturation = 0.0;
        boolean canAlwaysEat = false;
        Map<Holder<MobEffect>, FoodProperties.PossibleEffect> effects = new LinkedHashMap<>();
        Map<ItemStack, Integer> weights = new LinkedHashMap<>(); // stacks are compared by identity
        for (ItemStack stack : ingredients) {
            FoodProperties food = food(level, kind, stack);
            // Dishes had their bonus when they were made.
            double amount = stack.getCount() * (stack.has(ModRegistries.CUSTOM_DISH) ? 1.0 : Math.max(1.0, variety));
            nutrition += food.nutrition() * amount;
            saturation += food.saturation() * amount;
            canAlwaysEat |= food.canAlwaysEat();
            for (FoodProperties.PossibleEffect effect : food.effects()) {
                effects.merge(effect.effect().getEffect(), times(effect, stack.getCount()), CustomCooking::both);
            }
            weights.put(stack, food.nutrition() * stack.getCount());
        }
        int portions = Mth.clamp(Mth.ceil(nutrition / PORTION), 1, items.size());
        int feeds = Mth.clamp((int) Math.round(nutrition / portions), 1, 20);
        List<FoodProperties.PossibleEffect> shares = effects.values().stream().map(effect -> times(effect, 1.0 / portions)).toList();
        ingredients.sort(Comparator.<ItemStack>comparingInt(weights::get).reversed()
                .thenComparing(stack -> BuiltInRegistries.ITEM.getKey(stack.getItem())));

        ItemStack dish = new ItemStack(ModRegistries.CUSTOM_DISHES.get(kind).get(), portions);
        dish.set(ModRegistries.CUSTOM_DISH, new CustomDish(kind, ItemContainerContents.fromItems(ingredients), "", ""));
        dish.set(DataComponents.FOOD, new FoodProperties(feeds, (float) Math.min(saturation / portions, feeds * MAX_SATURATION), canAlwaysEat,
                1.6F, Optional.empty(), shares));
        return dish;
    }

    /** What one of {@code stack} does for a player who eats it as part of a dish. */
    private static FoodProperties food(Level level, DishKind kind, ItemStack stack) {
        FoodProperties food = stack.get(DataComponents.FOOD);
        if (kind.isHeated()) {
            FoodProperties cooked = level.getRecipeManager().getRecipeFor(RecipeType.SMOKING, new SingleRecipeInput(stack), level)
                    .map(recipe -> recipe.value().getResultItem(level.registryAccess()).get(DataComponents.FOOD)).orElse(null);
            food = cooked != null ? cooked : food;
        }
        return food != null ? food : stack.is(ModTags.SEASONINGS) ? NOTHING : A_LITTLE;
    }

    /** {@code effect} for {@code times} as long. */
    private static FoodProperties.PossibleEffect times(FoodProperties.PossibleEffect effect, double times) {
        MobEffectInstance one = effect.effect();
        return one.isInfiniteDuration() ? effect : lasting(effect, Math.max(1, (int) Math.round(one.getDuration() * times)));
    }

    /** The stronger of two of the same effect, for as long as both together if they're as strong. */
    private static FoodProperties.PossibleEffect both(FoodProperties.PossibleEffect a, FoodProperties.PossibleEffect b) {
        int difference = a.effect().getAmplifier() - b.effect().getAmplifier();
        if (difference != 0 || a.effect().isInfiniteDuration()) {
            return difference >= 0 ? a : b;
        }
        return lasting(a.probability() >= b.probability() ? a : b, a.effect().getDuration() + b.effect().getDuration());
    }

    private static FoodProperties.PossibleEffect lasting(FoodProperties.PossibleEffect effect, int duration) {
        MobEffectInstance one = effect.effect();
        return new FoodProperties.PossibleEffect(() -> new MobEffectInstance(one.getEffect(), duration, one.getAmplifier(), one.isAmbient(),
                one.isVisible(), one.showIcon()), effect.probability());
    }
}
