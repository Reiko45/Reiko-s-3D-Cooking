package io.github.reiko45.reikoscooking.stove;

import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The fuel in a stove's firebox. It only burns down while the stove is lit. */
public class StoveBlockEntity extends BlockEntity {
    /** How much burning the firebox holds, in ticks: eight pieces of coal. Bigger fuel still goes in, as long as there's room for any. */
    public static final int CAPACITY = 8 * 1600;

    private int fuel;

    public StoveBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.STOVE_BLOCK_ENTITY.get(), pos, state);
    }

    /** How many ticks of burning are left. */
    public int fuel() {
        return fuel;
    }

    /** Adds the burning in one of {@code stack}. Returns whether there was room. */
    public boolean addFuel(ItemStack stack) {
        int burnTime = stack.getBurnTime(null);
        if (burnTime <= 0 || fuel > 0 && fuel + burnTime > CAPACITY) {
            return false;
        }
        fuel += burnTime;
        setChanged();
        return true;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, StoveBlockEntity stove) {
        if (state.getValue(StoveBlock.LIT)) {
            stove.fuel--;
            stove.setChanged();
            if (stove.fuel <= 0) {
                stove.fuel = 0;
                StoveBlock.setLit(level, pos, state, false);
            }
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("fuel", fuel);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuel = tag.getInt("fuel");
    }
}
