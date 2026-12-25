package io.github.reiko45.reikoscooking.dough;

import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishBook;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.handtool.HandToolBlockEntity;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** A rolling pin on its mat. Dough is kneaded on it first, then rolled out, and then it can be cut with a knife. */
public class RollingPinBlockEntity extends HandToolBlockEntity {
    /** What can be done to the dough on the mat, and how many strokes it takes. */
    public enum Step {
        KNEAD(8), ROLL(4), CUT(3);

        private final int strokes;

        Step(int strokes) {
            this.strokes = strokes;
        }

        public int strokes() {
            return strokes;
        }
    }

    /** How many strokes of the {@link #step} have been done. */
    private int worked;
    /** Whether the dough was rolled out right here, and not just put back. */
    private boolean justRolled;

    public RollingPinBlockEntity(BlockPos pos, BlockState state) {
        super(pos, state);
    }

    @Override
    public boolean holdsDough() {
        return Dough.isByHand() && !isFinished() && Dough.isAll(items());
    }

    /** What comes next for the dough. Rolled out dough that somebody puts back is still there to be cut. */
    public Step step() {
        return switch (Dough.look(items().getFirst())) {
            case ROUGH, SAGGED -> Step.KNEAD;
            case KNEADED, RISEN -> Step.ROLL;
            case ROLLED -> Step.CUT;
        };
    }

    public int worked() {
        return worked;
    }

    /** Whether the dough was rolled out here and can be taken off. Otherwise an empty hand gathers it up into a ball again. */
    public boolean isJustRolled() {
        return justRolled;
    }

    @Override
    public Optional<Component> refusal(ItemStack stack) {
        return holdsDough() && Dough.is(stack) && !ItemStack.isSameItemSameComponents(stack, items().getFirst())
                ? Optional.of(Component.translatable("reikoscooking.dough.one_kind")) : super.refusal(stack);
    }

    @Override
    protected void itemsChanged() {
        worked = 0;
        justRolled = false;
        super.itemsChanged();
    }

    /** One stroke by hand, unless the last one is still going. Returns whether it was the last one that the step takes. */
    boolean work() {
        if (!beginStroke()) {
            return false;
        }
        Step step = step();
        if (step == Step.CUT) { // it was rolled out before, and is a ball again
            setItems(items().stream().map(Dough::kneaded).toList());
            return true;
        }
        if (++worked < step.strokes()) {
            changed();
            return false;
        }
        setItems(items().stream().map(step == Step.KNEAD ? Dough::kneaded : Dough::rolledOut).toList());
        justRolled = step == Step.ROLL;
        changed();
        return true;
    }

    /** What the dough on the mat makes when it's cut: pasta. */
    public Optional<ItemStack> cutInto() {
        return level == null || !holdsDough() ? Optional.empty()
                : DishBook.find(level, CookingTool.ROLLER, List.of(items().getFirst())).stream().findFirst().map(DishRecipe::result)
                        .map(one -> one.copyWithCount(one.getCount() * items().size()));
    }

    /** One stroke with a knife, unless the last one is still going. Returns whether there was one. */
    boolean cut() {
        Optional<ItemStack> result = cutInto();
        if (result.isEmpty() || step() != Step.CUT || !beginStroke()) {
            return false;
        }
        if (++worked < Step.CUT.strokes()) {
            changed();
        } else {
            finish(result.get());
        }
        return true;
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("worked", worked);
        tag.putBoolean("just_rolled", justRolled);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        worked = tag.getInt("worked");
        justRolled = tag.getBoolean("just_rolled");
    }
}
