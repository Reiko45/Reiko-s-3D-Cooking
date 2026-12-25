package io.github.reiko45.reikoscooking.dough;

import io.github.reiko45.reikoscooking.handtool.HandToolBlockEntity;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;

/** A mixing bowl. Kneaded dough that's left in it rises. */
public class MixingBowlBlockEntity extends HandToolBlockEntity {
    /** How often dough rises a little, in ticks. */
    private static final int INTERVAL = 20;
    /** In how many steps players see it rise. */
    private static final int VISIBLE_STEPS = 32;

    private Rising rising = Rising.NOT_YET;

    public MixingBowlBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    /** How far the dough in here has risen. */
    public Rising rising() {
        return rising;
    }

    @Override
    public boolean holdsDough() {
        return Dough.isByHand() && !isFinished() && Dough.isAll(items());
    }

    /** Whether there's dough in here that can rise, or has risen in here. */
    public boolean holdsRisingDough() {
        return holdsDough() && Dough.look(items().getFirst()) == Dough.Look.KNEADED;
    }

    @Override
    public Optional<Component> refusal(ItemStack stack) {
        if (holdsDough() && Dough.is(stack)) {
            if (rising.proof() != null) {
                return Optional.of(Component.translatable("reikoscooking.dough.take_risen_first"));
            }
            if (!ItemStack.isSameItemSameComponents(stack, items().getFirst())) {
                return Optional.of(Component.translatable("reikoscooking.dough.one_kind"));
            }
        }
        return super.refusal(stack);
    }

    @Override
    public void add(ItemStack stack) {
        Rising before = rising;
        super.add(stack);
        if (holdsRisingDough()) {
            rising = before.sharedWith(items().size() - 1, 1);
            changed();
        }
    }

    @Override
    protected void itemsChanged() {
        rising = Rising.NOT_YET;
        super.itemsChanged();
    }

    /** Dough that has risen comes out like that. */
    @Override
    public List<ItemStack> contents() {
        return holdsRisingDough() ? items().stream().map(dough -> Dough.risen(dough, rising.proof())).toList() : super.contents();
    }

    /** Lets {@code ticks} pass. */
    public void rise(int ticks) {
        if (level == null || !holdsRisingDough()) {
            return;
        }
        Rising before = rising;
        rising = before.after(ticks, level, worldPosition);
        if (step(before) != step(rising) || before.proof() != rising.proof()) {
            changed();
        } else {
            setChanged();
        }
    }

    private static int step(Rising rising) {
        return Mth.floor(rising.progress() * VISIBLE_STEPS);
    }

    static void serverTick(Level level, BlockPos pos, BlockState state, HandToolBlockEntity tool) {
        if (tool instanceof MixingBowlBlockEntity bowl && level.getGameTime() % INTERVAL == 0) {
            bowl.rise(INTERVAL);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("rise", rising.ticks());
        tag.putInt("warm_rise", rising.warm());
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        rising = new Rising(tag.getInt("rise"), tag.getInt("warm_rise"));
    }
}
