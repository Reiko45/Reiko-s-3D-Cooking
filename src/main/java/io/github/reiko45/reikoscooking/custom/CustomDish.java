package io.github.reiko45.reikoscooking.custom;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.registry.ModTags;
import java.util.ArrayList;
import java.util.List;
import java.util.stream.Stream;
import java.util.stream.StreamSupport;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.locale.Language;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.ComponentUtils;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.component.ItemContainerContents;

/**
 * What a dish that a player made up consists of. On a recipe card, it's the dish that the card is about.
 *
 * @param ingredients what went in, the one that matters most first. {@link CustomCooking} puts them in order, so that
 *         the same ingredients always make the same dish
 * @param name what its cook called it, or empty if it's named after its ingredients
 * @param cook who called it that, or empty
 */
public record CustomDish(DishKind kind, ItemContainerContents ingredients, String name, String cook) {
    public static final int MAX_NAME_LENGTH = 40;
    /** The most ingredients that a dish is named after. */
    private static final int MAX_NAMED = 3;

    public static final Codec<CustomDish> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            DishKind.CODEC.fieldOf("kind").forGetter(CustomDish::kind),
            ItemContainerContents.CODEC.fieldOf("ingredients").forGetter(CustomDish::ingredients),
            Codec.STRING.optionalFieldOf("name", "").forGetter(CustomDish::name),
            Codec.STRING.optionalFieldOf("cook", "").forGetter(CustomDish::cook)).apply(instance, CustomDish::new));
    public static final StreamCodec<RegistryFriendlyByteBuf, CustomDish> STREAM_CODEC = StreamCodec.composite(
            DishKind.STREAM_CODEC, CustomDish::kind,
            ItemContainerContents.STREAM_CODEC, CustomDish::ingredients,
            ByteBufCodecs.STRING_UTF8, CustomDish::name,
            ByteBufCodecs.STRING_UTF8, CustomDish::cook, CustomDish::new);

    /** This dish as {@code cook} calls it. */
    public CustomDish named(String name, String cook) {
        return new CustomDish(kind, ingredients, name, cook);
    }

    public boolean isNamed() {
        return !name.isEmpty();
    }

    private Stream<ItemStack> stream() {
        return StreamSupport.stream(ingredients.nonEmptyItems().spliterator(), false);
    }

    /** The ingredients, with as many in each stack as went in. Don't change the stacks. */
    public List<ItemStack> stacks() {
        return stream().toList();
    }

    /** How many basic ingredients are in it, counting those of dishes that went into it. */
    public int size() {
        return stream().mapToInt(CustomDish::sizeOf).sum();
    }

    /** How many basic ingredients {@code stack} adds to a dish. */
    public static int sizeOf(ItemStack stack) {
        CustomDish dish = stack.get(ModRegistries.CUSTOM_DISH);
        return stack.getCount() * (dish == null ? 1 : dish.size());
    }

    /**
     * What the dish is about: everything but the seasoning, the bun, and the dough or batter that it's baked of. If there's
     * nothing else, that. Don't change the stacks.
     */
    public List<ItemStack> mains() {
        List<ItemStack> mains = basics().filter(stack -> !stack.is(ModTags.SEASONINGS) && !stack.is(ModRegistries.SLICED_BUN)).toList();
        if (kind.hasBase()) {
            List<ItemStack> flavours = mains.stream().filter(stack -> !stack.is(ModTags.BAKING_BASES)).toList();
            mains = flavours.isEmpty() ? mains : flavours;
        }
        return mains.isEmpty() ? basics().toList() : mains;
    }

    /** The ingredients, with those of nameless dishes that went into it in the place of those dishes. */
    private Stream<ItemStack> basics() {
        return stream().flatMap(stack -> {
            CustomDish dish = stack.get(ModRegistries.CUSTOM_DISH);
            return dish == null || dish.isNamed() ? Stream.of(stack) : dish.basics();
        });
    }

    /** What the dish is called: by its cook, or else after what's in it. */
    public Component title() {
        if (isNamed()) {
            return Component.literal(name);
        }
        List<ItemStack> mains = mains();
        List<Component> names = mains.stream().map(CustomDish::nameOf).distinct().toList();
        String key = "reikoscooking.dish." + kind.getSerializedName();
        if (names.size() == 1) {
            key += ".one";
        } else if (!mains.isEmpty() && mains.stream().allMatch(stack -> stack.is(ModTags.SWEETS))) {
            key += ".sweet";
        }
        return Component.translatable(key, list(names.subList(0, Math.min(MAX_NAMED, names.size()))));
    }

    /** "Beef", "Beef and Carrot" or "Beef, Carrot and Potato". */
    private static Component list(List<Component> names) {
        return switch (names.size()) {
            case 0 -> Component.empty();
            case 1 -> names.getFirst();
            default -> Component.translatable("reikoscooking.dish.list." + names.size(), names.toArray());
        };
    }

    /** Everything in the dish, each with how many of it. */
    public Component contents() {
        List<Component> all = new ArrayList<>();
        for (ItemStack stack : ingredients.nonEmptyItems()) {
            all.add(stack.getCount() == 1 ? nameOf(stack) : Component.translatable("reikoscooking.dish.count", nameOf(stack), stack.getCount()));
        }
        return ComponentUtils.formatList(all, name -> name);
    }

    /** What an ingredient is called in the name of a dish: "Beef" rather than "Raw Beef", if the language file has a name for that. */
    public static Component nameOf(ItemStack stack) {
        CustomDish dish = stack.get(ModRegistries.CUSTOM_DISH);
        if (dish != null) {
            return dish.title();
        }
        String key = "reikoscooking.ingredient." + BuiltInRegistries.ITEM.getKey(stack.getItem()).toLanguageKey();
        return Language.getInstance().has(key) ? Component.translatable(key) : stack.getItem().getName(stack);
    }
}
