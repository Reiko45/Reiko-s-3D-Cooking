package io.github.reiko45.reikoscooking.cooking;

import io.github.reiko45.reikoscooking.prep.Prepping;
import java.util.ArrayList;
import java.util.Arrays;
import java.util.List;
import java.util.Optional;
import java.util.stream.Collectors;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;

/** Matching items to ingredients in any order, and naming ingredients for players. */
public final class Ingredients {
    private Ingredients() {
    }

    /** {@code wanted} without one ingredient for each of {@code items}, or nothing if some item has no ingredient to itself. */
    public static Optional<List<Ingredient>> missing(List<Ingredient> wanted, List<ItemStack> items) {
        return without(wanted, Prepping.foods(items));
    }

    private static Optional<List<Ingredient>> without(List<Ingredient> wanted, List<ItemStack> items) {
        if (items.isEmpty()) {
            return Optional.of(wanted);
        }
        if (items.size() > wanted.size()) {
            return Optional.empty();
        }
        for (int i = 0; i < wanted.size(); i++) {
            if (wanted.get(i).test(items.getFirst())) {
                List<Ingredient> rest = new ArrayList<>(wanted);
                rest.remove(i);
                Optional<List<Ingredient>> found = without(rest, items.subList(1, items.size()));
                if (found.isPresent()) {
                    return found;
                }
            }
        }
        return Optional.empty();
    }

    public static Component names(List<Ingredient> ingredients) {
        return ComponentUtils.formatList(ingredients, Ingredients::name);
    }

    /** The name of the item, or for an ingredient that many items fit, the name of its tag: "Vegetables" for c:vegetables. */
    private static Component name(Ingredient ingredient) {
        ItemStack[] items = ingredient.getItems();
        if (items.length > 1 && !ingredient.isCustom() && ingredient.getValues()[0] instanceof Ingredient.TagValue value) {
            String path = value.tag().location().getPath();
            return Component.literal(Arrays.stream(path.substring(path.lastIndexOf('/') + 1).split("_"))
                    .map(word -> word.isEmpty() ? word : Character.toUpperCase(word.charAt(0)) + word.substring(1))
                    .collect(Collectors.joining(" ")));
        }
        return items.length > 0 ? items[0].getHoverName() : Component.literal("?");
    }
}
