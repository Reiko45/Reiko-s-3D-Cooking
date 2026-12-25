package io.github.reiko45.reikoscooking.gametest;

import static io.github.reiko45.reikoscooking.gametest.Kitchen.TOP;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.click;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.foodCore;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.onCounter;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.onStove;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.board.CuttingBoardBlockEntity;
import io.github.reiko45.reikoscooking.cooking.DishBook;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.custom.CustomCooking;
import io.github.reiko45.reikoscooking.custom.DishKind;
import io.github.reiko45.reikoscooking.prep.Cut;
import io.github.reiko45.reikoscooking.prep.FoodPrep;
import io.github.reiko45.reikoscooking.prep.PreppedFood;
import io.github.reiko45.reikoscooking.prep.Prepping;
import io.github.reiko45.reikoscooking.prep.Step;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.registry.ModTags;
import io.github.reiko45.reikoscooking.simmer.SimmerBlockEntity;
import io.github.reiko45.reikoscooking.skillet.SkilletBlockEntity;
import java.util.List;
import java.util.Optional;
import java.util.regex.Pattern;
import net.minecraft.core.Holder;
import net.minecraft.core.component.DataComponents;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Peels and cuts food, and tries to cook it without. */
@GameTestHolder(ReikosCooking.MOD_ID)
@PrefixGameTestTemplate(false)
public final class PrepTests {
    private static final ItemStack NOTHING = ItemStack.EMPTY;
    /** Food that goes in a pot as it is: small things, things that are in pieces already, and dishes. */
    private static final Pattern AS_IT_IS = Pattern.compile(
            ".*(berr|grape|peas|peanut|guarana|haws|sloes|golden_apple|melon_slice|dried_fruit|bacon|sausage|ground_meat|tofu"
                    + "|crayfish|oyster|mussels|frog_legs|gator_bites|grilled_mushrooms|fried_|blackened_|lemon_butter).*");

    private PrepTests() {
    }

    private static void strokes(GameTestHelper helper, Player player, ItemStack tool, int count) {
        for (int i = 0; i < count; i++) {
            click(helper, player, TOP, tool);
        }
    }

    private static Optional<PreppedFood> prepped(ItemStack stack) {
        return Optional.ofNullable(stack.get(ModRegistries.PREPPED));
    }

