package io.github.reiko45.reikoscooking.board;

import io.github.reiko45.reikoscooking.cooking.PlacedToolBlockEntity;
import io.github.reiko45.reikoscooking.cooking.SlicingRecipe;
import io.github.reiko45.reikoscooking.cooking.StackingRecipe;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What lies on a cutting board: one thing being sliced, or a dish being stacked from the bottom up.
 * A finished dish keeps its layers, so the board can still show them, until it's picked up.
 */
public class CuttingBoardBlockEntity extends PlacedToolBlockEntity {
    private final List<ItemStack> items = new ArrayList<>();
    private int cuts;
    /** The finished dish, or empty while there is none. */
    private ItemStack dish = ItemStack.EMPTY;

    public CuttingBoardBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.CUTTING_BOARD_BLOCK_ENTITY.get(), pos, state);
    }

    /** What's on the board, from the bottom up. Don't change the stacks. */
    public List<ItemStack> items() {
        return items;
    }

    public int cuts() {
        return cuts;
    }

    public boolean isFinished() {
        return !dish.isEmpty();
    }

    @Override
    public List<ItemStack> contents() {
        return isFinished() ? List.of(dish) : items;
    }

    /** How to slice what's on the board, if it's a single thing that can be sliced. */
    public Optional<SlicingRecipe> slicing() {
        return items.size() == 1 && !isFinished() ? slicing(items.getFirst()) : Optional.empty();
    }

    private Optional<SlicingRecipe> slicing(ItemStack stack) {
        return level == null ? Optional.empty()
                : level.getRecipeManager().getRecipeFor(ModRegistries.SLICING.get(), new SingleRecipeInput(stack), level).map(RecipeHolder::value);
    }

    private Stream<StackingRecipe> stackingRecipes() {
        return level == null ? Stream.empty()
                : level.getRecipeManager().getAllRecipesFor(ModRegistries.STACKING.get()).stream().map(RecipeHolder::value);
    }

    /** Whether {@code stack} can go on: onto an empty board to be sliced or stacked on, or as the next layer of some dish. */
    public boolean accepts(ItemStack stack) {
        if (stack.isEmpty() || isFinished()) {
            return false;
        }
        if (items.isEmpty() && slicing(stack).isPresent()) {
            return true;
        }
        List<ItemStack> with = new ArrayList<>(items);
        with.add(stack);
        return stackingRecipes().anyMatch(recipe -> recipe.missing(with).isPresent());
    }

    /** Puts one of {@code stack} on. Check {@link #accepts} first. */
    public void add(ItemStack stack) {
        items.add(stack.copyWithCount(1));
        cuts = 0;
        changed();
    }

    /** One stroke of the knife. Returns whether that was the last one. Check {@link #slicing} first. */
    public boolean cut(SlicingRecipe recipe) {
        boolean done = ++cuts >= recipe.cuts();
        if (done) {
            items.set(0, recipe.result().copy());
            cuts = 0;
        }
        changed();
        return done;
    }

    /** What some dish on the board still needs, or nothing if there is no dish started. */
    public Optional<List<Ingredient>> missing() {
        return isFinished() ? Optional.empty()
                : stackingRecipes().flatMap(recipe -> recipe.missing(items).stream()).min((a, b) -> Integer.compare(a.size(), b.size()));
    }

    /** Finishes the dish if every layer is on. Returns whether it did. */
    public boolean finish() {
        if (level == null || isFinished()) {
            return false;
        }
        Optional<StackingRecipe> recipe = stackingRecipes().filter(r -> r.matches(new StackingRecipe.Stack(items), level)).findFirst();
        recipe.ifPresent(r -> {
            dish = r.result().copy();
            changed();
        });
        return recipe.isPresent();
    }

    /** Takes the finished dish, or else the top layer. */
    public ItemStack take() {
        ItemStack taken = ItemStack.EMPTY;
        if (isFinished()) {
            taken = dish;
            dish = ItemStack.EMPTY;
            items.clear();
        } else if (!items.isEmpty()) {
            taken = items.removeLast();
        }
        cuts = 0;
        changed();
        return taken;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        ListTag list = new ListTag();
        items.forEach(stack -> list.add(stack.save(registries)));
        tag.put("items", list);
        tag.putInt("cuts", cuts);
        tag.put("dish", dish.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        items.clear();
        for (Tag item : tag.getList("items", Tag.TAG_COMPOUND)) {
            ItemStack.parse(registries, item).ifPresent(items::add);
        }
        cuts = tag.getInt("cuts");
        dish = ItemStack.parseOptional(registries, tag.getCompound("dish"));
    }
}
