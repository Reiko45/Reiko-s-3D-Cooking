package io.github.reiko45.reikoscooking.skillet;

import io.github.reiko45.reikoscooking.cooking.FryingRecipe;
import io.github.reiko45.reikoscooking.cooking.PlacedToolBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.registry.ModTags;
import java.util.List;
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
import net.minecraft.world.level.block.state.properties.BlockStateProperties;

/** What's frying in a skillet. Only the side lying on the metal cooks, so it has to be flipped. */
public class SkilletBlockEntity extends PlacedToolBlockEntity {
    /** How many ticks a flip takes in the air. */
    public static final int FLIP_TICKS = 10;
    private static final int FLIP_EVENT = 1;
    private static final int SYNC_INTERVAL = 20;

    private final RecipeManager.CachedCheck<SingleRecipeInput, FryingRecipe> recipes = RecipeManager.createCheck(ModRegistries.FRYING.get());
    private ItemStack food = ItemStack.EMPTY;
    /** How many ticks each side has been on the heat. */
    private final int[] cooked = new int[2];
    /** Which side lies on the metal, 0 or 1. */
    private int down;
    /** Ticks left of the flip that players see. Only counts on the client. */
    private int flipTicks;

    public SkilletBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.SKILLET_BLOCK_ENTITY.get(), pos, state);
    }

    /** What's in the skillet, as it was put in. Don't change the stack. */
    public ItemStack food() {
        return food;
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

    @Override
    public List<ItemStack> contents() {
        return List.of(isReady() ? outcome(recipeFor(food).orElseThrow()) : food);
    }

    /** How to fry {@code stack}, if it can be fried. */
    public Optional<FryingRecipe> recipeFor(ItemStack stack) {
        return level == null || stack.isEmpty() ? Optional.empty()
                : recipes.getRecipeFor(new SingleRecipeInput(stack), level).map(RecipeHolder::value);
    }

    /** Lays one of {@code stack} in the skillet, if it's empty and that can be fried. Returns whether it did. */
    public boolean put(ItemStack stack) {
        if (!food.isEmpty() || recipeFor(stack).isEmpty()) {
            return false;
        }
        set(stack.copyWithCount(1));
        return true;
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

    /** Whether the food is ready to come out: both sides are done, or one is burnt and there is no saving it. */
    public boolean isReady() {
        return recipeFor(food).filter(recipe -> isBurnt(recipe) || isCookedThrough(recipe)).isPresent();
    }

    /** Takes the food out: cooked, burnt, or as it went in. Returns nothing if it's half-cooked and has to stay. */
    public ItemStack take() {
        FryingRecipe recipe = recipeFor(food).orElse(null);
        ItemStack taken;
        if (recipe == null || Math.max(cooked[0], cooked[1]) < recipe.sideTime() / 4) {
            taken = food;
        } else if (isReady()) {
            taken = outcome(recipe);
        } else {
            return ItemStack.EMPTY;
        }
        set(ItemStack.EMPTY);
        return taken;
    }

    private ItemStack outcome(FryingRecipe recipe) {
        return isBurnt(recipe) ? ModRegistries.BURNT_FOOD.get().getDefaultInstance() : recipe.result().copy();
    }

    private boolean isBurnt(FryingRecipe recipe) {
        return Math.max(cooked[0], cooked[1]) >= recipe.burnTime();
    }

    private boolean isCookedThrough(FryingRecipe recipe) {
        return Math.min(cooked[0], cooked[1]) >= recipe.sideTime();
    }

    private void set(ItemStack stack) {
        food = stack;
        cooked[0] = 0;
        cooked[1] = 0;
        down = 0;
        changed();
    }

    /** Whether something hot is right below {@code pos}. */
    public static boolean isHeated(Level level, BlockPos pos) {
        BlockState below = level.getBlockState(pos.below());
        return below.is(ModTags.SKILLET_HEAT_SOURCES) && below.getOptionalValue(BlockStateProperties.LIT).orElse(true);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, SkilletBlockEntity skillet) {
        FryingRecipe recipe = skillet.recipeFor(skillet.food).orElse(null);
        boolean cooking = recipe != null && isHeated(level, pos);
        if (cooking != state.getValue(SkilletBlock.COOKING)) {
            level.setBlock(pos, state.setValue(SkilletBlock.COOKING, cooking), Block.UPDATE_ALL);
            skillet.changed();
        }
        if (cooking) {
            skillet.cook(recipe);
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
            skillet.recipeFor(skillet.food).ifPresent(skillet::cook);
        }
    }

    private void cook(FryingRecipe recipe) {
        cooked[down] = Math.min(cooked[down] + 1, recipe.burnTime());
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("food", food.saveOptional(registries));
        tag.putIntArray("cooked", cooked);
        tag.putInt("down", down);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        food = ItemStack.parseOptional(registries, tag.getCompound("food"));
        int[] saved = tag.getIntArray("cooked");
        for (int side = 0; side < cooked.length; side++) {
            cooked[side] = side < saved.length ? saved[side] : 0;
        }
        down = tag.getInt("down") & 1;
    }
}
