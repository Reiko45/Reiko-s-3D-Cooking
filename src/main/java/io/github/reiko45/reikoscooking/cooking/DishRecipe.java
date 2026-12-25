package io.github.reiko45.reikoscooking.cooking;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikoscooking.custom.CustomDish;
import io.github.reiko45.reikoscooking.custom.DishKind;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.Level;

/**
 * A dish made in or on one cooking tool, from ingredients in any order. What has to be done with them depends on the
 * tool. {@link HandCooking} makes one of these from each of HarvestCraft's crafting recipes.
 *
 * @param baking how it's baked, if it's made in a tin
 */
public record DishRecipe(CookingTool tool, List<Ingredient> ingredients, ItemStack result, Optional<BakingTime> baking) implements Recipe<FoodInput> {
    /** The most ingredients a dish can have: a crafting grid's worth, without the tool. */
    public static final int MAX_INGREDIENTS = 8;

    /** Whatever goes in the oven has a time, even if nobody gave it one. */
    public DishRecipe {
        baking = !tool.isTin() ? Optional.empty() : baking.isPresent() ? baking : Optional.of(usualBaking(tool, result));
    }

    private static BakingTime usualBaking(CookingTool tool, ItemStack result) {
        CustomDish dish = result.get(ModRegistries.CUSTOM_DISH);
        return BakingTime.usual(dish == null ? DishKind.of(tool) : dish.kind());
    }

    @Override
    public boolean matches(FoodInput input, Level level) {
        return input.size() == ingredients.size() && Ingredients.missing(ingredients, input.items()).isPresent();
    }

    @Override
    public ItemStack assemble(FoodInput input, HolderLookup.Provider registries) {
        return result.copy();
    }

    @Override
    public boolean canCraftInDimensions(int width, int height) {
        return true;
    }

    @Override
    public ItemStack getResultItem(HolderLookup.Provider registries) {
        return result;
    }

    @Override
    public NonNullList<Ingredient> getIngredients() {
        NonNullList<Ingredient> all = NonNullList.create();
        all.addAll(ingredients);
        return all;
    }

    /** Kept out of the recipe book, which has no pages for cooking tools. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRegistries.DISH_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRegistries.DISH.get();
    }

    public static final class Serializer implements RecipeSerializer<DishRecipe> {
        public static final MapCodec<DishRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                CookingTool.CODEC.fieldOf("tool").forGetter(DishRecipe::tool),
                Ingredient.CODEC_NONEMPTY.listOf(1, MAX_INGREDIENTS).fieldOf("ingredients").forGetter(DishRecipe::ingredients),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(DishRecipe::result),
                BakingTime.CODEC.optionalFieldOf("baking").forGetter(DishRecipe::baking)).apply(instance, DishRecipe::new));
        public static final StreamCodec<RegistryFriendlyByteBuf, DishRecipe> STREAM_CODEC = StreamCodec.composite(
                CookingTool.STREAM_CODEC, DishRecipe::tool,
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(MAX_INGREDIENTS)), DishRecipe::ingredients,
                ItemStack.STREAM_CODEC, DishRecipe::result,
                ByteBufCodecs.optional(BakingTime.STREAM_CODEC), DishRecipe::baking, DishRecipe::new);

        @Override
        public MapCodec<DishRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, DishRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
