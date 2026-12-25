package io.github.reiko45.reikoscooking.bakeware;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishBook;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.custom.CustomCooking;
import io.github.reiko45.reikoscooking.custom.DishKind;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.Level;

/**
 * What a baking dish or a tin holds while it's carried around or in the oven.
 *
 * @param items the ingredients
 * @param choice which of the dishes they make it's going to be
 * @param dish the finished dish, or empty while there is none
 * @param baked how many ticks it has baked
 */
public record PanContents(ItemContainerContents items, int choice, ItemContainerContents dish, int baked) {
    /** How many ticks in a lit oven a dish takes to bake, and to burn. */
    public static final int BAKE_TICKS = 500;
    public static final int BURN_TICKS = 1000;

    public static final PanContents EMPTY = new PanContents(ItemContainerContents.EMPTY, 0, ItemContainerContents.EMPTY, 0);

    public static final Codec<PanContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemContainerContents.CODEC.fieldOf("items").forGetter(PanContents::items),
            Codec.INT.optionalFieldOf("choice", 0).forGetter(PanContents::choice),
            ItemContainerContents.CODEC.optionalFieldOf("dish", ItemContainerContents.EMPTY).forGetter(PanContents::dish),
            Codec.INT.optionalFieldOf("baked", 0).forGetter(PanContents::baked)).apply(instance, PanContents::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, PanContents> STREAM_CODEC = StreamCodec.composite(
            ItemContainerContents.STREAM_CODEC, PanContents::items,
            ByteBufCodecs.VAR_INT, PanContents::choice,
            ItemContainerContents.STREAM_CODEC, PanContents::dish,
            ByteBufCodecs.VAR_INT, PanContents::baked, PanContents::new);

    static PanContents of(List<ItemStack> items, int choice, ItemStack dish, int baked) {
        return new PanContents(ItemContainerContents.fromItems(items), choice, ItemContainerContents.fromItems(List.of(dish)), baked);
    }

    /** Copies of the ingredients. */
    public List<ItemStack> itemList() {
        return items.nonEmptyStream().toList();
    }

    /** A copy of the finished dish, or an empty stack while there is none. */
    public ItemStack dishStack() {
        return dish.copyOne();
    }

    /** Whether this can go in the oven in {@code tin}: it's something to bake, and isn't done yet. */
    public boolean isBakeable(CookingTool tin, Level level) {
        return dishStack().isEmpty() && !baking(tin, level).isEmpty();
    }

    /** What the ingredients bake into: a dish that a recipe has, or else one of the player's own. Don't change the stack. */
    private ItemStack baking(CookingTool tin, Level level) {
        List<ItemStack> items = itemList();
        List<DishRecipe> recipes = DishBook.find(level, tin, items);
        return recipes.isEmpty() ? CustomCooking.recipe(level, DishKind.baked(tin, items), items)
                .map(DishRecipe::result).orElse(ItemStack.EMPTY)
                : recipes.get(Math.min(choice, recipes.size() - 1)).result();
    }

    /** This after {@code baked} ticks in the oven in {@code tin}, with whatever has become of it. */
    public PanContents bakedFor(CookingTool tin, int baked, Level level) {
        ItemStack dish = ItemStack.EMPTY;
        if (baked >= BURN_TICKS) {
            dish = ModRegistries.BURNT_FOOD.get().getDefaultInstance();
        } else if (baked >= BAKE_TICKS) {
            dish = baking(tin, level).copy();
        }
        return of(itemList(), choice, dish, baked);
    }
}
