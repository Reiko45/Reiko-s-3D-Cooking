package io.github.reiko45.reikoscooking.registry;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.bakeware.BakewareBlock;
import io.github.reiko45.reikoscooking.bakeware.BakewareBlockEntity;
import io.github.reiko45.reikoscooking.bakeware.PanContents;
import io.github.reiko45.reikoscooking.board.CuttingBoardBlock;
import io.github.reiko45.reikoscooking.board.CuttingBoardBlockEntity;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.FryingRecipe;
import io.github.reiko45.reikoscooking.cooking.Meat;
import io.github.reiko45.reikoscooking.cooking.SlicingRecipe;
import io.github.reiko45.reikoscooking.cooking.StackingRecipe;
import io.github.reiko45.reikoscooking.cooking.ToolItem;
import io.github.reiko45.reikoscooking.cooking.VesselBlock;
import io.github.reiko45.reikoscooking.custom.CustomDish;
import io.github.reiko45.reikoscooking.custom.CustomDishItem;
import io.github.reiko45.reikoscooking.custom.DishKind;
import io.github.reiko45.reikoscooking.custom.RecipeCardItem;
import io.github.reiko45.reikoscooking.dough.DoughStage;
import io.github.reiko45.reikoscooking.dough.MixingBowlBlock;
import io.github.reiko45.reikoscooking.dough.RollingPinBlock;
import io.github.reiko45.reikoscooking.handtool.HandToolBlock;
import io.github.reiko45.reikoscooking.handtool.HandToolBlockEntity;
import io.github.reiko45.reikoscooking.prep.PreppedFood;
import io.github.reiko45.reikoscooking.prep.PreppedFoodItem;
import io.github.reiko45.reikoscooking.simmer.SimmerBlock;
import io.github.reiko45.reikoscooking.simmer.SimmerBlockEntity;
import io.github.reiko45.reikoscooking.skillet.SkilletBlock;
import io.github.reiko45.reikoscooking.skillet.SkilletBlockEntity;
import io.github.reiko45.reikoscooking.stove.StoveBlock;
import io.github.reiko45.reikoscooking.stove.StoveBlockEntity;
import java.util.EnumMap;
import java.util.Map;
import java.util.function.Function;
import java.util.function.Supplier;
import net.minecraft.core.BlockPos;
import net.minecraft.core.component.DataComponentType;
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
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.material.MapColor;
import net.minecraft.world.level.material.PushReaction;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.neoforge.registries.DeferredBlock;
import net.neoforged.neoforge.registries.DeferredHolder;
import net.neoforged.neoforge.registries.DeferredItem;
import net.neoforged.neoforge.registries.DeferredRegister;

/** Where the mod's blocks, items, recipe types and creative tab are registered. */
public final class ModRegistries {
    private static final DeferredRegister.Blocks BLOCKS = DeferredRegister.createBlocks(ReikosCooking.MOD_ID);
    private static final DeferredRegister.Items ITEMS = DeferredRegister.createItems(ReikosCooking.MOD_ID);
    private static final DeferredRegister<BlockEntityType<?>> BLOCK_ENTITIES =
            DeferredRegister.create(Registries.BLOCK_ENTITY_TYPE, ReikosCooking.MOD_ID);
    private static final DeferredRegister.DataComponents COMPONENTS =
            DeferredRegister.createDataComponents(Registries.DATA_COMPONENT_TYPE, ReikosCooking.MOD_ID);
    private static final DeferredRegister<RecipeType<?>> RECIPE_TYPES = DeferredRegister.create(Registries.RECIPE_TYPE, ReikosCooking.MOD_ID);
    private static final DeferredRegister<RecipeSerializer<?>> RECIPE_SERIALIZERS =
            DeferredRegister.create(Registries.RECIPE_SERIALIZER, ReikosCooking.MOD_ID);
    private static final DeferredRegister<CreativeModeTab> TABS = DeferredRegister.create(Registries.CREATIVE_MODE_TAB, ReikosCooking.MOD_ID);

    // --- Blocks

