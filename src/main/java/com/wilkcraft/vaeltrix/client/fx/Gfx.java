package com.wilkcraft.vaeltrix.client.fx;

import com.mojang.blaze3d.vertex.PoseStack;
import com.mojang.blaze3d.vertex.VertexConsumer;
import com.wilkcraft.vaeltrix.Vaeltrix;
import net.minecraft.client.Camera;
import net.minecraft.client.Minecraft;
import net.minecraft.client.renderer.LevelRenderer;
import net.minecraft.client.renderer.LightTexture;
import net.minecraft.client.renderer.MultiBufferSource;
import net.minecraft.client.renderer.RenderType;
import net.minecraft.client.renderer.texture.OverlayTexture;
import net.minecraft.core.BlockPos;
import net.minecraft.resources.ResourceLocation;
import net.minecraft.world.phys.Vec3;
import org.joml.Matrix4f;
import org.joml.Vector3f;

import java.util.List;
import java.util.function.DoubleUnaryOperator;

public final class Gfx {
  public static ResourceLocation tex(String n) {
    return ResourceLocation.fromNamespaceAndPath(Vaeltrix.MODID, "textures/fx/" + n + ".png");
  }

  public static final ResourceLocation GLOW = tex("glow");
  public static final ResourceLocation CLOUD = tex("cloud");
  public static final ResourceLocation STREAK = tex("streak");
  public static final ResourceLocation RING = tex("ring");
  public static final ResourceLocation RUNE = tex("rune");
  public static final ResourceLocation SPARK = tex("spark");
  public static final ResourceLocation LEAF = tex("leaf");
  public static final ResourceLocation VINE = tex("vine");
  public static final ResourceLocation BOLT = tex("bolt");
  public static final ResourceLocation CRYSTAL = tex("crystal");
  public static final ResourceLocation WHITE = ResourceLocation.withDefaultNamespace("textures/misc/white.png");
  public static final ResourceLocation STONE = ResourceLocation.withDefaultNamespace("textures/block/stone.png");

  public static RenderType add(ResourceLocation t) {
    return FxRenderTypes.additive(t);
  }

  public static RenderType alpha(ResourceLocation t) {
    return RenderType.entityTranslucentEmissive(t);
  }

  public static RenderType solid(ResourceLocation t) {
    return RenderType.entityCutoutNoCull(t);
  }

  public static final int FULL = LightTexture.FULL_BRIGHT;

  public static int argb(int rgb, double a) {
    int al = (int) (Math.max(0, Math.min(1, a)) * 255.0);
    return (al << 24) | (rgb & 0xFFFFFF);
  }

  public static int mul(int rgb, double f) {
    int r = (int) Math.min(255, ((rgb >> 16) & 255) * f);
    int g = (int) Math.min(255, ((rgb >> 8) & 255) * f);
    int b = (int) Math.min(255, (rgb & 255) * f);
    return (r << 16) | (g << 8) | b;
  }

  public static Vec3[] frame(Vec3 d) {
    Vec3 n = d.normalize();
    Vec3 ref = Math.abs(n.y) > 0.98 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
    Vec3 r = n.cross(ref).normalize();
    Vec3 u = r.cross(n).normalize();
    return new Vec3[] { r, u };
  }

  private record V(double x, double y, double z, float u, float v, int c) {
  }

  private final Matrix4f m;
  private final org.joml.Matrix3f nm;
  private final MultiBufferSource.BufferSource buf;
  public final Vec3 cam;
  private final Vec3 camRight, camUp;

  public Gfx(PoseStack pose, MultiBufferSource.BufferSource buf, Camera camera) {
    this.m = pose.last().pose();
    this.nm = new org.joml.Matrix3f(pose.last().normal());
    this.buf = buf;
    this.cam = camera.getPosition();
    Vector3f l = camera.getLeftVector();
    Vector3f u = camera.getUpVector();
    this.camRight = new Vec3(-l.x(), -l.y(), -l.z());
    this.camUp = new Vec3(u.x(), u.y(), u.z());
  }

  public void flush() {
    buf.endBatch();
  }

  public int lightAt(Vec3 p) {
    Minecraft mc = Minecraft.getInstance();
    return mc.level == null ? FULL : LevelRenderer.getLightColor(mc.level, BlockPos.containing(p));
  }

  private void put(VertexConsumer vc, V a, int light, org.joml.Vector3f n) {
    int col = a.c;
    int alpha = (col >>> 24) & 255;
    if (alpha < 255) {
      double dx = a.x - cam.x, dy = a.y - cam.y, dz = a.z - cam.z;
      double d = Math.sqrt(dx * dx + dy * dy + dz * dz);
      double k = Math.max(0, Math.min(1, (d - 0.8) / 2.0));
      col = ((int) (alpha * k) << 24) | (col & 0xFFFFFF);
    }
    vc.addVertex(m, (float) a.x, (float) a.y, (float) a.z).setColor(col).setUv(a.u, a.v)
        .setOverlay(OverlayTexture.NO_OVERLAY).setLight(light).setNormal(n.x, n.y, n.z);
  }

