package io.github.reiko45.reikoscooking.cooking;

import com.mojang.serialization.DataResult;
import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.NonNullList;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.ExtraCodecs;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.item.crafting.SingleRecipeInput;
import net.minecraft.world.level.Level;

/**
 * One thing fried in a skillet, on both sides.
 *
 * @param sideTime how many ticks each side needs on the heat
 * @param burnTime how many ticks on the heat burn a side
 */
public record FryingRecipe(Ingredient ingredient, int sideTime, int burnTime, ItemStack result) implements Recipe<SingleRecipeInput> {
    @Override
    public boolean matches(SingleRecipeInput input, Level level) {
        return ingredient.test(input.item());
    }

    @Override
    public ItemStack assemble(SingleRecipeInput input, HolderLookup.Provider registries) {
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
        return NonNullList.of(Ingredient.EMPTY, ingredient);
    }

    /** Kept out of the recipe book, which has no page for the skillet. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRegistries.FRYING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRegistries.FRYING.get();
    }

    public static final class Serializer implements RecipeSerializer<FryingRecipe> {
        private static final MapCodec<FryingRecipe> CODEC = RecordCodecBuilder.<FryingRecipe>mapCodec(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(FryingRecipe::ingredient),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("side_time", 200).forGetter(FryingRecipe::sideTime),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("burn_time", 500).forGetter(FryingRecipe::burnTime),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(FryingRecipe::result)).apply(instance, FryingRecipe::new))
                .validate(recipe -> recipe.burnTime > recipe.sideTime ? DataResult.success(recipe)
                        : DataResult.error(() -> "burn_time must be longer than side_time"));
        private static final StreamCodec<RegistryFriendlyByteBuf, FryingRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, FryingRecipe::ingredient,
                ByteBufCodecs.VAR_INT, FryingRecipe::sideTime,
                ByteBufCodecs.VAR_INT, FryingRecipe::burnTime,
                ItemStack.STREAM_CODEC, FryingRecipe::result, FryingRecipe::new);

        @Override
        public MapCodec<FryingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, FryingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
