package io.github.reiko45.reikoscooking.bakeware;

import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** What's in a baking dish. Unlike other tools it's picked up with everything in it, to go in the oven. */
public class BakewareBlockEntity extends VesselBlockEntity {
    private int baked;

    public BakewareBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.BAKEWARE_BLOCK_ENTITY.get(), pos, state);
    }

    /** How many ticks it has been in a lit oven. */
    public int baked() {
        return baked;
    }

    /** Sets down a baking dish with whatever it was carried with. */
    @Override
    public void setTool(ItemStack tool) {
        ItemStack empty = tool.copy();
        PanContents contents = empty.remove(ModRegistries.PAN_CONTENTS.get());
        if (contents != null) {
            setItems(contents.itemList());
            setChoice(contents.choice());
            baked = contents.baked();
            finish(contents.dishStack());
        }
        super.setTool(empty);
    }

    /** Empties this into the baking dish as an item, to be carried. */
    ItemStack pickUp() {
        ItemStack filled = tool().copy();
        filled.set(ModRegistries.PAN_CONTENTS.get(), PanContents.of(items(), choice(), dish(), baked));
        takeAll();
        return filled;
    }

    @Override
    public boolean accepts(ItemStack stack) {
        return baked == 0 && super.accepts(stack);
    }

    /** Only while it's as good as raw. */
    @Override
    public boolean canTakeBack() {
        return super.canTakeBack() && baked < PanContents.BAKE_TICKS / 4;
    }

    @Override
    protected void itemsChanged() {
        baked = 0;
        super.itemsChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("baked", baked);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        baked = tag.getInt("baked");
    }
}
