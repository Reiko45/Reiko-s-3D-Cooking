package io.github.reiko45.reikoscooking.cooking;

import com.mojang.serialization.Codec;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.netty.buffer.ByteBuf;
import java.util.Arrays;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.tags.TagKey;
import net.minecraft.util.ByIdMap;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.item.crafting.Recipe;

/**
 * The cooking tools. Each is an item and a block with the same name as here.
 *
 * <p>Most of them take the place of the ones in Pam's HarvestCraft 2: Food Core. Nearly every HarvestCraft dish is a
 * shapeless crafting recipe with exactly one of those among its ingredients, which says how the dish is made. HarvestCraft
 * bakes everything in one kind of bakeware. Here, {@link BakingTins} says which dishes have a tin of their own.
 */
public enum CookingTool implements StringRepresentable {
    CUTTING_BOARD("cuttingboard", false),
    SKILLET("skillet", true),
    SAUCEPAN("saucepan", true),
    POT("pot", true),
    BAKEWARE("bakeware", true),
    PIE_DISH("piedish"),
    CAKE_TIN("caketin"),
    MUFFIN_TIN("muffintin"),
    LOAF_TIN("loaftin"),
    BAKING_SHEET("bakingsheet"),
    PIZZA_PAN("pizzapan"),
    MIXING_BOWL("mixingbowl", false),
    JUICER("juicer", false),
    GRINDER("grinder", false),
    ROLLER("roller", false);

    public static final Codec<CookingTool> CODEC = StringRepresentable.fromEnum(CookingTool::values);
    public static final StreamCodec<ByteBuf, CookingTool> STREAM_CODEC = ByteBufCodecs.idMapper(
            ByIdMap.continuous(CookingTool::ordinal, values(), ByIdMap.OutOfBoundsStrategy.ZERO), CookingTool::ordinal);

    private final TagKey<Item> tag;
    /** The item of HarvestCraft's that this takes the place of, if any. */
    private final Optional<ResourceLocation> harvestCraftsItem;
    private final boolean heated;
    private final boolean tin;

    /**
     * @param harvestCraftsName what HarvestCraft calls the tool in the names of its tag and its item
     * @param heated whether it's used on a stove or in its oven
     */
    CookingTool(String harvestCraftsName, boolean heated) {
        this.tag = tag(harvestCraftsName);
        this.harvestCraftsItem = Optional.of(ResourceLocation.fromNamespaceAndPath("pamhc2foodcore", harvestCraftsName + "item"));
        this.heated = heated;
        this.tin = harvestCraftsName.equals("bakeware");
    }

    /** One that HarvestCraft doesn't have: a tin to bake in. */
    CookingTool(String tagName) {
        this.tag = tag(tagName);
        this.harvestCraftsItem = Optional.empty();
        this.heated = true;
        this.tin = true;
    }

    private static TagKey<Item> tag(String name) {
        return TagKey.create(Registries.ITEM, ResourceLocation.fromNamespaceAndPath("c", "tool_" + name));
    }

    /** Whether it's used on a stove or in its oven. */
    public boolean isHeated() {
        return heated;
    }

    /** Whether it goes in the oven: the baking dish and every tin. */
    public boolean isTin() {
        return tin;
    }

    /** The shared item tag that recipes ask for this tool by. */
    public TagKey<Item> tag() {
        return tag;
    }

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    public ToolItem item() {
        return ModRegistries.TOOL_ITEMS.get(this).get();
    }

    /** The tool that {@code stack} is, if it's one of HarvestCraft's own, which this mod's have taken the place of. */
    public static Optional<CookingTool> ofHarvestCraft(ItemStack stack) {
        ResourceLocation item = BuiltInRegistries.ITEM.getKey(stack.getItem());
        return Arrays.stream(values()).filter(tool -> tool.harvestCraftsItem.filter(item::equals).isPresent()).findFirst();
    }

    /** HarvestCraft's own tools become this mod's, with the same name and contents. Anything else stays what it is. */
    public static ItemStack replaceHarvestCrafts(ItemStack stack) {
        return ofHarvestCraft(stack).map(tool -> stack.transmuteCopy(tool.item())).orElse(stack);
    }

    /** The tool that {@code stack} is, if any. */
    public static Optional<CookingTool> of(ItemStack stack) {
        for (CookingTool tool : values()) {
            if (stack.is(tool.tag)) {
                return Optional.of(tool);
            }
        }
        return Optional.empty();
    }

    /** The tool a recipe asks for, if any. */
    public static Optional<CookingTool> of(Recipe<?> recipe) {
        return recipe.getIngredients().stream().flatMap(ingredient -> of(ingredient).stream()).findFirst();
    }

    /**
     * The tool an ingredient asks for, if any. This compares tag names rather than testing items, so it
     * also works while data packs are still loading, before the tags have anything in them.
     */
    public static Optional<CookingTool> of(Ingredient ingredient) {
        if (!ingredient.isCustom()) {
            for (Ingredient.Value value : ingredient.getValues()) {
                if (value instanceof Ingredient.TagValue tagValue) {
                    for (CookingTool tool : values()) {
                        if (tool.tag.equals(tagValue.tag())) {
                            return Optional.of(tool);
                        }
                    }
                }
            }
        }
        return Optional.empty();
    }
}
