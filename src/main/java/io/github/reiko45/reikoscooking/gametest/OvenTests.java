package io.github.reiko45.reikoscooking.gametest;

import static io.github.reiko45.reikoscooking.gametest.Kitchen.BASE;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.TOP;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.clickStove;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.doughFor;
import static io.github.reiko45.reikoscooking.gametest.Kitchen.foodCore;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.bakeware.Baked;
import io.github.reiko45.reikoscooking.bakeware.PanContents;
import io.github.reiko45.reikoscooking.cooking.BakingTime;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.OvenHeat;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.stove.StoveBlock;
import io.github.reiko45.reikoscooking.stove.StoveBlockEntity;
import java.util.EnumMap;
import java.util.HashMap;
import java.util.List;
import java.util.Map;
import net.minecraft.core.HolderLookup;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.item.component.ItemContainerContents;
import net.minecraft.world.level.GameType;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Sets the oven, waits until it's hot, and bakes on both of its racks. */
@GameTestHolder(ReikosCooking.MOD_ID)
@PrefixGameTestTemplate(false)
public final class OvenTests {
    private static final ItemStack NOTHING = ItemStack.EMPTY;
    // Where things are on the front of a stove, in pixels from its left and from its bottom.
    private static final double MIDDLE = 8.0;
    private static final double FIRE_KNOB = 3.8;
    private static final double OVEN_KNOB = 12.2;
    private static final double PANEL = 13.0;
    private static final double UPPER_RACK = 10.0;
    private static final double LOWER_RACK = 7.0;

    private OvenTests() {
    }

    /** A tin of {@code items}, ready for the oven. */
    private static ItemStack filled(CookingTool tin, ItemStack... items) {
        ItemStack pan = new ItemStack(tin.item());
        pan.set(ModRegistries.PAN_CONTENTS, new PanContents(ItemContainerContents.fromItems(List.of(items)), 0, ItemContainerContents.EMPTY, Baked.RAW));
        return pan;
    }

    private static ItemStack bread() {
        return filled(CookingTool.LOAF_TIN, doughFor(CookingTool.LOAF_TIN));
    }

    private static ItemStack fudge() {
        return filled(CookingTool.BAKEWARE, new ItemStack(foodCore("chocolatebaritem")), new ItemStack(foodCore("caramelitem")));
    }

    private static PanContents contents(Player player) {
        return player.getMainHandItem().getOrDefault(ModRegistries.PAN_CONTENTS, PanContents.EMPTY);
    }

