package io.github.reiko45.reikoscooking;

import io.github.reiko45.reikoscooking.client.CookingClient;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

/** Client-only setup. */
@Mod(value = ReikosCooking.MOD_ID, dist = Dist.CLIENT)
public final class ReikosCookingClient {
    public ReikosCookingClient(IEventBus modEventBus, ModContainer container) {
        // Adds a Config button for this mod to the Mods screen.
        container.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new);
        CookingClient.register(modEventBus);
    }
}
