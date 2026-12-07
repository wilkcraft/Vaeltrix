package com.wilkcraft.vaeltrix.net;

import com.wilkcraft.vaeltrix.Vaeltrix;
import com.wilkcraft.vaeltrix.ability.Abilities;
import com.wilkcraft.vaeltrix.client.ClientNetHandler;
import com.wilkcraft.vaeltrix.data.ClientPowerState;
import net.minecraft.server.level.ServerPlayer;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.network.event.RegisterPayloadHandlersEvent;
import net.neoforged.neoforge.network.registration.PayloadRegistrar;

@EventBusSubscriber(modid = Vaeltrix.MODID)
public final class ModNetwork {
    @SubscribeEvent
    public static void register(RegisterPayloadHandlersEvent event) {
        PayloadRegistrar registrar = event.registrar("1");

        registrar.playToServer(ActionPayload.TYPE, ActionPayload.STREAM_CODEC, (payload, ctx) -> {
            if (ctx.player() instanceof ServerPlayer sp) {
                Abilities.handle(sp, payload.action());
            }
        });

        registrar.playToClient(SyncPayload.TYPE, SyncPayload.STREAM_CODEC,
                (payload, ctx) -> ClientPowerState.set(payload.power(), payload.mana(), payload.cd1(), payload.cd2(),
                        payload.unlocked()));

        registrar.playToClient(RollPayload.TYPE, RollPayload.STREAM_CODEC,
                (payload, ctx) -> ClientNetHandler.openRoulette(payload.power()));

        registrar.playToClient(FxPayload.TYPE, FxPayload.STREAM_CODEC,
                (payload, ctx) -> ClientNetHandler.spawnFx(payload));
    }

    private ModNetwork() {
    }
}