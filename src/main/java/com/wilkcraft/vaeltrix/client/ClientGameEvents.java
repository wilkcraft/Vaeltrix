package com.wilkcraft.vaeltrix.client;

import com.wilkcraft.vaeltrix.Vaeltrix;
import com.wilkcraft.vaeltrix.ability.Abilities;
import com.wilkcraft.vaeltrix.data.ClientPowerState;
import com.wilkcraft.vaeltrix.net.ActionPayload;
import net.minecraft.client.Minecraft;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Vaeltrix.MODID, value = Dist.CLIENT)
public final class ClientGameEvents {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null) return;

        if (!mc.isPaused()) ClientPowerState.tick();

        while (ClientModEvents.MENU.consumeClick()) {
            if (mc.screen == null) mc.setScreen(new RadialScreen());
        }
        while (ClientModEvents.PRIMARY.consumeClick()) send(Abilities.PRIMARY);
        while (ClientModEvents.SECONDARY.consumeClick()) send(Abilities.SECONDARY);
    }

    private static void send(int action) {
        PacketDistributor.sendToServer(new ActionPayload(action));
    }

    private ClientGameEvents() {}
}
