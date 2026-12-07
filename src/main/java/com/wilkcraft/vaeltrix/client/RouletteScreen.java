package com.wilkcraft.vaeltrix.client;

import com.wilkcraft.vaeltrix.data.Power;
import com.wilkcraft.vaeltrix.net.RollPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.client.gui.GuiGraphics;
import net.minecraft.client.gui.screens.Screen;
import net.minecraft.client.resources.sounds.SimpleSoundInstance;
import net.minecraft.network.chat.Component;
import net.minecraft.sounds.SoundEvents;
import net.minecraft.world.item.ItemStack;
import net.minecraft.world.item.Items;

import static com.wilkcraft.vaeltrix.client.RadialScreen.argb;
import static com.wilkcraft.vaeltrix.client.RadialScreen.lighten;
import static com.wilkcraft.vaeltrix.client.RadialScreen.scaleRgb;

public class RouletteScreen extends Screen {
  private static final int INNER = 38;
  private static final int OUTER = 104;
  private static final double STEP = 360.0 / Power.values().length;
  private static final double HALF_SPAN = STEP / 2 - 3;

  private final int target;
  private final int[] schedule;
  private final int revealAt;
  private final int endAt;
  private ItemStack[] icons;
  private int age;
  private int lastSteps;

  public RouletteScreen(int target) {
    super(Component.empty());
    this.target = target;
    this.schedule = RollPayload.schedule(target);
    this.revealAt = RollPayload.revealTick(target);
    this.endAt = RollPayload.endTick(target);
  }

  @Override
  protected void init() {
    icons = new ItemStack[] {
        new ItemStack(Items.BLAZE_POWDER), new ItemStack(Items.WATER_BUCKET),
        new ItemStack(Items.FEATHER), new ItemStack(Items.COBBLESTONE),
        new ItemStack(Items.OAK_SAPLING), new ItemStack(Items.ENDER_EYE),
        new ItemStack(Items.PACKED_ICE), new ItemStack(Items.LIGHTNING_ROD),
        new ItemStack(Items.AMETHYST_SHARD)
    };
  }

  private int steps() {
    int n = 0;
    for (int t : schedule)
      if (t <= age)
        n++;
    return n;
  }

  @Override
  public void tick() {
    age++;
    int n = steps();
    Minecraft mc = Minecraft.getInstance();
    if (n > lastSteps && age < revealAt) {
      lastSteps = n;
      float pitch = 0.8f + 0.7f * n / schedule.length;
      mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.UI_BUTTON_CLICK, pitch));
    }
    if (age == revealAt)
      mc.getSoundManager().play(SimpleSoundInstance.forUI(SoundEvents.PLAYER_LEVELUP, 1.0f));
    if (age >= endAt)
      onClose();
  }

  @Override
  public boolean shouldCloseOnEsc() {
    return false;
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
    float t = age + pt;
    float open = Math.min(1f, t / 8f);
    boolean revealed = age >= revealAt;
    int current = revealed ? target : steps() % Power.values().length;
    Power[] all = Power.values();
    Power focus = all[current];

    float cx = width / 2f;
    float cy = height / 2f - 6;

    float bg = revealed ? Math.max(0.1f, 1f - (age - revealAt + pt) / 12f) : 1f;
    g.fillGradient(0, 0, width, height, argb((int) (0xA0 * open * bg), 0x05060A),
        argb((int) (0xDD * open * bg), 0x000000));
    RadialScreen.drawSector(g, cx, cy, 0, (OUTER + 44) * open, 0, 360,
        argb((int) (0x55 * open), focus.color), argb(0, focus.color));

    for (int i = 0; i < all.length; i++) {
      boolean on = i == current;
      double center = -90 + i * STEP;
      float pop = on ? (revealed ? 10 + 4 * (float) Math.sin(t * 0.3) : 8) : 0;
      int c = all[i].color;

      float r1 = INNER * open;
      float r2 = (OUTER + pop) * open;
      int aIn = (int) ((on ? 0xA0 : 0x30) * open);
      int aOut = (int) ((on ? 0xFF : 0x70) * open);
      RadialScreen.drawSector(g, cx, cy, r1, r2, center - HALF_SPAN, center + HALF_SPAN,
          argb(aIn, scaleRgb(c, 0.3f)), argb(aOut, c));
      RadialScreen.drawSector(g, cx, cy, r2 - 2.5f, r2, center - HALF_SPAN, center + HALF_SPAN,
          argb((int) ((on ? 0xFF : 0x90) * open), lighten(c)),
          argb((int) ((on ? 0xFF : 0x90) * open), lighten(c)));
      if (on)
        RadialScreen.drawSector(g, cx, cy, r2 + 4, r2 + 7, center - 9, center + 9,
            argb((int) (0xFF * open), 0xFFFFFF), argb((int) (0xFF * open), 0xFFFFFF));

      if (open > 0.85f) {
        double mid = Math.toRadians(center);
        float rr = (INNER + OUTER) / 2f + pop * 0.5f;
        int tx = (int) (cx + Math.cos(mid) * rr);
        int ty = (int) (cy + Math.sin(mid) * rr);
        g.renderItem(icons[i], tx - 8, ty - 14);
        textScaled(g, all[i].plainName(), tx, ty + 5, 0.75f, on ? 0xFFFFFF : 0xB0B0B0);
      }
    }

    RadialScreen.drawSector(g, cx, cy, 0, (INNER - 4) * open, 0, 360,
        argb((int) (0xE0 * open), 0x0B0D12), argb((int) (0xE0 * open), 0x0B0D12));
    RadialScreen.drawSector(g, cx, cy, (INNER - 6) * open, (INNER - 4) * open, 0, 360,
        argb((int) (0xFF * open), focus.color), argb((int) (0xFF * open), focus.color));

    if (open > 0.85f) {
      g.pose().pushPose();
      g.pose().translate(cx - 16, cy - 16, 0);
      g.pose().scale(2f, 2f, 1f);
      g.renderItem(icons[current], 0, 0);
      g.pose().popPose();

      textScaled(g, Component.translatable("roulette.vaeltrix.title"), cx, cy - OUTER - 34, 1.3f, 0xFFFFFF);
      if (revealed) {
        textScaled(g, focus.plainName(), cx, cy + OUTER + 22, 2.4f, 0xFF000000 | lighten(focus.color));
      }
    }

    if (revealed) {
      float flash = Math.max(0f, 1f - (age - revealAt + pt) / 10f);
      if (flash > 0f)
        g.fill(0, 0, width, height, argb((int) (0xC0 * flash), 0xFFFFFF));
    }
  }

  private void textScaled(GuiGraphics g, Component text, float x, float y, float scale, int color) {
    g.pose().pushPose();
    g.pose().translate(x, y, 0);
    g.pose().scale(scale, scale, 1f);
    g.drawCenteredString(font, text, 0, 0, color);
    g.pose().popPose();
  }
}