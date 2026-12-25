package io.github.reiko45.reikoscooking.stove;

import io.github.reiko45.reikoscooking.Config;
import io.github.reiko45.reikoscooking.bakeware.Baked;
import io.github.reiko45.reikoscooking.bakeware.PanContents;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishBook;
import io.github.reiko45.reikoscooking.cooking.DishRecipe;
import io.github.reiko45.reikoscooking.cooking.OvenHeat;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import java.util.Optional;
import net.minecraft.core.BlockPos;
import net.minecraft.core.HolderLookup;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.nbt.ListTag;
import net.minecraft.nbt.Tag;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.game.ClientGamePacketListener;
import net.minecraft.network.protocol.game.ClientboundBlockEntityDataPacket;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.sounds.SoundSource;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.level.Level;
import net.minecraft.world.level.block.Block;
import net.minecraft.world.level.block.entity.BlockEntity;
import net.minecraft.world.level.block.state.BlockState;
import org.jetbrains.annotations.Nullable;

/**
 * The fuel in a stove's firebox, and its oven: how hot that is, and the baking dish or tin on each of its two racks. The
 * fuel only burns down while the stove is lit. The oven heats up to what its knob is set to, and stays hot for a while
 * once the fire is out.
 *
 * <p>Clients work out by themselves how the oven heats up and how the food in it bakes, so that they can show it smoothly.
 * They're put right every few seconds.
 */
public class StoveBlockEntity extends BlockEntity {
    /** How much burning the firebox holds, in ticks: eight pieces of coal. Bigger fuel still goes in, as long as there's room for any. */
    public static final int CAPACITY = 8 * 1600;

    /** How warm it is in an oven that's off, in Fahrenheit like all temperatures here. */
    public static final float ROOM_TEMPERATURE = 70.0F;
    /** How many degrees the oven changes in a tick, when it heats up, when it's turned down, and when the fire is out. */
    private static final float HEATING = 1.0F;
    private static final float TURNED_DOWN = 0.5F;
    private static final float COOLING = 0.15F;
    /** How much heat gets out when the door is opened. */
    private static final float DOOR_LOSS = 20.0F;

    /** How often clients are put right, in ticks. */
    private static final int SYNC_TICKS = 100;
    /** How long a turn of the knob takes, so that it doesn't spin when the button is held down. */
    private static final int TURN_TICKS = 5;

    private int fuel;
    private OvenHeat heat = OvenHeat.MODERATE;
    private float temperature = ROOM_TEMPERATURE;
    private final Rack upper = new Rack();
    private final Rack lower = new Rack();
    private long turnedAt;

    /** One of the oven's racks. */
    public static final class Rack {
        private ItemStack pan = ItemStack.EMPTY;
        private Baked baked = Baked.RAW;
        /** What the pan's contents bake into, and the {@link DishBook}'s edition that says so. */
        private Optional<DishRecipe> recipe = Optional.empty();
        private int edition = -1;

        private Rack() {
        }

        /** The baking dish on it, as it went in, or empty. Don't change the stack. */
        public ItemStack pan() {
            return pan;
        }

        public boolean isEmpty() {
            return pan.isEmpty();
        }

        /** What kind of tin is on it. */
        public CookingTool tin() {
            return CookingTool.of(pan).orElse(CookingTool.BAKEWARE);
        }

        public PanContents contents() {
            return pan.getOrDefault(ModRegistries.PAN_CONTENTS, PanContents.EMPTY);
        }

        /** How far the food in the baking dish has baked by now. */
        public Baked baked() {
            return baked;
        }

        /** What it's baking into. */
        public Optional<DishRecipe> recipe(Level level) {
            if (edition != DishBook.edition()) {
                edition = DishBook.edition();
                recipe = contents().recipe(tin(), level);
            }
            return recipe;
        }

        private void set(ItemStack pan, Baked baked) {
            this.pan = pan;
            this.baked = baked;
            this.edition = -1;
        }

        private CompoundTag save(HolderLookup.Provider registries) {
            CompoundTag tag = new CompoundTag();
            tag.put("pan", pan.saveOptional(registries));
            baked.save(tag);
            return tag;
        }

        private void load(CompoundTag tag, HolderLookup.Provider registries) {
            set(ItemStack.parseOptional(registries, tag.getCompound("pan")), Baked.load(tag));
        }
    }

    public StoveBlockEntity(BlockPos pos, BlockState state) {
        super(ModRegistries.STOVE_BLOCK_ENTITY.get(), pos, state);
    }

    /** How many ticks of burning are left. */
    public int fuel() {
        return fuel;
    }

    /** Adds the burning in one of {@code stack}. Returns whether there was room. */
    public boolean addFuel(ItemStack stack) {
        int burnTime = stack.getBurnTime(null);
        if (burnTime <= 0 || fuel > 0 && fuel + burnTime > CAPACITY) {
            return false;
        }
        fuel += burnTime;
        setChanged();
        return true;
    }

    /** What the oven's knob is set to. */
    public OvenHeat heat() {
        return heat;
    }

    /** Turns the oven's knob. Returns false if it was only just turned. */
    boolean turn(int steps) {
        long now = level == null ? 0L : level.getGameTime();
        if (now - turnedAt < TURN_TICKS && now >= turnedAt) {
            return false;
        }
        turnedAt = now;
        heat = heat.turned(steps);
        changed();
        return true;
    }

