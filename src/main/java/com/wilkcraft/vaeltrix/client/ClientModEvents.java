package com.wilkcraft.vaeltrix.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.wilkcraft.vaeltrix.Vaeltrix;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.ModList;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.fml.event.lifecycle.FMLClientSetupEvent;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;
import net.neoforged.neoforge.client.gui.ConfigurationScreen;
import net.neoforged.neoforge.client.gui.IConfigScreenFactory;

@EventBusSubscriber(modid = Vaeltrix.MODID, value = Dist.CLIENT)
public final class ClientModEvents {
    public static final String CATEGORY = "key.categories.vaeltrix";
    public static final KeyMapping MENU = new KeyMapping("key.vaeltrix.menu", InputConstants.KEY_V, CATEGORY);
    public static final KeyMapping PRIMARY = new KeyMapping("key.vaeltrix.primary", InputConstants.KEY_R, CATEGORY);
    public static final KeyMapping HUD_SETTINGS = new KeyMapping("key.vaeltrix.hud_settings", InputConstants.KEY_H,
            CATEGORY);

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(MENU);
        event.register(PRIMARY);
        event.register(HUD_SETTINGS);
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(Vaeltrix.MODID, "power_hud"), PowerHud::render);
    }

    @SubscribeEvent
    public static void clientSetup(FMLClientSetupEvent event) {
        ModList.get().getModContainerById(Vaeltrix.MODID)
                .ifPresent(c -> c.registerExtensionPoint(IConfigScreenFactory.class, ConfigurationScreen::new));
    }

    private ClientModEvents() {
    }
}