    /** The block that each cooking tool becomes when it's set down. */
    public static final Map<CookingTool, DeferredBlock<? extends VesselBlock>> TOOLS = new EnumMap<>(CookingTool.class);
    public static final DeferredBlock<CuttingBoardBlock> CUTTING_BOARD =
            tool(CookingTool.CUTTING_BOARD, CuttingBoardBlock::new, MapColor.WOOD, SoundType.WOOD);
    public static final DeferredBlock<SkilletBlock> SKILLET = tool(CookingTool.SKILLET, SkilletBlock::new, MapColor.COLOR_BLACK, SoundType.LANTERN);
    public static final DeferredBlock<SimmerBlock> SAUCEPAN = tool(CookingTool.SAUCEPAN,
            properties -> new SimmerBlock(CookingTool.SAUCEPAN, properties), MapColor.METAL, SoundType.LANTERN);
    public static final DeferredBlock<SimmerBlock> POT = tool(CookingTool.POT,
            properties -> new SimmerBlock(CookingTool.POT, properties), MapColor.COLOR_RED, SoundType.LANTERN);
    public static final DeferredBlock<BakewareBlock> BAKEWARE = tin(CookingTool.BAKEWARE, MapColor.COLOR_BLUE, SoundType.DECORATED_POT);
    public static final DeferredBlock<BakewareBlock> PIE_DISH = tin(CookingTool.PIE_DISH, MapColor.TERRACOTTA_WHITE, SoundType.DECORATED_POT);
    public static final DeferredBlock<BakewareBlock> CAKE_TIN = tin(CookingTool.CAKE_TIN, MapColor.METAL, SoundType.LANTERN);
    public static final DeferredBlock<BakewareBlock> MUFFIN_TIN = tin(CookingTool.MUFFIN_TIN, MapColor.METAL, SoundType.LANTERN);
    public static final DeferredBlock<BakewareBlock> LOAF_TIN = tin(CookingTool.LOAF_TIN, MapColor.COLOR_GRAY, SoundType.LANTERN);
    public static final DeferredBlock<BakewareBlock> BAKING_SHEET = tin(CookingTool.BAKING_SHEET, MapColor.METAL, SoundType.LANTERN);
    public static final DeferredBlock<BakewareBlock> PIZZA_PAN = tin(CookingTool.PIZZA_PAN, MapColor.METAL, SoundType.LANTERN);
    public static final DeferredBlock<MixingBowlBlock> MIXING_BOWL = tool(CookingTool.MIXING_BOWL, MixingBowlBlock::new, MapColor.METAL, SoundType.LANTERN);
    public static final DeferredBlock<HandToolBlock> JUICER = tool(CookingTool.JUICER,
            properties -> new HandToolBlock(CookingTool.JUICER, properties), MapColor.NONE, SoundType.GLASS);
    public static final DeferredBlock<HandToolBlock> GRINDER = tool(CookingTool.GRINDER,
            properties -> new HandToolBlock(CookingTool.GRINDER, properties), MapColor.STONE, SoundType.STONE);
    public static final DeferredBlock<RollingPinBlock> ROLLER = tool(CookingTool.ROLLER, RollingPinBlock::new, MapColor.WOOL, SoundType.WOOL);
    public static final DeferredBlock<StoveBlock> KITCHEN_STOVE = BLOCKS.registerBlock("kitchen_stove", StoveBlock::new,
            BlockBehaviour.Properties.of().mapColor(MapColor.COLOR_BLACK).strength(3.5F).requiresCorrectToolForDrops().sound(SoundType.METAL)
                    .noOcclusion().lightLevel(state -> state.getValue(StoveBlock.LIT) ? 9 : 0));

