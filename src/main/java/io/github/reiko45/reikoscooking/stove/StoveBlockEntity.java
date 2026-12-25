package io.github.reiko45.reikoscooking.stove;

import io.github.reiko45.reikoscooking.bakeware.PanContents;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;

/** The fuel in a stove's firebox and the baking dish or tin in its oven. The fuel only burns down while the stove is lit. */
public class StoveBlockEntity extends BlockEntity {
    /** How much burning the firebox holds, in ticks: eight pieces of coal. Bigger fuel still goes in, as long as there's room for any. */
    public static final int CAPACITY = 8 * 1600;

    private int fuel;
    /** The baking dish in the oven, as it went in, or empty. */
    private ItemStack pan = ItemStack.EMPTY;
    private int baked;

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

    /** The baking dish in the oven, as it went in, or empty. Don't change the stack. */
    public ItemStack pan() {
        return pan;
    }

    /** What kind of tin is in the oven. */
    public CookingTool tin() {
        return CookingTool.of(pan).orElse(CookingTool.BAKEWARE);
    }

    /** How many ticks the baking dish has baked. Clients only hear when it's done and when it's burnt. */
    public int baked() {
        return baked;
    }

    /** Puts one of {@code stack}, a filled baking dish, in the oven. */
    public void putPan(ItemStack stack) {
        pan = stack.copyWithCount(1);
        baked = stack.getOrDefault(ModRegistries.PAN_CONTENTS, PanContents.EMPTY).baked();
        changed();
    }

    /** Takes the baking dish out, with what has become of the food in it. */
    public ItemStack takePan() {
        ItemStack taken = pan;
        PanContents contents = taken.get(ModRegistries.PAN_CONTENTS);
        if (contents != null && level != null) {
            taken.set(ModRegistries.PAN_CONTENTS, contents.bakedFor(tin(), baked, level));
        }
        pan = ItemStack.EMPTY;
        baked = 0;
        changed();
        return taken;
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, StoveBlockEntity stove) {
        if (state.getValue(StoveBlock.LIT)) {
            stove.bake(level, pos);
            stove.fuel--;
            stove.setChanged();
            if (stove.fuel <= 0) {
                stove.fuel = 0;
                StoveBlock.setLit(level, pos, state, false);
            }
        }
    }

    private void bake(Level level, BlockPos pos) {
        if (pan.isEmpty() || baked >= PanContents.BURN_TICKS) {
            return;
        }
        baked++;
        if (baked == PanContents.BAKE_TICKS) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0F, 1.2F);
            changed();
        } else if (baked == PanContents.BURN_TICKS) {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 0.8F);
            changed();
        }
    }

    /** Saves, and tells players nearby so they see what's in the oven. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("fuel", fuel);
        tag.put("pan", pan.saveOptional(registries));
        tag.putInt("baked", baked);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuel = tag.getInt("fuel");
        pan = ItemStack.parseOptional(registries, tag.getCompound("pan"));
        baked = tag.getInt("baked");
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
