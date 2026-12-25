package io.github.reiko45.reikoscooking.dough;

import io.github.reiko45.reikosfarming.caskwood.CaskWoods;
import io.github.reiko45.reikosfarming.cellar.RootCellars;
import io.github.reiko45.reikosfarming.proofing.Proof;
import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.proofing.ProofingBasketBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import org.jetbrains.annotations.Nullable;

/**
 * How dough rises. That goes by the rules and settings of Reiko's Farming, and its mark on the dough, so it makes no
 * difference whether dough rises in a mixing bowl or in a Proofing Basket.
 *
 * @param ticks how far it has risen, in ticks at room temperature
 * @param warm how many of those it did somewhere warm
 */
public record Rising(int ticks, int warm) {
    public static final Rising NOT_YET = new Rising(0, 0);

    /** How well {@code dough} has risen, or null if it hasn't. */
    static @Nullable Proof proofOf(ItemStack dough) {
        return dough.get(Proofing.PROOF);
    }

    static void setProof(ItemStack dough, @Nullable Proof proof) {
        dough.set(Proofing.PROOF, proof);
    }

    /** How many ticks at room temperature it takes. */
    public static int needed() {
        return ProofingBasketBlockEntity.proofingTime();
    }

    /** Next to a fire or in a hot place dough rises twice as fast. */
    public static boolean isWarm(Level level, BlockPos pos) {
        return CaskWoods.isWarm(level, pos);
    }

    /** In a cellar or in the snow it takes four times as long. */
    public static boolean isCold(Level level, BlockPos pos) {
        return !isWarm(level, pos) && (RootCellars.isInCellar(level, pos) || level.getBiome(pos).value().coldEnoughToSnow(pos));
    }

    /** This after {@code time} more ticks at {@code pos}. */
    public Rising after(int time, Level level, BlockPos pos) {
        boolean isWarm = isWarm(level, pos);
        int more = isWarm ? 2 * time : isCold(level, pos) ? Math.max(1, time / 4) : time;
        int left = Math.max(0, needed() - ticks);
        // There's nothing left to happen to it once it has sagged.
        int most = needed() + Math.max(0, ProofingBasketBlockEntity.overproofTime()) + 1;
        return new Rising(Math.min(ticks + more, most), warm + (isWarm ? Math.min(more, left) : 0));
    }

    /** This once {@code more} dough that hasn't risen at all is kneaded into {@code pieces}. */
    public Rising sharedWith(int pieces, int more) {
        return new Rising(ticks * pieces / (pieces + more), warm * pieces / (pieces + more));
    }

    /** From 0 to 1. */
    public float progress() {
        return Math.min(1.0F, (float) ticks / needed());
    }

    /** How well it has risen, or null if it isn't done. */
    public @Nullable Proof proof() {
        if (ticks < needed()) {
            return null;
        }
        int sags = ProofingBasketBlockEntity.overproofTime();
        return sags > 0 && ticks >= needed() + sags ? Proof.OVER : 2 * warm >= needed() ? Proof.WARM : Proof.PROOFED;
    }
}