  private void quad(VertexConsumer vc, V a, V b, V c, V d, int light) {
    Vec3 e1 = new Vec3(b.x - a.x, b.y - a.y, b.z - a.z);
    Vec3 e2 = new Vec3(d.x - a.x, d.y - a.y, d.z - a.z);
    Vec3 w = e1.cross(e2);
    if (w.lengthSqr() < 1.0E-12)
      w = new Vec3(0, 1, 0);
    w = w.normalize();
    Vec3 toCam = new Vec3(cam.x - (a.x + c.x) * 0.5, cam.y - (a.y + c.y) * 0.5, cam.z - (a.z + c.z) * 0.5);
    if (w.dot(toCam) < 0)
      w = w.scale(-1);
    org.joml.Vector3f n = nm.transform(new org.joml.Vector3f((float) w.x, (float) w.y, (float) w.z));
    put(vc, a, light, n);
    put(vc, b, light, n);
    put(vc, c, light, n);
    put(vc, d, light, n);
    put(vc, d, light, n);
    put(vc, c, light, n);
    put(vc, b, light, n);
    put(vc, a, light, n);
  }

  public void tube(RenderType rt, Vec3 base, Vec3 dir, double len, DoubleUnaryOperator radius,
      DoubleUnaryOperator alpha, int sides, int rings, double spin, double twist,
      float uRep, float vRep, float vScroll, int rgb, int light) {
    if (len < 1.0E-3)
      return;
    VertexConsumer vc = buf.getBuffer(rt);
    Vec3 d = dir.normalize();
    Vec3[] f = frame(d);
    V[][] g = new V[rings + 1][sides + 1];
    for (int i = 0; i <= rings; i++) {
      double t = i / (double) rings;
      Vec3 c = base.add(d.scale(len * t));
      double r = Math.max(0, radius.applyAsDouble(t));
      int col = argb(rgb, alpha.applyAsDouble(t));
      for (int j = 0; j <= sides; j++) {
        double a = Math.PI * 2 * j / sides + spin + twist * t;
        Vec3 p = c.add(f[0].scale(Math.cos(a) * r)).add(f[1].scale(Math.sin(a) * r));
        g[i][j] = new V(p.x, p.y, p.z, uRep * j / (float) sides, (float) (t * vRep) + vScroll, col);
      }
    }
    for (int i = 0; i < rings; i++)
      for (int j = 0; j < sides; j++)
        quad(vc, g[i][j], g[i][j + 1], g[i + 1][j + 1], g[i + 1][j], light);
  }

  public void ribbon(RenderType rt, List<Vec3> pts, DoubleUnaryOperator width, DoubleUnaryOperator alpha,
      float vRep, float vScroll, int rgb, int light) {
    int n = pts.size();
    if (n < 2)
      return;
    VertexConsumer vc = buf.getBuffer(rt);
    V[] l = new V[n], r = new V[n];
    for (int i = 0; i < n; i++) {
      Vec3 p = pts.get(i);
      Vec3 tan = pts.get(Math.min(n - 1, i + 1)).subtract(pts.get(Math.max(0, i - 1)));
      Vec3 side = tan.cross(cam.subtract(p));
      side = side.lengthSqr() < 1.0E-8 ? camUp : side.normalize();
      double t = i / (double) (n - 1);
      double w = width.applyAsDouble(t) * 0.5;
      int col = argb(rgb, alpha.applyAsDouble(t));
      float v = (float) (t * vRep) + vScroll;
      l[i] = new V(p.x - side.x * w, p.y - side.y * w, p.z - side.z * w, 0f, v, col);
      r[i] = new V(p.x + side.x * w, p.y + side.y * w, p.z + side.z * w, 1f, v, col);
    }
    for (int i = 0; i < n - 1; i++)
      quad(vc, l[i], r[i], r[i + 1], l[i + 1], light);
  }

  public void flat(RenderType rt, Vec3 c, double half, double rot, int argb, int light) {
    VertexConsumer vc = buf.getBuffer(rt);
    double cs = Math.cos(rot), sn = Math.sin(rot);
    quad(vc, corner(c, -half, -half, cs, sn, 0, 0, argb), corner(c, half, -half, cs, sn, 1, 0, argb),
        corner(c, half, half, cs, sn, 1, 1, argb), corner(c, -half, half, cs, sn, 0, 1, argb), light);
  }

