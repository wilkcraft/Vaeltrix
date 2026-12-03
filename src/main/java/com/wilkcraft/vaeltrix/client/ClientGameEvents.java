package com.wilkcraft.vaeltrix.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.wilkcraft.vaeltrix.Vaeltrix;
import com.wilkcraft.vaeltrix.ability.Abilities;
import com.wilkcraft.vaeltrix.ability.Fx;
import com.wilkcraft.vaeltrix.data.ClientPowerState;
import com.wilkcraft.vaeltrix.data.Power;
import com.wilkcraft.vaeltrix.net.ActionPayload;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.core.particles.ParticleTypes;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.MovementInputUpdateEvent;
import net.neoforged.neoforge.network.PacketDistributor;

@EventBusSubscriber(modid = Vaeltrix.MODID, value = Dist.CLIENT)
public final class ClientGameEvents {

    @SubscribeEvent
    public static void onClientTick(ClientTickEvent.Post event) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null)
            return;

        if (!mc.isPaused())
            ClientPowerState.tick();

        while (ClientModEvents.MENU.consumeClick()) {
            if (mc.screen == null)
                mc.setScreen(new RadialScreen());
        }
        while (ClientModEvents.HUD_SETTINGS.consumeClick()) {
            Vaeltrix.HudPos[] all = Vaeltrix.HudPos.values();
            Vaeltrix.HudPos next = all[(Vaeltrix.HUD_POSITION.get().ordinal() + 1) % all.length];
            Vaeltrix.HUD_POSITION.set(next);
            Vaeltrix.HUD_POSITION.save();
            mc.player.displayClientMessage(Component.translatable("hud.vaeltrix.position",
                    Component.translatable("vaeltrix.configuration.hudPosition." + next.name())), true);
        }
        boolean clicked = false;
        while (ClientModEvents.PRIMARY.consumeClick())
            clicked = true;

        if (mc.screen != null) {
            hold = 0;
        } else if (ClientModEvents.PRIMARY.isDown()) {
            hold++;
            if (hold == CHARGE_TICKS)
                mc.player.playSound(SoundEvents.EXPERIENCE_ORB_PICKUP, 0.6f, 1.5f);
            if (hold >= 4 && ClientPowerState.power() == Power.PSYCHIC)
                showMarker(mc, hold >= CHARGE_TICKS);
        } else if (hold > 0) {
            send(hold >= CHARGE_TICKS ? Abilities.SECONDARY : Abilities.PRIMARY);
            hold = 0;
        } else if (clicked) {
            send(Abilities.PRIMARY);
        }
    }

    @SubscribeEvent
    public static void onMovementInput(MovementInputUpdateEvent event) {
        Minecraft mc = Minecraft.getInstance();
        if (!(mc.screen instanceof RadialScreen))
            return;

        long w = mc.getWindow().getWindow();
        Input in = event.getInput();
        in.up = rawDown(mc.options.keyUp, w);
        in.down = rawDown(mc.options.keyDown, w);
        in.left = rawDown(mc.options.keyLeft, w);
        in.right = rawDown(mc.options.keyRight, w);
        in.jumping = rawDown(mc.options.keyJump, w);
        in.shiftKeyDown = rawDown(mc.options.keyShift, w);

        in.forwardImpulse = in.up == in.down ? 0f : (in.up ? 1f : -1f);
        in.leftImpulse = in.left == in.right ? 0f : (in.left ? 1f : -1f);
        if (in.shiftKeyDown) {
            in.forwardImpulse *= 0.3f;
            in.leftImpulse *= 0.3f;
        }
    }

    private static boolean rawDown(KeyMapping k, long window) {
        InputConstants.Key key = k.getKey();
        return key.getType() == InputConstants.Type.KEYSYM
                && InputConstants.isKeyDown(window, key.getValue());
    }

    private static void send(int action) {
        PacketDistributor.sendToServer(new ActionPayload(action));
    }

    public static final int CHARGE_TICKS = 15;
    private static int hold = 0;

    public static float chargeProgress() {
        return hold < 4 ? 0f : Math.min(1f, hold / (float) CHARGE_TICKS);
    }

    private static void showMarker(Minecraft mc, boolean charged) {
        HitResult hr = mc.player.pick(10, 1f, false);
        Vec3 p = hr.getType() == HitResult.Type.BLOCK
                ? hr.getLocation()
                : mc.player.getEyePosition().add(mc.player.getLookAngle().scale(10));

        int t = mc.player.tickCount;
        double spin = t * (charged ? 0.35 : 0.2);

        for (int i = 0; i < (charged ? 3 : 2); i++) {
            mc.level.addParticle(ParticleTypes.REVERSE_PORTAL,
                    p.x + (mc.level.random.nextDouble() - 0.5) * 0.6,
                    p.y + mc.level.random.nextDouble() * 1.2,
                    p.z + (mc.level.random.nextDouble() - 0.5) * 0.6,
                    0, 0.04, 0);
        }

        int points = charged ? 6 : 3;
        for (int i = 0; i < points; i++) {
            double a = spin + Math.PI * 2 * i / points;
            double h = ((t + i * 3) % 14) / 14.0 * 1.2;
            mc.level.addParticle(Fx.PSY,
                    p.x + Math.cos(a) * 0.5, p.y + 0.1 + h, p.z + Math.sin(a) * 0.5, 0, 0, 0);
        }

        if (charged) {
            mc.level.addParticle(ParticleTypes.END_ROD, p.x, p.y + 0.3, p.z, 0, 0.05, 0);
            mc.level.addParticle(ParticleTypes.END_ROD,
                    p.x + (mc.level.random.nextDouble() - 0.5) * 0.4,
                    p.y + 0.1 + mc.level.random.nextDouble() * 0.8,
                    p.z + (mc.level.random.nextDouble() - 0.5) * 0.4,
                    0, 0.03, 0);
        }
    }

    private ClientGameEvents() {
    }
}