    /** The right knob sets the heat, even with full hands, and the left one still lights the stove. */
    @GameTest(template = "empty")
    public static void theKnobSetsTheOven(GameTestHelper helper) {
        StoveBlockEntity stove = Kitchen.stove(helper, false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        helper.runAtTickTime(10, () -> {
            clickStove(helper, player, OVEN_KNOB, PANEL, NOTHING);
            helper.assertValueEqual(stove.heat(), OvenHeat.HOT, "after a turn");
            clickStove(helper, player, OVEN_KNOB, PANEL, NOTHING);
            helper.assertValueEqual(stove.heat(), OvenHeat.HOT, "right after a turn");
        });
        helper.runAtTickTime(20, () -> {
            clickStove(helper, player, OVEN_KNOB, PANEL, bread());
            helper.assertValueEqual(stove.heat(), OvenHeat.VERY_HOT, "after a turn with full hands");
            helper.assertTrue(stove.racks().stream().allMatch(StoveBlockEntity.Rack::isEmpty), "the knob isn't the door");
        });
        helper.runAtTickTime(30, () -> {
            clickStove(helper, player, OVEN_KNOB, PANEL, NOTHING);
            helper.assertValueEqual(stove.heat(), OvenHeat.LOW, "after a whole turn");
        });
        helper.runAtTickTime(40, () -> {
            player.setShiftKeyDown(true);
            clickStove(helper, player, OVEN_KNOB, PANEL, NOTHING);
            helper.assertValueEqual(stove.heat(), OvenHeat.VERY_HOT, "after a turn back");
            player.setShiftKeyDown(false);
            clickStove(helper, player, MIDDLE, PANEL, NOTHING);
            helper.assertBlockProperty(BASE, StoveBlock.LIT, false); // the thermometer only tells
            clickStove(helper, player, FIRE_KNOB, PANEL, NOTHING);
            helper.assertBlockProperty(BASE, StoveBlock.LIT, true);
            helper.succeed();
        });
    }

    /** It takes a while to heat up, and stays warm for a while once the fire is out. */
    @GameTest(template = "empty", timeoutTicks = 500)
    public static void theOvenHeatsUp(GameTestHelper helper) {
        StoveBlockEntity stove = Kitchen.stove(helper, true);
        helper.assertValueEqual(stove.temperature(), StoveBlockEntity.ROOM_TEMPERATURE, "temperature of a cold oven");
        helper.runAtTickTime(100, () -> helper.assertTrue(stove.temperature() > 150.0F && stove.temperature() < 200.0F, "halfway there, not " + stove.temperature()));
        helper.runAtTickTime(300, () -> {
            helper.assertValueEqual(stove.temperature(), 350.0F, "temperature of a hot oven");
            clickStove(helper, helper.makeMockPlayer(GameType.SURVIVAL), FIRE_KNOB, PANEL, NOTHING);
            helper.assertBlockProperty(BASE, StoveBlock.LIT, false);
        });
        helper.runAtTickTime(400, () -> {
            helper.assertTrue(stove.temperature() > 325.0F && stove.temperature() < 345.0F, "it should have cooled a little, not to " + stove.temperature());
            helper.succeed();
        });
    }

    /** Two things bake at once, each on the rack it was put on. */
    @GameTest(template = "empty", timeoutTicks = 800)
    public static void bothRacksBake(GameTestHelper helper) {
        StoveBlockEntity stove = Kitchen.hotOven(helper, OvenHeat.HOT);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        clickStove(helper, player, MIDDLE, UPPER_RACK, bread());
        helper.assertTrue(stove.upperRack().tin() == CookingTool.LOAF_TIN && stove.lowerRack().isEmpty(), "the bread should be on the upper rack");
        clickStove(helper, player, MIDDLE, UPPER_RACK, fudge());
        helper.assertTrue(stove.lowerRack().tin() == CookingTool.BAKEWARE, "the fudge should be on the rack that's free");
        clickStove(helper, player, MIDDLE, LOWER_RACK, bread());
        helper.assertFalse(player.getMainHandItem().isEmpty(), "a third tin shouldn't fit");
        player.setShiftKeyDown(true);
        clickStove(helper, player, MIDDLE, LOWER_RACK, NOTHING);
        helper.assertTrue(player.getMainHandItem().isEmpty(), "looking shouldn't take anything out");
        player.setShiftKeyDown(false);
        helper.runAtTickTime(720, () -> { // 35 seconds, and a little for the heat that the door let out
            helper.assertTrue(stove.lowerRack().baked().isBurnt(), "fudge should burn in an oven for bread");
            clickStove(helper, player, MIDDLE, UPPER_RACK, NOTHING);
            helper.assertTrue(contents(player).dishStack().is(Items.BREAD), "the bread should be done");
            clickStove(helper, player, MIDDLE, UPPER_RACK, NOTHING);
            helper.assertTrue(contents(player).dishStack().is(ModRegistries.BURNT_FOOD), "the other rack should be next");
            helper.succeed();
        });
    }

    /** Too hot burns the outside before the inside is done, and too cool takes longer and stays pale. */
    @GameTest(template = "empty")
    public static void theRightHeatMatters(GameTestHelper helper) {
        BakingTime cookies = new BakingTime(OvenHeat.MODERATE, 12);
        Baked right = bake(cookies, 350.0F, 241);
        helper.assertTrue(right.isDone() && right.crust() < 1.1F, "cookies in the right oven: " + right);
        helper.assertTrue(bake(cookies, 350.0F, 480 + 2).isBurnt(), "cookies in the right oven for twice as long");
        Baked hotter = bake(cookies, 400.0F, 200);
        helper.assertTrue(hotter.isDone() && !hotter.isBurnt() && hotter.crust() > Baked.DARK, "cookies in a hotter oven: " + hotter);
        Baked tooHot = bake(cookies, 450.0F, 130);
        helper.assertTrue(tooHot.isBurnt() && !tooHot.isDone(), "cookies in an oven that's far too hot: " + tooHot);
        Baked cooler = bake(cookies, 300.0F, 320);
        helper.assertTrue(cooler.isDone() && cooler.crust() < 0.75F, "cookies in a cooler oven: " + cooler);
        helper.assertFalse(bake(cookies, 300.0F, 290).isDone(), "cookies should take longer in a cooler oven");
        helper.assertValueEqual(bake(cookies, StoveBlockEntity.ROOM_TEMPERATURE, 1000), Baked.RAW, "cookies in a cold oven");
        helper.succeed();
    }

    private static Baked bake(BakingTime time, float degrees, int ticks) {
        Baked baked = Baked.RAW;
        for (int i = 0; i < ticks; i++) {
            baked = baked.after(time, degrees);
        }
        return baked;
    }

    /** Dishes have the heat and the time that they'd have at home. */
    @GameTest(template = "empty")
    public static void bakesHaveTheirTimes(GameTestHelper helper) {
        Map<String, BakingTime> times = new HashMap<>();
        Map<OvenHeat, Integer> counts = new EnumMap<>(OvenHeat.class);
        for (var holder : helper.getLevel().getRecipeManager().getAllRecipesFor(ModRegistries.DISH.get())) {
            DishRecipe dish = holder.value();
            helper.assertValueEqual(dish.baking().isPresent(), dish.tool().isTin(), "whether " + dish.result() + " has a baking time");
            dish.baking().ifPresent(time -> {
                times.put(BuiltInRegistries.ITEM.getKey(dish.result().getItem()).getPath(), time);
                counts.merge(time.heat(), 1, Integer::sum);
            });
        }
        Map.of("bread", new BakingTime(OvenHeat.HOT, 35), "sugarcookieitem", new BakingTime(OvenHeat.MODERATE, 10),
                "pepperonipizzaitem", new BakingTime(OvenHeat.VERY_HOT, 14), "fruitcakeitem", new BakingTime(OvenHeat.LOW, 75),
                "lasagnaitem", new BakingTime(OvenHeat.MODERATE, 50)).forEach((dish, time) -> helper.assertValueEqual(times.get(dish), time, "time for " + dish));
        helper.assertTrue(counts.get(OvenHeat.LOW) >= 16 && counts.get(OvenHeat.VERY_HOT) >= 21, "too few bakes: " + counts);
        helper.succeed();
    }

    /** What was in the oven before it had two racks is still there. */
    @GameTest(template = "empty")
    public static void anOldOvenKeepsItsPan(GameTestHelper helper) {
        StoveBlockEntity stove = Kitchen.stove(helper, false);
        HolderLookup.Provider registries = helper.getLevel().registryAccess();
        CompoundTag old = new CompoundTag();
        old.putInt("fuel", 200);
        old.put("pan", new ItemStack(CookingTool.PIE_DISH.item()).save(registries));
        old.putInt("baked", 250);
        stove.loadCustomOnly(old, registries);
        helper.assertTrue(stove.lowerRack().tin() == CookingTool.PIE_DISH && !stove.lowerRack().isEmpty() && stove.upperRack().isEmpty(), "the pie should be on the lower rack");
        stove.loadCustomOnly(stove.saveCustomOnly(registries), registries);
        helper.assertTrue(!stove.lowerRack().isEmpty() && stove.upperRack().isEmpty() && stove.fuel() == 200, "and stay there");
        helper.succeed();
    }

    /** Both tins fall out of a broken stove. */
    @GameTest(template = "empty")
    public static void aBrokenStoveDropsBothTins(GameTestHelper helper) {
        Kitchen.stove(helper, false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        clickStove(helper, player, MIDDLE, LOWER_RACK, bread());
        clickStove(helper, player, MIDDLE, UPPER_RACK, fudge());
        helper.getLevel().destroyBlock(helper.absolutePos(BASE), false);
        helper.assertItemEntityCountIs(CookingTool.LOAF_TIN.item(), TOP, 3.0, 1);
        helper.assertItemEntityCountIs(CookingTool.BAKEWARE.item(), TOP, 3.0, 1);
        helper.succeed();
    }
}
