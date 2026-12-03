package com.wilkcraft.vaeltrix.client;

import com.wilkcraft.vaeltrix.Vaeltrix;
import com.wilkcraft.vaeltrix.data.ClientPowerState;
import com.wilkcraft.vaeltrix.data.PlayerPowers;
import com.wilkcraft.vaeltrix.data.Power;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.item.ItemStack;
import net.neoforged.neoforge.common.NeoForgeMod;

import java.util.Locale;

import static com.wilkcraft.vaeltrix.client.RadialScreen.lighten;

public final class PowerHud {
    private static final int ICON = 16;
    private static final int BAR_H = 4;
    private static final int FULL_W = 124, FULL_H = 64;
    private static final int COMPACT_W = 81;

    private static ItemStack[] cores;
    private static float shownMana = -1f;

    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui || mc.screen instanceof RouletteScreen)
            return;

        Power power = ClientPowerState.power();

        float charge = ClientGameEvents.chargeProgress();
        if (charge > 0f) {
            int bx = g.guiWidth() / 2 - 20, by = g.guiHeight() / 2 + 14;
            g.fill(bx - 1, by - 1, bx + 41, by + 4, 0x80000000);
            g.fill(bx, by, bx + Math.round(40 * charge), by + 3,
                    0xFF000000 | (charge >= 1f ? lighten(power.color) : power.color));
        }

        float target = ClientPowerState.mana();
        if (shownMana < 0f)
            shownMana = target;
        shownMana += (target - shownMana) * (1f - (float) Math.pow(0.75, delta.getRealtimeDeltaTicks()));
        if (Math.abs(target - shownMana) < 0.05f)
            shownMana = target;
        float fill = Mth.clamp(shownMana / PlayerPowers.MAX_MANA, 0f, 1f);

        int sw = g.guiWidth(), sh = g.guiHeight();
        switch (Vaeltrix.HUD_POSITION.get()) {
            case TOP_LEFT -> full(g, mc, power, fill, 8, 8);
            case TOP_RIGHT -> full(g, mc, power, fill, sw - 8 - FULL_W, 8);
            case HOTBAR_LEFT -> compact(g, power, fill, sw / 2 - 91, leftTop(mc, sh) - ICON - 3);
            case HOTBAR_RIGHT -> compact(g, power, fill, sw / 2 + 91 - COMPACT_W, rightTop(mc, sh) - ICON - 3);
        }
    }

    private static int leftTop(Minecraft mc, int sh) {
        Player p = mc.player;
        if (mc.gameMode == null || !mc.gameMode.canHurtPlayer())
            return sh - 22;
        int rows = Mth.ceil((p.getMaxHealth() + Mth.ceil(p.getAbsorptionAmount())) / 20f);
        int rowH = Math.max(10 - (rows - 2), 3);
        int top = sh - 39 - (rows - 1) * rowH;
        return p.getArmorValue() > 0 ? top - 10 : top;
    }

    private static int rightTop(Minecraft mc, int sh) {
        Player p = mc.player;
        if (mc.gameMode == null || !mc.gameMode.canHurtPlayer())
            return sh - 22;
        boolean air = p.isEyeInFluidType(NeoForgeMod.WATER_TYPE.value()) || p.getAirSupply() < p.getMaxAirSupply();
        return air ? sh - 49 : sh - 39;
    }

    private static void full(GuiGraphics g, Minecraft mc, Power p, float fill, int px, int py) {
        g.fill(px, py, px + FULL_W, py + FULL_H, 0xB00B0D12);
        frame(g, px, py, px + FULL_W, py + FULL_H, 0x33FFFFFF);

        int ix = px + 6, iy = py + 6;
        g.renderItem(core(p), ix, iy);

        int tx = ix + ICON + 5;
        int right = px + FULL_W - 6;
        text(g, mc, p.plainName(), tx, iy, 1f, 0xFF000000 | lighten(p.color));
        Component m = Component.literal(ClientPowerState.mana() + "/" + PlayerPowers.MAX_MANA);
        text(g, mc, m, right - mc.font.width(m) * 0.75f, iy + 1, 0.75f, 0xB8B8C0);
        bar(g, tx, iy + 12, right - tx, BAR_H, fill, p.color);

        g.fill(px + 6, py + 28, px + FULL_W - 6, py + 29, 0x22FFFFFF);
        ability(g, mc, p, true, px + 6, py + 34, FULL_W - 12);
        ability(g, mc, p, false, px + 6, py + 48, FULL_W - 12);
    }

    private static void compact(GuiGraphics g, Power p, float fill, int x, int y) {
        g.renderItem(core(p), x, y);
        int bx = x + ICON + 4;
        int bw = COMPACT_W - ICON - 4;
        bar(g, bx, y + 2, bw, BAR_H, fill, p.color);

        int half = (bw - 3) / 2;
        pip(g, p, true, bx, y + 9, half);
        pip(g, p, false, bx + half + 3, y + 9, half);
    }

    private static void pip(GuiGraphics g, Power p, boolean primary, int x, int y, int w) {
        int ticks = primary ? ClientPowerState.cd1() : ClientPowerState.cd2();
        int total = primary ? p.cd1 : p.cd2;
        boolean ready = ticks <= 0;
        float prog = ready ? 1f : 1f - ticks / (float) Math.max(1, total);

        g.fill(x, y, x + w, y + 3, 0x80000000);
        g.fill(x, y, x + Math.round(w * prog), y + 3,
                0xFF000000 | (ready ? lighten(p.color) : 0xFFAA00));
    }

    private static void bar(GuiGraphics g, int x, int y, int w, int h, float fill, int color) {
        g.fill(x, y, x + w, y + h, 0x80000000);
        int fw = Math.round(w * fill);
        if (fw > 0)
            g.fill(x, y, x + fw, y + h, 0xFF000000 | color);
    }

    private static void ability(GuiGraphics g, Minecraft mc, Power p, boolean primary, int x, int y, int w) {
        int ticks = primary ? ClientPowerState.cd1() : ClientPowerState.cd2();
        int total = primary ? p.cd1 : p.cd2;
        boolean ready = ticks <= 0;

        Component label = Component.empty()
                .append("[")
                .append(ClientModEvents.PRIMARY.getTranslatedKeyMessage())
                .append(primary ? "] " : "…] ")
                .append(p.abilityName(primary));
        Component status = ready
                ? Component.translatable("hud.vaeltrix.ready")
                : Component.literal(String.format(Locale.ROOT, "%.1fs", ticks / 20.0));

        text(g, mc, label, x, y, 0.75f, ready ? 0xE8E8E8 : 0x9A9AA0);
        text(g, mc, status, x + w - mc.font.width(status) * 0.75f, y, 0.75f, ready ? 0x55FF55 : 0xFFAA00);

        int by = y + 9;
        float prog = ready ? 1f : 1f - ticks / (float) Math.max(1, total);
        g.fill(x, by, x + w, by + 2, 0x66000000);
        g.fill(x, by, x + Math.round(w * prog), by + 2, 0xFF000000 | (ready ? lighten(p.color) : 0xFFAA00));
    }

    private static void text(GuiGraphics g, Minecraft mc, Component c, float x, float y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1f);
        g.drawString(mc.font, c, 0, 0, color, true);
        g.pose().popPose();
    }

    private static void frame(GuiGraphics g, int x1, int y1, int x2, int y2, int color) {
        g.fill(x1, y1, x2, y1 + 1, color);
        g.fill(x1, y2 - 1, x2, y2, color);
        g.fill(x1, y1 + 1, x1 + 1, y2 - 1, color);
        g.fill(x2 - 1, y1 + 1, x2, y2 - 1, color);
    }

    private static ItemStack core(Power p) {
        if (cores == null) {
            cores = new ItemStack[Power.values().length];
            for (Power v : Power.values())
                cores[v.ordinal()] = new ItemStack(Vaeltrix.CORE.get(v).get());
        }
        return cores[p.ordinal()];
    }

    private PowerHud() {
    }
}