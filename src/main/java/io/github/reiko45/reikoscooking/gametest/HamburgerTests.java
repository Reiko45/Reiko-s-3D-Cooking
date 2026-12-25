package io.github.reiko45.reikoscooking.gametest;

import io.github.reiko45.reikoscooking.ReikosCooking;
import io.github.reiko45.reikoscooking.board.CuttingBoardBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.skillet.SkilletBlock;
import io.github.reiko45.reikoscooking.skillet.SkilletBlockEntity;
import io.github.reiko45.reikoscooking.stove.StoveBlock;
import io.github.reiko45.reikoscooking.stove.StoveBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTest;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.GameType;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.gametest.GameTestHolder;
import net.neoforged.neoforge.gametest.PrefixGameTestTemplate;

/** Makes a hamburger the way a player does, with right-clicks. */
@GameTestHolder(ReikosCooking.MOD_ID)
@PrefixGameTestTemplate(false)
public final class HamburgerTests {
    private static final BlockPos BASE = new BlockPos(1, 1, 1);
    private static final BlockPos TOP = BASE.above();

    private HamburgerTests() {
    }

    /** HarvestCraft's skillet and cutting board go down as blocks, and come back as the same items. */
    @GameTest(template = "empty")
    public static void toolsAreSetDownAndPickedUp(GameTestHelper helper) {
        helper.setBlock(BASE, Blocks.STONE);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        for (String tool : new String[] {"skilletitem", "cuttingboarditem"}) {
            Item item = foodCore(tool);
            click(helper, player, BASE, new ItemStack(item));
            helper.assertBlockPresent(tool.startsWith("skillet") ? ModRegistries.SKILLET.get() : ModRegistries.CUTTING_BOARD.get(), TOP);
            helper.assertTrue(player.getMainHandItem().isEmpty(), "the " + tool + " should have left the player's hand");
            helper.getLevel().destroyBlock(helper.absolutePos(TOP), true);
            helper.assertItemEntityPresent(item, TOP, 2.0);
        }
        helper.succeed();
    }

