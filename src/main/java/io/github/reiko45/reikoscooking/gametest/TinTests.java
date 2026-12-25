package io.github.reiko45.reikoscooking.gametest;

import static io.github.reiko45.reikoscooking.gametest.Kitchen.BASE;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.TOP;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.assertHas;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.click;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.doughFor;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.foodCore;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.onCounter;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.bakeware.BakewareBlockEntity;
import io.github.reiko45.reikoscooking.bakeware.PanContents;
import io.github.reiko45.reikoscooking.bakeware.Shaping;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.OvenHeat;
import io.github.reiko45.reikoscooking.custom.CustomCooking;
import io.github.reiko45.reikoscooking.custom.DishKind;
import io.github.reiko45.reikoscooking.prep.Prepping;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.registry.ModTags;
import java.util.Arrays;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import java.util.Optional;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Lines, fills and tops the baking tins. */
@GameTestHolder(ReikosCooking.MOD_ID)
@PrefixGameTestTemplate(false)
public final class TinTests {
    private static final ItemStack NOTHING = ItemStack.EMPTY;

    private TinTests() {
    }

    private static ItemStack prepped(Item item) {
        return Prepping.finished(new ItemStack(item));
    }

    /** One click with an empty hand every six ticks, {@code count} times from tick {@code from} on. */
    private static void clicks(GameTestHelper helper, Player player, int from, int count) {
        for (int i = 0; i < count; i++) {
            helper.runAtTickTime(from + 6L * i, () -> click(helper, player, TOP, NOTHING));
        }
    }

    /** Bakes are made in the tin they'd be made in at home, and everything that's made on dough has some. */
    @GameTest(template = "empty")
    public static void bakesHaveTheirTins(GameTestHelper helper) {
        Map<String, CookingTool> tools = new HashMap<>();
        Map<CookingTool, Integer> counts = new EnumMap<>(CookingTool.class);
        helper.getLevel().getRecipeManager().getAllRecipesFor(ModRegistries.DISH.get()).forEach(holder -> {
            DishRecipe dish = holder.value();
            tools.put(BuiltInRegistries.ITEM.getKey(dish.result().getItem()).getPath(), dish.tool());
            counts.merge(dish.tool(), 1, Integer::sum);
            helper.assertTrue(!Shaping.of(dish.tool()).isLined() || dish.ingredients().stream()
                    .anyMatch(ingredient -> Arrays.stream(ingredient.getItems()).allMatch(stack -> stack.is(ModTags.DOUGHS))),
                    dish.result() + " should have dough in it");
        });
        Map.of("applepieitem", CookingTool.PIE_DISH, "moonberry_pie", CookingTool.PIE_DISH, "chocolatecakeitem", CookingTool.CAKE_TIN,
                "applemuffinitem", CookingTool.MUFFIN_TIN, "bread", CookingTool.LOAF_TIN, "sugarcookieitem", CookingTool.BAKING_SHEET,
                "pepperonipizzaitem", CookingTool.PIZZA_PAN, "lasagnaitem", CookingTool.BAKEWARE)
                .forEach((dish, tool) -> helper.assertValueEqual(tools.get(dish), tool, "tool for " + dish));
        helper.assertTrue(counts.get(CookingTool.PIE_DISH) >= 70 && counts.get(CookingTool.BAKING_SHEET) >= 59, "too few bakes: " + counts);
        helper.succeed();
    }

