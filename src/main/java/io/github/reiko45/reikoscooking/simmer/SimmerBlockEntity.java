package io.github.reiko45.reikoscooking.simmer;

import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.Heat;
import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.state.BlockState;

/** What's simmering in a pot or a saucepan. It has to be stirred now and then, or it catches on the bottom and burns. */
public class SimmerBlockEntity extends VesselBlockEntity {
    /** How many ticks one turn of the spoon takes. */
    public static final int STIR_TICKS = 20;
    /** How many ticks it can stand without stirring before it burns. A finished dish lasts twice as long. */
    public static final int BURN_TICKS = 240;
    private static final int STIR_EVENT = 1;
    private static final int SYNC_INTERVAL = 20;

    private int simmered;
    private int sinceStirred;
    /** Ticks left of the turn of the spoon that players see. Only counts on the client. */
    private int stirTicks;

    public SimmerBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.SIMMER_BLOCK_ENTITY.get(), pos, state);
    }

    /** How many ticks a dish takes. */
    public int cookTime() {
        return kind() == CookingTool.POT ? 400 : 300;
    }

    /** How far along the dish is, from 0 to 1. */
    public float progress() {
        return isFinished() ? 1.0F : (float) simmered / cookTime();
    }

    public boolean isBurnt() {
        return dish().is(ModRegistries.BURNT_FOOD);
    }

    private int burnTicks() {
        return isFinished() ? 2 * BURN_TICKS : BURN_TICKS;
    }

    /** Whether it's starting to burn, and smoking. */
    public boolean isCatching() {
        return !isBurnt() && sinceStirred > burnTicks() * 0.6F;
    }

    public int stirTicks() {
        return stirTicks;
    }

    /** Only while it's as good as raw. */
    @Override
    public boolean canTakeBack() {
        return super.canTakeBack() && simmered < cookTime() / 4;
    }

    @Override
    protected void itemsChanged() {
        simmered = 0;
        sinceStirred = 0;
        super.itemsChanged();
    }

    public void stir() {
        sinceStirred = 0;
        changed();
        if (level != null) {
            level.blockEvent(worldPosition, getBlockState().getBlock(), STIR_EVENT, 0);
        }
    }

    @Override
    public boolean triggerEvent(int id, int parameter) {
        if (id == STIR_EVENT) {
            stirTicks = STIR_TICKS;
            return true;
        }
        return super.triggerEvent(id, parameter);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, SimmerBlockEntity pot) {
        boolean cooking = pot.recipe().isPresent() && !pot.isBurnt() && Heat.isUnder(level, pos);
        if (cooking != state.getValue(SimmerBlock.COOKING)) {
            level.setBlock(pos, state.setValue(SimmerBlock.COOKING, cooking), Block.UPDATE_ALL);
        }
        if (cooking) {
            pot.simmer(level, pos);
        }
    }

    private void simmer(Level level, BlockPos pos) {
        if (++sinceStirred >= burnTicks()) {
            finish(ModRegistries.BURNT_FOOD.get().getDefaultInstance());
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 0.8F);
        } else if (!isFinished() && ++simmered >= cookTime()) {
            sinceStirred = 0;
            finish(recipe().orElseThrow().result());
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 0.5F, 1.4F);
        } else if (level.getGameTime() % SYNC_INTERVAL == 0) {
            changed();
        } else {
            setChanged();
        }
    }

    static void clientTick(Level level, BlockPos pos, BlockState state, SimmerBlockEntity pot) {
        if (pot.stirTicks > 0) {
            pot.stirTicks--;
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("simmered", simmered);
        tag.putInt("since_stirred", sinceStirred);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        simmered = tag.getInt("simmered");
        sinceStirred = tag.getInt("since_stirred");
    }
}