    /** How hot the oven is, in Fahrenheit. */
    public float temperature() {
        return temperature;
    }

    /** How hot the oven is for {@code recipe}. That's always right if players have turned temperatures off. */
    float temperatureFor(DishRecipe recipe) {
        return Config.OVEN_TEMPERATURES.get() ? temperature
                : getBlockState().getValue(StoveBlock.LIT) ? recipe.baking().orElseThrow().heat().degrees() : ROOM_TEMPERATURE;
    }

    public Rack upperRack() {
        return upper;
    }

    public Rack lowerRack() {
        return lower;
    }

    /** Both racks, from the top. */
    public List<Rack> racks() {
        return List.of(upper, lower);
    }

    /** Puts one of {@code stack}, a filled baking dish, on {@code rack}. */
    void putPan(Rack rack, ItemStack stack) {
        ItemStack pan = stack.copyWithCount(1);
        rack.set(pan, pan.getOrDefault(ModRegistries.PAN_CONTENTS, PanContents.EMPTY).baked());
        openDoor();
    }

    /** Takes the baking dish off {@code rack}, with what has become of the food in it. */
    ItemStack takePan(Rack rack) {
        ItemStack taken = rack.pan;
        PanContents contents = taken.get(ModRegistries.PAN_CONTENTS);
        if (contents != null && level != null) {
            taken.set(ModRegistries.PAN_CONTENTS, contents.bakedTo(rack.baked, rack.tin(), level));
        }
        rack.set(ItemStack.EMPTY, Baked.RAW);
        openDoor();
        return taken;
    }

    private void openDoor() {
        temperature = Math.max(ROOM_TEMPERATURE, temperature - DOOR_LOSS);
        changed();
    }

    static void tick(Level level, BlockPos pos, BlockState state, StoveBlockEntity stove) {
        boolean lit = state.getValue(StoveBlock.LIT);
        stove.warm(lit);
        stove.racks().forEach(rack -> stove.bake(rack, level, pos));
        if (level.isClientSide()) {
            return;
        }
        if (lit) {
            stove.fuel--;
            if (stove.fuel <= 0) {
                stove.fuel = 0;
                StoveBlock.setLit(level, pos, state, false);
            }
        }
        if (lit || stove.temperature > ROOM_TEMPERATURE) {
            stove.setChanged();
            if (level.getGameTime() % SYNC_TICKS == 0) {
                stove.changed();
            }
        }
    }

    private void warm(boolean lit) {
        float goal = lit ? heat.degrees() : ROOM_TEMPERATURE;
        temperature = temperature < goal ? Math.min(goal, temperature + HEATING)
                : Math.max(goal, temperature - (lit ? TURNED_DOWN : COOLING));
    }

    private void bake(Rack rack, Level level, BlockPos pos) {
        Optional<DishRecipe> recipe = rack.isEmpty() ? Optional.empty() : rack.recipe(level);
        if (recipe.isEmpty()) {
            return;
        }
        Baked before = rack.baked;
        rack.baked = before.after(recipe.get().baking().orElseThrow(), temperatureFor(recipe.get()));
        if (level.isClientSide()) {
            return;
        }
        if (rack.baked.isBurnt() && !before.isBurnt()) {
            level.playSound(null, pos, SoundEvents.FIRE_EXTINGUISH, SoundSource.BLOCKS, 0.4F, 0.8F);
            changed();
        } else if (rack.baked.isDone() && !before.isDone()) {
            level.playSound(null, pos, SoundEvents.NOTE_BLOCK_BELL.value(), SoundSource.BLOCKS, 1.0F, 1.2F);
            changed();
        }
    }

    /** Saves, and tells players nearby so they see what's in the oven. */
    private void changed() {
        setChanged();
        if (level != null && !level.isClientSide()) {
            level.sendBlockUpdated(worldPosition, getBlockState(), getBlockState(), Block.UPDATE_CLIENTS);
        }
    }

    @Override
    protected void saveAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.saveAdditional(tag, registries);
        tag.putInt("fuel", fuel);
        tag.putString("heat", heat.getSerializedName());
        tag.putFloat("temperature", temperature);
        ListTag racks = new ListTag();
        racks().forEach(rack -> racks.add(rack.save(registries)));
        tag.put("racks", racks);
    }

    @Override
    protected void loadAdditional(CompoundTag tag, HolderLookup.Provider registries) {
        super.loadAdditional(tag, registries);
        fuel = tag.getInt("fuel");
        heat = OvenHeat.CODEC.byName(tag.getString("heat"), OvenHeat.MODERATE);
        temperature = Math.max(ROOM_TEMPERATURE, tag.getFloat("temperature"));
        ListTag racks = tag.getList("racks", Tag.TAG_COMPOUND);
        upper.load(racks.getCompound(0), registries);
        // Up to 0.12.0 there was one place, right in the tag.
        lower.load(tag.contains("pan") ? tag : racks.getCompound(1), registries);
    }

    @Override
    public CompoundTag getUpdateTag(HolderLookup.Provider registries) {
        return saveCustomOnly(registries);
    }

    @Override
    public @Nullable Packet<ClientGamePacketListener> getUpdatePacket() {
        return ClientboundBlockEntityDataPacket.create(this);
    }
}
