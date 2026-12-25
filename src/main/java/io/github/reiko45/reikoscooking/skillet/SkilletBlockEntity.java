package io.github.reiko45.reikoscooking.skillet;

import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.FryingRecipe;
import io.github.reiko45.reikoscooking.cooking.Heat;
import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.RecipeHolder;
import net.minecraft.world.item.crafting.RecipeManager;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** What's frying in a skillet. Only the side lying on the metal cooks, so it has to be flipped. */
public class SkilletBlockEntity extends VesselBlockEntity {
    /** How many ticks a flip takes in the air. */
    public static final int FLIP_TICKS = 10;
    private static final int FLIP_EVENT = 1;
    private static final int SYNC_INTERVAL = 20;

    private final RecipeManager.CachedCheck<SingleRecipeInput, FryingRecipe> recipes = RecipeManager.createCheck(ModRegistries.FRYING.get());
    /** How many ticks each side has been on the heat. */
    private final int[] cooked = new int[2];
    /** Which side lies on the metal, 0 or 1. */
    private int down;
    /** Ticks left of the flip that players see. Only counts on the client. */
    private int flipTicks;

    public SkilletBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.SKILLET_BLOCK_ENTITY.get(), pos, state);
    }

    public int cookedBelow() {
        return cooked[down];
    }

    public int cookedAbove() {
        return cooked[1 - down];
    }

    public int flipTicks() {
        return flipTicks;
    }

    private Optional<FryingRecipe> fryingRecipe(ItemStack stack) {
        return level == null || stack.isEmpty() ? Optional.empty()
                : recipes.getRecipeFor(new SingleRecipeInput(stack), level).map(RecipeHolder::value);
    }

    /** How what's in the skillet cooks: a single piece of something by its own recipe, or else a dish. */
    public Optional<Frying> frying() {
        return (items().size() == 1 ? fryingRecipe(items().getFirst()) : Optional.<FryingRecipe>empty()).map(Frying::of)
                .or(() -> recipe().map(Frying::of));
    }

    @Override
    protected Optional<DishRecipe> ownRecipe() {
        return frying().isPresent() ? Optional.empty() : super.ownRecipe();
    }

    @Override
    public boolean suits(ItemStack stack) {
        return super.suits(stack) || items().isEmpty() && fryingRecipe(stack).isPresent();
    }

    /** A steak or a fillet that's fried by itself stays whole. */
    @Override
    protected Optional<ItemStack> unprepped(ItemStack stack) {
        return items().isEmpty() && fryingRecipe(stack).isPresent() ? Optional.empty() : super.unprepped(stack);
    }

    /** What comes out: ready once both sides are done, and burnt food once either has burnt. */
    @Override
    public ItemStack dish() {
        return frying().map(frying -> {
            if (Math.max(cooked[0], cooked[1]) >= frying.burnTime()) {
                return ModRegistries.BURNT_FOOD.get().getDefaultInstance();
            }
            return Math.min(cooked[0], cooked[1]) >= frying.sideTime() ? frying.result() : ItemStack.EMPTY;
        }).orElse(ItemStack.EMPTY);
    }

    /** Only while it's as good as raw. */
    @Override
    public boolean canTakeBack() {
        return super.canTakeBack() && frying().filter(frying -> Math.max(cooked[0], cooked[1]) >= frying.sideTime() / 4).isEmpty();
    }

    @Override
    protected void itemsChanged() {
        cooked[0] = 0;
        cooked[1] = 0;
        down = 0;
        super.itemsChanged();
    }

    /** Turns the food over. */
    public void flip() {
        down = 1 - down;
        changed();
        if (level != null) {
            level.blockEvent(worldPosition, getBlockState().getBlock(), FLIP_EVENT, 0);
        }
    }

    @Override
    public boolean triggerEvent(int id, int parameter) {
        if (id == FLIP_EVENT) {
            flipTicks = FLIP_TICKS;
            return true;
        }
        return super.triggerEvent(id, parameter);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, SkilletBlockEntity skillet) {
        Frying frying = skillet.frying().orElse(null);
        boolean cooking = frying != null && Heat.isUnder(level, pos);
        if (cooking != state.getValue(SkilletBlock.COOKING)) {
            level.setBlock(pos, state.setValue(SkilletBlock.COOKING, cooking), Block.UPDATE_ALL);
            skillet.changed();
        }
        if (cooking) {
            skillet.cook(frying);
            // Clients count along by themselves; this keeps them from drifting.
            if (level.getGameTime() % SYNC_INTERVAL == 0) {
                skillet.changed();
            } else {
                skillet.setChanged();
            }
        }
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, SkilletBlockEntity skillet) {
        if (skillet.flipTicks > 0) {
            skillet.flipTicks--;
        }
        if (state.getValue(SkilletBlock.COOKING)) {
            skillet.frying().ifPresent(skillet::cook);
        }
    }

    private void cook(Frying frying) {
        cooked[down] = Math.min(cooked[down] + 1, frying.burnTime());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putIntArray("cooked", cooked);
        tag.putInt("down", down);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        int[] saved = tag.getIntArray("cooked");
        for (int side = 0; side < cooked.length; side++) {
            cooked[side] = side < saved.length ? saved[side] : 0;
        }
        down = tag.getInt("down") & 1;
    }
}
