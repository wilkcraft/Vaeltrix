package com.wilkcraft.vaeltrix.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.wilkcraft.vaeltrix.Vaeltrix;
import com.wilkcraft.vaeltrix.fx.FxType;
import com.wilkcraft.vaeltrix.net.FxPayload;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.world.phys.Vec3;
import net.neoforged.api.distmarker.Dist;
import net.neoforged.bus.api.SubscribeEvent;
import net.neoforged.fml.common.EventBusSubscriber;
import net.neoforged.neoforge.client.event.ClientPlayerNetworkEvent;
import net.neoforged.neoforge.client.event.ClientTickEvent;
import net.neoforged.neoforge.client.event.RenderLevelStageEvent;

import java.util.ArrayList;
import java.util.Iterator;
import java.util.List;

@EventBusSubscriber(modid = Vaeltrix.MODID, value = Dist.CLIENT)
public final class FxManager {
  private static final List<FxEffect> ACTIVE = new ArrayList<>();
  private static final int MAX = 200;

  private FxManager() {
  }

  public static void spawn(FxPayload p) {
    if (ACTIVE.size() >= MAX)
      return;
    FxEffect e = switch (FxType.byId(p.kind())) {
      case FIRE_BREATH -> new SpellEffects.FireBreath(p);
      case FIRE_NOVA -> new SpellEffects.FireNova(p);
      case WATER_JET -> new SpellEffects.WaterJet(p);
      case TIDAL_HEAL -> new SpellEffects.TidalHeal(p);
      case AIR_GUST -> new SpellEffects.AirGust(p);
      case AIR_LAUNCH -> new SpellEffects.AirLaunch(p);
      case AIR_GLIDE -> new SpellEffects.AirGlide(p);
      case ROCK_SPIKE -> new SpellEffects.RockSpike(p);
      case STONE_SKIN -> new SpellEffects.StoneSkin(p);
      case VINE_LASH -> new SpellEffects.VineLash(p);
      case VINE_WRAP -> new SpellEffects.VineWrap(p);
      case BLOOM -> new SpellEffects.Bloom(p);
      case CHAOS_BLAST -> new SpellEffects.ChaosBlast(p);
      case HEX -> new SpellEffects.Hex(p);
      case FROST_RAY -> new SpellEffects.FrostRay(p);
      case ICE_BRIDGE -> new SpellEffects.IceBridge(p);
      case LIGHTNING_ARC -> new SpellEffects.LightningArc(p);
      case LIGHTNING_BLINK -> new SpellEffects.LightningBlink(p);
      case FLASH -> new SpellEffects.Flash(p);
      case SHADOW_VEIL -> new SpellEffects.ShadowVeil(p);
      case UNLOCK -> new SpellEffects.Unlock(p);
      case RITUAL -> new SpellEffects.Ritual(p);
      case ALL_POWERS -> new SpellEffects.AllPowers(p);
    };
    ACTIVE.add(e);
  }

  public enum PreviewKind {
    HEX(false), BLINK(false), BRIDGE(false), AIR(true),
    WALL(true), NOVA(true), TIDE(true), BLOOM(true), VEIL(true);

    final boolean selfCentered;

    PreviewKind(boolean selfCentered) {
      this.selfCentered = selfCentered;
    }
  }

  private static PreviewKind previewKind;
  private static Vec3 previewPos = Vec3.ZERO, previewDir = Vec3.ZERO;
  private static boolean previewCharged;
  private static long previewTick = -100;

  public static void preview(PreviewKind kind, Vec3 pos, Vec3 dir, boolean charged) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.level == null)
      return;
    previewKind = kind;
    previewPos = pos;
    previewDir = dir;
    previewCharged = charged;
    previewTick = mc.level.getGameTime();
  }

  public static void marker(Vec3 p, boolean charged) {
    preview(PreviewKind.HEX, p, new Vec3(0, 1, 0), charged);
  }

  @SubscribeEvent
  public static void onClientTick(ClientTickEvent.Post event) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.level == null) {
      ACTIVE.clear();
      return;
    }
    if (mc.isPaused())
      return;
    for (Iterator<FxEffect> it = ACTIVE.iterator(); it.hasNext();) {
      FxEffect e = it.next();
      e.tick();
      if (e.isDead())
        it.remove();
    }
  }

  @SubscribeEvent
  public static void onLogout(ClientPlayerNetworkEvent.LoggingOut event) {
    ACTIVE.clear();
    previewKind = null;
  }

  @SubscribeEvent
  public static void onRender(RenderLevelStageEvent event) {
    if (event.getStage() != RenderLevelStageEvent.Stage.AFTER_PARTICLES)
      return;
    Minecraft mc = Minecraft.getInstance();
    if (mc.level == null)
      return;
    boolean showPreview = previewKind != null && mc.level.getGameTime() - previewTick <= 2;
    if (ACTIVE.isEmpty() && !showPreview)
      return;

    float pt = event.getPartialTick().getGameTimeDeltaPartialTick(false);
    Camera camera = event.getCamera();
    PoseStack pose = event.getPoseStack();
    Vec3 c = camera.getPosition();

    pose.pushPose();
    pose.translate(-c.x, -c.y, -c.z);
    Gfx g = new Gfx(pose, mc.renderBuffers().bufferSource(), camera);
    for (FxEffect e : ACTIVE)
      e.render(g, pt);
    if (showPreview) {
      Vec3 pp = previewPos;
      if (previewKind.selfCentered && mc.player != null)
        pp = mc.player.getPosition(pt);
      SpellEffects.drawPreview(g, previewKind, pp, previewDir, previewCharged,
          mc.level.getGameTime() + pt);
    }
    g.flush();
    pose.popPose();
  }
}
