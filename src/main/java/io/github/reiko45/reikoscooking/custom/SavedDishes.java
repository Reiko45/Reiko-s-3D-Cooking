package io.github.reiko45.reikoscooking.custom;

import com.mojang.serialization.DynamicOps;
import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.cooking.DishBook;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.network.SavedDishPayload;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.ArrayList;
import java.util.Collection;
import java.util.Collections;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import java.util.TreeMap;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.NbtOps;
import net.minecraft.nbt.Tag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.server.MinecraftServer;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.level.saveddata.SavedData;
import net.neoforged.neoforge.network.PacketDistributor;

/**
 * The dishes that players of this world wrote down. Each is a {@link DishRecipe} among all the others, so everyone can
 * cook it, and gets hints for it like for any other dish.
 */
public final class SavedDishes extends SavedData {
    private static final String FILE = "reikoscooking_dishes";
    private static final SavedData.Factory<SavedDishes> FACTORY = new SavedData.Factory<>(SavedDishes::new, SavedDishes::load);

    /** By number, in the order they were written down. */
    private final Map<Integer, DishRecipe> dishes = new TreeMap<>();
    /** Dishes that can't be made now, as they were saved: a mod with one of their ingredients may come back. */
    private final List<CompoundTag> unreadable = new ArrayList<>();
    private int lastNumber;

    public static SavedDishes of(MinecraftServer server) {
        return server.overworld().getDataStorage().computeIfAbsent(FACTORY, FILE);
    }

    private static CustomDish dish(DishRecipe recipe) {
        return recipe.result().get(ModRegistries.CUSTOM_DISH);
    }

    public Collection<CustomDish> all() {
        return dishes.values().stream().map(SavedDishes::dish).toList();
    }

    public Collection<DishRecipe> recipes() {
        return Collections.unmodifiableCollection(dishes.values());
    }

    /**
     * Saves how {@code dish} is made, or if {@code cook} did so before, gives it a new name. Returns it with its name,
     * or nothing if somebody else has written it down already, or it can't be made.
     */
    public Optional<CustomDish> save(MinecraftServer server, CustomDish dish, String name, String cook) {
        List<ItemStack> ingredients = dish.stacks().stream()
                .flatMap(stack -> Collections.nCopies(stack.getCount(), stack.copyWithCount(1)).stream()).toList();
        DishRecipe recipe = CustomCooking.recipe(server.overworld(), dish.kind(), ingredients).orElse(null);
        if (recipe == null) {
            return Optional.empty();
        }
        CustomDish made = dish(recipe);
        Optional<Integer> before = dishes.keySet().stream().filter(number -> {
            CustomDish saved = dish(dishes.get(number));
            return saved.kind() == made.kind() && saved.ingredients().equals(made.ingredients());
        }).findFirst();
        if (before.isPresent() && !dish(dishes.get(before.get())).cook().equals(cook)) {
            return Optional.empty();
        }
        CustomDish named = made.named(name, cook);
        recipe.result().set(ModRegistries.CUSTOM_DISH, named);
        int number = before.orElseGet(() -> ++lastNumber);
        dishes.put(number, recipe);
        setDirty();
        publish(server, number, Optional.of(recipe));
        return Optional.of(named);
    }

    /** Makes everyone forget the dishes called {@code name}. Returns those dishes. */
    public List<CustomDish> forget(MinecraftServer server, String name) {
        List<Integer> numbers = dishes.keySet().stream().filter(number -> dish(dishes.get(number)).name().equalsIgnoreCase(name)).toList();
        List<CustomDish> forgotten = new ArrayList<>();
        for (int number : numbers) {
            forgotten.add(dish(dishes.remove(number)));
            setDirty();
            publish(server, number, Optional.empty());
        }
        return forgotten;
    }

    private static void publish(MinecraftServer server, int number, Optional<DishRecipe> recipe) {
        put(server.getRecipeManager(), id(number), recipe);
        PacketDistributor.sendToAllPlayers(new SavedDishPayload(id(number), recipe));
    }

    private static ResourceLocation id(int number) {
        return ReikosCooking.id("saved/" + number);
    }

    /** Adds the recipe {@code id} to {@code recipes} or replaces it there, or takes it out if there's no {@code dish}. */
    public static void put(RecipeManager recipes, ResourceLocation id, Optional<DishRecipe> dish) {
        List<RecipeHolder<?>> all = new ArrayList<>(recipes.getRecipes());
        all.removeIf(recipe -> recipe.id().equals(id));
        dish.ifPresent(recipe -> all.add(new RecipeHolder<Recipe<?>>(id, recipe)));
        recipes.replaceRecipes(all);
        DishBook.reopen();
    }

    /** Adds all of this world's saved dishes to {@code recipes}, which has just been read from the data packs. */
    public static void addTo(RecipeManager recipes, MinecraftServer server) {
        List<RecipeHolder<?>> all = new ArrayList<>(recipes.getRecipes());
        of(server).dishes.forEach((number, recipe) -> all.add(new RecipeHolder<Recipe<?>>(id(number), recipe)));
        recipes.replaceRecipes(all);
        DishBook.reopen();
    }

    public static SavedDishes load(CompoundTag tag, HolderLookup.Provider registries) {
        SavedDishes saved = new SavedDishes();
        saved.lastNumber = tag.getInt("last_number");
        DynamicOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        for (Tag entry : tag.getList("dishes", Tag.TAG_COMPOUND)) {
            CompoundTag dish = (CompoundTag) entry;
            DishRecipe.Serializer.CODEC.codec().parse(ops, dish.get("recipe"))
                    .ifSuccess(recipe -> saved.dishes.put(dish.getInt("number"), recipe))
                    .ifError(error -> {
                        ReikosCooking.LOGGER.warn("A saved dish can't be made now: {}", error.message());
                        saved.unreadable.add(dish);
                    });
        }
        return saved;
    }

    @Override
    public CompoundTag save(CompoundTag tag, HolderLookup.Provider registries) {
        DynamicOps<Tag> ops = registries.createSerializationContext(NbtOps.INSTANCE);
        ListTag list = new ListTag();
        dishes.forEach((number, recipe) -> {
            CompoundTag dish = new CompoundTag();
            dish.putInt("number", number);
            dish.put("recipe", DishRecipe.Serializer.CODEC.codec().encodeStart(ops, recipe).getOrThrow());
            list.add(dish);
        });
        list.addAll(unreadable);
        tag.put("dishes", list);
        tag.putInt("last_number", lastNumber);
        return tag;
    }
}
