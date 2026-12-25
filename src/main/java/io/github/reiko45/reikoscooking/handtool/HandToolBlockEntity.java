package io.github.reiko45.reikoscooking.handtool;

import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.dough.Dough;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** What's being mixed, squeezed, ground or rolled out, one stroke at a time. */
public class HandToolBlockEntity extends VesselBlockEntity {
    /** How many ticks a stroke takes. */
    public static final int STROKE_TICKS = 8;
    private static final int STROKE_EVENT = 1;
    /** Clicks that are no further apart than this come from a button that's being held down. */
    private static final int HOLD_TICKS = 7;

    private int strokes;
    /** When the next stroke can start, in game time. */
    private long readyAt;
    /** Ticks left of the stroke that players see. Only counts on the client. */
    private int strokeTicks;
    /** When somebody last clicked it, in game time. */
    private long lastClick;
    private boolean paused;

    public HandToolBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.HAND_TOOL_BLOCK_ENTITY.get(), pos, state);
    }

    /** Whether there's nothing in or on it but dough that's being made by hand. */
    public boolean holdsDough() {
        return false;
    }

    /** Dough can go in or on whatever is for making dough, without anything else. */
    @Override
    public boolean suits(ItemStack stack) {
        return super.suits(stack) || Dough.isByHand() && Dough.is(stack) && (holdsDough() ? items().size() < DishRecipe.MAX_INGREDIENTS
                : items().isEmpty() && (kind() == CookingTool.MIXING_BOWL || kind() == CookingTool.ROLLER));
    }

    /** Nothing more happens until the button is let go, so that whoever holds it down doesn't go on with the next thing to do. */
    public void pause() {
        paused = true;
    }

    /** Called for each click. Returns whether to ignore it because of {@link #pause}. */
    boolean ignoresClick() {
        long now = level == null ? 0 : level.getGameTime();
        paused &= now - lastClick <= HOLD_TICKS;
        lastClick = now;
        return paused;
    }

    /** How many strokes a dish takes. */
    public int strokesNeeded() {
        return switch (kind()) {
            case MIXING_BOWL -> 6;
            case GRINDER -> 5;
            default -> 4;
        };
    }

    public int strokes() {
        return strokes;
    }

    public int strokeTicks() {
        return strokeTicks;
    }

    @Override
    protected void itemsChanged() {
        strokes = 0;
        super.itemsChanged();
    }

    /** Whether the last stroke is over. */
    public boolean canStroke() {
        return level != null && level.getGameTime() >= readyAt;
    }

    /** Starts a stroke that players see, unless the last one is still going. Returns whether it did. */
    protected boolean beginStroke() {
        if (level == null || !canStroke()) {
            return false;
        }
        readyAt = level.getGameTime() + STROKE_TICKS;
        level.blockEvent(worldPosition, getBlockState().getBlock(), STROKE_EVENT, 0);
        return true;
    }

    /** One stroke, unless the last one is still going. The last one finishes the dish. Returns whether there was one. */
    public boolean stroke() {
        if (recipe().isEmpty() || !beginStroke()) {
            return false;
        }
        if (++strokes >= strokesNeeded()) {
            finish(recipe().get().result());
        } else {
            changed();
        }
        return true;
    }

    @Override
    public boolean triggerEvent(int id, int parameter) {
        if (id == STROKE_EVENT) {
            strokeTicks = STROKE_TICKS;
            return true;
        }
        return super.triggerEvent(id, parameter);
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, HandToolBlockEntity tool) {
        if (tool.strokeTicks > 0) {
            tool.strokeTicks--;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("strokes", strokes);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        strokes = tag.getInt("strokes");
    }
}
