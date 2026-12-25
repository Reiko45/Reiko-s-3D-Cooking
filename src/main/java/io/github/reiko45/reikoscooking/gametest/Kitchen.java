package io.github.reiko45.reikoscooking.gametest;

import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.OvenHeat;
import io.github.reiko45.reikoscooking.dough.Dough;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import io.github.reiko45.reikoscooking.stove.StoveBlock;
import io.github.reiko45.reikoscooking.stove.StoveBlockEntity;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.registries.BuiltInRegistries;
import net.minecraft.gametest.framework.GameTestHelper;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/** What the cooking tests have in common: a counter or a stove with a tool on it, and a player's clicks. */
final class Kitchen {
    static final BlockPos BASE = new BlockPos(1, 1, 1);
    static final BlockPos TOP = BASE.above();

    private Kitchen() {
    }

    /** Sets {@code tool} down on a stone. */
    static <T extends BlockEntity> T onCounter(GameTestHelper helper, Block tool) {
        helper.setBlock(BASE, Blocks.STONE);
        helper.setBlock(TOP, tool);
        return helper.getBlockEntity(TOP);
    }

    /** Sets {@code tool} down on a stove with a piece of coal in it. */
    static <T extends BlockEntity> T onStove(GameTestHelper helper, Block tool, boolean lit) {
        stove(helper, lit);
        helper.setBlock(TOP, tool);
        return helper.getBlockEntity(TOP);
    }

    static StoveBlockEntity stove(GameTestHelper helper, boolean lit) {
        BlockState stove = ModRegistries.KITCHEN_STOVE.get().defaultBlockState();
        helper.setBlock(BASE, stove);
        helper.<StoveBlockEntity>getBlockEntity(BASE).addFuel(new ItemStack(Items.COAL));
        helper.setBlock(BASE, stove.setValue(StoveBlock.LIT, lit));
        return helper.getBlockEntity(BASE);
    }

    /** A lit stove whose oven is set to {@code heat}, and has got there. */
    static StoveBlockEntity hotOven(GameTestHelper helper, OvenHeat heat) {
        StoveBlockEntity stove = stove(helper, true);
        CompoundTag tag = stove.saveCustomOnly(helper.getLevel().registryAccess());
        tag.putString("heat", heat.getSerializedName());
        tag.putFloat("temperature", heat.degrees());
        stove.loadCustomOnly(tag, helper.getLevel().registryAccess());
        return stove;
    }

    /** Right-clicks the front of the stove at {@link #BASE}, {@code right} and {@code up} of its bottom left corner, in pixels. */
    static void clickStove(GameTestHelper helper, Player player, double right, double up, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        Direction front = helper.getBlockState(BASE).getValue(StoveBlock.FACING);
        BlockPos absolute = helper.absolutePos(BASE);
        Vec3 corner = Vec3.atBottomCenterOf(absolute).relative(front, 0.5).relative(front.getClockWise(), 0.5);
        helper.useBlock(BASE, player, new BlockHitResult(corner.relative(front.getCounterClockWise(), right / 16.0).add(0.0, up / 16.0, 0.0),
                front, absolute, false));
    }

    /** Right-clicks the top of the block at {@code pos} with {@code held}. */
    static void click(GameTestHelper helper, Player player, BlockPos pos, ItemStack held) {
        click(helper, player, pos, Direction.UP, held);
    }

    static void click(GameTestHelper helper, Player player, BlockPos pos, Direction side, ItemStack held) {
        player.setItemInHand(InteractionHand.MAIN_HAND, held);
        BlockPos absolute = helper.absolutePos(pos);
        helper.useBlock(pos, player, new BlockHitResult(Vec3.atCenterOf(absolute).relative(side, 0.5), side, absolute, false));
    }

    static void assertHas(GameTestHelper helper, Player player, Item item) {
        helper.assertTrue(player.getInventory().contains(new ItemStack(item)), "the player should have " + item);
    }

    /** Dough as it goes in {@code tool}. */
    static ItemStack doughFor(CookingTool tool) {
        return Dough.readyFor(tool, new ItemStack(foodCore("doughitem")));
    }

    static Item foodCore(String path) {
        return BuiltInRegistries.ITEM.get(ResourceLocation.fromNamespaceAndPath("pamhc2foodcore", path));
    }
}
