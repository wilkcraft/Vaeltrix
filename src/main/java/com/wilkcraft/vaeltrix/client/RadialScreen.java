package com.wilkcraft.vaeltrix.client;

import com.mojang.blaze3d.platform.InputConstants;
import com.mojang.blaze3d.systems.RenderSystem;
import com.mojang.blaze3d.vertex.BufferBuilder;
import com.mojang.blaze3d.vertex.BufferUploader;
import com.mojang.blaze3d.vertex.DefaultVertexFormat;
import com.mojang.blaze3d.vertex.Tesselator;
import com.mojang.blaze3d.vertex.VertexFormat;
import com.wilkcraft.vaeltrix.ability.Abilities;
import com.wilkcraft.vaeltrix.data.ClientPowerState;
import com.wilkcraft.vaeltrix.data.PlayerPowers;
import com.wilkcraft.vaeltrix.data.Power;
import com.wilkcraft.vaeltrix.net.ActionPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.renderer.GameRenderer;
import net.minecraft.network.chat.Component;
import net.minecraft.util.Mth;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;
import net.neoforged.neoforge.network.PacketDistributor;
import org.joml.Matrix4f;

public class RadialScreen extends Screen {
    private static final int INNER = 46;
    private static final int OUTER = 100;
    private static final int POP = 12;
    static final double STEP = 360.0 / Power.values().length;
    private static final double HALF_SPAN = STEP / 2 - 3;

    private final float[] hover = new float[Power.values().length];
    private final float[] prevHover = new float[Power.values().length];
    private ItemStack[] icons;
    private ItemStack lockIcon;
    private int age;
    private double lastX;
    private double lastY;

    public RadialScreen() {
        super(Component.empty());
    }

    @Override
    protected void init() {
        lastX = width / 2.0;
        lastY = height / 2.0;
        age = 0;
        icons = new ItemStack[] {
                new ItemStack(Items.BLAZE_POWDER), new ItemStack(Items.WATER_BUCKET),
                new ItemStack(Items.FEATHER), new ItemStack(Items.COBBLESTONE),
                new ItemStack(Items.OAK_SAPLING), new ItemStack(Items.ENDER_EYE),
                new ItemStack(Items.PACKED_ICE), new ItemStack(Items.LIGHTNING_ROD),
                new ItemStack(Items.AMETHYST_SHARD)
        };
        lockIcon = new ItemStack(Items.BARRIER);
    }

    @Override
    public void mouseMoved(double mouseX, double mouseY) {
        lastX = mouseX;
        lastY = mouseY;
    }

    @Override
    public void tick() {
        age++;
        int target = hoveredIndex(lastX, lastY);
        for (int i = 0; i < hover.length; i++) {
            prevHover[i] = hover[i];
            hover[i] += ((i == target ? 1f : 0f) - hover[i]) * 0.4f;
        }

        long window = Minecraft.getInstance().getWindow().getWindow();
        if (!InputConstants.isKeyDown(window, ClientModEvents.MENU.getKey().getValue())) {
            if (target >= 0) {
                PacketDistributor.sendToServer(new ActionPayload(Abilities.SELECT_BASE + target));
            }
            onClose();
        }
    }

    @Override
    public boolean isPauseScreen() {
        return false;
    }

    @Override
    public void renderBackground(GuiGraphics g, int mouseX, int mouseY, float partialTick) {
    }

    @Override
    public void render(GuiGraphics g, int mouseX, int mouseY, float pt) {
        float cx = width / 2f;
        float cy = height / 2f;
        float t = Math.min(1f, (age + pt) / 6f);
        float open = 1f - (1f - t) * (1f - t) * (1f - t);

        int hovered = hoveredIndex(mouseX, mouseY);
        Power current = ClientPowerState.power();
        Power[] all = Power.values();
        Power focus = hovered >= 0 ? all[hovered] : current;

        g.fillGradient(0, 0, width, height, argb((int) (0x60 * open), 0x05060A), argb((int) (0xB8 * open), 0x000000));
        drawSector(g, cx, cy, 0, (OUTER + 46) * open, 0, 360, argb((int) (0x55 * open), focus.color),
                argb(0, focus.color));

        float trackIn = (OUTER + POP + 6) * open;
        float trackOut = (OUTER + POP + 9) * open;
        drawSector(g, cx, cy, trackIn, trackOut, 0, 360, argb((int) (0x50 * open), 0xFFFFFF),
                argb((int) (0x50 * open), 0xFFFFFF));
        double manaSweep = 360.0 * ClientPowerState.mana() / PlayerPowers.MAX_MANA;
        if (manaSweep > 0.5) {
            drawSector(g, cx, cy, trackIn, trackOut, -90, -90 + manaSweep,
                    argb((int) (0xFF * open), lighten(focus.color)), argb((int) (0xFF * open), lighten(focus.color)));
        }

        for (int i = 0; i < all.length; i++) {
            float h = Mth.lerp(pt, prevHover[i], hover[i]);
            double center = -90 + i * STEP;
            boolean locked = !ClientPowerState.isUnlocked(i);
            int c = locked ? 0x4A4A4F : all[i].color;
            boolean isCurrent = all[i] == current;

            float r1 = INNER * open;
            float r2 = (OUTER + POP * h) * open;
            int aIn = (int) ((0x38 + 0x48 * h + (isCurrent ? 0x20 : 0)) * open);
            int aOut = (int) ((0x95 + 0x6A * h) * open);
            drawSector(g, cx, cy, r1, r2, center - HALF_SPAN, center + HALF_SPAN,
                    argb(aIn, scaleRgb(c, 0.3f)), argb(aOut, c));

            drawSector(g, cx, cy, r2 - 2.5f, r2, center - HALF_SPAN, center + HALF_SPAN,
                    argb((int) ((0xB0 + 0x4F * h) * open), lighten(c)),
                    argb((int) ((0xB0 + 0x4F * h) * open), lighten(c)));

            if (isCurrent) {
                drawSector(g, cx, cy, r2 + 4 * open, r2 + 6.5f * open, center - 9, center + 9,
                        argb((int) (0xFF * open), 0xFFFFFF), argb((int) (0xFF * open), 0xFFFFFF));
            }

            if (open > 0.85f) {
                double mid = Math.toRadians(center);
                float rr = (INNER + OUTER) / 2f + POP * h * 0.5f;
                int tx = (int) (cx + Math.cos(mid) * rr);
                int ty = (int) (cy + Math.sin(mid) * rr);
                g.renderItem(locked ? lockIcon : icons[i], tx - 8, ty - 15);
                int textColor = locked ? 0x808080 : (i == hovered ? 0xFFFFFF : 0xE0E0E0);
                textScaled(g, all[i].plainName(), tx, ty + 4, 0.8f, textColor);
            }
        }

        drawSector(g, cx, cy, 0, (INNER - 4) * open, 0, 360, argb((int) (0xE0 * open), 0x0B0D12),
                argb((int) (0xE0 * open), 0x0B0D12));
        drawSector(g, cx, cy, (INNER - 6) * open, (INNER - 4) * open, 0, 360,
                argb((int) (0xFF * open), focus.color), argb((int) (0xFF * open), focus.color));

        if (open > 0.85f) {
            textScaled(g, focus.plainName(), cx, cy - 17, 1.3f, 0xFF000000 | lighten(focus.color));
            textScaled(g, keyLine(ClientModEvents.PRIMARY.getTranslatedKeyMessage(), focus.abilityName(true), false),
                    cx,
                    cy + 1, 0.65f, 0xDDDDDD);
            textScaled(g, keyLine(ClientModEvents.PRIMARY.getTranslatedKeyMessage(), focus.abilityName(false), true),
                    cx,
                    cy + 11, 0.65f, 0xDDDDDD);
        }
    }

