package io.github.reiko45.reikoscooking.registry;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.board.CuttingBoardBlock;
import io.github.reiko45.reikoscooking.board.CuttingBoardBlockEntity;
import io.github.reiko45.reikoscooking.cooking.FryingRecipe;
import io.github.reiko45.reikoscooking.cooking.SlicingRecipe;
import io.github.reiko45.reikoscooking.cooking.StackingRecipe;
import io.github.reiko45.reikoscooking.skillet.SkilletBlock;
import io.github.reiko45.reikoscooking.skillet.SkilletBlockEntity;
import io.github.reiko45.reikoscooking.stove.StoveBlock;
import io.github.reiko45.reikoscooking.stove.StoveBlockEntity;
import java.util.function.Supplier;
import net.minecraft.core.registries.Registries;
import net.minecraft.network.chat.Component;
import net.minecraft.world.food.FoodProperties;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.CreativeModeTab;
import net.minecraft.world.item.CreativeModeTabs;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.crafting.Recipe;
import net.minecraft.world.item.crafting.RecipeSerializer;
import net.minecraft.world.item.crafting.RecipeType;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockBehaviour;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Where the mod's blocks, items, recipe types and creative tab are registered. */
public final class ModRegistries {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ReikosCooking.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ReikosCooking.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ReikosCooking.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, ReikosCooking.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, ReikosCooking.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ReikosCooking.MOD_ID);

    // --- Blocks. The cutting board and the skillet have no items: HarvestCraft's own tools are what you place.

    public static final DeferredBlock<CuttingBoardBlock> CUTTING_BOARD = BLOCKS.registerBlock("cutting_board", CuttingBoardBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.WOOD).strength(0.5F).sound(SoundType.WOOD).noOcclusion().noLootTable()
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<SkilletBlock> SKILLET = BLOCKS.registerBlock("skillet", SkilletBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_ORANGE).strength(0.5F).sound(SoundType.LANTERN).noOcclusion().noLootTable()
                    .pushReaction(PushReaction.DESTROY));
    public static final DeferredBlock<StoveBlock> KITCHEN_STOVE = BLOCKS.registerBlock("kitchen_stove", StoveBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.5F).requiresCorrectToolForDrops().sound(SoundType.METAL)
                    .noOcclusion().lightLevel(state -> state.getValue(StoveBlock.LIT) ? 9 : 0));

    public static final Supplier<BlockEntityType<CuttingBoardBlockEntity>> CUTTING_BOARD_BLOCK_ENTITY = BLOCK_ENTITIES.register("cutting_board",
            () -> BlockEntityType.Builder.of(CuttingBoardBlockEntity::new, CUTTING_BOARD.get()).build(null));
    public static final Supplier<BlockEntityType<SkilletBlockEntity>> SKILLET_BLOCK_ENTITY = BLOCK_ENTITIES.register("skillet",
            () -> BlockEntityType.Builder.of(SkilletBlockEntity::new, SKILLET.get()).build(null));
    public static final Supplier<BlockEntityType<StoveBlockEntity>> STOVE_BLOCK_ENTITY = BLOCK_ENTITIES.register("kitchen_stove",
            () -> BlockEntityType.Builder.of(StoveBlockEntity::new, KITCHEN_STOVE.get()).build(null));

    // --- Items

    public static final DeferredItem<BlockItem> KITCHEN_STOVE_ITEM = ITEMS.registerSimpleBlockItem(KITCHEN_STOVE);
    public static final DeferredItem<Item> KITCHEN_KNIFE = ITEMS.registerSimpleItem("kitchen_knife", new Item.Properties().durability(250));
    public static final DeferredItem<Item> SLICED_BUN = ITEMS.registerSimpleItem("sliced_bun", food(4, 0.6F));
    public static final DeferredItem<Item> BURGER_PATTY = ITEMS.registerSimpleItem("burger_patty", food(6, 0.7F));
    /** What anything left too long in a skillet turns into. */
    public static final DeferredItem<Item> BURNT_FOOD = ITEMS.registerSimpleItem("burnt_food", food(1, 0.1F));

    // --- Recipe types

    public static final Supplier<RecipeType<SlicingRecipe>> SLICING = recipeType("slicing");
    public static final Supplier<RecipeType<FryingRecipe>> FRYING = recipeType("frying");
    public static final Supplier<RecipeType<StackingRecipe>> STACKING = recipeType("stacking");
    public static final Supplier<RecipeSerializer<?>> SLICING_SERIALIZER = RECIPE_SERIALIZERS.register("slicing", SlicingRecipe.Serializer::new);
    public static final Supplier<RecipeSerializer<?>> FRYING_SERIALIZER = RECIPE_SERIALIZERS.register("frying", FryingRecipe.Serializer::new);
    public static final Supplier<RecipeSerializer<?>> STACKING_SERIALIZER = RECIPE_SERIALIZERS.register("stacking", StackingRecipe.Serializer::new);

    static {
        TABS.register("cooking", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.reikoscooking"))
                .withTabsBefore(CreativeModeTabs.FOOD_AND_DRINKS)
                .icon(() -> KITCHEN_STOVE_ITEM.get().getDefaultInstance())
                .displayItems((parameters, output) -> ITEMS.getEntries().forEach(item -> output.accept(item.get())))
                .build());
    }

    private ModRegistries() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        TABS.register(modEventBus);
    }

    private static Item.Properties food(int nutrition, float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build());
    }

    private static <T extends Recipe<?>> Supplier<RecipeType<T>> recipeType(String name) {
        return RECIPE_TYPES.register(name, () -> RecipeType.simple(ReikosCooking.id(name)));
    }
}
