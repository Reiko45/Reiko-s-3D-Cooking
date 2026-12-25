package io.github.reiko45.reikoscooking.gametest;

import static io.github.reiko45.reikoscooking.gametest.Kitchen.BASE;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.TOP;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.assertHas;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.click;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.foodCore;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.onCounter;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.onStove;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.bakeware.BakewareBlockEntity;
import io.github.reiko45.reikoscooking.bakeware.PanContents;
import io.github.reiko45.reikoscooking.board.CuttingBoardBlockEntity;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.handtool.HandToolBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.simmer.SimmerBlockEntity;
import io.github.reiko45.reikoscooking.skillet.SkilletBlockEntity;
import io.github.reiko45.reikoscooking.stove.StoveBlockEntity;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.entity.EntityType;
import net.minecraft.world.entity.item.ItemEntity;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.crafting.Ingredient;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.AABB;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Makes a dish with each kind of tool the way a player does, with right-clicks. */
@GameTestHolder(ReikosCooking.MOD_ID)
@PrefixGameTestTemplate(false)
public final class KitchenTests {
    private static final ItemStack NOTHING = ItemStack.EMPTY;

    private KitchenTests() {
    }

    /** All of the tools go down as blocks, and come back as the same items. */
    @GameTest(template = "empty")
    public static void everyToolIsSetDownAndPickedUp(GameTestHelper helper) {
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (CookingTool tool : CookingTool.values()) {
            helper.setBlock(BASE, Blocks.STONE);
            click(helper, player, BASE, new ItemStack(tool.item()));
            helper.assertBlockPresent(ModRegistries.TOOLS.get(tool).get(), TOP);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "the " + tool + " should have left the player's hand");
            helper.getLevel().destroyBlock(helper.absolutePos(TOP), true);
            helper.assertItemEntityPresent(tool.item(), TOP, 2.0);
        }
        helper.succeed();
    }

    /** Only food goes in, and the last ingredient can be taken back. */
    @GameTest(template = "empty")
    public static void onlyFoodGoesIn(GameTestHelper helper) {
        SimmerBlockEntity pot = onCounter(helper, ModRegistries.POT.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, new ItemStack(Items.DIRT));
        helper.assertTrue(pot.items().isEmpty(), "dirt should stay out of the pot");
        ItemStack egg = new ItemStack(Items.EGG);
        click(helper, player, TOP, egg);
        helper.assertValueEqual(pot.items().size(), 1, "eggs in the pot");
        helper.assertTrue(egg.isEmpty(), "the egg should have left the player's hand");
        player.setShiftKeyDown(true);
        click(helper, player, TOP, NOTHING);
        player.setShiftKeyDown(false);
        helper.assertTrue(pot.items().isEmpty(), "the egg should have come out");
        assertHas(helper, player, Items.EGG);
        helper.succeed();
    }

    /** Pecans and sugar make both candied pecans and pralines. */
    @GameTest(template = "empty")
    public static void theSameIngredientsMakeEitherDish(GameTestHelper helper) {
        SimmerBlockEntity pan = onCounter(helper, ModRegistries.SAUCEPAN.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        DishRecipe pralines = helper.getLevel().getRecipeManager().getAllRecipesFor(ModRegistries.DISH.get()).stream()
                .filter(dish -> dish.id().getPath().endsWith("/pralinesitem")).findFirst().orElseThrow().value();
        pralines.ingredients().forEach(ingredient -> click(helper, player, TOP, ingredient.getItems()[0].copy()));
        Item first = pan.recipe().orElseThrow().result().getItem();
        player.setShiftKeyDown(true);
        click(helper, player, TOP, NOTHING);
        Item second = pan.recipe().orElseThrow().result().getItem();
        helper.assertTrue(first != second && (first == pralines.result().getItem() || second == pralines.result().getItem()),
                "sneaking should have changed the dish: " + first + ", " + second);
        helper.assertValueEqual(pan.items().size(), 2, "ingredients left in");
        click(helper, player, TOP, NOTHING);
        helper.assertValueEqual(pan.items().size(), 1, "ingredients left in after going through every dish");
        helper.succeed();
    }

    /** A bucket is given back once what was in it has been used, and only once. */
    @GameTest(template = "empty")
    public static void theBucketComesBack(GameTestHelper helper) {
        HandToolBlockEntity bowl = onCounter(helper, ModRegistries.MIXING_BOWL.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, new ItemStack(Items.MILK_BUCKET));
        helper.assertValueEqual(bowl.items().size(), 1, "milk in the bowl");
        helper.assertFalse(player.getInventory().contains(new ItemStack(Items.BUCKET)), "the bucket should stay until the milk is used");
        work(helper, player, bowl, () -> {
            assertHas(helper, player, foodCore("creamitem"));
            helper.assertValueEqual(player.getInventory().countItem(Items.BUCKET), 1, "buckets");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theJuicerSqueezes(GameTestHelper helper) {
        HandToolBlockEntity juicer = onCounter(helper, ModRegistries.JUICER.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, new ItemStack(Items.APPLE));
        click(helper, player, TOP, NOTHING);
        helper.assertValueEqual(juicer.strokes(), 0, "squeezes before every ingredient is in");
        click(helper, player, TOP, new ItemStack(Items.APPLE));
        work(helper, player, juicer, () -> {
            assertHas(helper, player, foodCore("applejuiceitem"));
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theMortarGrinds(GameTestHelper helper) {
        HandToolBlockEntity mortar = onCounter(helper, ModRegistries.GRINDER.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, new ItemStack(Items.BEEF));
        work(helper, player, mortar, () -> {
            assertHas(helper, player, foodCore("groundbeefitem"));
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void theRollingPinRolls(GameTestHelper helper) {
        HandToolBlockEntity pin = onCounter(helper, ModRegistries.ROLLER.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, new ItemStack(foodCore("doughitem")));
        work(helper, player, pin, () -> {
            assertHas(helper, player, foodCore("pastaitem"));
            helper.succeed();
        });
    }

    /** Chopping takes a knife and every ingredient. */
    @GameTest(template = "empty")
    public static void theBoardChops(GameTestHelper helper) {
        CuttingBoardBlockEntity board = onCounter(helper, ModRegistries.CUTTING_BOARD.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        DishRecipe salad = dish(helper, CookingTool.CUTTING_BOARD, 4);
        ItemStack knife = new ItemStack(ModRegistries.KITCHEN_KNIFE.get());
        for (int i = 0; i < salad.ingredients().size(); i++) {
            click(helper, player, TOP, knife);
            helper.assertValueEqual(board.cuts(), 0, "cuts before every ingredient is on");
            click(helper, player, TOP, salad.ingredients().get(i).getItems()[0].copy());
            helper.assertValueEqual(board.items().size(), i + 1, "ingredients on the board");
        }
        click(helper, player, TOP, NOTHING);
        helper.assertFalse(board.isFinished(), "bare hands shouldn't chop");
        for (int cut = 0; cut < 4; cut++) {
            helper.assertFalse(board.isFinished(), "it should take four cuts");
            click(helper, player, TOP, knife);
        }
        click(helper, player, TOP, NOTHING);
        assertHas(helper, player, salad.result().getItem());
        helper.assertTrue(board.items().isEmpty(), "the board should be clear");
        helper.succeed();
    }

    /** A dish of several ingredients fries like a patty does: only once it's all in, and on both sides. */
    @GameTest(template = "empty", timeoutTicks = 500)
    public static void aDishFriesInTheSkillet(GameTestHelper helper) {
        SkilletBlockEntity skillet = onStove(helper, ModRegistries.SKILLET.get(), true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        DishRecipe dish = dish(helper, CookingTool.SKILLET, 4);
        for (Ingredient ingredient : dish.ingredients()) {
            helper.assertTrue(skillet.recipe().isEmpty(), "it should need every ingredient");
            click(helper, player, TOP, ingredient.getItems()[0].copy());
        }
        helper.runAtTickTime(160, () -> click(helper, player, TOP, NOTHING));
        helper.runAtTickTime(320, () -> {
            click(helper, player, TOP, NOTHING);
            assertHas(helper, player, dish.result().getItem());
            helper.assertTrue(skillet.items().isEmpty(), "the skillet should be empty");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aStirredPotCooks(GameTestHelper helper) {
        SimmerBlockEntity pot = onStove(helper, ModRegistries.POT.get(), true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, new ItemStack(Items.EGG));
        helper.runAtTickTime(200, () -> {
            helper.assertFalse(pot.isFinished(), "it should take longer");
            helper.assertTrue(pot.isCatching(), "it should be smoking by now");
            click(helper, player, TOP, NOTHING);
            helper.assertFalse(pot.isCatching(), "stirring should have helped");
        });
        helper.runAtTickTime(420, () -> {
            click(helper, player, TOP, NOTHING);
            assertHas(helper, player, foodCore("boiledeggitem"));
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aForgottenSaucepanBurns(GameTestHelper helper) {
        SimmerBlockEntity pan = onStove(helper, ModRegistries.SAUCEPAN.get(), true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, new ItemStack(Items.SUGAR));
        helper.runAtTickTime(260, () -> {
            helper.assertTrue(pan.isBurnt(), "it should be burnt");
            click(helper, player, TOP, NOTHING);
            assertHas(helper, player, ModRegistries.BURNT_FOOD.get());
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aPotStaysColdOffTheStove(GameTestHelper helper) {
        SimmerBlockEntity pot = onStove(helper, ModRegistries.POT.get(), false);
        click(helper, helper.makeMockPlayer(GameType.SURVIVAL), TOP, new ItemStack(Items.EGG));
        helper.runAtTickTime(40, () -> {
            helper.assertValueEqual(pot.progress(), 0.0F, "cooking on a cold stove");
            helper.succeed();
        });
    }

    /** The whole way: fill the baking dish, carry it to the oven, bake it, set it down again and take the dish out. */
    @GameTest(template = "empty", timeoutTicks = 700)
    public static void theOvenBakes(GameTestHelper helper) {
        StoveBlockEntity stove = bake(helper);
        helper.runAtTickTime(300, () -> {
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            click(helper, player, BASE, Direction.NORTH, NOTHING);
            helper.assertTrue(contents(player.getMainHandItem()).dishStack().isEmpty(), "it shouldn't be done yet");
            click(helper, player, BASE, Direction.NORTH, player.getMainHandItem());
            helper.assertTrue(stove.pan().isEmpty(), "holding the button shouldn't put it straight back");
            click(helper, player, BASE, Direction.NORTH, afterAMoment(player));
            helper.assertFalse(stove.pan().isEmpty(), "it should have gone back in");
        });
        helper.runAtTickTime(530, () -> {
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            click(helper, player, BASE, Direction.NORTH, NOTHING);
            helper.assertTrue(stove.pan().isEmpty(), "the oven should be empty");
            helper.assertTrue(contents(player.getMainHandItem()).dishStack().is(foodCore("chocolatecaramelfudgeitem")), "it should have baked into fudge");
            click(helper, player, BASE, afterAMoment(player));
            helper.assertBlockPresent(ModRegistries.BAKEWARE.get(), TOP);
            click(helper, player, TOP, NOTHING);
            assertHas(helper, player, foodCore("chocolatecaramelfudgeitem"));
            helper.assertFalse(helper.<BakewareBlockEntity>getBlockEntity(TOP).tool().has(ModRegistries.PAN_CONTENTS), "the baking dish should be empty");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 1200)
    public static void aForgottenOvenBurns(GameTestHelper helper) {
        bake(helper);
        helper.runAtTickTime(1040, () -> {
            Player player = helper.makeMockPlayer(GameType.SURVIVAL);
            click(helper, player, BASE, Direction.NORTH, NOTHING);
            helper.assertTrue(contents(player.getMainHandItem()).dishStack().is(ModRegistries.BURNT_FOOD), "it should be burnt");
            helper.succeed();
        });
    }

    /** A broken baking dish drops itself and what was in it, and nothing twice. */
    @GameTest(template = "empty")
    public static void aBrokenBakingDishDropsEverythingOnce(GameTestHelper helper) {
        helper.setBlock(BASE, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        Item bakeware = CookingTool.BAKEWARE.item();
        click(helper, player, BASE, new ItemStack(bakeware));
        click(helper, player, TOP, new ItemStack(foodCore("chocolatebaritem")));
        click(helper, player, TOP, new ItemStack(foodCore("caramelitem")));
        click(helper, player, TOP, NOTHING);
        ItemStack filled = afterAMoment(player);
        helper.assertBlockPresent(Blocks.AIR, TOP);
        helper.assertValueEqual(contents(filled).itemList().size(), 2, "ingredients carried");
        helper.assertEntityNotPresent(EntityType.ITEM);
        click(helper, player, BASE, filled);
        helper.getLevel().destroyBlock(helper.absolutePos(TOP), true);
        helper.assertItemEntityCountIs(bakeware, TOP, 2.0, 1);
        helper.assertItemEntityCountIs(foodCore("caramelitem"), TOP, 2.0, 1);
        helper.assertTrue(helper.getLevel().getEntitiesOfClass(ItemEntity.class,
                new AABB(helper.absolutePos(TOP)).inflate(2.0)).stream().noneMatch(item -> item.getItem().has(ModRegistries.PAN_CONTENTS)),
                "the baking dish should drop empty");
        helper.succeed();
    }

    // --- Helpers

    /** Puts a baking dish of fudge into a lit oven. */
    private static StoveBlockEntity bake(GameTestHelper helper) {
        StoveBlockEntity stove = Kitchen.stove(helper, true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, BASE, new ItemStack(Ingredient.of(CookingTool.BAKEWARE.tag()).getItems()[0].getItem()));
        click(helper, player, TOP, new ItemStack(foodCore("chocolatebaritem")));
        click(helper, player, TOP, new ItemStack(foodCore("caramelitem")));
        click(helper, player, TOP, NOTHING);
        helper.assertBlockPresent(Blocks.AIR, TOP);
        click(helper, player, BASE, Direction.NORTH, afterAMoment(player));
        helper.assertFalse(stove.pan().isEmpty(), "the baking dish should be in the oven");
        helper.assertTrue(player.getMainHandItem().isEmpty(), "the baking dish should have left the player's hand");
        return stove;
    }

    /** What the player holds, once it can be used again after it was picked up. Mock players don't tick, so they can't wait. */
    private static ItemStack afterAMoment(Player player) {
        ItemStack held = player.getMainHandItem();
        player.getCooldowns().removeCooldown(held.getItem());
        return held;
    }

    private static PanContents contents(ItemStack pan) {
        return pan.getOrDefault(ModRegistries.PAN_CONTENTS, PanContents.EMPTY);
    }

    /** Works what's in {@code tool} until it's done, one stroke after the other, takes the dish and then runs {@code then}. */
    private static void work(GameTestHelper helper, Player player, HandToolBlockEntity tool, Runnable then) {
        for (int stroke = 0; stroke < tool.strokesNeeded(); stroke++) {
            int number = stroke;
            helper.runAtTickTime(2 + 10 * stroke, () -> {
                helper.assertValueEqual(tool.strokes(), number, "strokes");
                click(helper, player, TOP, NOTHING);
                click(helper, player, TOP, NOTHING); // too soon for another
            });
        }
        helper.runAtTickTime(2 + 10 * tool.strokesNeeded(), then);
    }

    /** The first dish of {@code tool} with this many ingredients, all different. */
    private static DishRecipe dish(GameTestHelper helper, CookingTool tool, int ingredients) {
        return helper.getLevel().getRecipeManager().getAllRecipesFor(ModRegistries.DISH.get()).stream().map(holder -> holder.value())
                .filter(dish -> dish.tool() == tool && dish.ingredients().stream().distinct().count() == ingredients
                        && dish.ingredients().size() == ingredients).findFirst().orElseThrow();
    }
}
