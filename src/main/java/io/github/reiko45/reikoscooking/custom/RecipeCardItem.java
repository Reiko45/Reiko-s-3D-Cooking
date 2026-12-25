package io.github.reiko45.reikoscooking.custom;

import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import java.util.function.BiConsumer;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.network.chat.Component;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.InteractionResultHolder;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.UseOnContext;
import net.minecraft.world.level.Level;

/**
 * A card to write a recipe on. Using a blank one on a tool with a dish of the player's own in it, or with the dish in
 * the other hand, asks for a name and saves the recipe in {@link SavedDishes}. The card then tells how the dish is made.
 */
public class RecipeCardItem extends Item {
    /** Asks the player what to call a dish. The position is that of the tool it's in, if it isn't in the player's hand. Set on clients. */
    public static BiConsumer<ItemStack, Optional<BlockPos>> askForName = (dish, tool) -> {
    };

    public RecipeCardItem(Properties properties) {
        super(properties);
    }

    public static boolean isBlank(ItemStack stack) {
        return stack.is(ModRegistries.RECIPE_CARD) && !stack.has(ModRegistries.CUSTOM_DISH);
    }

    /** The dish that a blank card in {@code hand} would be about, if it isn't used on a tool. */
    private static Optional<ItemStack> inOtherHand(Player player, InteractionHand hand) {
        ItemStack other = player.getItemInHand(hand == InteractionHand.MAIN_HAND ? InteractionHand.OFF_HAND : InteractionHand.MAIN_HAND);
        return other.getItem() instanceof CustomDishItem && other.has(ModRegistries.CUSTOM_DISH) ? Optional.of(other) : Optional.empty();
    }

    /** The dish that {@code player} is writing down with a blank card in {@code hand}, in the tool at {@code tool} or in the other hand. */
    static Optional<CustomDish> dish(Player player, InteractionHand hand, Optional<BlockPos> tool) {
        return tool.map(pos -> player.level().getBlockEntity(pos) instanceof VesselBlockEntity vessel ? vessel.ownDish() : Optional.<ItemStack>empty())
                .orElseGet(() -> inOtherHand(player, hand)).map(dish -> dish.get(ModRegistries.CUSTOM_DISH));
    }

    @Override
    public InteractionResult useOn(UseOnContext context) {
        Level level = context.getLevel();
        if (!isBlank(context.getItemInHand()) || !(level.getBlockEntity(context.getClickedPos()) instanceof VesselBlockEntity vessel)
                || context.getPlayer() == null) {
            return InteractionResult.PASS;
        }
        Optional<ItemStack> dish = vessel.ownDish();
        if (level.isClientSide()) {
            dish.ifPresent(found -> askForName.accept(found, Optional.of(context.getClickedPos())));
        } else if (dish.isEmpty()) {
            context.getPlayer().displayClientMessage(Component.translatable("item.reikoscooking.recipe_card.no_dish"), true);
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    public InteractionResultHolder<ItemStack> use(Level level, Player player, InteractionHand hand) {
        ItemStack card = player.getItemInHand(hand);
        if (!isBlank(card)) {
            return InteractionResultHolder.pass(card);
        }
        Optional<ItemStack> dish = inOtherHand(player, hand);
        if (level.isClientSide()) {
            dish.ifPresent(found -> askForName.accept(found, Optional.empty()));
        } else if (dish.isEmpty()) {
            player.displayClientMessage(Component.translatable("item.reikoscooking.recipe_card.no_dish"), true);
        }
        return InteractionResultHolder.sidedSuccess(card, level.isClientSide());
    }

    @Override
    public Component getName(ItemStack stack) {
        CustomDish dish = stack.get(ModRegistries.CUSTOM_DISH);
        return dish == null ? super.getName(stack) : Component.translatable("item.reikoscooking.recipe_card.written", dish.title());
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CustomDish dish = stack.get(ModRegistries.CUSTOM_DISH);
        if (dish == null) {
            tooltip.add(Component.translatable("item.reikoscooking.recipe_card.hint").withStyle(ChatFormatting.GRAY));
            return;
        }
        tooltip.add(Component.translatable("item.reikoscooking.recipe_card.tool", ModRegistries.TOOLS.get(dish.kind().tool()).get().getName())
                .withStyle(ChatFormatting.GRAY));
        CustomDishItem.describe(dish, tooltip);
    }
}