    public static final Supplier<BlockEntityType<CuttingBoardBlockEntity>> CUTTING_BOARD_BLOCK_ENTITY = BLOCK_ENTITIES.register("cutting_board",
            () -> BlockEntityType.Builder.of(CuttingBoardBlockEntity::new, CUTTING_BOARD.get()).build(null));
    public static final Supplier<BlockEntityType<SkilletBlockEntity>> SKILLET_BLOCK_ENTITY = BLOCK_ENTITIES.register("skillet",
            () -> BlockEntityType.Builder.of(SkilletBlockEntity::new, SKILLET.get()).build(null));
    public static final Supplier<BlockEntityType<SimmerBlockEntity>> SIMMER_BLOCK_ENTITY = BLOCK_ENTITIES.register("simmer",
            () -> BlockEntityType.Builder.of(SimmerBlockEntity::new, SAUCEPAN.get(), POT.get()).build(null));
    public static final Supplier<BlockEntityType<BakewareBlockEntity>> BAKEWARE_BLOCK_ENTITY = BLOCK_ENTITIES.register("bakeware",
            () -> BlockEntityType.Builder.of(BakewareBlockEntity::new, BAKEWARE.get(), PIE_DISH.get(), CAKE_TIN.get(), MUFFIN_TIN.get(),
                    LOAF_TIN.get(), BAKING_SHEET.get(), PIZZA_PAN.get()).build(null));
    public static final Supplier<BlockEntityType<HandToolBlockEntity>> HAND_TOOL_BLOCK_ENTITY = BLOCK_ENTITIES.register("hand_tool",
            () -> BlockEntityType.Builder.of(ModRegistries::handTool, MIXING_BOWL.get(), JUICER.get(), GRINDER.get(), ROLLER.get()).build(null));
    public static final Supplier<BlockEntityType<StoveBlockEntity>> STOVE_BLOCK_ENTITY = BLOCK_ENTITIES.register("kitchen_stove",
            () -> BlockEntityType.Builder.of(StoveBlockEntity::new, KITCHEN_STOVE.get()).build(null));

    // --- Items

    public static final DeferredItem<BlockItem> KITCHEN_STOVE_ITEM = ITEMS.registerSimpleBlockItem(KITCHEN_STOVE);
    public static final Map<CookingTool, DeferredItem<ToolItem>> TOOL_ITEMS = new EnumMap<>(CookingTool.class);

    static {
        TOOLS.forEach((tool, block) -> TOOL_ITEMS.put(tool, ITEMS.registerItem(tool.getSerializedName(),
                properties -> new ToolItem(block.get(), properties), new Item.Properties().stacksTo(1))));
    }

    public static final DeferredItem<Item> KITCHEN_KNIFE = ITEMS.registerSimpleItem("kitchen_knife", new Item.Properties().durability(250));
    public static final DeferredItem<Item> PEELER = ITEMS.registerSimpleItem("peeler", new Item.Properties().durability(250));
    public static final DeferredItem<Item> SLICED_BUN = ITEMS.registerSimpleItem("sliced_bun", food(4, 0.6F));
    /** The patties that ground meats fry into. */
    public static final Map<Meat, DeferredItem<Item>> PATTIES = new EnumMap<>(Meat.class);
    public static final DeferredItem<Item> BURGER_PATTY = patty(Meat.BEEF, "burger_patty");

    static {
        for (Meat meat : Meat.values()) {
            if (meat != Meat.BEEF) {
                patty(meat, meat.getSerializedName() + "_patty");
            }
        }
    }

    /** What anything left on the heat too long turns into. */
    public static final DeferredItem<Item> BURNT_FOOD = ITEMS.registerSimpleItem("burnt_food", food(1, 0.1F));

    /** Every food that has been peeled or cut. */
    public static final DeferredItem<PreppedFoodItem> PREPPED_FOOD = ITEMS.registerItem("prepped_food", PreppedFoodItem::new);

    /** What a prepped food is, and what has been done to it. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PreppedFood>> PREPPED = COMPONENTS.registerComponentType(
            "prepped", builder -> builder.persistent(PreppedFood.CODEC).networkSynchronized(PreppedFood.STREAM_CODEC).cacheEncoding());

    /** The dishes that players make up. */
    public static final Map<DishKind, DeferredItem<CustomDishItem>> CUSTOM_DISHES = new EnumMap<>(DishKind.class);

    static {
        for (DishKind kind : DishKind.values()) {
            CUSTOM_DISHES.put(kind, ITEMS.registerItem("custom_" + kind.getSerializedName(), properties -> new CustomDishItem(kind, properties)));
        }
    }

    public static final DeferredItem<RecipeCardItem> RECIPE_CARD = ITEMS.registerItem("recipe_card", RecipeCardItem::new);

