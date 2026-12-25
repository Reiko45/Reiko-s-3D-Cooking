package io.github.reiko45.reikoscooking.cooking;

import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.Collections;
import java.util.Comparator;
import java.util.EnumMap;
import java.util.List;
import java.util.Map;
import java.util.WeakHashMap;
import java.util.stream.Collectors;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.Level;

/**
 * Looks up dishes by tool. When the same items could make several dishes, the pickiest one comes first: carrots,
 * potatoes and onions make the dish that asks for exactly those before the one that takes any three vegetables.
 */
public final class DishBook {
    /** One book for each side: a game with a server in it has two recipe managers. */
    private static final Map<RecipeManager, Map<CookingTool, List<DishRecipe>>> BOOKS = Collections.synchronizedMap(new WeakHashMap<>());
    private static volatile int edition;

    private DishBook() {
    }

    /** Goes up whenever recipes or tags change, so that whoever remembers a lookup knows to repeat it. */
    public static int edition() {
        return edition;
    }

    /** Called when recipes or tags have changed. */
    public static void reopen() {
        BOOKS.clear();
        edition++;
    }

    private static List<DishRecipe> dishes(Level level, CookingTool tool) {
        return BOOKS.computeIfAbsent(level.getRecipeManager(), DishBook::write).getOrDefault(tool, List.of());
    }

    private static Map<CookingTool, List<DishRecipe>> write(RecipeManager recipes) {
        return recipes.getAllRecipesFor(ModRegistries.DISH.get()).stream()
                .sorted(Comparator.<RecipeHolder<DishRecipe>>comparingInt(dish -> choices(dish.value())).thenComparing(RecipeHolder::id))
                .map(RecipeHolder::value)
                .collect(Collectors.groupingBy(DishRecipe::tool, () -> new EnumMap<>(CookingTool.class), Collectors.toList()));
    }

    /** How many different items a dish takes, over all its ingredients. */
    private static int choices(DishRecipe dish) {
        return dish.ingredients().stream().mapToInt(ingredient -> ingredient.getItems().length).sum();
    }

    /** Every dish that {@code items} make with {@code tool}. */
    public static List<DishRecipe> find(Level level, CookingTool tool, List<ItemStack> items) {
        FoodInput input = new FoodInput(items);
        return dishes(level, tool).stream().filter(dish -> dish.matches(input, level)).toList();
    }

    /** Every dish that {@code items} are all of or part of. */
    public static List<DishRecipe> startingWith(Level level, CookingTool tool, List<ItemStack> items) {
        return dishes(level, tool).stream().filter(dish -> Ingredients.missing(dish.ingredients(), items).isPresent()).toList();
    }

    /** Whether some dish has all of {@code items} in it. */
    public static boolean canStart(Level level, CookingTool tool, List<ItemStack> items) {
        return dishes(level, tool).stream().anyMatch(dish -> Ingredients.missing(dish.ingredients(), items).isPresent());
    }
}
