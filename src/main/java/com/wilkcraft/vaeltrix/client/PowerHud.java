package com.wilkcraft.vaeltrix.client;

import com.wilkcraft.vaeltrix.data.ClientPowerState;
import com.wilkcraft.vaeltrix.data.PlayerPowers;
import com.wilkcraft.vaeltrix.data.Power;
import net.minecraft.client.DeltaTracker;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.network.chat.Component;
import net.minecraft.network.chat.MutableComponent;

import java.util.Locale;

public final class PowerHud {
    public static void render(GuiGraphics g, DeltaTracker delta) {
        Minecraft mc = Minecraft.getInstance();
        if (mc.player == null || mc.options.hideGui) return;

        Power power = ClientPowerState.power();
        int x = 10, y = 10, w = 100, h = 8;

        g.drawString(mc.font, power.displayName(), x, y, 0xFFFFFF, true);

        int by = y + 12;
        g.fill(x - 1, by - 1, x + w + 1, by + h + 1, 0xFF000000);
        g.fill(x, by, x + w, by + h, 0xFF333333);
        g.fill(x, by, x + w * ClientPowerState.mana() / PlayerPowers.MAX_MANA, by + h, 0xFF000000 | power.color);

        line(g, mc, x, by + h + 5, true, power, ClientPowerState.cd1());
        line(g, mc, x, by + h + 16, false, power, ClientPowerState.cd2());
    }

    private static void line(GuiGraphics g, Minecraft mc, int x, int y, boolean primary, Power power, int ticks) {
        MutableComponent key = Component.empty()
                .append("[")
                .append((primary ? ClientModEvents.PRIMARY : ClientModEvents.SECONDARY).getTranslatedKeyMessage())
                .append("] ")
                .append(power.abilityName(primary))
                .append(" ");

        if (ticks <= 0) {
            key.append(Component.translatable("hud.vaeltrix.ready"));
            g.drawString(mc.font, key, x, y, 0x55FF55, true);
        } else {
            key.append(String.format(Locale.ROOT, "%.1fs", ticks / 20.0));
            g.drawString(mc.font, key, x, y, 0xFFAA00, true);
        }
    }

    private PowerHud() {}
}
