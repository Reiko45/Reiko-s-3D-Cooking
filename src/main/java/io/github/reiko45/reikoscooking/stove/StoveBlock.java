package io.github.reiko45.reikoscooking.stove;

import com.mojang.serialization.MapCodec;
import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.bakeware.Baked;
import io.github.reiko45.reikoscooking.bakeware.PanContents;
import io.github.reiko45.reikoscooking.cooking.BakingTime;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.OvenHeat;
import io.github.reiko45.reikoscooking.cooking.ToolPlacing;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import net.minecraft.ChatFormatting;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.core.particles.ParticleTypes;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.util.Mth;
import net.minecraft.util.RandomSource;
import net.minecraft.util.StringUtil;
import net.minecraft.world.Containers;
import net.minecraft.world.InteractionHand;
import net.minecraft.world.InteractionResult;
import net.minecraft.world.ItemInteractionResult;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.TooltipFlag;
import net.minecraft.world.item.context.BlockPlaceContext;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.Mirror;
import net.minecraft.world.level.block.RenderShape;
import net.minecraft.world.level.block.Rotation;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.entity.BlockEntityTicker;
import net.minecraft.world.level.block.entity.BlockEntityType;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.level.block.state.StateDefinition;
import net.minecraft.world.level.block.state.properties.BlockStateProperties;
import net.minecraft.world.level.block.state.properties.BooleanProperty;
import net.minecraft.world.level.block.state.properties.DirectionProperty;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.Vec3;

/**
 * A cast iron stove. Right-click with fuel to fill the firebox and with an empty hand to light it or put it out.
 * Pans set down on top cook while it's lit. A filled baking dish goes in the oven, on the rack that was clicked, and comes
 * out again when its door is right-clicked with an empty hand. The right knob sets how hot the oven gets, and the
 * thermometer next to it shows how hot it is.
 */
public class StoveBlock extends BaseEntityBlock {
    public static final MapCodec<StoveBlock> CODEC = simpleCodec(StoveBlock::new);
    public static final DirectionProperty FACING = BlockStateProperties.HORIZONTAL_FACING;
    public static final BooleanProperty LIT = BlockStateProperties.LIT;