  private static V corner(Vec3 c, double x, double z, double cs, double sn, float u, float v, int col) {
    return new V(c.x + x * cs - z * sn, c.y, c.z + x * sn + z * cs, u, v, col);
  }

  public void band(RenderType rt, Vec3 c, double r0, double r1, int segs, float uRep, float uScroll,
      int rgb, double aIn, double aOut, int light) {
    if (r1 <= r0)
      return;
    VertexConsumer vc = buf.getBuffer(rt);
    V[] in = new V[segs + 1], out = new V[segs + 1];
    int ci = argb(rgb, aIn), co = argb(rgb, aOut);
    for (int i = 0; i <= segs; i++) {
      double a = Math.PI * 2 * i / segs;
      float u = uRep * i / (float) segs + uScroll;
      in[i] = new V(c.x + Math.cos(a) * r0, c.y, c.z + Math.sin(a) * r0, u, 0f, ci);
      out[i] = new V(c.x + Math.cos(a) * r1, c.y, c.z + Math.sin(a) * r1, u, 1f, co);
    }
    for (int i = 0; i < segs; i++)
      quad(vc, in[i], in[i + 1], out[i + 1], out[i], light);
  }

  public void sphere(RenderType rt, Vec3 c, double r, double latMin, double latMax, int lats, int lons,
      float uRep, float vRep, float vScroll, DoubleUnaryOperator alphaByT, int rgb, int light) {
    if (r < 1.0E-3)
      return;
    VertexConsumer vc = buf.getBuffer(rt);
    V[][] g = new V[lats + 1][lons + 1];
    for (int i = 0; i <= lats; i++) {
      double t = i / (double) lats;
      double lat = latMin + (latMax - latMin) * t;
      double y = Math.sin(lat) * r, rr = Math.cos(lat) * r;
      int col = argb(rgb, alphaByT.applyAsDouble(t));
      for (int j = 0; j <= lons; j++) {
        double a = Math.PI * 2 * j / lons;
        g[i][j] = new V(c.x + Math.cos(a) * rr, c.y + y, c.z + Math.sin(a) * rr,
            uRep * j / (float) lons, (float) (t * vRep) + vScroll, col);
      }
    }
    for (int i = 0; i < lats; i++)
      for (int j = 0; j < lons; j++)
        quad(vc, g[i][j], g[i][j + 1], g[i + 1][j + 1], g[i + 1][j], light);
  }

  private static final int[][] FACES = { { 0, 1, 3, 2 }, { 4, 6, 7, 5 }, { 0, 4, 5, 1 }, { 2, 3, 7, 6 },
      { 0, 2, 6, 4 }, { 1, 5, 7, 3 } };
  private static final double[] SHADE = { 0.8, 0.8, 0.5, 1.0, 0.65, 0.65 };
  private static final float[][] FUV = { { 0, 0 }, { 1, 0 }, { 1, 1 }, { 0, 1 } };

  public void box(RenderType rt, Vec3 c, double hx, double hy, double hz, double yaw, double pitch,
      int rgb, double alpha, int light) {
    VertexConsumer vc = buf.getBuffer(rt);
    Vec3[] pts = new Vec3[8];
    for (int n = 0; n < 8; n++) {
      Vec3 local = new Vec3((n & 1) == 0 ? -hx : hx, (n & 2) == 0 ? -hy : hy, (n & 4) == 0 ? -hz : hz);
      pts[n] = local.xRot((float) pitch).yRot((float) yaw).add(c);
    }
    for (int f = 0; f < 6; f++) {
      int col = argb(mul(rgb, SHADE[f]), alpha);
      V[] q = new V[4];
      for (int k = 0; k < 4; k++) {
        Vec3 p = pts[FACES[f][k]];
        q[k] = new V(p.x, p.y, p.z, FUV[k][0], FUV[k][1], col);
      }
      quad(vc, q[0], q[1], q[2], q[3], light);
    }
  }

  public void billboard(RenderType rt, Vec3 c, double size, double roll, int argb, int light) {
    VertexConsumer vc = buf.getBuffer(rt);
    double h = size * 0.5, cs = Math.cos(roll), sn = Math.sin(roll);
    Vec3 rx = camRight.scale(cs).add(camUp.scale(sn)).scale(h);
    Vec3 ry = camUp.scale(cs).subtract(camRight.scale(sn)).scale(h);
    Vec3 a = c.subtract(rx).subtract(ry), b = c.add(rx).subtract(ry), cc = c.add(rx).add(ry),
        d = c.subtract(rx).add(ry);
    quad(vc, new V(a.x, a.y, a.z, 0, 1, argb), new V(b.x, b.y, b.z, 1, 1, argb),
        new V(cc.x, cc.y, cc.z, 1, 0, argb), new V(d.x, d.y, d.z, 0, 0, argb), light);
  }
}
