package io.github.reiko45.reikoscooking.prep;

import io.github.reiko45.reikoscooking.custom.CustomDish;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import net.minecraft.ChatFormatting;
import net.minecraft.network.chat.Component;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;

/** Food that has been peeled or cut. Its {@link PreppedFood} says what it is, and in recipes it counts as that food. */
public class PreppedFoodItem extends Item {
    public PreppedFoodItem(Properties properties) {
        super(properties);
    }

    @Override
    public Component getName(ItemStack stack) {
        PreppedFood prepped = stack.get(ModRegistries.PREPPED);
        if (prepped == null) {
            return super.getName(stack);
        }
        String key = prepped.cut().map(cut -> "cut." + cut.getSerializedName())
                .or(() -> prepped.peel().map(peel -> "peel." + peel.getSerializedName())).orElse("cut.cubes");
        return Component.translatable("reikoscooking.prep." + key, CustomDish.nameOf(new ItemStack(prepped.food())));
    }

    @Override
    public void appendHoverText(ItemStack stack, TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        if (Prepping.next(stack).isPresent()) {
            tooltip.add(Component.translatable("item.reikoscooking.prepped_food.uncut").withStyle(ChatFormatting.GRAY));
        }
    }
}
