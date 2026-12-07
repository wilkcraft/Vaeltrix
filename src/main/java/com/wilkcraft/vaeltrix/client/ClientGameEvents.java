package com.wilkcraft.vaeltrix.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.wilkcraft.vaeltrix.Vaeltrix;
import com.wilkcraft.vaeltrix.ability.Abilities;
import com.wilkcraft.vaeltrix.client.fx.FxManager;
import com.wilkcraft.vaeltrix.data.ClientPowerState;
import com.wilkcraft.vaeltrix.net.ActionPayload;

import net.minecraft.client.KeyMapping;
import net.minecraft.client.Minecraft;
import net.minecraft.client.player.Input;
import net.minecraft.core.BlockPos;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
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
            if (hold >= 4) {
                boolean charged = hold >= CHARGE_TICKS;
                switch (ClientPowerState.power()) {
                    case PSYCHIC -> showMarker(mc, charged);
                    case LIGHTNING -> showBlink(mc, charged);
                    case ICE -> showBridge(mc, charged);
                    case ROCK -> FxManager.preview(FxManager.PreviewKind.WALL, mc.player.position(),
                            mc.player.getLookAngle(), charged);
                    case FIRE -> showRadius(mc, FxManager.PreviewKind.NOVA, charged);
                    case WATER -> showRadius(mc, FxManager.PreviewKind.TIDE, charged);
                    case PLANT -> showRadius(mc, FxManager.PreviewKind.BLOOM, charged);
                    case SHADOW -> showRadius(mc, FxManager.PreviewKind.VEIL, charged);
                    default -> {
                    }
                }
            }
        } else if (hold > 0) {
            send(hold >= CHARGE_TICKS ? Abilities.SECONDARY : Abilities.PRIMARY);
            hold = 0;
        } else if (clicked) {
            send(Abilities.PRIMARY);
        }

        armLift += (chargeProgress() - armLift) * 0.35f;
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

    private static float armLift = 0f;

    public static float armLift() {
        return armLift;
    }

    private static void showMarker(Minecraft mc, boolean charged) {
        HitResult hr = mc.player.pick(10, 1f, false);
        Vec3 p = hr.getType() == HitResult.Type.BLOCK
                ? hr.getLocation()
                : mc.player.getEyePosition().add(mc.player.getLookAngle().scale(10));
        com.wilkcraft.vaeltrix.client.fx.FxManager.marker(p, charged);
    }

    private static void showBlink(Minecraft mc, boolean charged) {
        var p = mc.player;
        Vec3 start = p.position(), look = p.getLookAngle(), eye = p.getEyePosition();
        BlockHitResult hit = mc.level.clip(new ClipContext(eye, eye.add(look.scale(12)),
                ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
        double max = hit.getType() == HitResult.Type.BLOCK
                ? Math.max(0, hit.getLocation().distanceTo(eye) - 0.6)
                : 12;
        for (double d = max; d >= 2; d -= 0.5) {
            Vec3 target = start.add(look.scale(d));
            if (mc.level.noCollision(p, p.getBoundingBox().move(target.subtract(start)))) {
                FxManager.preview(FxManager.PreviewKind.BLINK, target, target.subtract(start), charged);
                return;
            }
        }
    }

    private static void showBridge(Minecraft mc, boolean charged) {
        Vec3 look = mc.player.getLookAngle();
        Vec3 flat = new Vec3(look.x, 0, look.z);
        if (flat.lengthSqr() < 1.0E-4)
            return;
        BlockPos base = mc.player.blockPosition().below();
        FxManager.preview(FxManager.PreviewKind.BRIDGE,
                new Vec3(base.getX(), base.getY(), base.getZ()), flat.normalize(), charged);
    }

    private static void showRadius(Minecraft mc, FxManager.PreviewKind kind, boolean charged) {
        if (charged)
            FxManager.preview(kind, mc.player.position(), mc.player.getLookAngle(), true);
    }

    private ClientGameEvents() {
    }
}
