package io.github.reiko45.reikoscooking.cooking;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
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

/** A dish stacked by hand on a cutting board: the base goes down first, then the layers, in any order. */
public record StackingRecipe(Ingredient base, List<Ingredient> layers, ItemStack result) implements Recipe<FoodInput> {
    @Override
    public boolean matches(FoodInput stack, Level level) {
        return missing(stack.items()).filter(List::isEmpty).isPresent();
    }

    /** The layers still to add to {@code items}, or nothing if they are not the start of this dish. */
    public Optional<List<Ingredient>> missing(List<ItemStack> items) {
        if (items.isEmpty() || !base.test(items.getFirst())) {
            return Optional.empty();
        }
        return Ingredients.missing(layers, items.subList(1, items.size()));
    }

    @Override
    public ItemStack assemble(FoodInput stack, HolderLookup.Provider registries) {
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
        all.add(base);
        all.addAll(layers);
        return all;
    }

    /** Kept out of the recipe book, which has no page for the cutting board. */
    @Override
    public boolean isSpecial() {
        return true;
    }

    @Override
    public RecipeSerializer<?> getSerializer() {
        return ModRegistries.STACKING_SERIALIZER.get();
    }

    @Override
    public RecipeType<?> getType() {
        return ModRegistries.STACKING.get();
    }

    public static final class Serializer implements RecipeSerializer<StackingRecipe> {
        private static final MapCodec<StackingRecipe> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
                Ingredient.CODEC_NONEMPTY.fieldOf("base").forGetter(StackingRecipe::base),
                Ingredient.CODEC_NONEMPTY.listOf(1, 8).fieldOf("layers").forGetter(StackingRecipe::layers),
                ItemStack.STRICT_CODEC.fieldOf("result").forGetter(StackingRecipe::result)).apply(instance, StackingRecipe::new));
        private static final StreamCodec<RegistryFriendlyByteBuf, StackingRecipe> STREAM_CODEC = StreamCodec.composite(
                Ingredient.CONTENTS_STREAM_CODEC, StackingRecipe::base,
                Ingredient.CONTENTS_STREAM_CODEC.apply(ByteBufCodecs.list()), StackingRecipe::layers,
                ItemStack.STREAM_CODEC, StackingRecipe::result, StackingRecipe::new);

        @Override
        public MapCodec<StackingRecipe> codec() {
            return CODEC;
        }

        @Override
        public StreamCodec<RegistryFriendlyByteBuf, StackingRecipe> streamCodec() {
            return STREAM_CODEC;
        }
    }
}
