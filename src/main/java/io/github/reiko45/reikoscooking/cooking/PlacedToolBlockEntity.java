package io.github.reiko45.reikoscooking.cooking;

import java.util.List;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;

/** Remembers which item was set down as a {@link PlacedToolBlock}, and shares what's on it with players nearby. */
public abstract class PlacedToolBlockEntity extends BlockEntity {
    private ItemStack tool = ItemStack.EMPTY;

    protected PlacedToolBlockEntity(BlockEntityType<?> type, BlockPos pos, BlockState state) {
        super(type, pos, state);
    }

    /** What was set down, or a new tool if a command put the block here. */
    public ItemStack tool() {
        return tool.isEmpty() ? new ItemStack(getBlockState().getBlock()) : tool;
    }

    public void setTool(ItemStack tool) {
        this.tool = CookingTool.replaceHarvestCrafts(tool);
        changed();
    }

    /** What falls off when the tool is picked up. */
    public abstract List<ItemStack> contents();

    /** Saves, and tells players nearby so the block shows what's on it. */
    protected void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.put("tool", tool.saveOptional(registries));
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        tool = CookingTool.replaceHarvestCrafts(ItemStack.parseOptional(registries, tag.getCompound("tool")));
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
