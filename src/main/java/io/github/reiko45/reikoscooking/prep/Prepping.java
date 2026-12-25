package io.github.reiko45.reikoscooking.prep;

import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.custom.CustomDish;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.component.DataComponents;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import org.jetbrains.annotations.Nullable;

/** Peeling and cutting food, and what has to be done to which. */
public final class Prepping {
    private Prepping() {
    }

    /** Whether pots and pans only take food that has been prepped. */
    public static boolean isRequired() {
        return Config.REQUIRE_PREP.get();
    }

    /** What {@code stack} was before it was prepped, which is what recipes ask for, or {@code stack} itself if it wasn't. */
    public static ItemStack food(ItemStack stack) {
        PreppedFood prepped = stack.get(ModRegistries.PREPPED);
        return prepped == null ? stack : new ItemStack(prepped.food(), stack.getCount());
    }

    /** {@link #food} of each of {@code stacks}. */
    public static List<ItemStack> foods(List<ItemStack> stacks) {
        return stacks.stream().map(Prepping::food).toList();
    }

    private static @Nullable FoodPrep wanted(ItemStack stack) {
        return food(stack).getItemHolder().getData(FoodPrep.DATA_MAP);
    }

    /** What has to be done to {@code stack} next, or nothing if it's ready to be cooked. */
    public static Optional<Step> next(ItemStack stack) {
        FoodPrep wanted = wanted(stack);
        if (wanted == null) {
            return Optional.empty();
        }
        PreppedFood done = stack.get(ModRegistries.PREPPED);
        if (done != null && done.cut().isPresent()) {
            return Optional.empty();
        }
        return wanted.peel().isPresent() && (done == null || done.peel().isEmpty()) ? Optional.of(Step.PEEL)
                : wanted.cut().isPresent() ? Optional.of(Step.CUT) : Optional.empty();
    }

    /** {@code stack} after {@code step}, which has to be the {@link #next} one. */
    public static ItemStack after(ItemStack stack, Step step) {
        FoodPrep wanted = wanted(stack);
        if (wanted == null) {
            return stack;
        }
        ItemStack food = food(stack);
        Optional<Peel> peel = step == Step.PEEL || stack.has(ModRegistries.PREPPED) ? wanted.peel() : Optional.empty();
        ItemStack prepped = new ItemStack(ModRegistries.PREPPED_FOOD.get(), stack.getCount());
        prepped.set(ModRegistries.PREPPED, new PreppedFood(food.getItemHolder(), peel, step == Step.CUT ? wanted.cut() : Optional.empty()));
        prepped.copyFrom(food, DataComponents.FOOD);
        return prepped;
    }

    /** {@code stack} once everything has been done to it. */
    public static ItemStack finished(ItemStack stack) {
        ItemStack prepped = stack;
        for (Optional<Step> step = next(prepped); step.isPresent(); step = next(prepped)) {
            prepped = after(prepped, step.get());
        }
        return prepped;
    }

    /** Tells a player what to do to {@code stack}, for which something has to be done, before it can be cooked. */
    public static Component instructions(ItemStack stack) {
        FoodPrep wanted = wanted(stack);
        String key = next(stack).orElseThrow() == Step.CUT ? "cut" : wanted != null && wanted.cut().isPresent() ? "peel_and_cut" : "peel";
        return Component.translatable("reikoscooking.prep.first." + key, CustomDish.nameOf(food(stack)));
    }
}
