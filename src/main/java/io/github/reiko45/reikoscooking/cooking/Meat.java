package io.github.reiko45.reikoscooking.cooking;

import io.github.reiko45.reikoscooking.registry.ModTags;
import java.util.Locale;
import java.util.Optional;
import net.minecraft.tags.TagKey;
import net.minecraft.util.StringRepresentable;
import net.minecraft.world.item.Item;
import net.minecraft.world.item.ItemStack;

/** The meats that HarvestCraft grinds. A lump of any of them lies in a skillet as a patty. */
public enum Meat implements StringRepresentable {
    BEEF, PORK, CHICKEN, FISH, MUTTON, RABBIT;

    private final TagKey<Item> ground = ModTags.common("groundmeats/ground" + getSerializedName());

    @Override
    public String getSerializedName() {
        return name().toLowerCase(Locale.ROOT);
    }

    /** The meat that {@code stack} is ground from, if it's ground meat. */
    public static Optional<Meat> ofGround(ItemStack stack) {
        for (Meat meat : values()) {
            if (stack.is(meat.ground)) {
                return Optional.of(meat);
            }
        }
        return Optional.empty();
    }
}
