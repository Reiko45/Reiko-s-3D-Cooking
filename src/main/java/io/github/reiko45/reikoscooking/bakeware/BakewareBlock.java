package io.github.reiko45.reikoscooking.bakeware;

import com.mojang.serialization.MapCodec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.ToolPlacing;
import io.github.reiko45.reikoscooking.cooking.VesselBlock;
import io.github.reiko45.reikoscooking.cooking.VesselBlockEntity;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.core.BlockPos;
import net.minecraft.core.Direction;
import net.minecraft.network.chat.Component;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.BlockGetter;
import net.minecraft.world.level.block.BaseEntityBlock;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.shapes.CollisionContext;
import net.minecraft.world.phys.shapes.VoxelShape;

/**
 * A baking dish or a tin set down in the world. An empty hand shapes what's in it, as {@link Shaping} says. Once that's
 * done and it holds everything a dish needs, an empty hand picks it up as it is, to put in a stove's oven.
 */
public class BakewareBlock extends VesselBlock {
    public static final MapCodec<BakewareBlock> CODEC = RecordCodecBuilder.mapCodec(instance -> instance.group(
            CookingTool.CODEC.fieldOf("tool").forGetter(BakewareBlock::kind), propertiesCodec()).apply(instance, BakewareBlock::new));

    private final VoxelShape northSouth;
    private final VoxelShape eastWest;

    public BakewareBlock(CookingTool tin, Properties properties) {
        super(tin, properties);
        northSouth = switch (tin) {
            case PIE_DISH -> shape(12.0, 12.0, 2.5);
            case CAKE_TIN -> shape(10.0, 10.0, 4.0);
            case MUFFIN_TIN -> shape(14.0, 10.0, 2.5);
            case LOAF_TIN -> shape(13.0, 7.0, 4.0);
            case BAKING_SHEET -> shape(15.0, 11.0, 1.0);
            case PIZZA_PAN -> shape(14.0, 14.0, 1.0);
            default -> shape(13.0, 9.0, 3.5);
        };
        eastWest = switch (tin) {
            case MUFFIN_TIN -> shape(10.0, 14.0, 2.5);
            case LOAF_TIN -> shape(7.0, 13.0, 4.0);
            case BAKING_SHEET -> shape(11.0, 15.0, 1.0);
            case BAKEWARE -> shape(9.0, 13.0, 3.5);
            default -> northSouth;
        };
    }

    private static VoxelShape shape(double width, double depth, double height) {
        return Block.box(8.0 - width / 2.0, 0.0, 8.0 - depth / 2.0, 8.0 + width / 2.0, height, 8.0 + depth / 2.0);
    }

    @Override
    protected MapCodec<? extends BaseEntityBlock> codec() {
        return CODEC;
    }

    @Override
    protected VoxelShape getShape(BlockState state, BlockGetter level, BlockPos pos, CollisionContext context) {
        return state.getValue(FACING).getAxis() == Direction.Axis.Z ? northSouth : eastWest;
    }

    @Override
    public BlockEntity newBlockEntity(BlockPos pos, BlockState state) {
        return new BakewareBlockEntity(pos, state);
    }

    /** The language key of something that players are told about this kind of tin. */
    private String key(String message) {
        return "block.reikoscooking." + kind().getSerializedName() + "." + message;
    }

    @Override
    protected Component describe(VesselBlockEntity vessel) {
        if (vessel instanceof BakewareBlockEntity pan) {
            if (pan.needsLining()) {
                return Component.translatable(key("line"));
            }
            if (pan.needsTopping()) {
                return Component.translatable("reikoscooking.tin.then", super.describe(pan), Component.translatable(key("shape")));
            }
        }
        return super.describe(vessel);
    }

    @Override
    protected boolean shape(VesselBlockEntity vessel, ServerLevel level, BlockPos pos, Player player) {
        if (!(vessel instanceof BakewareBlockEntity pan)) {
            return false;
        }
        if (!pan.isRested()) {
            return true; // so that holding the button doesn't pick it up right after the last stroke
        }
        boolean lining = pan.needsLining();
        if (lining || pan.needsTopping()) {
            pan.shape();
            level.playSound(null, pos, lining ? SoundEvents.SLIME_BLOCK_STEP : SoundEvents.WOOL_PLACE, SoundSource.BLOCKS, 0.4F,
                    1.1F + level.random.nextFloat() * 0.2F);
            scatter(level, pos, pan.items().getFirst(), 3.0);
            if (lining && !pan.needsLining()) {
                tell(player, key("fill"));
            } else if (!lining && !pan.needsTopping()) {
                tell(player, "reikoscooking.tin.ready");
            }
            return true;
        }
        if (pan.isOnlyLined()) {
            tell(player, key("fill"));
            return true;
        }
        return false;
    }

    @Override
    protected void work(BlockState state, ServerLevel level, BlockPos pos, Player player) {
        if (level.getBlockEntity(pos) instanceof BakewareBlockEntity pan) {
            ItemStack filled = pan.pickUp();
            level.removeBlock(pos, false);
            ToolPlacing.pickUp(player, filled);
            level.playSound(null, pos, SoundEvents.DECORATED_POT_PLACE, SoundSource.BLOCKS, 0.6F, 1.2F);
            filled.getOrDefault(ModRegistries.PAN_CONTENTS, PanContents.EMPTY).recipe(kind(), level).flatMap(DishRecipe::baking)
                    .ifPresent(time -> player.displayClientMessage(Config.OVEN_TEMPERATURES.get()
                            ? Component.translatable("block.reikoscooking.bakeware.to_the_oven_at", time.heat().text())
                            : Component.translatable("block.reikoscooking.bakeware.to_the_oven"), true));
        }
    }
}
