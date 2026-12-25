package io.github.reiko45.reikoscooking.bakeware;

import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishBook;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.custom.DishKind;
import io.github.reiko45.reikoscooking.prep.Prepping;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.registry.ModTags;
import java.util.Arrays;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.block.state.BlockState;

/** What's in a baking dish or a tin. Unlike other tools it's picked up with everything in it, to go in the oven. */
public class BakewareBlockEntity extends VesselBlockEntity {
    /** How many ticks a stroke takes, and how long nothing happens after the last one. */
    private static final int STROKE_TICKS = 5;
    private static final int REST_TICKS = 15;

    private int baked;
    /** How many of its {@link Shaping}'s strokes have been done. */
    private int shaped;
    /** When something can be done to it again, in game time. */
    private long readyAt;

    public BakewareBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.BAKEWARE_BLOCK_ENTITY.get(), pos, state);
    }

    /** How many ticks it has been in a lit oven. */
    public int baked() {
        return baked;
    }

    public Shaping shaping() {
        return Shaping.of(kind());
    }

    /** How many of its {@link #shaping}'s strokes have been done. */
    public int shaped() {
        return shaped;
    }

    /** Whether there's dough in it that has to be pressed out before anything else goes in. */
    public boolean needsLining() {
        return !items().isEmpty() && shaped < shaping().lining();
    }

    /** Whether everything is in, but it still has to be shaped. */
    public boolean needsTopping() {
        return !needsLining() && shaped < shaping().strokes() && recipe().isPresent();
    }

    /** Whether there's nothing but the pressed out dough in it. */
    boolean isOnlyLined() {
        return shaping().isLined() && items().size() == 1 && !needsLining();
    }

    /** Whether the last stroke is over. */
    boolean isRested() {
        return level != null && level.getGameTime() >= readyAt;
    }

    /** One stroke. Check {@link #needsLining} or {@link #needsTopping}, and {@link #isRested} first. */
    void shape() {
        shaped++;
        boolean last = shaped == shaping().lining() || shaped == shaping().strokes();
        readyAt = level == null ? 0 : level.getGameTime() + (last ? REST_TICKS : STROKE_TICKS);
        changed();
    }

    @Override
    protected DishKind ownKind() {
        return DishKind.baked(kind(), items());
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
            shaped = shaping().strokes(); // or it couldn't have been picked up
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
    public boolean suits(ItemStack stack) {
        return baked == 0 && super.suits(stack) && !(shaping().isLined() && !items().isEmpty() && isDough(stack));
    }

    private static boolean isDough(ItemStack stack) {
        return Prepping.food(stack).is(ModTags.DOUGHS);
    }

    /** Pies and pizzas start with their dough, and that has to be pressed out. */
    @Override
    public Optional<Component> refusal(ItemStack stack) {
        String tin = "block.reikoscooking." + kind().getSerializedName();
        return needsLining() ? Optional.of(Component.translatable(tin + ".line"))
                : shaping().isLined() && items().isEmpty() && !isDough(stack) ? Optional.of(Component.translatable(tin + ".needs_dough"))
                : super.refusal(stack);
    }

    /** If the ingredients make a dish in another tin, that's what players are told. */
    @Override
    public Component hint() {
        Optional<DishRecipe> elsewhere = recipeElsewhere();
        if (elsewhere.isPresent()) {
            return Component.translatable("reikoscooking.tin.other", elsewhere.get().result().getHoverName(),
                    elsewhere.get().tool().item().getDescription());
        }
        return ownKind().needsFlour() && unfinished().isEmpty() && ownRecipe().isEmpty()
                ? Component.translatable("reikoscooking.tin.needs_flour", kind().item().getDescription()) : super.hint();
    }

    private Optional<DishRecipe> recipeElsewhere() {
        return level == null || isFinished() || recipe().isPresent() ? Optional.empty() : Arrays.stream(CookingTool.values())
                .filter(tool -> tool.isTin() && tool != kind()).flatMap(tool -> DishBook.find(level, tool, items()).stream()).findFirst();
    }

    /** Only while it's as good as raw. */
    @Override
    public boolean canTakeBack() {
        return super.canTakeBack() && baked < PanContents.BAKE_TICKS / 4;
    }

    @Override
    protected void itemsChanged() {
        baked = 0;
        shaped = items().isEmpty() ? 0 : Math.min(shaped, shaping().lining());
        super.itemsChanged();
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("baked", baked);
        tag.putInt("shaped", shaped);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        baked = tag.getInt("baked");
        shaped = tag.getInt("shaped");
    }
}
