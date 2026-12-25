package io.github.reiko45.reikoscooking;

import com.mojang.logging.LogUtils;
import io.github.reiko45.reikoscooking.cooking.HandCooking;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import org.slf4j.Logger;

/** Entry point for Reiko's 3D Cooking. */
@Mod(ReikosCooking.MOD_ID)
public final class ReikosCooking {
    /** Must match {@code mod_id} in gradle.properties. */
    public static final String MOD_ID = "reikoscooking";
    public static final Logger LOGGER = LogUtils.getLogger();

    public ReikosCooking(IEventBus modEventBus, ModContainer modContainer) {
        modContainer.registerConfig(ModConfig.Type.COMMON, Config.SPEC);
        NeoForge.EVENT_BUS.addListener(HandCooking::onAddReloadListeners);
    }
}