    /** What a dish that a player made up consists of, or what the recipe on a card is for. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<CustomDish>> CUSTOM_DISH = COMPONENTS.registerComponentType(
            "custom_dish", builder -> builder.persistent(CustomDish.CODEC).networkSynchronized(CustomDish.STREAM_CODEC).cacheEncoding());

    /** What has been done to dough by hand. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<DoughStage>> DOUGH = COMPONENTS.registerComponentType(
            "dough", builder -> builder.persistent(DoughStage.CODEC).networkSynchronized(DoughStage.STREAM_CODEC));

    /** What's in a baking dish that's being carried. */
    public static final DeferredHolder<DataComponentType<?>, DataComponentType<PanContents>> PAN_CONTENTS = COMPONENTS.registerComponentType(
            "pan_contents", builder -> builder.persistent(PanContents.CODEC).networkSynchronized(PanContents.STREAM_CODEC));

    // --- Recipe types

    public static final Supplier<RecipeType<SlicingRecipe>> SLICING = recipeType("slicing");
    public static final Supplier<RecipeType<FryingRecipe>> FRYING = recipeType("frying");
    public static final Supplier<RecipeType<StackingRecipe>> STACKING = recipeType("stacking");
    public static final Supplier<RecipeType<DishRecipe>> DISH = recipeType("dish");
    public static final Supplier<RecipeSerializer<?>> SLICING_SERIALIZER = RECIPE_SERIALIZERS.register("slicing", SlicingRecipe.Serializer::new);
    public static final Supplier<RecipeSerializer<?>> FRYING_SERIALIZER = RECIPE_SERIALIZERS.register("frying", FryingRecipe.Serializer::new);
    public static final Supplier<RecipeSerializer<?>> STACKING_SERIALIZER = RECIPE_SERIALIZERS.register("stacking", StackingRecipe.Serializer::new);

    public static final Supplier<RecipeSerializer<?>> DISH_SERIALIZER = RECIPE_SERIALIZERS.register("dish", DishRecipe.Serializer::new);

    static {
        TABS.register("cooking", () -> CreativeModeTab.builder()
                .title(Component.translatable("itemGroup.reikoscooking"))
                .withTabsBefore(CreativeModeTabs.FOOD_AND_DRINKS)
                .icon(() -> KITCHEN_STOVE_ITEM.get().getDefaultInstance())
                // Players' own dishes and prepped food are nothing without what they're made of.
                .displayItems((parameters, output) -> ITEMS.getEntries().stream().map(DeferredHolder::get)
                        .filter(item -> !(item instanceof CustomDishItem || item instanceof PreppedFoodItem)).forEach(output::accept))
                .build());
    }

    private ModRegistries() {
    }

    public static void register(IEventBus modEventBus) {
        BLOCKS.register(modEventBus);
        ITEMS.register(modEventBus);
        BLOCK_ENTITIES.register(modEventBus);
        COMPONENTS.register(modEventBus);
        RECIPE_TYPES.register(modEventBus);
        RECIPE_SERIALIZERS.register(modEventBus);
        TABS.register(modEventBus);
    }

    /** Which class remembers what's in a hand tool depends on the block. */
    private static HandToolBlockEntity handTool(BlockPos pos, BlockState state) {
        return (HandToolBlockEntity) ((HandToolBlock) state.getBlock()).newBlockEntity(pos, state);
    }

    private static <B extends VesselBlock> DeferredBlock<B> tool(CookingTool tool, Function<BlockBehaviour.Properties, B> factory,
            MapColor color, SoundType sound) {
        DeferredBlock<B> block = BLOCKS.registerBlock(tool.getSerializedName(), factory, BlockBehaviour.Properties.of().mapColor(color)
                .strength(0.5F).sound(sound).noOcclusion().noLootTable().pushReaction(PushReaction.DESTROY));
        TOOLS.put(tool, block);
        return block;
    }

    private static DeferredBlock<BakewareBlock> tin(CookingTool tin, MapColor color, SoundType sound) {
        return tool(tin, properties -> new BakewareBlock(tin, properties), color, sound);
    }

    private static DeferredItem<Item> patty(Meat meat, String name) {
        DeferredItem<Item> patty = ITEMS.registerSimpleItem(name, food(6, 0.7F));
        PATTIES.put(meat, patty);
        return patty;
    }

    private static Item.Properties food(int nutrition, float saturation) {
        return new Item.Properties().food(new FoodProperties.Builder().nutrition(nutrition).saturationModifier(saturation).build());
    }

    private static <T extends Recipe<?>> Supplier<RecipeType<T>> recipeType(String name) {
        return RECIPE_TYPES.register(name, () -> RecipeType.simple(ReikosCooking.id(name)));
    }
}