    public StoveBlock(Properties properties) {
        super(properties);
        registerDefaultState(stateDefinition.any().setValue(FACING, Direction.NORTH).setValue(LIT, false));
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected void createBlockStateDefinition(StateDefinition.Builder<Block, BlockState> builder) {
        builder.add(FACING, LIT);
    }

    @Override
    public BlockState getStateForPlacement(BlockPlaceContext context) {
        return defaultBlockState().setValue(FACING, context.getHorizontalDirection().getOpposite());
    }

    @Override
    protected BlockState rotate(BlockState state, Rotation rotation) {
        return state.setValue(FACING, rotation.rotate(state.getValue(FACING)));
    }

    @Override
    protected BlockState mirror(BlockState state, Mirror mirror) {
        return state.rotate(mirror.getRotation(state.getValue(FACING)));
    }

    @Override
    protected RenderShape getRenderShape(BlockState state) {
        return RenderShape.MODEL;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new StoveBlockEntity(pos, state);
    }

    @Override
    public <T extends BlockEntity> BlockEntityTicker<T> getTicker(Level level, BlockState state, BlockEntityType<T> type) {
        return createTickerHelper(type, ModRegistries.STOVE_BLOCK_ENTITY.get(), StoveBlockEntity::tick);
    }

    static void setLit(Level level, BlockPos pos, BlockState state, boolean lit) {
        level.setBlock(pos, state.setValue(LIT, lit), Block.UPDATE_ALL);
        level.playSound(null, pos, lit ? SoundEvents.FLINTANDSTEEL_USE : SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS,
                lit ? 0.8F : 0.3F, 1.0F);
    }

    /** What there is to click on a stove. */
    private enum Part {
        /** The left knob, which lights the stove, and everything else that has nothing better to do. */
        FIRE,
        THERMOMETER,
        OVEN_KNOB,
        UPPER_RACK,
        LOWER_RACK;

        /** How high the oven's door begins, its upper rack is and the panel with the knobs begins, in blocks. */
        private static final double DOOR = 4.6 / 16.0;
        private static final double RACK = 8.5 / 16.0;
        private static final double PANEL = 11.95 / 16.0;

        static Part at(BlockState state, BlockPos pos, BlockHitResult hit) {
            Direction front = state.getValue(FACING);
            Vec3 point = hit.getLocation().subtract(Vec3.atBottomCenterOf(pos));
            if (hit.getDirection() != front || point.y < DOOR) {
                return FIRE;
            }
            if (point.y < PANEL) {
                return point.y < RACK ? LOWER_RACK : UPPER_RACK;
            }
            Direction right = front.getCounterClockWise(); // for whoever looks at the stove
            double across = point.x * right.getStepX() + point.z * right.getStepZ();
            return across > 1.0 / 6.0 ? OVEN_KNOB : across > -1.0 / 6.0 ? THERMOMETER : FIRE;
        }

        boolean isDoor() {
            return this == UPPER_RACK || this == LOWER_RACK;
        }
    }

    private static MutableComponent message(String message, Object... args) {
        return Component.translatable("block.reikoscooking.kitchen_stove." + message, args);
    }

    private static void tell(Player player, String message, Object... args) {
        player.displayClientMessage(message(message, args), true);
    }

    @Override
    protected ItemInteractionResult useItemOn(ItemStack stack, BlockState state, Level level, BlockPos pos, Player player,
            InteractionHand hand, BlockHitResult hit) {
        if (stack.isEmpty() || !(level.getBlockEntity(pos) instanceof StoveBlockEntity stove)) {
            return ItemInteractionResult.PASS_TO_DEFAULT_BLOCK_INTERACTION; // see useWithoutItem
        }
        Part part = Part.at(state, pos, hit);
        if (part == Part.OVEN_KNOB) { // with full hands too
            if (!level.isClientSide()) {
                turnKnob(player, stove);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        PanContents contents = stack.get(ModRegistries.PAN_CONTENTS);
        if (contents != null && hit.getDirection() != Direction.UP && contents.isBakeable(CookingTool.of(stack).orElse(CookingTool.BAKEWARE), level)
                && !player.getCooldowns().isOnCooldown(stack.getItem())) {
            if (!level.isClientSide()) {
                putInOven(stack, state, level, pos, player, stove, part);
            }
            return ItemInteractionResult.sidedSuccess(level.isClientSide());
        }
        if (ToolPlacing.isPlaceable(stack) || stack.getBurnTime(null) <= 0) {
            return ItemInteractionResult.SKIP_DEFAULT_BLOCK_INTERACTION; // so pans can be set down on it
        }
        if (!level.isClientSide()) {
            ItemStack container = stack.getCraftingRemainingItem();
            if (stove.addFuel(stack)) {
                stack.consume(1, player);
                if (!container.isEmpty() && !player.hasInfiniteMaterials()) {
                    player.getInventory().placeItemBackInInventory(container);
                }
                level.playSound(null, pos, SoundEvents.WOOD_PLACE, SoundSource.BLOCKS, 0.6F, 0.8F);
                tell(player, "fuel", StringUtil.formatTickDuration(stove.fuel(), level.tickRateManager().tickrate()));
            } else {
                tell(player, "full");
            }
        }
        return ItemInteractionResult.sidedSuccess(level.isClientSide());
    }

    /** One of the racks: the one that the player points at, or the other one if only that has something on it, or has nothing. */
    private static Optional<StoveBlockEntity.Rack> rack(StoveBlockEntity stove, Part part, boolean empty) {
        StoveBlockEntity.Rack pointedAt = part == Part.UPPER_RACK ? stove.upperRack() : stove.lowerRack();
        return pointedAt.isEmpty() == empty ? Optional.of(pointedAt) : stove.racks().stream().filter(rack -> rack.isEmpty() == empty).findFirst();
    }

    private static void putInOven(ItemStack pan, BlockState state, Level level, BlockPos pos, Player player, StoveBlockEntity stove, Part part) {
        Optional<StoveBlockEntity.Rack> rack = rack(stove, part, true);
        if (rack.isEmpty()) {
            tell(player, "oven_full");
            return;
        }
        stove.putPan(rack.get(), pan);
        pan.consume(1, player);
        level.playSound(null, pos, SoundEvents.IRON_DOOR_CLOSE, SoundSource.BLOCKS, 0.4F, 1.3F);
        rack.get().recipe(level).ifPresent(dish -> player.displayClientMessage(outlook(state, stove, rack.get(), dish), true));
    }

    /** What's going to become of a dish that was just put in the oven, or what's wrong with the oven. */
    private static Component outlook(BlockState state, StoveBlockEntity stove, StoveBlockEntity.Rack rack, DishRecipe dish) {
        BakingTime time = dish.baking().orElseThrow();
        Component name = dish.result().getHoverName();
        if (!state.getValue(LIT)) {
            return message("oven_cold");
        }
        if (Config.OVEN_TEMPERATURES.get()) {
            if (stove.heat() != time.heat()) {
                return message("oven_wrong", name, time.heat().text(), stove.heat().text());
            }
            if (stove.temperature() < time.heat().degrees() - OvenHeat.STEP / 2.0F) {
                return message("oven_heating", name, OvenHeat.text(stove.temperature()));
            }
        }
        return message("oven_baking", name, secondsLeft(stove, rack, dish));
    }

    /** How many seconds a dish still has to bake, if the oven stays as hot as it is. */
    private static int secondsLeft(StoveBlockEntity stove, StoveBlockEntity.Rack rack, DishRecipe dish) {
        BakingTime time = dish.baking().orElseThrow();
        return Mth.ceil((1.0F - rack.baked().inside()) * time.seconds() / Math.max(0.1F, Baked.speed(time, stove.temperatureFor(dish))));
    }

    private static void turnKnob(Player player, StoveBlockEntity stove) {
        if (stove.turn(player.isSecondaryUseActive() ? -1 : 1)) {
            stove.getLevel().playSound(null, stove.getBlockPos(), SoundEvents.LEVER_CLICK, SoundSource.BLOCKS, 0.3F, 1.1F + 0.1F * stove.heat().ordinal());
            tell(player, "oven_set", stove.heat().text());
        }
    }

    @Override
    protected InteractionResult useWithoutItem(BlockState state, Level level, BlockPos pos, Player player, BlockHitResult hit) {
        if (level.getBlockEntity(pos) instanceof StoveBlockEntity stove && !level.isClientSide()) {
            Part part = Part.at(state, pos, hit);
            Optional<StoveBlockEntity.Rack> rack = part.isDoor() ? rack(stove, part, false) : Optional.empty();
            if (part == Part.OVEN_KNOB) {
                turnKnob(player, stove);
            } else if (part == Part.THERMOMETER) {
                tell(player, "oven_temperature", OvenHeat.text(stove.temperature()), stove.heat().text());
            } else if (rack.isPresent() && player.isSecondaryUseActive()) {
                rack.get().recipe(level).ifPresent(dish -> player.displayClientMessage(look(stove, rack.get(), dish), true));
            } else if (rack.isPresent()) {
                takeOut(level, pos, player, stove, rack.get());
            } else if (stove.fuel() > 0) {
                setLit(level, pos, state, !state.getValue(LIT));
            } else {
                tell(player, "no_fuel");
            }
        }
        return InteractionResult.sidedSuccess(level.isClientSide());
    }

    /** How a dish in the oven is doing. */
    private static Component look(StoveBlockEntity stove, StoveBlockEntity.Rack rack, DishRecipe dish) {
        Baked baked = rack.baked();
        Component name = dish.result().getHoverName();
        return baked.isBurnt() ? message("look.burnt", name)
                : baked.isDone() ? message(baked.crust() >= Baked.DARK ? "look.dark" : "look.done", name)
                : stove.temperatureFor(dish) < Baked.COOKS_FROM ? message("look.cold", name)
                : message("look.baking", name, secondsLeft(stove, rack, dish));
    }

    private static void takeOut(Level level, BlockPos pos, Player player, StoveBlockEntity stove, StoveBlockEntity.Rack rack) {
        Baked baked = rack.baked();
        if (baked.isBurnt()) {
            tell(player, baked.isDone() ? "oven_burnt" : "oven_too_hot");
        } else if (!baked.isDone()) {
            tell(player, "oven_not_done");
        }
        ToolPlacing.pickUp(player, stove.takePan(rack));
        level.playSound(null, pos, SoundEvents.IRON_DOOR_OPEN, SoundSource.BLOCKS, 0.4F, 1.3F);
    }

    /** Baking dishes fall out when the stove goes. */
    @Override
    protected void onRemove(BlockState state, Level level, BlockPos pos, BlockState newState, boolean movedByPiston) {
        if (!state.is(newState.getBlock()) && level.getBlockEntity(pos) instanceof StoveBlockEntity stove) {
            stove.racks().stream().filter(rack -> !rack.isEmpty()).forEach(rack ->
                    Containers.dropItemStack(level, pos.getX(), pos.getY(), pos.getZ(), stove.takePan(rack)));
        }
        super.onRemove(state, level, pos, newState, movedByPiston);
    }

    @Override
    public void animateTick(BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (level.getBlockEntity(pos) instanceof StoveBlockEntity stove) {
            stove.racks().stream().filter(rack -> !rack.isEmpty()).forEach(rack -> smoke(rack.baked(), state, level, pos, random));
        }
        if (!state.getValue(LIT)) {
            return;
        }
        if (random.nextInt(10) == 0) {
            level.playLocalSound(pos, SoundEvents.FURNACE_FIRE_CRACKLE, SoundSource.BLOCKS, 0.7F, 1.0F, false);
        }
        if (random.nextInt(4) == 0) {
            Direction front = state.getValue(FACING);
            double along = (random.nextDouble() - 0.5) * 0.4;
            level.addParticle(ParticleTypes.SMALL_FLAME, pos.getX() + 0.5 + front.getStepX() * 0.5 + front.getStepZ() * along,
                    pos.getY() + 0.18 + random.nextDouble() * 0.05, pos.getZ() + 0.5 + front.getStepZ() * 0.5 + front.getStepX() * along,
                    0.0, 0.0, 0.0);
        }
    }

    /** Out of the oven door: steam once a dish is done, dark smoke when it's about to burn, and more of it when it has. */
    private static void smoke(Baked baked, BlockState state, Level level, BlockPos pos, RandomSource random) {
        if (baked.isDone() || baked.crust() >= Baked.DARK) {
            Direction front = state.getValue(FACING);
            level.addParticle(baked.isBurnt() && random.nextInt(3) == 0 ? ParticleTypes.LARGE_SMOKE : baked.crust() >= Baked.DARK ? ParticleTypes.SMOKE : ParticleTypes.WHITE_SMOKE,
                    pos.getX() + 0.5 + front.getStepX() * 0.55 + front.getStepZ() * (random.nextDouble() - 0.5) * 0.5, pos.getY() + 0.72,
                    pos.getZ() + 0.5 + front.getStepZ() * 0.55 + front.getStepX() * (random.nextDouble() - 0.5) * 0.5, 0.0, 0.03, 0.0);
        }
    }

    @Override
    public void appendHoverText(ItemStack stack, Item.TooltipContext context, List<Component> tooltip, TooltipFlag flag) {
        tooltip.add(message("hint").withStyle(ChatFormatting.GRAY));
        tooltip.add(message("hint.oven").withStyle(ChatFormatting.GRAY));
    }
}
