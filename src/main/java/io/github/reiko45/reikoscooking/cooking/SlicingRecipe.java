package io.github.reiko45.reikoscooking.cooking;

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

/** One thing on a cutting board, cut with {@code cuts} strokes of a tool. */
public record SlicingRecipe(Ingredient ingredient, Ingredient tool, int cuts, ItemStack result) implements Recipe<SingleRecipeInput> {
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

    /** Kept out of the recipe book, which has no page for the cutting board. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRegistries.SLICING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRegistries.SLICING.get();
    }

    public static final class Serializer implements RecipeSerializer<SlicingRecipe> {
        private static final MapCodec<SlicingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("ingredient").forGetter(SlicingRecipe::ingredient),
                Ingredient.CODEC_NONEMPTY.fieldOf("tool").forGetter(SlicingRecipe::tool),
                ExtraCodecs.POSITIVE_INT.optionalFieldOf("cuts", 3).forGetter(SlicingRecipe::cuts),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(SlicingRecipe::result)).apply(instance, SlicingRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, SlicingRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, SlicingRecipe::ingredient,
                Ingredient.CONTENTS_STREAM_CODEC, SlicingRecipe::tool,
                ByteBufCodecs.VAR_INT, SlicingRecipe::cuts,
                ItemStack.STREAM_CODEC, SlicingRecipe::result, SlicingRecipe::new);

        @Override
        public MapCodec<SlicingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, SlicingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
