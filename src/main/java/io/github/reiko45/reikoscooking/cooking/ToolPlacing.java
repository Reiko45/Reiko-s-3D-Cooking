package io.github.reiko45.reikoscooking.cooking;

import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.BlockItem;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.SoundType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.gameevent.GameEvent;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.neoforged.neoforge.common.util.BlockSnapshot;
import net.neoforged.neoforge.event.EventHooks;
import net.neoforged.neoforge.event.entity.player.UseItemOnBlockEvent;

/**
 * Lets players set HarvestCraft's own cooking tools down as well, so that those from before this mod had its own aren't
 * lost. They turn into this mod's when they're set down.
 */
public final class ToolPlacing {
    private static final int PICK_UP_COOLDOWN = 10;

    private ToolPlacing() {
    }

    /** True if {@code stack} is a tool that can be set down. */
    public static boolean isPlaceable(ItemStack stack) {
        return stack.getItem() instanceof ToolItem || blockFor(stack) != null;
    }

    /** Puts a tool that was just picked up in the player's empty hand. It can't be set down for a moment, or holding the button would do that. */
    public static void pickUp(Player player, ItemStack tool) {
        player.setItemInHand(InteractionHand.MAIN_HAND, tool);
        player.getCooldowns().addCooldown(tool.getItem(), PICK_UP_COOLDOWN);
    }

    private static Block blockFor(ItemStack stack) {
        // Another mod's tool may be a block already.
        return stack.getItem() instanceof BlockItem ? null : CookingTool.of(stack).map(tool -> ModRegistries.TOOLS.get(tool).get()).orElse(null);
    }

    /** Runs when the block that was clicked had no use for the item, just before the item's own use. */
    public static void onUseItemOnBlock(UseItemOnBlockEvent event) {
        Player player = event.getPlayer();
        if (event.getUsePhase() != UseItemOnBlockEvent.UsePhase.ITEM_AFTER_BLOCK || player == null || !player.mayBuild()
                || player.getCooldowns().isOnCooldown(event.getItemStack().getItem())) {
            return;
        }
        Block block = blockFor(event.getItemStack());
        if (block != null && place(block, new BlockPlaceContext(event.getUseOnContext()), player)) {
            event.cancelWithResult(ItemInteractionResult.sidedSuccess(event.getLevel().isClientSide()));
        }
    }

    private static boolean place(Block block, BlockPlaceContext context, Player player) {
        Level level = context.getLevel();
        BlockPos pos = context.getClickedPos();
        BlockState state = block.getStateForPlacement(context);
        if (!context.canPlace() || state == null || !state.canSurvive(level, pos)
                || !level.isUnobstructed(state, pos, CollisionContext.of(player))) {
            return false;
        }
        if (level.isClientSide()) {
            return true;
        }
        BlockSnapshot before = BlockSnapshot.create(level.dimension(), level, pos);
        level.setBlock(pos, state, Block.UPDATE_ALL_IMMEDIATE);
        if (EventHooks.onBlockPlace(player, before, Direction.UP)) {
            before.restore(); // a protection mod said no
            return false;
        }
        ItemStack stack = context.getItemInHand();
        if (level.getBlockEntity(pos) instanceof PlacedToolBlockEntity placed) {
            placed.setTool(stack.copyWithCount(1));
        }
        stack.consume(1, player);
        SoundType sound = state.getSoundType(level, pos, player);
        level.playSound(null, pos, sound.getPlaceSound(), SoundSource.BLOCKS, (sound.getVolume() + 1.0F) / 2.0F, sound.getPitch() * 0.8F);
        level.gameEvent(GameEvent.BLOCK_PLACE, pos, GameEvent.Context.of(player, state));
        return true;
    }
}