    @Override
    public boolean mouseClicked(double mouseX, double mouseY, int button) {
        int hovered = hoveredIndex(mouseX, mouseY);
        if (button == 0 && hovered >= 0) {
            PacketDistributor.sendToServer(new ActionPayload(Abilities.SELECT_BASE + hovered));
            onClose();
            return true;
        }
        return super.mouseClicked(mouseX, mouseY, button);
    }

    private int hoveredIndex(double mx, double my) {
        double dx = mx - width / 2.0;
        double dy = my - height / 2.0;
        double dist = Math.sqrt(dx * dx + dy * dy);
        if (dist < INNER || dist > OUTER + POP)
            return -1;
        double angle = Math.toDegrees(Math.atan2(dy, dx));
        double a = (angle + 90 + STEP / 2) % 360;
        if (a < 0)
            a += 360;
        int idx = (int) (a / STEP);
        return ClientPowerState.isUnlocked(idx) ? idx : -1;
    }

    private static Component keyLine(Component key, Component name, boolean hold) {
        return Component.empty().append("[").append(key).append(hold ? "…] " : "] ").append(name);
    }

    private void textScaled(GuiGraphics g, Component text, float x, float y, float scale, int color) {
        g.pose().pushPose();
        g.pose().translate(x, y, 0);
        g.pose().scale(scale, scale, 1f);
        g.drawCenteredString(font, text, 0, 0, color);
        g.pose().popPose();
    }

    static int argb(int a, int rgb) {
        return (Mth.clamp(a, 0, 255) << 24) | (rgb & 0xFFFFFF);
    }

    static int scaleRgb(int rgb, float f) {
        int r = (int) (((rgb >> 16) & 255) * f);
        int g = (int) (((rgb >> 8) & 255) * f);
        int b = (int) ((rgb & 255) * f);
        return (r << 16) | (g << 8) | b;
    }

    static int lighten(int rgb) {
        int r = (rgb >> 16) & 255;
        int g = (rgb >> 8) & 255;
        int b = rgb & 255;
        r += (int) ((255 - r) * 0.45f);
        g += (int) ((255 - g) * 0.45f);
        b += (int) ((255 - b) * 0.45f);
        return (r << 16) | (g << 8) | b;
    }

    static void drawSector(GuiGraphics g, float cx, float cy, float r1, float r2, double a0, double a1,
            int innerArgb, int outerArgb) {
        RenderSystem.enableBlend();
        RenderSystem.defaultBlendFunc();
        RenderSystem.disableCull();
        RenderSystem.setShader(GameRenderer::getPositionColorShader);

        BufferBuilder buf = Tesselator.getInstance().begin(VertexFormat.Mode.TRIANGLE_STRIP,
                DefaultVertexFormat.POSITION_COLOR);
        Matrix4f m = g.pose().last().pose();
        int steps = Math.max(12, (int) (Math.abs(a1 - a0) / 3.0));
        for (int i = 0; i <= steps; i++) {
            double a = Math.toRadians(a0 + (a1 - a0) * i / steps);
            float cos = (float) Math.cos(a);
            float sin = (float) Math.sin(a);
            buf.addVertex(m, cx + cos * r2, cy + sin * r2, 0f).setColor(outerArgb);
            buf.addVertex(m, cx + cos * r1, cy + sin * r1, 0f).setColor(innerArgb);
        }
        BufferUploader.drawWithShader(buf.buildOrThrow());

        RenderSystem.enableCull();
        RenderSystem.disableBlend();
    }
}