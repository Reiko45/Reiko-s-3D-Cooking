package io.github.reiko45.reikoscooking.bakeware;

import com.mojang.serialization.Codec;
import com.mojang.serialization.codecs.RecordCodecBuilder;
import io.github.reiko45.reikoscooking.cooking.BakingTime;
import io.github.reiko45.reikoscooking.cooking.OvenHeat;
import io.netty.buffer.ByteBuf;
import net.minecraft.nbt.CompoundTag;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.util.Mth;

/**
 * How far something has baked. In an oven at the right heat, its inside and its crust are done together. In a hotter one
 * it bakes a little faster but browns a lot faster, so it can be burnt while it's still raw inside. In a cooler one it
 * takes longer and stays pale.
 *
 * @param inside from 0, raw, to 1, done
 * @param crust from 0, pale, over 1, golden brown, to 2, burnt
 */
public record Baked(float inside, float crust) {
    public static final Baked RAW = new Baked(0.0F, 0.0F);
    /** What the crust is once it's burnt. */
    public static final float BURNT = 2.0F;
    /** From when on it's clearly getting too dark. */
    public static final float DARK = 1.5F;

    /** Below these, food doesn't cook through and doesn't brown. */
    public static final float COOKS_FROM = 120.0F;
    private static final float BROWNS_FROM = 220.0F;
    /** However hot an oven is, heat only gets into food so fast. */
    private static final float FASTEST = 1.4F;

    public static final Codec<Baked> CODEC = RecordCodecBuilder.create(instance -> instance.group(
            Codec.FLOAT.fieldOf("inside").forGetter(Baked::inside),
            Codec.FLOAT.fieldOf("crust").forGetter(Baked::crust)).apply(instance, Baked::new));
    public static final StreamCodec<ByteBuf, Baked> STREAM_CODEC = StreamCodec.composite(
            ByteBufCodecs.FLOAT, Baked::inside, ByteBufCodecs.FLOAT, Baked::crust, Baked::new);

    public static Baked load(CompoundTag tag) {
        return new Baked(tag.getFloat("inside"), tag.getFloat("crust"));
    }

    public void save(CompoundTag tag) {
        tag.putFloat("inside", inside);
        tag.putFloat("crust", crust);
    }

    /** Whether it's still as good as raw. */
    public boolean isRaw() {
        return inside < 0.25F && crust < 0.25F;
    }

    public boolean isDone() {
        return inside >= 1.0F;
    }

    public boolean isBurnt() {
        return crust >= BURNT;
    }

    /** This after a tick in an oven of {@code degrees}. Once it's burnt, nothing more happens to it. */
    public Baked after(BakingTime time, float degrees) {
        if (isBurnt() || degrees <= COOKS_FROM) {
            return this;
        }
        float tick = 1.0F / (20.0F * time.seconds());
        return new Baked(Math.min(1.0F, inside + tick * speed(time, degrees)), Math.min(BURNT, crust + tick * browning(time, degrees)));
    }

    /** How fast it cooks through in an oven of {@code degrees}, compared to one that's right. */
    public static float speed(BakingTime time, float degrees) {
        return Mth.clamp((degrees - COOKS_FROM) / (time.heat().degrees() - COOKS_FROM), 0.0F, FASTEST);
    }

    /** How fast it browns: twice as fast for each setting that the oven is hotter. */
    private static float browning(BakingTime time, float degrees) {
        return degrees < BROWNS_FROM ? 0.0F : (float) Math.pow(2.0, (degrees - time.heat().degrees()) / OvenHeat.STEP);
    }
}
