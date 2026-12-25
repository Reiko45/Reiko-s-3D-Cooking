package io.github.reiko45.reikoscooking.gametest;

import static io.github.reiko45.reikoscooking.gametest.Kitchen.TOP;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.assertHas;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.click;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.doughFor;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.foodCore;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.onCounter;

import io.github.reiko45.reikosfarming.proofing.Proof;
import io.github.reiko45.reikosfarming.proofing.Proofing;
import io.github.reiko45.reikosfarming.proofing.ProofingBasketBlockEntity;
import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.custom.CustomCooking;
import io.github.reiko45.reikoscooking.custom.DishKind;
import io.github.reiko45.reikoscooking.dough.Dough;
import io.github.reiko45.reikoscooking.dough.MixingBowlBlockEntity;
import io.github.reiko45.reikoscooking.dough.Rising;
import io.github.reiko45.reikoscooking.dough.RollingPinBlockEntity;
import io.github.reiko45.reikoscooking.handtool.HandToolBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import java.util.Map;
import net.minecraft.core.Direction;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.common.CommonHooks;
import net.neoforged.neoforge.event.entity.player.PlayerInteractEvent;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Mixes, kneads, raises, rolls out and cuts dough. */
@GameTestHolder(ReikosCooking.MOD_ID)
@PrefixGameTestTemplate(false)
public final class DoughTests {
    private static final ItemStack NOTHING = ItemStack.EMPTY;

    private DoughTests() {
    }

    private static ItemStack dough() {
        return new ItemStack(foodCore("doughitem"));
    }

    /** Whoever holds the button down clicks every four ticks with whatever is in their hand: from tick {@code from} to {@code to}. */
    private static void hold(GameTestHelper helper, Player player, int from, int to) {
        for (int tick = from; tick <= to; tick += 4) {
            helper.runAtTickTime(tick, () -> click(helper, player, TOP, player.getMainHandItem()));
        }
    }

    private static void assertLook(GameTestHelper helper, ItemStack dough, Dough.Look look) {
        helper.assertValueEqual(Dough.is(dough) ? Dough.look(dough) : null, look, "look of " + dough);
    }