    /** A pie from the dough up: pressed out, filled, topped, baked and taken out. */
    @GameTest(template = "empty", timeoutTicks = 1100)
    public static void anApplePie(GameTestHelper helper) {
        Kitchen.hotOven(helper, OvenHeat.HOT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, BASE, new ItemStack(CookingTool.PIE_DISH.item()));
        BakewareBlockEntity pan = helper.getBlockEntity(TOP);
        click(helper, player, TOP, new ItemStack(Items.SUGAR));
        helper.assertTrue(pan.items().isEmpty(), "the dough should go in first");
        click(helper, player, TOP, doughFor(CookingTool.PIE_DISH));
        click(helper, player, TOP, new ItemStack(Items.SUGAR));
        helper.assertValueEqual(pan.items().size(), 1, "things in the dish before the dough is pressed out");
        clicks(helper, player, 2, 3);
        helper.runAtTickTime(20, () -> {
            helper.assertFalse(pan.needsLining(), "the dough should have been pressed out");
            click(helper, player, TOP, doughFor(CookingTool.PIE_DISH));
            click(helper, player, TOP, new ItemStack(Items.SUGAR));
            click(helper, player, TOP, new ItemStack(Items.APPLE));
            helper.assertValueEqual(pan.items().size(), 2, "things in the dish: no more dough, and no whole apple");
            click(helper, player, TOP, prepped(Items.APPLE));
            helper.assertTrue(pan.recipe().map(DishRecipe::result).filter(pie -> pie.is(foodCore("applepieitem"))).isPresent(), "it should make an apple pie");
        });
        clicks(helper, player, 40, 2);
        helper.runAtTickTime(50, () -> {
            helper.assertFalse(pan.needsTopping(), "it should have its top");
            click(helper, player, TOP, NOTHING);
            helper.assertBlockPresent(ModRegistries.PIE_DISH.get(), TOP); // holding the button doesn't pick it up right away
        });
        helper.runAtTickTime(65, () -> {
            click(helper, player, TOP, NOTHING);
            helper.assertBlockPresent(Blocks.AIR, TOP);
            ItemStack filled = player.getMainHandItem();
            player.getCooldowns().removeCooldown(filled.getItem());
            click(helper, player, BASE, Direction.NORTH, filled);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "the pie should be in the oven");
        });
        helper.runAtTickTime(1000, () -> {
            click(helper, player, BASE, Direction.NORTH, NOTHING);
            ItemStack filled = player.getMainHandItem();
            player.getCooldowns().removeCooldown(filled.getItem());
            helper.assertTrue(filled.getOrDefault(ModRegistries.PAN_CONTENTS, PanContents.EMPTY).dishStack().is(foodCore("applepieitem")), "it should be done");
            click(helper, player, BASE, filled);
            click(helper, player, TOP, NOTHING);
            assertHas(helper, player, foodCore("applepieitem"));
            helper.succeed();
        });
    }

    /** Taking the last ingredient out undoes the top, and taking the dough out undoes everything. */
    @GameTest(template = "empty")
    public static void takingThingsOutStartsOver(GameTestHelper helper) {
        BakewareBlockEntity pan = onCounter(helper, ModRegistries.PIE_DISH.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, doughFor(CookingTool.PIE_DISH));
        clicks(helper, player, 2, 3);
        helper.runAtTickTime(20, () -> {
            click(helper, player, TOP, new ItemStack(Items.SUGAR));
            click(helper, player, TOP, prepped(Items.APPLE));
        });
        clicks(helper, player, 40, 2);
        helper.runAtTickTime(70, () -> {
            helper.assertValueEqual(pan.shaped(), 5, "strokes for a whole pie");
            player.setShiftKeyDown(true);
            click(helper, player, TOP, NOTHING);
            helper.assertValueEqual(pan.shaped(), 3, "strokes once the apple is out");
            click(helper, player, TOP, NOTHING);
            click(helper, player, TOP, NOTHING);
            helper.assertTrue(pan.items().isEmpty() && pan.shaped() == 0, "it should be empty");
            helper.succeed();
        });
    }

    /** A filled tin that's put down again is still ready for the oven. */
    @GameTest(template = "empty")
    public static void aShapedLoafStaysShaped(GameTestHelper helper) {
        BakewareBlockEntity pan = onCounter(helper, ModRegistries.LOAF_TIN.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, doughFor(CookingTool.LOAF_TIN));
        helper.assertTrue(pan.needsTopping(), "the loaf should have to be shaped");
        clicks(helper, player, 2, 3);
        helper.runAtTickTime(40, () -> {
            click(helper, player, TOP, NOTHING);
            helper.assertBlockPresent(Blocks.AIR, TOP);
            ItemStack filled = player.getMainHandItem();
            player.getCooldowns().removeCooldown(filled.getItem());
            click(helper, player, BASE, filled);
            helper.assertFalse(helper.<BakewareBlockEntity>getBlockEntity(TOP).needsTopping(), "the loaf should still be shaped");
            helper.succeed();
        });
    }

    /** Whoever fills the wrong tin hears which one is right. */
    @GameTest(template = "empty")
    public static void theWrongTinNamesTheRightOne(GameTestHelper helper) {
        BakewareBlockEntity pan = onCounter(helper, ModRegistries.BAKEWARE.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        List.of(doughFor(CookingTool.BAKEWARE), new ItemStack(Items.SUGAR), prepped(Items.APPLE)).forEach(stack -> click(helper, player, TOP, stack));
        helper.assertValueEqual(pan.hint().getString(), "That makes Apple Pie, but in a Pie Dish", "hint");
        helper.succeed();
    }

    /** What players make up themselves depends on the tin, and some of it needs dough, batter or flour. */
    @GameTest(template = "empty")
    public static void ownBakes(GameTestHelper helper) {
        assertBakes(helper, CookingTool.PIE_DISH, "Potato and Apple Pie", doughFor(CookingTool.PIE_DISH), prepped(Items.APPLE), prepped(Items.POTATO));
        assertBakes(helper, CookingTool.CAKE_TIN, "Apple Cake", new ItemStack(foodCore("batteritem")), prepped(Items.APPLE), new ItemStack(Items.EGG));
        assertBakes(helper, CookingTool.CAKE_TIN, "nothing", prepped(Items.APPLE));
        assertBakes(helper, CookingTool.BAKING_SHEET, "Roasted Potato", prepped(Items.POTATO), prepped(Items.POTATO));
        assertBakes(helper, CookingTool.BAKING_SHEET, "Apple Cookie", doughFor(CookingTool.PIE_DISH), prepped(Items.APPLE));
        assertBakes(helper, CookingTool.PIZZA_PAN, "Beef Pizza", doughFor(CookingTool.PIE_DISH), prepped(Items.BEEF));
        assertBakes(helper, CookingTool.PIZZA_PAN, "nothing", prepped(Items.BEEF));
        helper.succeed();
    }

    private static void assertBakes(GameTestHelper helper, CookingTool tin, String name, ItemStack... ingredients) {
        List<ItemStack> items = List.of(ingredients);
        Optional<String> dish = CustomCooking.recipe(helper.getLevel(), DishKind.baked(tin, items), items).map(recipe -> recipe.result().getHoverName().getString());
        helper.assertValueEqual(dish.orElse("nothing"), name, "what " + items + " bakes into in a " + tin);
    }
}