    /** A skillet can be set down on a stove: neither its fuel slot nor its switch gets in the way. */
    @GameTest(template = "empty")
    public static void theSkilletGoesOnTheStove(GameTestHelper helper) {
        helper.setBlock(BASE, ModRegistries.KITCHEN_STOVE.get());
        click(helper, helper.makeMockPlayer(GameType.SURVIVAL), BASE, new ItemStack(foodCore("skilletitem")));
        helper.assertBlockPresent(ModRegistries.SKILLET.get(), TOP);
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 200)
    public static void theStoveBurnsFuelOnlyWhileLit(GameTestHelper helper) {
        helper.setBlock(BASE, ModRegistries.KITCHEN_STOVE.get());
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        StoveBlockEntity stove = helper.getBlockEntity(BASE);
        click(helper, player, BASE, ItemStack.EMPTY);
        helper.assertBlockProperty(BASE, StoveBlock.LIT, false); // nothing to burn
        click(helper, player, BASE, new ItemStack(Items.STICK));
        helper.assertValueEqual(stove.fuel(), 100, "fuel from a stick");
        helper.runAtTickTime(20, () -> {
            helper.assertValueEqual(stove.fuel(), 100, "fuel left in an unlit stove");
            click(helper, player, BASE, ItemStack.EMPTY);
            helper.assertBlockProperty(BASE, StoveBlock.LIT, true);
        });
        helper.runAtTickTime(130, () -> {
            helper.assertBlockProperty(BASE, StoveBlock.LIT, false); // burnt out
            helper.assertValueEqual(stove.fuel(), 0, "fuel left");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void aKnifeSlicesTheBun(GameTestHelper helper) {
        CuttingBoardBlockEntity board = board(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, new ItemStack(Items.BREAD, 2));
        helper.assertValueEqual(player.getMainHandItem().getCount(), 1, "bread left in hand");
        click(helper, player, TOP, new ItemStack(Items.STICK));
        helper.assertValueEqual(board.cuts(), 0, "cuts made with a stick");
        ItemStack knife = new ItemStack(ModRegistries.KITCHEN_KNIFE.get());
        for (int cut = 0; cut < 3; cut++) {
            helper.assertTrue(board.items().getFirst().is(Items.BREAD), "it should take three cuts");
            click(helper, player, TOP, knife);
        }
        helper.assertTrue(board.items().getFirst().is(ModRegistries.SLICED_BUN), "the bun should be sliced");
        helper.assertValueEqual(knife.getDamageValue(), 3, "wear on the knife");
        helper.succeed();
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void thePattyHasToBeFlipped(GameTestHelper helper) {
        SkilletBlockEntity skillet = skillet(helper, true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, new ItemStack(foodCore("groundbeefitem")));
        helper.runAtTickTime(220, () -> {
            helper.assertBlockProperty(TOP, SkilletBlock.COOKING, true);
            helper.assertTrue(skillet.cookedBelow() >= 200, "the side below should be done");
            helper.assertValueEqual(skillet.cookedAbove(), 0, "cooking on the side above");
            player.setShiftKeyDown(true);
            click(helper, player, TOP, ItemStack.EMPTY);
            player.setShiftKeyDown(false);
            helper.assertFalse(skillet.food().isEmpty(), "a half-cooked patty should stay in the skillet");
            click(helper, player, TOP, ItemStack.EMPTY);
            helper.assertTrue(skillet.cookedAbove() >= 200, "the done side should be up after a flip");
        });
        helper.runAtTickTime(440, () -> {
            click(helper, player, TOP, ItemStack.EMPTY);
            helper.assertTrue(player.getInventory().contains(new ItemStack(ModRegistries.BURGER_PATTY.get())), "the patty should come out cooked");
            helper.assertTrue(skillet.food().isEmpty(), "the skillet should be empty");
            helper.succeed();
        });
    }

    @GameTest(template = "empty", timeoutTicks = 600)
    public static void aForgottenPattyBurns(GameTestHelper helper) {
        skillet(helper, true);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, new ItemStack(foodCore("groundbeefitem")));
        helper.runAtTickTime(520, () -> {
            click(helper, player, TOP, ItemStack.EMPTY);
            helper.assertTrue(player.getInventory().contains(new ItemStack(ModRegistries.BURNT_FOOD.get())), "the patty should be burnt");
            helper.succeed();
        });
    }

    @GameTest(template = "empty")
    public static void nothingCooksOnAColdStove(GameTestHelper helper) {
        SkilletBlockEntity skillet = skillet(helper, false);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        click(helper, player, TOP, new ItemStack(foodCore("groundbeefitem")));
        helper.runAtTickTime(40, () -> {
            helper.assertValueEqual(skillet.cookedBelow(), 0, "cooking on a cold stove");
            player.setShiftKeyDown(true);
            click(helper, player, TOP, ItemStack.EMPTY);
            helper.assertTrue(player.getInventory().contains(new ItemStack(foodCore("groundbeefitem"))), "raw beef should come back out");
            helper.succeed();
        });
    }

    /** The patty and the sauce go on in either order, and the burger only comes together once both are on. */
    @GameTest(template = "empty")
    public static void theBurgerIsStacked(GameTestHelper helper) {
        CuttingBoardBlockEntity board = board(helper);
        Player player = helper.makeMockPlayer(GameType.SURVIVAL);
        ItemStack patty = new ItemStack(ModRegistries.BURGER_PATTY.get());
        ItemStack sauce = new ItemStack(foodCore("mayonaiseitem"));
        for (ItemStack[] layers : new ItemStack[][] {{patty, sauce}, {sauce, patty}}) {
            player.getInventory().clearContent();
            click(helper, player, TOP, new ItemStack(ModRegistries.SLICED_BUN.get()));
            click(helper, player, TOP, layers[0].copy());
            click(helper, player, TOP, layers[0].copy());
            helper.assertValueEqual(board.items().size(), 2, "layers after adding the same thing twice");
            click(helper, player, TOP, ItemStack.EMPTY);
            helper.assertFalse(board.isFinished(), "the burger should need every layer");
            click(helper, player, TOP, layers[1].copy());
            click(helper, player, TOP, ItemStack.EMPTY);
            helper.assertTrue(board.isFinished(), "the burger should be finished");
            click(helper, player, TOP, ItemStack.EMPTY);
            helper.assertTrue(player.getInventory().contains(new ItemStack(foodCore("basichamburgeritem"))), "HarvestCraft's hamburger should be picked up");
            helper.assertTrue(board.items().isEmpty(), "the board should be clear");
        }
        helper.succeed();
    }

    // --- Helpers

    private static CuttingBoardBlockEntity board(GameTestHelper helper) {
        helper.setBlock(BASE, Blocks.STONE);
        helper.setBlock(TOP, ModRegistries.CUTTING_BOARD.get());
        return helper.getBlockEntity(TOP);
    }

    private static SkilletBlockEntity skillet(GameTestHelper helper, boolean lit) {
        BlockState stove = ModRegistries.KITCHEN_STOVE.get().defaultBlockState();
        helper.setBlock(BASE, stove);
        helper.<StoveBlockEntity>getBlockEntity(BASE).addFuel(new ItemStack(Items.COAL));
        helper.setBlock(BASE, stove.setValue(StoveBlock.LIT, lit));
        helper.setBlock(TOP, ModRegistries.SKILLET.get());
        return helper.getBlockEntity(TOP);
    }

    /** Right-clicks the top of the block at {@code pos} with {@code held}. */
    private static void click(GameTestHelper helper, Player player, BlockPos pos, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockPos absolute = helper.absolutePos(pos);
        helper.useBlock(pos, player, new BlockHitResult(Vec3.atCenterOf(absolute).add(0.0, 0.5, 0.0), Direction.UP, absolute, false));
    }

    private static Item foodCore(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("pamhc2foodcore", path));
    }
}
