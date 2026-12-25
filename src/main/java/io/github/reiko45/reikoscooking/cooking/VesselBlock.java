package io.github.reiko45.reikoscooking.cooking;

import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.particles.ItemParticleOption;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;

/**
 * A cooking tool that ingredients go in or on. All of them are used the same way:
 *
 * <ul>
 *   <li>Right-click with an ingredient to add it.</li>
 *   <li>Right-click with an empty hand to cook. If no recipe has the ingredients, the first click only says which dish
 *       of the player's own they'll be, and the next one starts on it.</li>
 *   <li>Right-click with an empty hand to take the finished dish.</li>
 *   <li>Sneak and right-click with an empty hand to take the last ingredient back. If the ingredients make more than
 *       one dish, that goes through those first.</li>
 * </ul>
 */
public abstract class VesselBlock extends PlacedToolBlock {
    private final CookingTool kind;

    protected VesselBlock(CookingTool kind, Properties properties) {
        super(properties);
        this.kind = kind;
    }

    public CookingTool kind() {
        return kind;
    }

    /** What an empty hand does to ingredients that make a dish. */
    protected abstract void work(BlockState state, ServerLevel level, BlockPos pos, Player player);

    /** Shapes the ingredients by hand, before or after they're all there. Returns whether there was anything to shape. */
    protected boolean shape(VesselBlockEntity vessel, ServerLevel level, BlockPos pos, Player player) {
        return false;
    }

    /** Whether the ingredients are all there, so that they can be worked. */
    protected boolean isComplete(VesselBlockEntity vessel) {
        return vessel.recipe().isPresent();
    }

    /** What players are told when an ingredient went in: what it all makes, or what it could become with more. */
    protected Component describe(VesselBlockEntity vessel) {
        return isComplete(vessel) ? vessel.describeRecipe().orElse(Component.empty()) : vessel.hint();
    }

    /** Runs when an ingredient went in. */
    protected void playAddSound(Level level, BlockPos pos) {
        level.playSound(null, pos, SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.6F, 1.3F);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof VesselBlockEntity vessel)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        if (!vessel.suits(stack)) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // the item does what it normally does
        }
        Optional<Component> refusal = vessel.refusal(stack);
        if (refusal.isPresent()) {
            if (!level.isClientSide()) {
                player.displayClientMessage(refusal.get(), true);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (!level.isClientSide()) {
            vessel.add(stack);
            stack.consume(1, player);
            playAddSound(level, pos);
            player.displayClientMessage(describe(vessel), true);
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (!(level.getBlockEntity(pos) instanceof VesselBlockEntity vessel)) {
            return InteractionResult.PASS;
        }
        if (!(level instanceof ServerLevel serverLevel)) {
            return InteractionResult.SUCCESS;
        }
        if (vessel.isFinished()) {
            takeAll(vessel, level, pos, player);
        } else if (vessel.items().isEmpty()) {
            tell(player, "reikoscooking.vessel.empty");
        } else if (player.isSecondaryUseActive()) {
            if (vessel.canTakeBack() && vessel.chooseNext()) {
                vessel.describeRecipe().ifPresent(description -> player.displayClientMessage(description, true));
            } else if (vessel.canTakeBack()) {
                player.getInventory().placeItemBackInInventory(vessel.takeBack());
                level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.2F);
            } else {
                tell(player, "reikoscooking.vessel.too_late");
            }
        } else if (shape(vessel, serverLevel, pos, player)) {
            // That was all for now.
        } else if (isComplete(vessel)) {
            work(state, serverLevel, pos, player);
        } else {
            startOwn(vessel, player);
        }
        return InteractionResult.CONSUME;
    }

    /** Sets out to make a dish that no recipe has, or if that can't be done, says what's still missing for one that has a recipe. */
    protected static void startOwn(VesselBlockEntity vessel, Player player) {
        player.displayClientMessage(vessel.startOwn()
                .<Component>map(recipe -> Component.translatable("reikoscooking.vessel.own", recipe.result().getHoverName()))
                .orElseGet(vessel::hint), true);
    }

    protected static void takeAll(VesselBlockEntity vessel, Level level, BlockPos pos, Player player) {
        vessel.takeAll().forEach(player.getInventory()::placeItemBackInInventory);
        level.playSound(null, pos, SoundEvents.ITEM_PICKUP, SoundSource.BLOCKS, 0.4F, 1.2F);
    }

    protected static void tell(Player player, String key) {
        player.displayClientMessage(Component.translatable(key), true);
    }

    /** Crumbs of {@code stack} fly up from {@code height} pixels above the bottom of the block. */
    protected static void scatter(ServerLevel level, BlockPos pos, ItemStack stack, double height) {
        level.sendParticles(new ItemParticleOption(ParticleTypes.ITEM, stack.copy()),
                pos.getX() + 0.5, pos.getY() + height / 16.0, pos.getZ() + 0.5, 4, 0.12, 0.03, 0.12, 0.02);
    }
}
