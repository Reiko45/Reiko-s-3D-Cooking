package io.github.reiko45.reikoscooking.handtool;

import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** What's being mixed, squeezed, ground or rolled out, one stroke at a time. */
public class HandToolBlockEntity extends VesselBlockEntity {
    /** How many ticks a stroke takes. */
    public static final int STROKE_TICKS = 8;
    private static final int STROKE_EVENT = 1;

    private int strokes;
    /** When the next stroke can start, in game time. */
    private long readyAt;
    /** Ticks left of the stroke that players see. Only counts on the client. */
    private int strokeTicks;

    public HandToolBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.HAND_TOOL_BLOCK_ENTITY.get(), pos, state);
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

    /** One stroke, unless the last one is still going. The last one finishes the dish. Returns whether there was one. */
    public boolean stroke() {
        if (level == null || recipe().isEmpty() || level.getGameTime() < readyAt) {
            return false;
        }
        readyAt = level.getGameTime() + STROKE_TICKS;
        if (++strokes >= strokesNeeded()) {
            finish(recipe().get().result());
        } else {
            changed();
        }
        level.blockEvent(worldPosition, getBlockState().getBlock(), STROKE_EVENT, 0);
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