    /** Potatoes have to be peeled before they're cut. All that are on the board are done at once, one stroke for each. */
    @GameTest(template = "empty")
    public static void potatoesArePeeledAndCut(GameTestHelper helper) {
        CuttingBoardBlockEntity board = onCounter(helper, ModRegistries.CUTTING_BOARD.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack knife = new ItemStack(ModRegistries.KITCHEN_KNIFE.get());
        ItemStack peeler = new ItemStack(ModRegistries.PEELER.get());
        for (int i = 0; i < 4; i++) {
            click(helper, player, TOP, new ItemStack(Items.POTATO));
        }
        strokes(helper, player, knife, 4);
        helper.assertTrue(board.items().stream().allMatch(stack -> stack.is(Items.POTATO)), "the knife shouldn't cut potatoes with their skin on");
        helper.assertValueEqual(knife.getDamageValue(), 0, "damage to the knife");
        strokes(helper, player, peeler, 3);
        helper.assertValueEqual((int) board.shownItems().stream().filter(stack -> prepped(stack).isPresent()).count(), 3, "potatoes that look peeled");
        strokes(helper, player, peeler, 1);
        helper.assertValueEqual(board.items().size(), 4, "potatoes on the board");
        helper.assertTrue(board.items().stream().allMatch(stack -> prepped(stack).filter(food -> food.peel().isPresent() && food.cut().isEmpty()).isPresent()),
                "the potatoes should be peeled");
        helper.assertValueEqual(peeler.getDamageValue(), 4, "damage to the peeler");
        helper.runAtTickTime(20, () -> {
            strokes(helper, player, knife, 4);
            helper.assertTrue(board.isPrepped(), "the potatoes should be ready");
            click(helper, player, TOP, NOTHING);
            ItemStack diced = player.getMainHandItem();
            helper.assertValueEqual(diced.getCount(), 4, "potatoes in one stack");
            helper.assertValueEqual(prepped(diced).flatMap(PreppedFood::cut).orElse(null), Cut.CUBES, "what the potatoes are cut into");
            helper.assertValueEqual(diced.getHoverName().getString(), "Diced Potato", "name");
            helper.assertValueEqual(diced.get(DataComponents.FOOD), new ItemStack(Items.POTATO).get(DataComponents.FOOD), "how filling it is");
            helper.assertTrue(board.items().isEmpty(), "the board should be empty");
            helper.succeed();
        });
    }

    /** Whoever keeps clicking after two apples are cut doesn't get a fruit salad by accident, but can still make one. */
    @GameTest(template = "empty")
    public static void applesCanStillBecomeASalad(GameTestHelper helper) {
        CuttingBoardBlockEntity board = onCounter(helper, ModRegistries.CUTTING_BOARD.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack knife = new ItemStack(ModRegistries.KITCHEN_KNIFE.get());
        click(helper, player, TOP, new ItemStack(Items.APPLE));
        click(helper, player, TOP, new ItemStack(Items.APPLE));
        strokes(helper, player, knife, 6);
        helper.assertTrue(board.isPrepped(), "the apples should be cut, and nothing else");
        helper.runAtTickTime(20, () -> {
            strokes(helper, player, knife, 2);
            helper.assertTrue(board.dish().is(foodCore("fruitsaladitem")), "the apples should be a fruit salad, not " + board.dish());
            helper.succeed();
        });
    }

    /** A pot takes a potato once it's peeled and cut, and not before. */
    @GameTest(template = "empty")
    public static void potsOnlyTakePreppedFood(GameTestHelper helper) {
        SimmerBlockEntity pot = onStove(helper, ModRegistries.POT.get(), false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack potato = new ItemStack(Items.POTATO);
        ItemStack peeled = Prepping.after(potato, Step.PEEL);
        ItemStack diced = Prepping.finished(potato);
        click(helper, player, TOP, potato);
        click(helper, player, TOP, peeled);
        helper.assertTrue(pot.items().isEmpty(), "the pot shouldn't take food that isn't ready");
        helper.assertTrue(potato.getCount() == 1 && peeled.getCount() == 1, "the player should still have the potatoes");
        click(helper, player, TOP, diced);
        click(helper, player, TOP, new ItemStack(Items.SWEET_BERRIES));
        helper.assertValueEqual(pot.items().size(), 2, "ingredients in the pot");
        helper.assertTrue(diced.isEmpty(), "the diced potato should have left the player's hand");
        helper.succeed();
    }

    /** A steak is fried whole, but only by itself. */
    @GameTest(template = "empty")
    public static void steaksAreFriedWhole(GameTestHelper helper) {
        SkilletBlockEntity skillet = onStove(helper, ModRegistries.SKILLET.get(), false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, new ItemStack(Items.CARROT));
        helper.assertTrue(skillet.items().isEmpty(), "the skillet shouldn't take a whole carrot");
        click(helper, player, TOP, new ItemStack(Items.BEEF));
        helper.assertTrue(skillet.frying().filter(frying -> frying.result().is(Items.COOKED_BEEF)).isPresent(), "the steak should fry");
        click(helper, player, TOP, Prepping.finished(new ItemStack(Items.CARROT)));
        helper.assertValueEqual(skillet.items().size(), 1, "things in the skillet with a whole steak");
        helper.succeed();
    }

    /** Every dish that's cooked on the stove can be made of prepped food. */
    @GameTest(template = "empty")
    public static void everyDishTakesPreppedFood(GameTestHelper helper) {
        for (var holder : helper.getLevel().getRecipeManager().getAllRecipesFor(ModRegistries.DISH.get())) {
            DishRecipe dish = holder.value();
            if (dish.tool().isHeated()) {
                List<ItemStack> food = dish.ingredients().stream().map(ingredient -> Prepping.finished(ingredient.getItems()[0])).toList();
                helper.assertTrue(food.stream().allMatch(stack -> Prepping.next(stack).isEmpty()), "everything should be ready for " + holder.id());
                helper.assertTrue(DishBook.find(helper.getLevel(), dish.tool(), food).contains(dish), holder.id() + " should take " + food);
            }
        }
        helper.succeed();
    }

    /** No vegetable, fruit, mushroom, meat or fish has been forgotten. */
    @GameTest(template = "empty")
    public static void allFoodSaysHowItsPrepped(GameTestHelper helper) {
        for (String tag : List.of("vegetables", "fruits", "mushrooms", "rawmeats", "foods/vegetable", "foods/fruit", "foods/raw_meat", "foods/raw_fish",
                "foods/cooked_meat", "foods/cooked_fish")) {
            for (Holder<Item> food : BuiltInRegistries.ITEM.getTagOrEmpty(ModTags.common(tag))) {
                helper.assertTrue(food.getData(FoodPrep.DATA_MAP) != null || AS_IT_IS.matcher(food.getRegisteredName()).matches(),
                        food.getRegisteredName() + " should say how it's prepped");
            }
        }
        helper.succeed();
    }

    /** A dish that a player makes up is the same, whether its ingredients had to be cut or not. */
    @GameTest(template = "empty")
    public static void preppedFoodMakesTheSameDish(GameTestHelper helper) {
        List<ItemStack> whole = List.of(new ItemStack(Items.CARROT), new ItemStack(Items.BEEF), new ItemStack(Items.COOKIE));
        ItemStack one = CustomCooking.recipe(helper.getLevel(), DishKind.STEW, whole).orElseThrow().result();
        ItemStack other = CustomCooking.recipe(helper.getLevel(), DishKind.STEW, whole.stream().map(Prepping::finished).toList()).orElseThrow().result();
        helper.assertTrue(ItemStack.isSameItemSameComponents(one, other), "the stews should stack");
        helper.succeed();
    }
}
