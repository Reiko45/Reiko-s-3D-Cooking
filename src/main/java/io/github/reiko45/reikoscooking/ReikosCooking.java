package io.github.reiko45.reikoscooking;

import com.mojang.logging.LogUtils;
import io.github.reiko45.reikoscooking.cooking.CookingTool;
import io.github.reiko45.reikoscooking.cooking.DishBook;
import io.github.reiko45.reikoscooking.cooking.HandCooking;
import io.github.reiko45.reikoscooking.cooking.ToolPlacing;
import io.github.reiko45.reikoscooking.custom.DishCommand;
import io.github.reiko45.reikoscooking.dough.Dough;
import io.github.reiko45.reikoscooking.network.CookingNetwork;
import io.github.reiko45.reikoscooking.prep.FoodPrep;
import io.github.reiko45.reikoscooking.registry.ModRegistries;
import java.util.List;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.item.CreativeModeTab;
import net.neoforged.bus.api.EventPriority;
import net.neoforged.bus.api.IEventBus;
import net.neoforged.fml.ModContainer;
import net.neoforged.fml.common.Mod;
import net.neoforged.fml.config.ModConfig;
import net.neoforged.neoforge.common.NeoForge;
import net.neoforged.neoforge.event.BuildCreativeModeTabContentsEvent;
import net.neoforged.neoforge.event.TagsUpdatedEvent;
import net.neoforged.neoforge.registries.datamaps.RegisterDataMapTypesEvent;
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
        modEventBus.addListener(EventPriority.LOWEST, ReikosCooking::hideHarvestCraftsTools);
        modEventBus.addListener(CookingNetwork::register);
        modEventBus.addListener((RegisterDataMapTypesEvent event) -> event.register(FoodPrep.DATA_MAP));
        NeoForge.EVENT_BUS.addListener(HandCooking::onAddReloadListeners);
        NeoForge.EVENT_BUS.addListener(HandCooking::onServerStarted);
        NeoForge.EVENT_BUS.addListener(DishCommand::register);
        NeoForge.EVENT_BUS.addListener(ToolPlacing::onUseItemOnBlock);
        NeoForge.EVENT_BUS.addListener(Dough::onRightClickBlock);
        NeoForge.EVENT_BUS.addListener((TagsUpdatedEvent event) -> DishBook.reopen());
    }

    /** They're out of the creative inventory, and with that out of Just Enough Items: this mod's own take their place. */
    private static void hideHarvestCraftsTools(BuildCreativeModeTabContentsEvent event) {
        List.copyOf(event.getParentEntries()).stream().filter(stack -> CookingTool.ofHarvestCraft(stack).isPresent())
                .forEach(tool -> event.remove(tool, CreativeModeTab.TabVisibility.PARENT_AND_SEARCH_TABS));
    }

    /** An ID in this mod's namespace. */
    public static ResourceLocation id(String path) {
        return ResourceLocation.fromNamespaceAndPath(MOD_ID, path);
    }
}
