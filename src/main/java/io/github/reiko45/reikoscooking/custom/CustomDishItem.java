package io.github.reiko45.reikoscooking.custom;

import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.UseAnim;

/** A dish that a player made up. Its {@link CustomDish} says what's in it, which gives it its name and its colours. */
public class CustomDishItem extends Item {
    private final DishKind kind;

    public CustomDishItem(DishKind kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    @Override
    public Component getName(ItemStack stack) {
        CustomDish dish = stack.get(ModRegistries.CUSTOM_DISH);
        return dish == null ? super.getName(stack) : dish.title();
    }

    @Override
    public UseAnim getUseAnimation(ItemStack stack) {
        return kind == DishKind.JUICE ? UseAnim.DRINK : super.getUseAnimation(stack);
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        CustomDish dish = stack.get(ModRegistries.CUSTOM_DISH);
        if (dish != null) {
            describe(dish, tooltip);
        }
    }

    static void describe(CustomDish dish, List<Component> tooltip) {
        tooltip.add(dish.contents().copy().withStyle(ChatFormatting.GRAY));
        if (!dish.cook().isEmpty()) {
            tooltip.add(Component.translatable("reikoscooking.dish.cook", dish.cook()).withStyle(ChatFormatting.GOLD));
        }
    }
}