    /** Flour, water and salt whisked together are only the start. Holding the button down doesn't put the dough back in the bowl. */
    @GameTest(template = "empty", timeoutTicks = 200)
    public static void mixedDoughIsRough(GameTestHelper helper) {
        HandToolBlockEntity bowl = onCounter(helper, ModRegistries.MIXING_BOWL.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (String ingredient : List.of("flouritem", "freshwateritem", "saltitem")) {
            click(helper, player, TOP, new ItemStack(foodCore(ingredient)));
        }
        helper.assertValueEqual(bowl.items().size(), 3, "ingredients in the bowl");
        player.setItemInHand(InteractionHand.MAIN_HAND, NOTHING);
        hold(helper, player, 10, 90);
        helper.runAtTickTime(100, () -> {
            helper.assertTrue(bowl.isFinished(), "the dough should be mixed, and still in the bowl");
            click(helper, player, TOP, NOTHING);
            assertLook(helper, player.getMainHandItem(), Dough.Look.ROUGH);
            helper.assertValueEqual(player.getMainHandItem().getCount(), 2, "dough");
        });
        hold(helper, player, 104, 130);
        helper.runAtTickTime(140, () -> {
            helper.assertTrue(bowl.items().isEmpty(), "the dough shouldn't have gone back in");
            helper.succeed();
        });
    }

    /** Kneading, rolling out and cutting each stop until the button is let go. */
    @GameTest(template = "empty", timeoutTicks = 400)
    public static void fromDoughToPasta(GameTestHelper helper) {
        RollingPinBlockEntity mat = onCounter(helper, ModRegistries.ROLLER.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, dough());
        click(helper, player, TOP, dough());
        click(helper, player, TOP, doughFor(CookingTool.PIE_DISH));
        helper.assertValueEqual(mat.items().size(), 2, "dough on the mat, all of it as far along");
        click(helper, player, TOP, new ItemStack(ModRegistries.KITCHEN_KNIFE.get()));
        helper.assertValueEqual(mat.worked(), 0, "cuts in dough that hasn't been rolled out");
        player.setItemInHand(InteractionHand.MAIN_HAND, NOTHING);
        hold(helper, player, 10, 110);
        helper.runAtTickTime(120, () -> {
            assertLook(helper, mat.items().getFirst(), Dough.Look.KNEADED);
            helper.assertValueEqual(mat.worked(), 0, "strokes with the pin while the button was held");
        });
        hold(helper, player, 130, 200);
        helper.runAtTickTime(210, () -> {
            assertLook(helper, mat.items().getLast(), Dough.Look.ROLLED);
            click(helper, player, TOP, NOTHING);
            helper.assertTrue(mat.items().isEmpty(), "the dough should be off the mat");
            assertLook(helper, player.getMainHandItem(), Dough.Look.ROLLED);
            helper.assertValueEqual(player.getMainHandItem().getCount(), 2, "rolled out dough");
        });
        ItemStack knife = new ItemStack(ModRegistries.KITCHEN_KNIFE.get());
        helper.runAtTickTime(230, () -> {
            click(helper, player, TOP, player.getMainHandItem());
            click(helper, player, TOP, player.getMainHandItem());
        });
        for (int cut = 0; cut < 3; cut++) {
            helper.runAtTickTime(240 + 10 * cut, () -> click(helper, player, TOP, knife));
        }
        helper.runAtTickTime(280, () -> {
            helper.assertValueEqual(knife.getDamageValue(), 3, "wear on the knife");
            click(helper, player, TOP, NOTHING);
            helper.assertValueEqual(player.getInventory().countItem(foodCore("pastaitem")), 2, "pasta");
            helper.succeed();
        });
    }

    /** Dough that was rolled out before can be gathered up again, and whoever sneaks takes it off as it is. */
    @GameTest(template = "empty")
    public static void rolledDoughCanBeKneadedAgain(GameTestHelper helper) {
        RollingPinBlockEntity mat = onCounter(helper, ModRegistries.ROLLER.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, doughFor(CookingTool.PIE_DISH));
        click(helper, player, TOP, NOTHING);
        assertLook(helper, mat.items().getFirst(), Dough.Look.KNEADED);
        helper.runAtTickTime(20, () -> {
            player.setShiftKeyDown(true);
            click(helper, player, TOP, NOTHING);
            assertLook(helper, player.getMainHandItem(), Dough.Look.KNEADED);
            helper.succeed();
        });
    }

    /** Kneaded dough rises in the bowl, twice as fast on a hot stove, and sags if it's forgotten. */
    @GameTest(template = "empty")
    public static void doughRisesInTheBowl(GameTestHelper helper) {
        MixingBowlBlockEntity bowl = onCounter(helper, ModRegistries.MIXING_BOWL.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, dough());
        helper.assertFalse(bowl.holdsRisingDough(), "rough dough shouldn't rise");
        click(helper, player, TOP, NOTHING);
        helper.assertTrue(bowl.items().isEmpty(), "rough dough should come out again");
        helper.runAtTickTime(20, () -> {
            click(helper, player, TOP, doughFor(CookingTool.POT));
            bowl.rise(Rising.needed() / 2);
            click(helper, player, TOP, NOTHING);
            helper.assertValueEqual(bowl.items().size(), 1, "dough left alone while it rises");
            click(helper, player, TOP, doughFor(CookingTool.POT));
            helper.assertTrue(Math.abs(bowl.rising().progress() - 0.25F) < 0.03F, "more dough should set it back to a quarter, not " + bowl.rising());
            bowl.rise(Rising.needed() * 3 / 4 + 20);
            click(helper, player, TOP, doughFor(CookingTool.POT));
            helper.assertValueEqual(bowl.items().size(), 2, "nothing goes in with dough that has risen");
            assertLook(helper, bowl.contents().getFirst(), Dough.Look.RISEN);
            click(helper, player, TOP, NOTHING);
            assertLook(helper, player.getMainHandItem(), Dough.Look.RISEN);
        });
        helper.runAtTickTime(40, () -> {
            click(helper, player, TOP, doughFor(CookingTool.POT));
            bowl.rise(100 * Rising.needed());
            assertLook(helper, bowl.contents().getFirst(), Dough.Look.SAGGED);
            helper.setBlock(TOP, Blocks.AIR);
            Kitchen.stove(helper, true);
            helper.setBlock(TOP, ModRegistries.MIXING_BOWL.get());
            MixingBowlBlockEntity warm = helper.getBlockEntity(TOP);
            click(helper, player, TOP, doughFor(CookingTool.POT));
            warm.rise(Rising.needed() / 2);
            helper.assertValueEqual(warm.contents().getFirst().get(Proofing.PROOF), Proof.WARM, "dough on a lit stove for half the time");
            helper.succeed();
        });
    }

    /** What dough has to be depends on what it goes in. */
    @GameTest(template = "empty")
    public static void eachTinWantsItsDough(GameTestHelper helper) {
        ItemStack rough = dough();
        ItemStack kneaded = Dough.kneaded(rough);
        ItemStack risen = Dough.risen(kneaded, Proof.WARM);
        ItemStack sagged = Dough.risen(kneaded, Proof.OVER);
        ItemStack rolled = Dough.rolledOut(kneaded);
        Map<CookingTool, List<ItemStack>> takes = Map.of(CookingTool.PIE_DISH, List.of(rolled), CookingTool.PIZZA_PAN, List.of(rolled),
                CookingTool.LOAF_TIN, List.of(risen), CookingTool.BAKING_SHEET, List.of(rolled, risen),
                CookingTool.SKILLET, List.of(kneaded, risen, sagged, rolled), CookingTool.BAKEWARE, List.of(kneaded, risen, sagged, rolled));
        takes.forEach((tool, wanted) -> {
            Block block = ModRegistries.TOOLS.get(tool).get();
            for (ItemStack stack : List.of(rough, kneaded, risen, sagged, rolled)) {
                helper.setBlock(TOP, Blocks.AIR);
                VesselBlockEntity vessel = onCounter(helper, block);
                click(helper, helper.makeMockPlayer(GameType.SURVIVAL), TOP, stack.copy());
                helper.assertValueEqual(vessel.items().size(), wanted.contains(stack) ? 1 : 0, Dough.look(stack) + " dough in a " + tool);
            }
            helper.assertTrue(Dough.refusal(tool, Dough.readyFor(tool, rough)).isEmpty(), "a " + tool + " should take dough that's ready for it");
        });
        helper.succeed();
    }

    /** Reiko's Farming's Proofing Basket takes kneaded dough only, and what rises in there is as good. */
    @GameTest(template = "empty")
    public static void theProofingBasketWorksToo(GameTestHelper helper) {
        ProofingBasketBlockEntity basket = onCounter(helper, Proofing.PROOFING_BASKET.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(rightClick(helper, player, dough()).isCanceled(), "rough dough should stay out of the basket");
        ItemStack kneaded = doughFor(CookingTool.POT);
        helper.assertFalse(rightClick(helper, player, kneaded).isCanceled(), "kneaded dough should go in the basket");
        basket.add(kneaded, false);
        basket.setRise(Rising.needed(), 0);
        ItemStack risen = basket.take();
        assertLook(helper, risen, Dough.Look.RISEN);
        helper.assertTrue(Dough.refusal(CookingTool.LOAF_TIN, risen).isEmpty(), "it should make bread");
        helper.succeed();
    }

    private static PlayerInteractEvent.RightClickBlock rightClick(GameTestHelper helper, Player player,
            ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        return CommonHooks.onRightClickBlock(player, InteractionHand.MAIN_HAND, helper.absolutePos(TOP),
                new BlockHitResult(Vec3.atCenterOf(helper.absolutePos(TOP)), Direction.UP, helper.absolutePos(TOP), false));
    }

    /** What was done to the dough makes no difference to a dish that a player made up. */
    @GameTest(template = "empty")
    public static void ownDishesDontCareAboutTheirDough(GameTestHelper helper) {
        ItemStack cheese = new ItemStack(foodCore("cheeseitem"));
        ItemStack one = CustomCooking.recipe(helper.getLevel(), DishKind.PIZZA, List.of(dough(), cheese)).orElseThrow().result();
        ItemStack other = CustomCooking.recipe(helper.getLevel(), DishKind.PIZZA, List.of(doughFor(CookingTool.PIZZA_PAN), cheese)).orElseThrow().result();
        helper.assertTrue(ItemStack.isSameItemSameComponents(one, other), "the pizzas should stack");
        helper.succeed();
    }

    /** With the setting off, dough is ready as it is, and the rolling pin makes pasta of it right away. */
    @GameTest(template = "empty", batch = "doughNotByHand", timeoutTicks = 200)
    public static void withTheSettingOff(GameTestHelper helper) {
        Config.DOUGH_BY_HAND.set(false);
        HandToolBlockEntity pin = onCounter(helper, ModRegistries.ROLLER.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.assertTrue(Dough.refusal(CookingTool.LOAF_TIN, dough()).isEmpty(), "any dough should do");
        click(helper, player, TOP, dough());
        for (int stroke = 0; stroke < 4; stroke++) {
            helper.runAtTickTime(10 + 10 * stroke, () -> click(helper, player, TOP, NOTHING));
        }
        helper.runAtTickTime(60, () -> {
            boolean done = pin.isFinished();
            Config.DOUGH_BY_HAND.set(true);
            helper.assertTrue(done, "it should be pasta");
            click(helper, player, TOP, NOTHING);
            assertHas(helper, player, foodCore("pastaitem"));
            helper.succeed();
        });
    }
}
