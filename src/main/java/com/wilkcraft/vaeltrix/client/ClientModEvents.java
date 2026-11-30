package com.wilkcraft.vaeltrix.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.wilkcraft.vaeltrix.Vaeltrix;
import net.minecraft.client.KeyMapping;
import net.minecraft.resources.ResourceLocation;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.RegisterGuiLayersEvent;
import net.neoforged.neoforge.client.event.RegisterKeyMappingsEvent;

@EventBusSubscriber(modid = Vaeltrix.MODID, value = Dist.CLIENT)
public final class ClientModEvents {
    public static final String CATEGORY = "key.categories.vaeltrix";
    public static final KeyMapping MENU = new KeyMapping("key.vaeltrix.menu", InputConstants.KEY_V, CATEGORY);
    public static final KeyMapping PRIMARY = new KeyMapping("key.vaeltrix.primary", InputConstants.KEY_R, CATEGORY);
    public static final KeyMapping SECONDARY = new KeyMapping("key.vaeltrix.secondary", InputConstants.KEY_G, CATEGORY);

    @SubscribeEvent
    public static void registerKeys(RegisterKeyMappingsEvent event) {
        event.register(MENU);
        event.register(PRIMARY);
        event.register(SECONDARY);
    }

    @SubscribeEvent
    public static void registerLayers(RegisterGuiLayersEvent event) {
        event.registerAboveAll(ResourceLocation.fromNamespaceAndPath(Vaeltrix.MODID, "power_hud"), PowerHud::render);
    }

    private ClientModEvents() {}
}
