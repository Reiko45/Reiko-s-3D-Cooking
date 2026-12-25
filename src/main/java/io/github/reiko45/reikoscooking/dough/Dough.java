package io.github.reiko45.reikoscooking.dough;

import io.github.reiko45.reikosfarming.proofing.Proof;
import io.github.reiko45.reikosfarming.proofing.ProofingBasketBlock;
import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.registry.ModTags;
import java.util.List;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import org.jetbrains.annotations.Nullable;

/**
 * Making dough by hand. It's mixed in a bowl, kneaded on the mat of a rolling pin, and then either left to rise or
 * rolled out. What it has to be depends on what it's baked in. Recipes don't ask: they only see that it's dough.
 */
public final class Dough {
    /** What dough looks like, in the order that its models are numbered. */
    public enum Look {
        ROUGH, KNEADED, RISEN, SAGGED, ROLLED
    }

    private Dough() {
    }

    /** Whether dough has to be kneaded, risen or rolled out before it's cooked. */
    public static boolean isByHand() {
        return Config.DOUGH_BY_HAND.get();
    }

    public static boolean is(ItemStack stack) {
        return stack.is(ModTags.DOUGHS);
    }

    public static boolean isKneaded(ItemStack dough) {
        return dough.get(ModRegistries.DOUGH) == DoughStage.KNEADED;
    }

    public static boolean isRolled(ItemStack dough) {
        return dough.get(ModRegistries.DOUGH) == DoughStage.ROLLED;
    }

    /** Whether it's a ball that has risen well. */
    public static boolean isRisen(ItemStack dough) {
        return look(dough) == Look.RISEN;
    }

    public static Look look(ItemStack dough) {
        Proof proof = Rising.proofOf(dough);
        return isRolled(dough) ? Look.ROLLED : !isKneaded(dough) ? Look.ROUGH : proof == null ? Look.KNEADED
                : proof == Proof.OVER ? Look.SAGGED : Look.RISEN;
    }

    /** {@code stack} without anything that was done to it as dough, or {@code stack} itself if nothing was. */
    public static ItemStack plain(ItemStack stack) {
        if (!stack.has(ModRegistries.DOUGH) && Rising.proofOf(stack) == null) {
            return stack;
        }
        ItemStack plain = stack.copy();
        plain.remove(ModRegistries.DOUGH);
        Rising.setProof(plain, null);
        return plain;
    }

    /** {@code dough} after it was kneaded, which knocks the air out of it. */
    public static ItemStack kneaded(ItemStack dough) {
        ItemStack kneaded = dough.copy();
        kneaded.set(ModRegistries.DOUGH, DoughStage.KNEADED);
        Rising.setProof(kneaded, null);
        return kneaded;
    }

    public static ItemStack rolledOut(ItemStack dough) {
        ItemStack rolled = dough.copy();
        rolled.set(ModRegistries.DOUGH, DoughStage.ROLLED);
        return rolled;
    }

    /** {@code dough} after it rose as {@code proof} says, or as it was if that's null. */
    public static ItemStack risen(ItemStack dough, @Nullable Proof proof) {
        ItemStack risen = dough.copy();
        if (proof != null) {
            Rising.setProof(risen, proof);
        }
        return risen;
    }

    /** {@code dough} as it goes in {@code tool}. */
    public static ItemStack readyFor(CookingTool tool, ItemStack dough) {
        return switch (Need.of(tool)) {
            case NOTHING -> dough;
            case KNEADED -> kneaded(dough);
            case RISEN -> risen(kneaded(dough), Proof.PROOFED);
            case ROLLED, ROLLED_OR_RISEN -> rolledOut(kneaded(dough));
        };
    }

    /** What still has to be done to {@code stack} before it goes in {@code tool}, or nothing if it can go in or isn't dough. */
    public static Optional<Component> refusal(CookingTool tool, ItemStack stack) {
        Need need = isByHand() && is(stack) ? Need.of(tool) : Need.NOTHING;
        Look look = look(stack);
        String problem = switch (need) {
            case NOTHING -> null;
            case KNEADED -> look == Look.ROUGH ? "knead" : null;
            case RISEN -> switch (look) {
                case ROUGH -> "knead_and_rise";
                case KNEADED -> "rise";
                case RISEN -> null;
                case SAGGED -> "sagged";
                case ROLLED -> "was_rolled";
            };
            case ROLLED -> look == Look.ROUGH ? "knead_and_roll" : look == Look.ROLLED ? null : "roll";
            case ROLLED_OR_RISEN -> look == Look.ROUGH ? "knead" : look == Look.ROLLED || look == Look.RISEN ? null : "roll_or_rise";
        };
        return Optional.ofNullable(problem).map(key -> Component.translatable("reikoscooking.dough.first." + key));
    }

    /** What to do with {@code dough}, for its tooltip. */
    public static Component use(ItemStack dough) {
        return Component.translatable("reikoscooking.dough.use." + look(dough).name().toLowerCase(Locale.ROOT));
    }

    /** Whether there's nothing but dough in {@code items}. */
    static boolean isAll(List<ItemStack> items) {
        return !items.isEmpty() && items.stream().allMatch(Dough::is);
    }

    /** Dough has to be kneaded before it rises in a Proofing Basket too. It would have to rise all over again otherwise. */
    public static void onRightClickBlock(PlayerInteractEvent.RightClickBlock event) {
        ItemStack stack = event.getItemStack();
        if (isByHand() && is(stack) && !isKneaded(stack) && event.getLevel().getBlockState(event.getPos()).getBlock() instanceof ProofingBasketBlock) {
            if (!event.getLevel().isClientSide()) {
                event.getEntity().displayClientMessage(Component.translatable("reikoscooking.dough.first.knead"), true);
            }
            event.setCanceled(true);
            event.setCancellationResult(InteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        }
    }

    /** What dough has to be for each tool. */
    private enum Need {
        NOTHING, KNEADED, RISEN, ROLLED, ROLLED_OR_RISEN;

        static Need of(CookingTool tool) {
            return switch (tool) {
                case PIE_DISH, PIZZA_PAN, MUFFIN_TIN -> ROLLED;
                case LOAF_TIN -> RISEN;
                case BAKING_SHEET -> ROLLED_OR_RISEN; // cookies and pastries, or buns
                default -> tool.isHeated() ? KNEADED : NOTHING;
            };
        }
    }
}
