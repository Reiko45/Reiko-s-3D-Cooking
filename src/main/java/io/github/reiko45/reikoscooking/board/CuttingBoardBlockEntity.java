package io.github.reiko45.reikoscooking.board;

import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.FoodInput;
import io.github.reiko45.reikoscooking.cooking.SlicingRecipe;
import io.github.reiko45.reikoscooking.cooking.StackingRecipe;
import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.custom.CustomDish;
import io.github.reiko45.reikoscooking.custom.DishKind;
import io.github.reiko45.reikoscooking.prep.Prepping;
import io.github.reiko45.reikoscooking.prep.Step;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.ArrayList;
import java.util.List;
import java.util.Optional;
import java.util.stream.IntStream;
import java.util.stream.Stream;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.block.state.BlockState;

/**
 * What lies on a cutting board: one thing being sliced, a few of the same food being peeled or cut, a dish being stacked
 * from the bottom up, or ingredients to chop.
 */
public class CuttingBoardBlockEntity extends VesselBlockEntity {
    /** How many ticks after food is ready strokes do nothing, so that nobody goes on to chop it into a dish by accident. */
    private static final int REST_TICKS = 15;

    private int cuts;
    private long readyAt;

    public CuttingBoardBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.CUTTING_BOARD_BLOCK_ENTITY.get(), pos, state);
    }

    public int cuts() {
        return cuts;
    }

    /** How to slice what's on the board, if it's a single thing that can be sliced. */
    public Optional<SlicingRecipe> slicing() {
        return items().size() == 1 && !isFinished() ? slicing(items().getFirst()) : Optional.empty();
    }

    private Optional<SlicingRecipe> slicing(ItemStack stack) {
        return level == null ? Optional.empty()
                : level.getRecipeManager().getRecipeFor(ModRegistries.SLICING.get(), new SingleRecipeInput(stack), level).map(RecipeHolder::value);
    }

    private Stream<StackingRecipe> stackingRecipes() {
        return level == null ? Stream.empty()
                : level.getRecipeManager().getAllRecipesFor(ModRegistries.STACKING.get()).stream().map(RecipeHolder::value);
    }

    /** Whether a dish is being stacked, rather than ingredients laid out side by side. */
    public boolean isStack() {
        return stackingRecipes().anyMatch(recipe -> recipe.missing(items()).isPresent());
    }

    @Override
    public boolean suits(ItemStack stack) {
        if (stack.isEmpty() || isFinished()) {
            return false;
        }
        List<ItemStack> with = with(stack);
        return super.suits(stack) || Prepping.next(stack).isPresent() && items().size() < DishRecipe.MAX_INGREDIENTS && isAllTheSame(with)
                || items().isEmpty() && slicing(stack).isPresent()
                || stackingRecipes().anyMatch(recipe -> recipe.missing(with).isPresent());
    }

    @Override
    protected void itemsChanged() {
        cuts = 0;
        super.itemsChanged();
    }

    /** Whether {@code stacks} are all the same food, as far prepped. */
    private static boolean isAllTheSame(List<ItemStack> stacks) {
        return stacks.stream().allMatch(stack -> ItemStack.isSameItemSameComponents(stack, stacks.getFirst()));
    }

    /** What has to be done next to what's on the board, if it's all the same food. */
    public Optional<Step> nextStep() {
        return items().isEmpty() || isFinished() || !isAllTheSame(items()) ? Optional.empty() : Prepping.next(items().getFirst());
    }

    /** Whether there's nothing on the board but one food that has been prepped, ready to be cooked. */
    public boolean isPrepped() {
        return !items().isEmpty() && !isFinished() && isAllTheSame(items()) && items().getFirst().has(ModRegistries.PREPPED)
                && nextStep().isEmpty();
    }

    /** Whether food has been ready for a moment, or isn't yet. */
    public boolean isRested() {
        return level == null || level.getGameTime() >= readyAt;
    }

    /** One stroke of the peeler or the knife over what's on the board. Returns whether that was the last one. */
    public boolean prep(Step step) {
        boolean done = ++cuts >= strokes();
        if (done) {
            setItems(items().stream().map(stack -> Prepping.after(stack, step)).toList());
            readyAt = level == null ? 0 : level.getGameTime() + REST_TICKS;
        } else {
            changed();
        }
        return done;
    }

    private int strokes() {
        return Math.max(3, items().size());
    }

    /** What to show on the board: when it's being prepped, one after the other is done. */
    public List<ItemStack> shownItems() {
        Step step = nextStep().orElse(null);
        if (step == null || cuts == 0) {
            return items();
        }
        int done = cuts * items().size() / strokes();
        return IntStream.range(0, items().size()).mapToObj(i -> i < done ? Prepping.after(items().get(i), step) : items().get(i)).toList();
    }

    /** One stroke of the knife through something to be sliced. Returns whether that was the last one. */
    public boolean slice(SlicingRecipe recipe) {
        boolean done = ++cuts >= recipe.cuts();
        if (done) {
            setItems(List.of(recipe.result().copy()));
        } else {
            changed();
        }
        return done;
    }

    /** One stroke of the knife through the ingredients of a dish. Returns whether that was the last one. */
    public boolean chop(DishRecipe recipe) {
        boolean done = ++cuts >= Math.max(2, items().size());
        if (done) {
            finish(recipe.result());
        } else {
            changed();
        }
        return done;
    }

    /** The dish that's stacked on the board, if every layer is on, or if it's a burger of the player's own. */
    public Optional<ItemStack> stacked() {
        return level == null || isFinished() ? Optional.empty()
                : stackingRecipes().filter(recipe -> recipe.matches(new FoodInput(items()), level)).map(StackingRecipe::result).findFirst()
                        .or(() -> recipe().map(DishRecipe::result).filter(CuttingBoardBlockEntity::isOwnBurger));
    }

    private static boolean isOwnBurger(ItemStack stack) {
        CustomDish dish = stack.get(ModRegistries.CUSTOM_DISH);
        return dish != null && dish.kind() == DishKind.BURGER;
    }

    /** Puts the top on a stacked dish. */
    public void close(ItemStack burger) {
        finish(burger);
    }

    @Override
    protected DishKind ownKind() {
        return items().size() > 1 && items().getFirst().is(ModRegistries.SLICED_BUN) ? DishKind.BURGER : DishKind.SALAD;
    }

    @Override
    protected Optional<DishRecipe> ownRecipe() {
        return slicing().isPresent() || stacked().isPresent() ? Optional.empty() : super.ownRecipe();
    }

    @Override
    protected List<Unfinished> unfinished() {
        List<Unfinished> dishes = new ArrayList<>(super.unfinished());
        stackingRecipes().forEach(recipe -> recipe.missing(items()).filter(missing -> !missing.isEmpty())
                .ifPresent(missing -> dishes.add(new Unfinished(recipe.result(), missing))));
        return dishes;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("cuts", cuts);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        cuts = tag.getInt("cuts");
    }
}
