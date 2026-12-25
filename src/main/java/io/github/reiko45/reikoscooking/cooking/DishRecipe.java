package io.github.reiko45.reikoscooking.cooking;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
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
 */
public record DishRecipe(CookingTool tool, List<Ingredient> ingredients, ItemStack result) implements Recipe<FoodInput> {
    /** The most ingredients a dish can have: a crafting grid's worth, without the tool. */
    public static final int MAX_INGREDIENTS = 8;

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
        private static final MapCodec<DishRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                CookingTool.CODEC.fieldOf("tool").forGetter(DishRecipe::tool),
                Ingredient.CODEC_NONEMPTY.listOf(1, MAX_INGREDIENTS).fieldOf("ingredients").forGetter(DishRecipe::ingredients),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(DishRecipe::result)).apply(instance, DishRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, DishRecipe> STREAM_CODEC = StreamCodec.composite(
                CookingTool.STREAM_CODEC, DishRecipe::tool,
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list(MAX_INGREDIENTS)), DishRecipe::ingredients,
                ItemStack.STREAM_CODEC, DishRecipe::result, DishRecipe::new);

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
