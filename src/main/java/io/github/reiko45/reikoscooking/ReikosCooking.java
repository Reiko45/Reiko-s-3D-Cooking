package io.github.reiko45.reikoscooking;

import com.mojang.logging.LogUtils;
import io.github.reiko45.reikoscooking.cooking.DishBook;
import io.github.reiko45.reikoscooking.cooking.HandCooking;
import io.github.reiko45.reikoscooking.cooking.ToolPlacing;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import org.slf4j.Logger;

/** Entry point for Reiko's 3D Cooking. */
@Mod(ReikosCooking.MOD_ID)
public final class ReikosCooking {
    /** Must match {@code mod_id} in gradle.properties. */
    public static final String MOD_ID = "reikoscooking";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ReikosCooking(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        ModRegistries.register(modEventBus);
        NeoForge.EVENT_BUS.addListener(HandCooking::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(ToolPlacing::onUseItemOnBlock);
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> DishBook.reopen());
    }

    /** An ID in this mod's namespace. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
