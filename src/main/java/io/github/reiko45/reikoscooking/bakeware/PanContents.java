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
import java.util.Optional;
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
 * @param baked how far it has baked
 */
public record PanContents(ItemContainerContents items, int choice, ItemContainerContents dish, Baked baked) {
    public static final PanContents EMPTY = new PanContents(ItemContainerContents.EMPTY, 0, ItemContainerContents.EMPTY, Baked.RAW);

    public static final Codec<PanContents> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            ItemContainerContents.CODEC.fieldOf("items").forGetter(PanContents::items),
            Codec.INT.optionalFieldOf("choice", 0).forGetter(PanContents::choice),
            ItemContainerContents.CODEC.optionalFieldOf("dish", ItemContainerContents.EMPTY).forGetter(PanContents::dish),
            // Not "baked": up to 0.12.0 that was a number of ticks.
            Baked.CODEC.optionalFieldOf("done", Baked.RAW).forGetter(PanContents::baked)).apply(instance, PanContents::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, PanContents> STREAM_CODEC = StreamCodec.composite(
            ItemContainerContents.STREAM_CODEC, PanContents::items,
            ByteBufCodecs.VAR_INT, PanContents::choice,
            ItemContainerContents.STREAM_CODEC, PanContents::dish,
            Baked.STREAM_CODEC, PanContents::baked, PanContents::new);

    static PanContents of(List<ItemStack> items, int choice, ItemStack dish, Baked baked) {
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
        return dishStack().isEmpty() && recipe(tin, level).isPresent();
    }

    /** What the ingredients bake into: a dish that a recipe has, or else one of the player's own. */
    public Optional<DishRecipe> recipe(CookingTool tin, Level level) {
        List<ItemStack> items = itemList();
        List<DishRecipe> recipes = DishBook.find(level, tin, items);
        return recipes.isEmpty() ? CustomCooking.recipe(level, DishKind.baked(tin, items), items)
                : Optional.of(recipes.get(Math.min(choice, recipes.size() - 1)));
    }

    /** This once it's {@code baked} in {@code tin}, with whatever has become of it. */
    public PanContents bakedTo(Baked baked, CookingTool tin, Level level) {
        ItemStack dish = baked.isBurnt() ? ModRegistries.BURNT_FOOD.get().getDefaultInstance()
                : baked.isDone() ? recipe(tin, level).map(recipe -> recipe.result().copy()).orElse(ItemStack.EMPTY) : ItemStack.EMPTY;
        return of(itemList(), choice, dish, baked);
    }
}
