package com.wilkcraft.vaeltrix.client.fx;

import java.util.ArrayList;
import java.util.List;
import java.util.function.DoubleUnaryOperator;

import com.wilkcraft.vaeltrix.ability.BridgeShape;
import com.wilkcraft.vaeltrix.ability.SpellShapes;
import com.wilkcraft.vaeltrix.ability.WorldEffects;
import com.wilkcraft.vaeltrix.data.Power;
import com.wilkcraft.vaeltrix.net.FxPayload;

import net.minecraft.client.Minecraft;
import net.minecraft.world.level.ClipContext;
import net.minecraft.world.level.block.Blocks;
import net.minecraft.core.BlockPos;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.level.block.state.BlockState;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;

public final class SpellEffects {
  private SpellEffects() {
  }

  static final int FIRE_CORE = 0xFFE9A0, FIRE_MID = 0xFF8A1E, FIRE_OUT = 0xD6320C, SMOKE = 0x2A211C;
  static final int WATER_PALE = 0xE6FAFF, WATER_LIGHT = 0xBFEFFF, WATER_MID = 0x3FA9FF, WATER_DEEP = 0x1E5BFF;
  static final int AIR_WHITE = 0xFFFFFF, AIR_BLUE = 0xCFEFFF;
  static final int ROCK_TINT = 0xC9A66B;
  static final int VINE_A = 0x6FD14A, VINE_B = 0x3DBE4A, LEAF_LIGHT = 0xA6F23C, PETAL = 0xFFA6D0;
  static final int PSY_RED = 0xFF2A5A, PSY_VIOLET = 0xA23CFF, PSY_PINK = 0xFF6FA0;
  static final int ICE_PALE = 0xEFFFFF, ICE_LIGHT = 0xB8F4FF, ICE_MID = 0x5BD5E6;
  static final int BOLT_WHITE = 0xFFFFFF, BOLT_YELLOW = 0xFFE14D, BOLT_BLUE = 0x6FA8FF;
  static final int LIGHT_GOLD = 0xFFF0A0, LIGHT_WHITE = 0xFFFFFF;
  static final int SHADOW_DARK = 0x120A24, SHADOW_VIOLET = 0x7A5CC7;
  static final int FULL = Gfx.FULL;

  private static List<Vec3> helix(Vec3 o, Vec3 d, double len, int n, double turns, double phase,
      DoubleUnaryOperator radius) {
    Vec3[] f = Gfx.frame(d);
    Vec3 nd = d.normalize();
    List<Vec3> pts = new ArrayList<>(n);
    for (int i = 0; i < n; i++) {
      double s = i / (double) (n - 1);
      pts.add(onCircle(o.add(nd.scale(len * s)), f, phase + s * turns * Math.PI * 2, radius.applyAsDouble(s)));
    }
    return pts;
  }

  private static Vec3 onCircle(Vec3 c, Vec3[] f, double ang, double r) {
    return c.add(f[0].scale(Math.cos(ang) * r)).add(f[1].scale(Math.sin(ang) * r));
  }

  static int tint(int rgb, double k) {
    int r = (rgb >> 16) & 255, g = (rgb >> 8) & 255, b = rgb & 255;
    r += (int) ((255 - r) * k);
    g += (int) ((255 - g) * k);
    b += (int) ((255 - b) * k);
    return (r << 16) | (g << 8) | b;
  }

  static int mix(int a, int b, double t) {
    t = t < 0 ? 0 : (t > 1 ? 1 : t);
    int r = (int) (((a >> 16) & 255) * (1 - t) + ((b >> 16) & 255) * t);
    int g = (int) (((a >> 8) & 255) * (1 - t) + ((b >> 8) & 255) * t);
    int bl = (int) ((a & 255) * (1 - t) + (b & 255) * t);
    return (r << 16) | (g << 8) | bl;
  }

  private static void rings(Gfx g, Vec3 c, double b, boolean outward, double maxR, int rgb, double amp) {
    for (int k = 0; k < 3; k++) {
      double x = b * 1.5 + k / 3.0;
      double s = x - Math.floor(x);
      double r = outward ? 0.3 + maxR * s : maxR * (1 - s) + 0.2;
      double a = amp * Math.sin(Math.PI * s);
      g.band(Gfx.add(Gfx.RING), c.add(0, 0.1 + 0.02 * k, 0), Math.max(0, r - 0.5), r + 0.1, 40, 4f, 0f, rgb, a, a,
          FULL);
    }
  }

  private static List<Vec3> bolt(Vec3 from, Vec3 dir, double len, int seed, double jag) {
    Vec3[] f = Gfx.frame(dir);
    Vec3 d = dir.normalize();
    int n = Math.max(4, (int) (len * 2.5));
    List<Vec3> pts = new ArrayList<>(n + 1);
    for (int i = 0; i <= n; i++) {
      double s = i / (double) n;
      double amp = jag * Math.sin(Math.PI * s);
      double a = (FxEffect.hash(seed + i * 3) - 0.5) * 2 * amp;
      double b = (FxEffect.hash(seed + i * 3 + 1) - 0.5) * 2 * amp;
      pts.add(from.add(d.scale(len * s)).add(f[0].scale(a)).add(f[1].scale(b)));
    }
    return pts;
  }

  public static final class FireBreath extends FxEffect {
    private final double len;

    public FireBreath(FxPayload p) {
      super(p, 14);
      this.len = p.param() > 0.5f ? p.param() : 7.0;
    }

    private void shell(Gfx g, double L, double w, int rgb, double a, double time, double speed, double twist) {
      final int k = (int) (w * 100);
      g.tube(Gfx.add(Gfx.STREAK), pos, dir, L,
          q -> (0.10 + w * 2.2 * q) * (1 + 0.14 * Math.sin(q * 13 - time * 1.9 + k)),
          q -> a * Math.min(1, q * 6) * (1 - q * q * q),
          12, 16, time * 0.25 * speed, twist, 2f, 2.5f, (float) (-time * 0.35 * speed), rgb, FULL);
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), time = time(pt);
      double ext = ease(t / 0.3);
      final double fade = 1 - smooth((t - 0.5) / 0.5);
      double L = len * ext;
      if (L < 0.3)
        return;

      g.tube(Gfx.alpha(Gfx.CLOUD), pos, dir, L, q -> 0.25 + 1.5 * q,
          q -> 0.4 * fade * Math.sin(Math.PI * Math.min(1, q * 1.1)), 12, 8, time * 0.1, 0, 2f, 2f,
          (float) (-time * 0.08), SMOKE, FULL);
      shell(g, L, 0.55, FIRE_OUT, 0.6 * fade, time, 0.8, 1.0);
      shell(g, L, 0.40, FIRE_MID, 0.85 * fade, time, 1.1, -1.2);
      shell(g, L, 0.22, FIRE_CORE, 0.95 * fade, time, 1.5, 0.7);

      Vec3[] f = Gfx.frame(dir);
      for (int i = 0; i < 14; i++) {
        double s = frac(hash(i) + time * 0.09 * (0.7 + hash(i + 50)));
        if (s * len > L)
          continue;
        double r = 0.15 + 0.9 * s;
        Vec3 p = pos.add(dir.scale(s * len))
            .add(f[0].scale((hash(i + 10) - 0.5) * 2 * r))
            .add(f[1].scale((hash(i + 20) - 0.5) * 2 * r))
            .add(0, s * 0.6, 0);
        g.billboard(Gfx.add(Gfx.GLOW), p, (0.35 - 0.2 * s) * (0.7 + hash(i + 7)), 0,
            Gfx.argb(i % 2 == 0 ? FIRE_CORE : FIRE_MID, 0.9 * fade), FULL);
      }
      g.billboard(Gfx.add(Gfx.GLOW), pos, 1.3 * (1 - t * 0.6), 0, Gfx.argb(FIRE_CORE, 0.8 * fade), FULL);
      if (ext > 0.9) {
        Vec3 end = pos.add(dir.scale(len));
        g.billboard(Gfx.add(Gfx.GLOW), end, 1.8 + 0.3 * Math.sin(time * 2), 0,
            Gfx.argb(FIRE_MID, 0.7 * fade), FULL);
      }
    }
  }

  public static final class FireNova extends FxEffect {
    private final double radius;

    public FireNova(FxPayload p) {
      super(p, 26);
      this.radius = p.param() > 0.5f ? p.param() : 5.0;
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), time = time(pt);
      final double fade = 1 - smooth((t - 0.55) / 0.45);
      Vec3 c = pos.add(0, 0.06, 0);

      double rs = radius * (0.35 + 0.65 * ease(t / 0.35));
      g.flat(Gfx.add(Gfx.RUNE), c, rs, time * 0.12, Gfx.argb(FIRE_MID, 0.9 * fade), FULL);
      g.flat(Gfx.add(Gfx.RUNE), c.add(0, 0.01, 0), rs * 0.62, -time * 0.2, Gfx.argb(FIRE_CORE, 0.6 * fade), FULL);

      double r = radius * ease(t / 0.6);
      g.band(Gfx.add(Gfx.RING), c.add(0, 0.12, 0), Math.max(0, r - 1.4), r + 0.3, 48, 6f,
          (float) (time * 0.1), FIRE_MID, 0.9 * fade, 0.9 * fade, FULL);
      g.sphere(Gfx.add(Gfx.STREAK), c, r * 0.85, 0, Math.PI / 2, 8, 24, 4f, 1.5f, (float) (-time * 0.25),
          q -> 0.6 * fade * (1 - q), FIRE_OUT, FULL);

      double h = 4.2 * ease(t / 0.4);
      g.tube(Gfx.add(Gfx.STREAK), c, UP, h, q -> 0.9 * (1 - q * 0.7) * (1 + 0.12 * Math.sin(q * 9 - time)),
          q -> 0.8 * fade * (1 - q), 12, 10, time * 0.2, 1.5, 3f, 2f, (float) (-time * 0.4), FIRE_MID, FULL);
      g.tube(Gfx.add(Gfx.STREAK), c, UP, h * 0.85, q -> 0.4 * (1 - q * 0.6), q -> 0.95 * fade * (1 - q), 10, 8,
          -time * 0.3, -1.0, 2f, 2f, (float) (-time * 0.5), FIRE_CORE, FULL);

      if (t < 0.3)
        g.billboard(Gfx.add(Gfx.GLOW), c.add(0, 1, 0), 6 * (1 - t / 0.3) + 1, 0,
            Gfx.argb(FIRE_CORE, 1 - t / 0.3), FULL);

      for (int i = 0; i < 22; i++) {
        double a = hash(i) * Math.PI * 2;
        double rr = radius * 0.9 * Math.sqrt(hash(i + 30)) * ease(t / 0.5);
        double rise = frac(hash(i + 60) + time * 0.05) * 2.4;
        g.billboard(Gfx.add(Gfx.GLOW), c.add(Math.cos(a) * rr, rise, Math.sin(a) * rr),
            (0.5 + 0.6 * hash(i + 90)) * (1 - rise / 3.2), 0,
            Gfx.argb(i % 3 == 0 ? FIRE_CORE : FIRE_MID, 0.8 * fade), FULL);
      }
    }
  }

  public static final class WaterJet extends FxEffect {
    private final double len;
    private final boolean impact;

    public WaterJet(FxPayload p) {
      super(p, 14);
      float a = Math.abs(p.param());
      this.len = a > 0.5f ? a : 9.0;
      this.impact = p.param() > 0;
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), time = time(pt);
      double ext = ease(t / 0.35);
      final double fade = 1 - smooth((t - 0.55) / 0.45);
      double L = len * ext;
      if (L < 0.3)
        return;

      g.tube(Gfx.add(Gfx.STREAK), pos, dir, L, q -> 0.12 + 0.3 * q, q -> 0.9 * fade * Math.min(1, q * 8), 10, 12,
          time * 0.3, 0, 2f, 3f, (float) (-time * 0.5), WATER_LIGHT, FULL);
      g.tube(Gfx.add(Gfx.STREAK), pos, dir, L, q -> 0.25 + 0.6 * q, q -> 0.45 * fade * Math.min(1, q * 8), 12, 12,
          -time * 0.2, 1.0, 2f, 2f, (float) (-time * 0.35), WATER_MID, FULL);

      for (int h = 0; h < 2; h++) {
        List<Vec3> pts = helix(pos, dir, L, 36, 5, time * 0.9 + h * Math.PI,
            q -> (0.25 + 0.45 * q) * (1 + 0.1 * Math.sin(q * 20 - time)));
        g.ribbon(Gfx.add(Gfx.STREAK), pts, q -> 0.22 * (0.6 + 0.4 * q), q -> 0.9 * fade * Math.min(1, q * 6), 4f,
            (float) (-time * 0.5), WATER_PALE, FULL);
      }

      Vec3[] f = Gfx.frame(dir);
      for (int i = 0; i < 16; i++) {
        double s = frac(hash(i) + time * 0.12);
        if (s * len > L)
          continue;
        double r = 0.9 * s;
        Vec3 p = pos.add(dir.scale(s * len)).add(f[0].scale((hash(i + 10) - 0.5) * 2 * r))
            .add(f[1].scale((hash(i + 20) - 0.5) * 2 * r)).add(0, -0.6 * s * s, 0);
        g.billboard(Gfx.add(Gfx.GLOW), p, 0.12 + 0.14 * hash(i + 5), 0, Gfx.argb(WATER_LIGHT, 0.9 * fade), FULL);
      }

      g.billboard(Gfx.add(Gfx.GLOW), pos, 0.9 * (1 - t * 0.5), 0, Gfx.argb(WATER_PALE, 0.7 * fade), FULL);
      if (impact && ext > 0.85) {
        Vec3 end = pos.add(dir.scale(len));
        double st = clamp01((t - 0.3) / 0.6);
        g.band(Gfx.add(Gfx.RING), end.add(0, 0.03, 0), 0.2 + 1.2 * st, 0.5 + 1.9 * st, 28, 3f, 0f, WATER_LIGHT,
            0.8 * (1 - st), 0.8 * (1 - st), FULL);
        g.billboard(Gfx.add(Gfx.GLOW), end, 1.4 * (1 - st * 0.5), 0, Gfx.argb(WATER_PALE, 0.8 * (1 - st)), FULL);
      }
    }
  }

  public static final class TidalHeal extends FxEffect {
    private final double radius;

    public TidalHeal(FxPayload p) {
      super(p, 30);
      this.radius = p.param() > 0.5f ? p.param() : 4.0;
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), time = time(pt);
      final double fade = 1 - smooth((t - 0.6) / 0.4);
      Vec3 c = anchor(pt).add(0, 0.05, 0);

      double half = radius * 0.75 * ease(t / 0.3);
      g.flat(Gfx.add(Gfx.RUNE), c, half, time * 0.1, Gfx.argb(WATER_MID, 0.9 * fade), FULL);
      g.flat(Gfx.add(Gfx.RUNE), c.add(0, 0.01, 0), half * 0.6, -time * 0.18, Gfx.argb(WATER_LIGHT, 0.7 * fade), FULL);

      double r = radius * ease(t / 0.7);
      g.band(Gfx.add(Gfx.RING), c.add(0, 0.1, 0), Math.max(0, r - 1.2), r + 0.2, 44, 5f, (float) (time * 0.06),
          WATER_LIGHT, 0.8 * fade, 0.8 * fade, FULL);

      double H = 2.8 * ease(t / 0.35);
      g.tube(Gfx.add(Gfx.STREAK), c, UP, H, q -> 1.0 + 0.2 * Math.sin(q * 6 - time * 0.5),
          q -> 0.6 * fade * (1 - q * 0.6), 18, 10, time * 0.12, 1.2, 3f, 2f, (float) (-time * 0.3), WATER_MID, FULL);
      g.tube(Gfx.add(Gfx.STREAK), c, UP, H * 0.9, q -> 0.65, q -> 0.55 * fade * (1 - q * 0.4), 14, 8, -time * 0.2,
          -2.0, 3f, 2f, (float) (-time * 0.45), WATER_PALE, FULL);

      for (int i = 0; i < 18; i++) {
        double a = hash(i) * Math.PI * 2 + time * 0.15 * (1 + hash(i + 4));
        double rr = 0.5 + 0.7 * hash(i + 3);
        double y = frac(hash(i + 11) + time * 0.04) * 2.8;
        g.billboard(Gfx.add(Gfx.GLOW), c.add(Math.cos(a) * rr, y, Math.sin(a) * rr), 0.12 + 0.16 * hash(i + 8), 0,
            Gfx.argb(WATER_PALE, 0.9 * fade), FULL);
      }
      for (int i = 0; i < 6; i++) {
        double a = hash(i + 200) * Math.PI * 2 + time * 0.1;
        double y = frac(hash(i + 210) + time * 0.03) * 2.6;
        g.billboard(Gfx.add(Gfx.SPARK), c.add(Math.cos(a) * 0.9, y, Math.sin(a) * 0.9), 0.4, time * 0.1,
            Gfx.argb(AIR_WHITE, 0.9 * fade), FULL);
      }
    }
  }

  public static final class AirGust extends FxEffect {
    private final double len;

    public AirGust(FxPayload p) {
      super(p, 15);
      this.len = p.param() > 0.5f ? p.param() : 8.0;
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), time = time(pt);
      double ext = ease(t / 0.4);
      final double fade = 1 - smooth((t - 0.5) / 0.5);
      double L = len * ext;
      if (L < 0.3)
        return;
      Vec3[] f = Gfx.frame(dir);

      g.tube(Gfx.add(Gfx.CLOUD), pos, dir, L, q -> 0.1 + 1.25 * q, q -> 0.22 * fade * Math.min(1, q * 5), 14, 8,
          time * 0.15, 0, 2f, 2f, (float) (-time * 0.1), AIR_BLUE, FULL);

      for (int h = 0; h < 3; h++) {
        double sgn = h % 2 == 0 ? 1 : -1;
        List<Vec3> pts = helix(pos, dir, L, 30, 3.2 * sgn, time * 0.7 * sgn + h * Math.PI * 2 / 3,
            q -> 0.15 + 1.1 * q);
        g.ribbon(Gfx.add(Gfx.STREAK), pts, q -> 0.4, q -> 0.8 * fade * Math.min(1, q * 5) * (1 - q * 0.5), 3f,
            (float) (-time * 0.4), h == 1 ? AIR_BLUE : AIR_WHITE, FULL);
      }

      for (int i = 0; i < 14; i++) {
        double s0 = frac(hash(i) + time * 0.11);
        double a = hash(i + 20) * Math.PI * 2;
        double k = 0.2 + 0.7 * hash(i + 40);
        List<Vec3> pts = new ArrayList<>();
        for (int j = 0; j < 4; j++) {
          double s = clamp01(s0 - j * 0.07);
          double r = (0.15 + 1.1 * s) * k;
          pts.add(onCircle(pos.add(dir.scale(s * L)), f, a, r));
        }
        g.ribbon(Gfx.add(Gfx.STREAK), pts, q -> 0.07, q -> 0.9 * fade * (1 - q), 1f, 0f, AIR_WHITE, FULL);
      }
      g.billboard(Gfx.add(Gfx.GLOW), pos, 1.1 * (1 - t), 0, Gfx.argb(AIR_WHITE, 0.7 * fade), FULL);
      if (ext > 0.9)
        g.billboard(Gfx.add(Gfx.GLOW), pos.add(dir.scale(len)), 2.2, 0, Gfx.argb(AIR_BLUE, 0.5 * fade), FULL);
    }
  }

  public static final class AirLaunch extends FxEffect {
    public AirLaunch(FxPayload p) {
      super(p, 24);
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), time = time(pt);
      final double fade = 1 - smooth((t - 0.5) / 0.5);
      Vec3 c = pos.add(0, 0.05, 0);
      double H = 3.6 * ease(t / 0.3);

      for (int k = 0; k < 2; k++) {
        final double sgn = k == 0 ? 1 : -1;
        final double widen = 1 + 0.1 * k;
        g.tube(Gfx.add(Gfx.CLOUD), c, UP, H, q -> 0.25 + 1.5 * Math.pow(q, 1.3) * widen,
            q -> 0.55 * fade * Math.sin(Math.PI * Math.min(1, q * 1.05)), 16, 12, time * 0.5 * sgn, 2.5 * sgn, 3f,
            2f, (float) (-time * (0.25 + 0.1 * k)), k == 0 ? AIR_WHITE : AIR_BLUE, FULL);
      }
      g.tube(Gfx.add(Gfx.STREAK), c, UP, H, q -> 0.15 + 0.9 * q, q -> 0.6 * fade * (1 - q * 0.5), 12, 10,
          -time * 0.8, -3.0, 4f, 2f, (float) (-time * 0.6), AIR_WHITE, FULL);

      for (int k = 0; k < 2; k++) {
        double tt = t - k * 0.15;
        if (tt <= 0)
          continue;
        double r = 3.4 * ease(tt / 0.7);
        double a = 0.8 * (1 - clamp01(tt / 0.8));
        g.band(Gfx.add(Gfx.RING), c, Math.max(0, r - 0.9), r + 0.2, 40, 6f, (float) (time * 0.1), AIR_WHITE, a, a,
            FULL);
      }
      for (int i = 0; i < 12; i++) {
        double a = hash(i) * Math.PI * 2 + time * 0.1;
        double r = 0.5 + 1.8 * ease(t / 0.5) * hash(i + 5);
        double y = 0.1 + frac(hash(i + 9) + time * 0.03) * 1.6;
        g.billboard(Gfx.alpha(Gfx.CLOUD), c.add(Math.cos(a) * r, y, Math.sin(a) * r), 0.7 + 0.5 * hash(i + 2), a,
            Gfx.argb(0xDDDDDD, 0.35 * fade), FULL);
      }
      if (t < 0.25)
        g.billboard(Gfx.add(Gfx.GLOW), c.add(0, 0.6, 0), 3.5 * (1 - t / 0.25), 0,
            Gfx.argb(AIR_WHITE, 0.8 * (1 - t / 0.25)), FULL);
    }
  }

  public static final class AirGlide extends FxEffect {
    private final List<Vec3> trail = new ArrayList<>();
    private boolean ending;

    public AirGlide(FxPayload p) {
      super(p, p.param() > 1 ? (int) p.param() + 30 : 130);
    }

    @Override
    public void tick() {
      super.tick();
      Entity e = entityObj();
      if (!ending && (e == null || (age > 6 && (e.onGround() || e.isInWater() || e.isShiftKeyDown()))))
        ending = true;
      if (!ending) {
        trail.add(e.position().add(0, 0.9, 0));
        if (trail.size() > 34)
          trail.remove(0);
      } else if (!trail.isEmpty()) {
        trail.remove(0);
        if (!trail.isEmpty())
          trail.remove(0);
      }
    }

    @Override
    public boolean isDead() {
      return age >= life || (ending && trail.isEmpty());
    }

    @Override
    public void render(Gfx g, float pt) {
      Entity e = entityObj();
      List<Vec3> pts = new ArrayList<>(trail);
      if (e != null && !ending)
        pts.add(e.getPosition(pt).add(0, 0.9, 0));
      int n = pts.size();
      if (n < 3)
        return;
      double time = time(pt);

      g.ribbon(Gfx.add(Gfx.CLOUD), pts, q -> 0.25 + 1.2 * (1 - q), q -> 0.5 * q, 3f, (float) (-time * 0.05),
          AIR_WHITE, FULL);
      for (int w = -1; w <= 1; w += 2) {
        List<Vec3> side = new ArrayList<>(n);
        for (int i = 0; i < n; i++) {
          Vec3 tan = pts.get(Math.min(n - 1, i + 1)).subtract(pts.get(Math.max(0, i - 1)));
          Vec3 perp = new Vec3(-tan.z, 0, tan.x);
          perp = perp.lengthSqr() < 1.0E-6 ? new Vec3(1, 0, 0) : perp.normalize();
          double wob = Math.sin(i * 0.6 - time * 0.4) * 0.08;
          side.add(pts.get(i).add(perp.scale(w * (0.75 + wob))));
        }
        g.ribbon(Gfx.add(Gfx.STREAK), side, q -> 0.16, q -> 0.85 * q, 4f, (float) (-time * 0.3), AIR_BLUE, FULL);
      }
    }
  }

  public static final class RockSpike extends FxEffect {
    private final double height;
    private final int seed;

    public RockSpike(FxPayload p) {
      super(p, 34);
      this.height = Math.max(1, p.param());
      this.seed = (int) (p.x() * 7 + p.z() * 13);
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), tt = time(pt);
      int light = g.lightAt(pos.add(0, height + 1.5, 0));
      var rock = Gfx.solid(Gfx.STONE);
      double grow = ease(t / 0.15);
      double sink = 1 - smooth((t - 0.55) / 0.35);

      double tip = height + 0.2 + 1.2 * Math.max(0, Math.sin(Math.PI * Math.min(1, t / 0.45)));
      g.tube(rock, pos, UP, tip, q -> 0.5 * (1 - Math.pow(q, 2.2)), q -> 1.0, 5, 6, hash(seed) * 6.28, 0.3, 1f, 1.5f,
          0f, 0xE6E6E6, light);

      for (int i = 0; i < 5; i++) {
        double a = i * Math.PI * 2 / 5 + hash(seed + i) * 0.6;
        Vec3 lean = new Vec3(Math.cos(a) * 0.55, 1, Math.sin(a) * 0.55).normalize();
        Vec3 start = pos.add(Math.cos(a) * 0.62, 0, Math.sin(a) * 0.62);
        double length = (0.9 + 1.0 * hash(seed + i + 5)) * grow * sink;
        double w = 0.26 + 0.08 * hash(seed + i + 9);
        g.tube(rock, start, lean, length, q -> w * (1 - q), q -> 1.0, 4, 3, a, 0, 1f, 1f, 0f, 0xD8D8D8, light);
      }

      if (tt < 28) {
        for (int i = 0; i < 10; i++) {
          double a = hash(seed + i + 30) * Math.PI * 2;
          double sp = 0.07 + 0.11 * hash(seed + i + 40);
          double up = 0.26 + 0.24 * hash(seed + i + 50);
          Vec3 p = pos.add(0, 0.8, 0).add(Math.cos(a) * sp * tt, up * tt - 0.5 * 0.045 * tt * tt,
              Math.sin(a) * sp * tt);
          if (p.y < pos.y + 0.08)
            p = new Vec3(p.x, pos.y + 0.08, p.z);
          double sz = (0.05 + 0.07 * hash(seed + i + 60)) * (1 - smooth((tt - 20) / 8));
          g.box(rock, p, sz, sz, sz, tt * 0.3 * hash(seed + i), tt * 0.2 * hash(seed + i + 1), 0xDDDDDD, 1.0, light);
        }
      }

      double dt = clamp01(t / 0.45);
      double a = 0.55 * (1 - smooth(t / 0.7));
      g.band(Gfx.alpha(Gfx.CLOUD), pos.add(0, 0.1, 0), 0.3 + 1.0 * ease(dt), 0.7 + 1.9 * ease(dt), 24, 5f, 0f,
          0xB5A58C, a, 0, FULL);
      for (int i = 0; i < 6; i++) {
        double ang = hash(seed + i + 70) * Math.PI * 2;
        double r = 0.4 + 1.1 * ease(t / 0.6) * hash(seed + i + 80);
        double y = 0.2 + 0.8 * ease(t / 0.8) * hash(seed + i + 90);
        g.billboard(Gfx.alpha(Gfx.CLOUD), pos.add(Math.cos(ang) * r, y, Math.sin(ang) * r), 0.7 + 0.6 * t, ang,
            Gfx.argb(0xA89C88, 0.45 * (1 - smooth(t / 0.8))), FULL);
      }
    }
  }

  public static final class StoneSkin extends FxEffect {
    public StoneSkin(FxPayload p) {
      super(p, p.param() > 20 ? (int) p.param() : 200);
    }

    @Override
    public void render(Gfx g, float pt) {
      double tt = time(pt);
      Vec3 c = anchor(pt);
      var rock = Gfx.solid(Gfx.STONE);
      double in = ease(tt / 14);
      double out = smooth((tt - (life - 16)) / 16);

      if (tt < 26) {
        double k = tt / 26;
        double a = 1 - smooth(k);
        g.flat(Gfx.add(Gfx.RUNE), c.add(0, 0.06, 0), 2.6 * ease(k * 2), tt * 0.1, Gfx.argb(0xC9A66B, 0.9 * a), FULL);
        double r = 3.2 * ease(k);
        g.band(Gfx.alpha(Gfx.CLOUD), c.add(0, 0.1, 0), Math.max(0, r - 0.8), r, 28, 5f, 0f, 0xB5A58C, 0.5 * a, 0,
            FULL);
      }

      for (int i = 0; i < 9; i++) {
        int ring = i % 3;
        double sgn = ring % 2 == 0 ? 1 : -1;
        double rad = lerp(2.8, 1.0 - ring * 0.08, in) * (1 + out * 1.8);
        double a = i * Math.PI * 2 / 9 + tt * 0.11 * (1 + 0.2 * ring) * sgn;
        double y = 0.35 + ring * 0.55 + 0.1 * Math.sin(tt * 0.15 + i);
        Vec3 p = c.add(Math.cos(a) * rad, y, Math.sin(a) * rad);
        double sz = (0.13 + 0.1 * hash(i)) * (1 - out);
        g.box(rock, p, sz, sz, sz, tt * 0.07 + i, tt * 0.05 * (1 + hash(i + 3)), 0xE0E0E0, 1.0, g.lightAt(p));
      }
    }
  }

  public static final class VineLash extends FxEffect {
    private final double dist;

    public VineLash(FxPayload p) {
      super(p, 12);
      this.dist = Math.max(1, p.param());
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), time = time(pt);
      double ext = ease(t / 0.5);
      final double fade = 1 - smooth((t - 0.7) / 0.3);
      Vec3[] f = Gfx.frame(dir);
      int n = 28;
      List<Vec3> pts = new ArrayList<>(n);
      for (int i = 0; i < n; i++) {
        double s = i / (double) (n - 1) * ext;
        double amp = 0.38 * Math.min(1, s * 5) * (1 - 0.3 * s);
        Vec3 p = pos.add(dir.scale(dist * s))
            .add(f[0].scale(Math.sin(s * 11 + time * 0.8) * amp))
            .add(f[1].scale(Math.cos(s * 11 + time * 0.8) * amp));
        pts.add(p);
      }
      g.ribbon(Gfx.alpha(Gfx.VINE), pts, q -> 0.34 * (1 - 0.5 * q), q -> 0.95 * fade, 4f, 0f, VINE_A, FULL);
      g.ribbon(Gfx.add(Gfx.GLOW), pts, q -> 0.5, q -> 0.12 * fade, 1f, 0f, LEAF_LIGHT, FULL);
      for (int i = 1; i <= 6; i++) {
        int idx = (int) ((n - 1) * (i / 7.0));
        if (idx >= pts.size())
          continue;
        g.billboard(Gfx.alpha(Gfx.LEAF), pts.get(idx), 0.38 * ease(t / 0.4), hash(i) * 6.28,
            Gfx.argb(i % 2 == 0 ? VINE_B : LEAF_LIGHT, fade), FULL);
      }
    }
  }

  public static final class VineWrap extends FxEffect {
    public VineWrap(FxPayload p) {
      super(p, p.param() > 20 ? (int) p.param() : 70);
    }

    @Override
    public void render(Gfx g, float pt) {
      Entity e = entityObj();
      double tt = time(pt);
      double grow = ease((tt - 5) / 16);
      if (grow <= 0)
        return;
      double wither = smooth((tt - (life - 14)) / 14);
      final double a = 1 - wither;
      double height = e != null ? e.getBbHeight() : 1.8;
      double rad = (e != null ? e.getBbWidth() : 0.6) * 0.55 + 0.12;
      Vec3 c = anchor(pt);

      for (int h = 0; h < 2; h++) {
        List<Vec3> pts = new ArrayList<>();
        int n = 34;
        for (int i = 0; i < n; i++) {
          double s = i / (double) (n - 1) * grow;
          double ang = s * 3.6 * Math.PI * 2 + h * Math.PI + tt * 0.04;
          double r = rad * (1 + 0.15 * Math.sin(s * 20 + tt * 0.2)) * (1 + 0.2 * wither);
          pts.add(c.add(Math.cos(ang) * r, s * height, Math.sin(ang) * r));
        }
        g.ribbon(Gfx.alpha(Gfx.VINE), pts, q -> 0.22, q -> 0.95 * a, 6f, 0f, h == 0 ? VINE_A : VINE_B, FULL);
        for (int i = 2; i < n; i += 4) {
          if (i >= pts.size())
            break;
          g.billboard(Gfx.alpha(Gfx.LEAF), pts.get(i), 0.4 * grow * a, hash(i + h * 31) * 6.28 + tt * 0.02,
              Gfx.argb(i % 8 == 2 ? LEAF_LIGHT : VINE_B, a), FULL);
        }
      }

      for (int k = 0; k < 5; k++) {
        double ang = k * Math.PI * 2 / 5 + hash(k) * 0.5;
        List<Vec3> pts = new ArrayList<>();
        for (int i = 0; i < 10; i++) {
          double s = i / 9.0;
          double d = 1.3 * s * grow;
          double side = Math.sin(s * 5 + k) * 0.25 * s;
          pts.add(c.add(Math.cos(ang) * d - Math.sin(ang) * side, 0.06 + 0.1 * Math.sin(s * Math.PI),
              Math.sin(ang) * d + Math.cos(ang) * side));
        }
        g.ribbon(Gfx.alpha(Gfx.VINE), pts, q -> 0.16 * (1 - 0.6 * q), q -> 0.9 * a, 3f, 0f, VINE_B, FULL);
      }
      g.billboard(Gfx.add(Gfx.GLOW), c.add(0, 0.2, 0), 1.6 * grow, 0,
          Gfx.argb(LEAF_LIGHT, 0.3 * a * (0.7 + 0.3 * Math.sin(tt * 0.3))), FULL);
    }
  }

  public static final class Bloom extends FxEffect {
    private final double radius;

    public Bloom(FxPayload p) {
      super(p, 34);
      this.radius = p.param() > 0.5f ? p.param() : 4.0;
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), tt = time(pt);
      final double fade = 1 - smooth((t - 0.6) / 0.4);
      Vec3 c = anchor(pt).add(0, 0.05, 0);

      double half = radius * 0.8 * ease(t / 0.3);
      g.flat(Gfx.add(Gfx.RUNE), c, half, tt * 0.08, Gfx.argb(VINE_B, 0.9 * fade), FULL);
      g.flat(Gfx.add(Gfx.RUNE), c.add(0, 0.01, 0), half * 0.6, -tt * 0.15, Gfx.argb(LEAF_LIGHT, 0.7 * fade), FULL);
      double r = radius * ease(t / 0.7);
      g.band(Gfx.add(Gfx.RING), c.add(0, 0.1, 0), Math.max(0, r - 1.2), r + 0.2, 44, 5f, (float) (tt * 0.05),
          LEAF_LIGHT, 0.75 * fade, 0.75 * fade, FULL);

      double H = 3.2 * ease(t / 0.4);
      g.tube(Gfx.add(Gfx.STREAK), c, UP, H, q -> 0.55 * (1 - 0.5 * q), q -> 0.5 * fade * (1 - q), 14, 8, tt * 0.1, 1.0,
          3f, 2f, (float) (-tt * 0.3), LEAF_LIGHT, FULL);

      for (int i = 0; i < 32; i++) {
        double a = hash(i) * Math.PI * 2 + tt * (0.12 + 0.1 * hash(i + 9));
        double rr = 0.5 + 2.0 * ease(t / 0.8) * hash(i + 3);
        double yy = 0.1 + 3.0 * frac(hash(i + 11) + tt * 0.026);
        double edge = Math.sin(Math.PI * clamp01(yy / 3.1));
        g.billboard(Gfx.alpha(Gfx.LEAF), c.add(Math.cos(a) * rr, yy, Math.sin(a) * rr), 0.3, tt * 0.2 + i,
            Gfx.argb(i % 3 == 0 ? PETAL : (i % 3 == 1 ? VINE_A : LEAF_LIGHT), fade * edge), FULL);
      }
      for (int i = 0; i < 8; i++) {
        double a = hash(i + 300) * Math.PI * 2 - tt * 0.1;
        double yy = frac(hash(i + 310) + tt * 0.03) * 3.0;
        g.billboard(Gfx.add(Gfx.SPARK), c.add(Math.cos(a) * 1.2, yy, Math.sin(a) * 1.2), 0.35, tt * 0.1,
            Gfx.argb(0xFFF3A0, 0.9 * fade), FULL);
      }
    }
  }

  public static final class ChaosBlast extends FxEffect {
    private final double len;

    public ChaosBlast(FxPayload p) {
      super(p, 13);
      this.len = p.param() > 0.5f ? p.param() : 9.0;
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), time = time(pt);
      double ext = ease(t / 0.25);
      final double fade = 1 - smooth((t - 0.4) / 0.6);
      double L = len * ext;
      if (L < 0.3)
        return;
      final double pulse = 1 + 0.25 * Math.sin(time * 2.2);

      g.tube(Gfx.add(Gfx.STREAK), pos, dir, L, q -> 0.1 * pulse, q -> fade, 8, 4, 0, 0, 2f, 3f,
          (float) (-time * 0.6), AIR_WHITE, FULL);
      g.tube(Gfx.add(Gfx.STREAK), pos, dir, L, q -> (0.3 + 0.18 * Math.sin(q * 20 - time * 2)) * pulse,
          q -> 0.6 * fade, 14, 12, time * 0.3, 2.0, 2f, 3f, (float) (-time * 0.4), PSY_RED, FULL);
      g.tube(Gfx.add(Gfx.CLOUD), pos, dir, L, q -> 0.55 * pulse, q -> 0.3 * fade, 12, 6, -time * 0.25, 0, 2f, 2f,
          (float) (time * 0.1), PSY_VIOLET, FULL);

      for (int h = 0; h < 2; h++) {
        double sgn = h == 0 ? 1 : -1;
        List<Vec3> pts = helix(pos, dir, L, 40, 6 * sgn, -time * 1.2 * sgn,
            q -> 0.65 * (1 + 0.3 * Math.sin(time + q * 8)));
        g.ribbon(Gfx.add(Gfx.STREAK), pts, q -> 0.28, q -> 0.85 * fade * Math.min(1, q * 6), 5f,
            (float) (-time * 0.5), h == 0 ? PSY_VIOLET : PSY_RED, FULL);
      }

      for (int i = 0; i < 5; i++) {
        double s = frac(i / 5.0 + time * 0.12);
        if (s * len > L)
          continue;
        final double rr = 0.4 + 0.8 * s;
        g.tube(Gfx.add(Gfx.STREAK), pos.add(dir.scale(s * len)), dir, 0.14, q -> rr, q -> 0.85 * fade * (1 - s), 20,
            1, time * 0.3, 0, 1f, 1f, 0f, PSY_PINK, FULL);
      }

      Vec3[] f = Gfx.frame(dir);
      int seed = (int) (time / 1.5) * 7;
      for (int a = 0; a < 3; a++) {
        List<Vec3> pts = new ArrayList<>();
        for (int j = 0; j < 14; j++) {
          double s = j / 13.0;
          double off = 0.9 * Math.sin(Math.PI * s);
          double ang = hash(seed + a * 13 + j) * Math.PI * 2;
          double r = (hash(seed + a * 17 + j + 5) - 0.2) * off;
          pts.add(onCircle(pos.add(dir.scale(L * s)), f, ang, Math.abs(r)));
        }
        g.ribbon(Gfx.add(Gfx.STREAK), pts, q -> 0.09, q -> 0.9 * fade, 1f, 0f, AIR_WHITE, FULL);
      }
      g.billboard(Gfx.add(Gfx.GLOW), pos, 1.5 * (1 - t * 0.5), 0, Gfx.argb(PSY_RED, 0.9 * fade), FULL);
      if (ext > 0.95)
        g.billboard(Gfx.add(Gfx.SPARK), pos.add(dir.scale(len)), 2.4 * (1 - t), time * 0.2,
            Gfx.argb(AIR_WHITE, fade), FULL);
    }
  }

  public static final class Hex extends FxEffect {
    private final int build;

    public Hex(FxPayload p) {
      super(p, (p.param() > 5 ? (int) p.param() : 50) + 14);
      this.build = this.life - 14;
    }

    @Override
    public void render(Gfx g, float pt) {
      double tt = time(pt);
      Vec3 floor = pos.add(0, 0.06, 0);
      Vec3 c = pos.add(0, 0.9, 0);

      if (tt < build) {
        double b = tt / build;
        double in = ease(tt / 10);
        g.flat(Gfx.add(Gfx.RUNE), floor, 3.6, tt * 0.07, Gfx.argb(PSY_RED, 0.9 * in), FULL);
        g.flat(Gfx.add(Gfx.RUNE), floor.add(0, 0.01, 0), 2.5, -tt * 0.12, Gfx.argb(PSY_VIOLET, 0.8 * in), FULL);
        g.band(Gfx.add(Gfx.CLOUD), c, 0.5, 2.3 + 0.8 * b, 40, 4f, (float) (tt * 0.03), PSY_RED, 0.7 * in, 0.0, FULL);
        g.band(Gfx.add(Gfx.CLOUD), c.add(0, 0.05, 0), 0.5, 1.9 + 0.8 * b, 40, 4f, (float) (-tt * 0.05), PSY_VIOLET,
            0.7 * in, 0.0, FULL);

        double halo = (2.0 + 0.5 * Math.sin(tt * 0.5)) * (0.6 + 0.6 * b);
        g.billboard(Gfx.add(Gfx.GLOW), c, halo, 0, Gfx.argb(0xC03CFF, 0.8 * in), FULL);
        g.billboard(Gfx.add(Gfx.GLOW), c, halo * 0.5, 0, Gfx.argb(AIR_WHITE, 0.4 * in), FULL);
        g.sphere(Gfx.alpha(Gfx.WHITE), c, (0.35 + 0.35 * b) * in, -Math.PI / 2, Math.PI / 2, 8, 14, 0f, 0f, 0f,
            q -> 0.97, 0x000000, FULL);

        for (int k = 0; k < 18; k++) {
          double s0 = frac(hash(k) + tt * 0.035 * (0.8 + 0.5 * hash(k + 40)));
          double base = hash(k + 80) * Math.PI * 2, ph = hash(k + 120) * 6;
          List<Vec3> pts = new ArrayList<>();
          for (int j = 0; j < 8; j++) {
            double s = Math.max(0, s0 - j * 0.03);
            double ang = base + s * 2.6 + tt * 0.05;
            double r = 0.3 + 4.2 * Math.pow(1 - s, 1.4);
            pts.add(c.add(Math.cos(ang) * r, Math.sin(ph + s * 4) * 0.9 * (1 - s), Math.sin(ang) * r));
          }
          final double head = Math.min(1, s0 * 6) * in;
          g.ribbon(Gfx.add(Gfx.STREAK), pts, q -> 0.13 * (1 - 0.7 * q), q -> 0.9 * (1 - q) * head, 2f, 0f,
              k % 2 == 0 ? PSY_RED : PSY_VIOLET, FULL);
        }
      } else {
        double k = (tt - build) / 14.0;
        final double inv = 1 - clamp01(k);
        g.flat(Gfx.add(Gfx.RUNE), floor, 3.6, tt * 0.07, Gfx.argb(PSY_RED, 0.9 * inv), FULL);
        g.billboard(Gfx.add(Gfx.GLOW), c, 2 + 9 * ease(k), 0, Gfx.argb(AIR_WHITE, inv), FULL);
        g.billboard(Gfx.add(Gfx.SPARK), c, 3 + 5 * ease(k), tt * 0.2, Gfx.argb(PSY_PINK, inv), FULL);
        double r = 4.2 * ease(k);
        g.band(Gfx.add(Gfx.RING), floor.add(0, 0.1, 0), Math.max(0, r - 1.3), r + 0.2, 48, 6f, 0f, PSY_RED,
            0.9 * inv, 0.9 * inv, FULL);
        double r2 = 4.2 * ease(k - 0.12);
        if (r2 > 0)
          g.band(Gfx.add(Gfx.RING), floor.add(0, 0.14, 0), Math.max(0, r2 - 1.0), r2, 48, 6f, 0f, PSY_VIOLET,
              0.7 * inv, 0.7 * inv, FULL);
        for (int i = 0; i < 14; i++) {
          double a = i * Math.PI * 2 / 14 + hash(i) * 0.3;
          double yv = (hash(i + 5) - 0.3) * 0.8;
          Vec3 d = new Vec3(Math.cos(a), yv, Math.sin(a)).normalize();
          double d1 = 4.5 * ease(k), d0 = Math.max(0, d1 - 2.2);
          g.ribbon(Gfx.add(Gfx.STREAK), List.of(c.add(d.scale(d0)), c.add(d.scale((d0 + d1) / 2)), c.add(d.scale(d1))),
              q -> 0.12, q -> inv * q, 1f, 0f, i % 2 == 0 ? AIR_WHITE : PSY_PINK, FULL);
        }
        double core = 0.7 * (1 - ease(Math.min(1, k * 3)));
        g.sphere(Gfx.alpha(Gfx.WHITE), c, core, -Math.PI / 2, Math.PI / 2, 8, 14, 0f, 0f, 0f, q -> 0.97, 0x000000,
            FULL);
      }
    }
  }

  public static final class FrostRay extends FxEffect {
    private final double len;
    private final boolean impact;

    public FrostRay(FxPayload p) {
      super(p, 16);
      float a = Math.abs(p.param());
      this.len = a > 0.5f ? a : 9.0;
      this.impact = p.param() > 0;
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), time = time(pt);
      double ext = ease(t / 0.3);
      final double fade = 1 - smooth((t - 0.55) / 0.45);
      double L = len * ext;
      if (L < 0.3)
        return;

      g.tube(Gfx.alpha(Gfx.CLOUD), pos, dir, L, q -> 0.2 + 1.1 * q,
          q -> 0.35 * fade * Math.sin(Math.PI * Math.min(1, q * 1.1)), 12, 8, time * 0.1, 0, 2f, 2f,
          (float) (-time * 0.08), ICE_LIGHT, FULL);
      g.tube(Gfx.add(Gfx.STREAK), pos, dir, L, q -> 0.08 + 0.2 * q, q -> 0.95 * fade * Math.min(1, q * 8), 10, 12,
          time * 0.3, 0, 2f, 3f, (float) (-time * 0.6), ICE_PALE, FULL);
      g.tube(Gfx.add(Gfx.STREAK), pos, dir, L, q -> 0.2 + 0.55 * q, q -> 0.5 * fade * Math.min(1, q * 8), 12, 12,
          -time * 0.2, 1.0, 2f, 2f, (float) (-time * 0.35), ICE_MID, FULL);

      Vec3[] f = Gfx.frame(dir);
      for (int i = 0; i < 18; i++) {
        double s = frac(hash(i) + time * 0.1);
        if (s * len > L)
          continue;
        double r = 0.15 + 0.8 * s;
        Vec3 p = pos.add(dir.scale(s * len)).add(f[0].scale((hash(i + 10) - 0.5) * 2 * r))
            .add(f[1].scale((hash(i + 20) - 0.5) * 2 * r));
        g.billboard(Gfx.add(Gfx.CRYSTAL), p, 0.25 + 0.3 * hash(i + 5), time * 0.2 + i,
            Gfx.argb(i % 2 == 0 ? ICE_PALE : ICE_LIGHT, 0.9 * fade), FULL);
      }
      g.billboard(Gfx.add(Gfx.GLOW), pos, 1.0 * (1 - t * 0.5), 0, Gfx.argb(ICE_PALE, 0.7 * fade), FULL);
      if (impact && ext > 0.85) {
        Vec3 end = pos.add(dir.scale(len));
        double st = clamp01((t - 0.3) / 0.6);
        g.band(Gfx.add(Gfx.RING), end.add(0, 0.03, 0), 0.2 + 1.2 * st, 0.5 + 2.0 * st, 28, 3f, 0f, ICE_LIGHT,
            0.8 * (1 - st), 0.8 * (1 - st), FULL);
        g.billboard(Gfx.add(Gfx.CRYSTAL), end, 1.6 * (1 - st * 0.4), time * 0.1,
            Gfx.argb(ICE_PALE, 0.85 * (1 - st)), FULL);
      }
    }
  }

  public static final class IceBridge extends FxEffect {
    private final double len;

    public IceBridge(FxPayload p) {
      super(p, 30);
      this.len = p.param() > 0.5f ? p.param() : 11.0;
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), time = time(pt);
      final double fade = 1 - smooth((t - 0.5) / 0.5);
      double ext = ease(t / 0.5);
      Vec3 c = pos.add(0, 0.05, 0);
      Vec3 side = Gfx.frame(dir)[0];

      g.flat(Gfx.add(Gfx.RUNE), c, 1.8 * ease(t / 0.3), time * 0.12, Gfx.argb(ICE_MID, 0.9 * fade), FULL);
      g.flat(Gfx.add(Gfx.RUNE), c.add(0, 0.01, 0), 1.1, -time * 0.2, Gfx.argb(ICE_PALE, 0.7 * fade), FULL);
      double r = 3.0 * ease(t / 0.6);
      g.band(Gfx.add(Gfx.RING), c.add(0, 0.1, 0), Math.max(0, r - 0.8), r + 0.2, 36, 5f, 0f, ICE_LIGHT,
          0.7 * fade, 0.7 * fade, FULL);

      for (int i = 0; i < (int) (len * ext); i++)
        g.flat(Gfx.add(Gfx.CLOUD), c.add(dir.scale(i + 0.5)).add(0, 0.02, 0), 1.5, i * 0.7,
            Gfx.argb(ICE_LIGHT, 0.45 * fade), FULL);

      for (int i = 0; i < 16; i++) {
        double s = hash(i) * ext;
        double w = (hash(i + 20) - 0.5) * 2.4;
        double rise = frac(hash(i + 40) + time * 0.04) * 1.6;
        g.billboard(Gfx.add(Gfx.CRYSTAL), c.add(dir.scale(s * len)).add(side.scale(w)).add(0, 0.2 + rise, 0),
            0.3 + 0.25 * hash(i + 7), time * 0.15 + i,
            Gfx.argb(i % 2 == 0 ? ICE_PALE : ICE_LIGHT, 0.9 * fade * (1 - rise / 1.8)), FULL);
      }
      g.billboard(Gfx.add(Gfx.GLOW), c.add(dir.scale(len * ext)).add(0, 0.4, 0), 1.6, 0,
          Gfx.argb(ICE_PALE, 0.8 * fade), FULL);
    }
  }

  public static final class LightningArc extends FxEffect {
    private final double len;
    private final int seed;

    public LightningArc(FxPayload p) {
      super(p, 9);
      this.len = Math.max(0.5, p.param());
      this.seed = (int) (p.x() * 31 + p.y() * 17 + p.z() * 13);
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), time = time(pt);
      final double fade = 1 - smooth((t - 0.35) / 0.65);
      int flick = seed + (int) (time * 0.7) * 7;
      List<Vec3> pts = bolt(pos, dir, len, flick, 0.35);
      float rep = (float) (len * 0.5);

      g.ribbon(Gfx.add(Gfx.BOLT), pts, q -> 0.55, q -> 0.55 * fade, rep, 0f, BOLT_BLUE, FULL);
      g.ribbon(Gfx.add(Gfx.BOLT), pts, q -> 0.28, q -> fade, rep, 0f, BOLT_YELLOW, FULL);
      g.ribbon(Gfx.add(Gfx.BOLT), pts, q -> 0.12, q -> fade, rep, 0f, BOLT_WHITE, FULL);

      for (int b = 0; b < 2; b++) {
        Vec3 o = pts.get(2 + (int) (hash(flick + b * 11) * (pts.size() - 4)));
        Vec3 bd = dir.add(new Vec3(hash(flick + b * 5) - 0.5, hash(flick + b * 5 + 1) - 0.5,
            hash(flick + b * 5 + 2) - 0.5).scale(1.6)).normalize();
        List<Vec3> br = bolt(o, bd, len * 0.25, flick + 50 + b, 0.15);
        g.ribbon(Gfx.add(Gfx.BOLT), br, q -> 0.16 * (1 - q * 0.6), q -> 0.8 * fade * (1 - q), 1f, 0f, BOLT_YELLOW,
            FULL);
      }
      Vec3 end = pos.add(dir.scale(len));
      g.billboard(Gfx.add(Gfx.GLOW), pos, 0.9, 0, Gfx.argb(BOLT_YELLOW, 0.8 * fade), FULL);
      g.billboard(Gfx.add(Gfx.GLOW), end, 1.6 * (1 - t * 0.4), 0, Gfx.argb(BOLT_YELLOW, 0.9 * fade), FULL);
      g.billboard(Gfx.add(Gfx.SPARK), end, 1.8, time * 0.3, Gfx.argb(BOLT_WHITE, fade), FULL);
    }
  }

  public static final class LightningBlink extends FxEffect {
    private final double len;
    private final int seed;

    public LightningBlink(FxPayload p) {
      super(p, 14);
      this.len = Math.max(0.5, p.param());
      this.seed = (int) (p.x() * 29 + p.z() * 11);
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), time = time(pt);
      final double fade = 1 - smooth((t - 0.3) / 0.7);
      Vec3 a = pos.add(0, 0.9, 0);
      Vec3 b = a.add(dir.scale(len));
      float rep = (float) (len * 0.5);

      for (int k = 0; k < 3; k++) {
        List<Vec3> pts = bolt(a, dir, len, seed + k * 19 + (int) (time * 0.6) * 5, 0.45);
        g.ribbon(Gfx.add(Gfx.BOLT), pts, q -> 0.5, q -> 0.5 * fade, rep, 0f, BOLT_BLUE, FULL);
        g.ribbon(Gfx.add(Gfx.BOLT), pts, q -> 0.22, q -> fade, rep, 0f, k == 0 ? BOLT_WHITE : BOLT_YELLOW, FULL);
      }
      for (Vec3 e : new Vec3[] { a, b }) {
        g.billboard(Gfx.add(Gfx.GLOW), e, 3.2 * (1 - t * 0.5), 0, Gfx.argb(BOLT_YELLOW, 0.9 * fade), FULL);
        g.billboard(Gfx.add(Gfx.SPARK), e, 2.6 * (1 - t * 0.3), time * 0.3, Gfx.argb(BOLT_WHITE, fade), FULL);
        double r = 2.2 * ease(t / 0.7);
        g.band(Gfx.add(Gfx.RING), e.add(0, -0.85, 0), Math.max(0, r - 0.8), r, 28, 4f, 0f, BOLT_YELLOW,
            0.8 * fade, 0.8 * fade, FULL);
      }
    }
  }

  public static final class Flash extends FxEffect {
    private final double len;

    public Flash(FxPayload p) {
      super(p, 16);
      this.len = p.param() > 0.5f ? p.param() : 9.0;
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), time = time(pt);
      double ext = ease(t / 0.35);
      final double fade = 1 - smooth((t - 0.3) / 0.7);
      final double skip = 1.3;
      Vec3 o = pos.add(dir.scale(skip));
      double L = (len - skip) * ext;
      if (L < 0.3)
        return;

      g.tube(Gfx.add(Gfx.CLOUD), o, dir, L, q -> 0.1 + 1.5 * q, q -> 0.12 * fade * (1 - q * 0.5), 16, 8,
          time * 0.1, 0, 2f, 2f, (float) (-time * 0.1), LIGHT_GOLD, FULL);
      g.tube(Gfx.add(Gfx.STREAK), o, dir, L, q -> 0.04 + 0.6 * q, q -> 0.4 * fade * Math.min(1, q * 6), 12, 10,
          time * 0.2, 1.0, 2f, 3f, (float) (-time * 0.5), LIGHT_WHITE, FULL);

      Vec3[] f = Gfx.frame(dir);
      for (int i = 0; i < 8; i++) {
        double a = i * Math.PI * 2 / 8 + hash(i) * 0.4;
        double spread = 0.3 * (0.5 + hash(i + 3));
        Vec3 d = dir.add(f[0].scale(Math.cos(a) * spread)).add(f[1].scale(Math.sin(a) * spread)).normalize();
        double l = L * (0.6 + 0.4 * hash(i + 9));
        g.ribbon(Gfx.add(Gfx.STREAK), List.of(o, o.add(d.scale(l * 0.5)), o.add(d.scale(l))),
            q -> 0.1 * (1 - q * 0.7), q -> 0.55 * fade * (1 - q * 0.6), 1f, 0f,
            i % 2 == 0 ? LIGHT_WHITE : LIGHT_GOLD, FULL);
      }
      for (int i = 0; i < 10; i++) {
        double s = frac(hash(i + 100) + time * 0.08);
        double r = 0.1 + 1.4 * s;
        Vec3 p = o.add(dir.scale(s * L)).add(f[0].scale((hash(i + 110) - 0.5) * 2 * r))
            .add(f[1].scale((hash(i + 120) - 0.5) * 2 * r));
        g.billboard(Gfx.add(Gfx.GLOW), p, 0.2 + 0.15 * hash(i + 7), 0, Gfx.argb(LIGHT_GOLD, 0.6 * fade), FULL);
      }
      g.billboard(Gfx.add(Gfx.GLOW), o, 0.9 * (1 - t * 0.5) + 0.2, 0, Gfx.argb(LIGHT_WHITE, 0.35 * fade), FULL);
      g.billboard(Gfx.add(Gfx.SPARK), o, 1.1 * (1 - t * 0.4), time * 0.1, Gfx.argb(LIGHT_GOLD, 0.45 * fade), FULL);
      if (ext > 0.9)
        g.billboard(Gfx.add(Gfx.GLOW), pos.add(dir.scale(len)), 1.8, 0, Gfx.argb(LIGHT_GOLD, 0.3 * fade), FULL);
    }
  }

  public static final class ShadowVeil extends FxEffect {
    private final double radius;

    public ShadowVeil(FxPayload p) {
      super(p, 40);
      this.radius = p.param() > 0.5f ? p.param() : 6.0;
    }

    @Override
    public void render(Gfx g, float pt) {
      double t = prog(pt), tt = time(pt);
      final double fade = 1 - smooth((t - 0.6) / 0.4);
      Vec3 c = anchor(pt).add(0, 0.05, 0);

      double half = radius * 0.6 * ease(t / 0.3);
      g.flat(Gfx.add(Gfx.RUNE), c, half, tt * 0.08, Gfx.argb(SHADOW_VIOLET, 0.9 * fade), FULL);
      g.flat(Gfx.add(Gfx.RUNE), c.add(0, 0.01, 0), half * 0.6, -tt * 0.14, Gfx.argb(LIGHT_GOLD, 0.7 * fade), FULL);
      double r = radius * ease(t / 0.6);
      g.band(Gfx.add(Gfx.RING), c.add(0, 0.1, 0), Math.max(0, r - 1.2), r + 0.2, 44, 5f, (float) (tt * 0.05),
          SHADOW_VIOLET, 0.7 * fade, 0.7 * fade, FULL);

      double H = 2.6 * ease(t / 0.35);
      if (H > 0.2) {
        g.tube(Gfx.alpha(Gfx.CLOUD), c, UP, H, q -> 0.9 + 0.4 * Math.sin(q * 5 - tt * 0.4),
            q -> 0.7 * fade * Math.sin(Math.PI * Math.min(1, q * 1.05)), 16, 10, tt * 0.1, 1.5, 3f, 2f,
            (float) (-tt * 0.15), SHADOW_DARK, FULL);
        for (int h = 0; h < 2; h++) {
          List<Vec3> pts = helix(c, UP, H, 32, 3, tt * 0.35 + h * Math.PI, q -> 0.8 + 0.2 * Math.sin(q * 6 - tt * 0.3));
          g.ribbon(Gfx.add(Gfx.STREAK), pts, q -> 0.2, q -> 0.9 * fade * Math.min(1, q * 6), 4f,
              (float) (-tt * 0.4), h == 0 ? SHADOW_VIOLET : LIGHT_GOLD, FULL);
        }
      }
      for (int i = 0; i < 20; i++) {
        double a = hash(i) * Math.PI * 2 + tt * 0.1;
        double rr = 0.5 + (radius - 1) * ease(t / 0.7) * hash(i + 3);
        double y = frac(hash(i + 11) + tt * 0.03) * 2.8;
        g.billboard(Gfx.add(Gfx.GLOW), c.add(Math.cos(a) * rr, y, Math.sin(a) * rr), 0.15 + 0.2 * hash(i + 8), 0,
            Gfx.argb(i % 2 == 0 ? LIGHT_GOLD : SHADOW_VIOLET, 0.9 * fade), FULL);
      }
    }
  }

  public static final class Unlock extends FxEffect {
    private static final int BUILD = 40;
    private final int idx;
    private final boolean lost;

    public Unlock(FxPayload p) {
      super(p, 58);
      this.idx = Math.floorMod(Math.round(Math.abs(p.param())) - 1, Power.values().length);
      this.lost = p.param() < 0;
    }

    @Override
    public void render(Gfx g, float pt) {
      final double tt = time(pt);
      Vec3 c = anchor(pt);
      Vec3 floor = c.add(0, 0.06, 0);
      int raw = Power.byIndex(idx).color;
      if (lost) {
        renderLost(g, tt, c, floor, raw);
        return;
      }
      final int base = lost ? Gfx.mul(raw, 0.5) : raw;
      final int light = lost ? 0x9A9AA0 : tint(raw, 0.55);
      double dirS = lost ? -1 : 1;

      if (tt < BUILD) {
        final double b = tt / BUILD;
        final double in = ease(tt / 8);
        double conv = lost ? smooth(b) : 1 - smooth(b);

        g.flat(Gfx.add(Gfx.RUNE), floor, 1.0 + 1.4 * conv, tt * 0.15 * dirS, Gfx.argb(base, 0.9 * in), FULL);
        g.flat(Gfx.add(Gfx.RUNE), floor.add(0, 0.01, 0), 0.7 + 0.9 * conv, -tt * 0.22 * dirS,
            Gfx.argb(light, 0.7 * in), FULL);
        rings(g, floor, b, lost, 2.8, light, 0.8 * in);

        g.tube(Gfx.add(Gfx.STREAK), floor, UP, 3.4 * ease(b * 2), q -> (0.35 + 0.35 * b) * (1 - q * 0.4),
            q -> 0.55 * in * (1 - q * 0.5), 14, 10, tt * 0.2, 1.5, 3f, 2f, (float) (-tt * 0.4), light, FULL);
        g.billboard(Gfx.add(Gfx.GLOW), c.add(0, 1, 0), 0.8 + 1.4 * b, 0, Gfx.argb(base, 0.5 * in), FULL);

        accent(g, c, tt, b, base, light);
      } else {
        double k = (tt - BUILD) / 18.0;
        final double inv = 1 - clamp01(k);
        double e = ease(k);
        Vec3 ctr = c.add(0, 1, 0);

        g.billboard(Gfx.add(Gfx.GLOW), ctr, 1.5 + 8 * e, 0, Gfx.argb(lost ? 0x777777 : 0xFFFFFF, inv), FULL);
        if (!lost)
          g.billboard(Gfx.add(Gfx.SPARK), ctr, 2 + 5 * e, tt * 0.2, Gfx.argb(light, inv), FULL);
        g.band(Gfx.add(Gfx.RING), floor.add(0, 0.1, 0), Math.max(0, 4.5 * e - 1.3), 4.5 * e + 0.2, 48, 6f, 0f,
            base, 0.9 * inv, 0.9 * inv, FULL);
        double e2 = ease(k - 0.15);
        if (e2 > 0)
          g.band(Gfx.add(Gfx.RING), floor.add(0, 0.14, 0), Math.max(0, 4.5 * e2 - 1.0), 4.5 * e2, 48, 6f, 0f,
              light, 0.7 * inv, 0.7 * inv, FULL);
        g.tube(Gfx.add(Gfx.STREAK), floor, UP, 4.5, q -> 0.7 * (1 - q * 0.6), q -> inv * (1 - q), 12, 8,
            tt * 0.3, 1.0, 2f, 2f, (float) (-tt * 0.6), light, FULL);

        for (int i = 0; i < 12; i++) {
          double a = i * Math.PI * 2 / 12 + hash(i) * 0.3;
          double yv = lost ? -0.1 : (hash(i + 5) - 0.2) * 0.8;
          Vec3 d = new Vec3(Math.cos(a), yv, Math.sin(a)).normalize();
          double d1 = 4.2 * e, d0 = Math.max(0, d1 - 2.0);
          g.ribbon(Gfx.add(Gfx.STREAK),
              List.of(ctr.add(d.scale(d0)), ctr.add(d.scale((d0 + d1) / 2)), ctr.add(d.scale(d1))),
              q -> 0.12, q -> inv * q, 1f, 0f, i % 2 == 0 ? light : base, FULL);
        }
      }
    }

    private void renderLost(Gfx g, final double tt, Vec3 c, Vec3 floor, int raw) {
      final int ash = 0x8A8A90, red = 0xA01830, dark = 0x1A1418;
      Vec3 ctr = c.add(0, 1, 0);

      if (tt < BUILD) {
        final double b = tt / BUILD;
        final double in = ease(tt / 6);
        final double flick = 0.55 + 0.45 * Math.abs(Math.sin(tt * 1.3));
        final double ext = Math.min(1, b * 2.5);

        g.flat(Gfx.add(Gfx.RUNE), floor, 2.6 * (1 - 0.45 * b), -tt * 0.2,
            Gfx.argb(mix(raw, ash, b), 0.9 * in * flick), FULL);
        g.flat(Gfx.add(Gfx.RUNE), floor.add(0, 0.01, 0), 1.8 * (1 - 0.45 * b), tt * 0.3,
            Gfx.argb(red, 0.6 * in * flick), FULL);

        for (int i = 0; i < 6; i++) {
          double a0 = i * Math.PI / 3 + hash(i) * 0.5;
          List<Vec3> pts = new ArrayList<>();
          for (int j = 0; j <= 6; j++) {
            double s = j / 6.0 * ext;
            double aa = a0 + (hash(i * 7 + j) - 0.5) * 0.5 * s;
            double rr = 0.2 + 3.0 * s;
            pts.add(floor.add(Math.cos(aa) * rr, 0.03, Math.sin(aa) * rr));
          }
          g.ribbon(Gfx.add(Gfx.STREAK), pts, q -> 0.09, q -> 0.9 * in * (1 - q * 0.5), 1f, 0f,
              i % 2 == 0 ? red : ash, FULL);
        }

        rings(g, floor, b, false, 2.8, ash, 0.6 * in);

        g.tube(Gfx.alpha(Gfx.CLOUD), floor, UP, 2.6, q -> 0.9 * (1 - 0.3 * q) + 0.2,
            q -> 0.45 * in * Math.sin(Math.PI * Math.min(1, q * 1.05)), 14, 8, -tt * 0.15, -1.0, 2f, 2f,
            (float) (tt * 0.08), dark, FULL);

        for (int i = 0; i < 14; i++) {
          double s = frac(hash(i) + tt * 0.03 * (0.7 + hash(i + 40)));
          double a = hash(i + 9) * Math.PI * 2 + tt * 0.05;
          double r = (0.4 + 0.8 * hash(i + 3)) * (1 + s);
          g.billboard(Gfx.add(Gfx.GLOW), c.add(Math.cos(a) * r, s * 3.2, Math.sin(a) * r),
              0.3 * (1 - 0.5 * s) + 0.1, 0, Gfx.argb(mix(raw, ash, s), 0.9 * (1 - s) * in), FULL);
        }
        g.billboard(Gfx.add(Gfx.GLOW), ctr, 1.6 * (1 - 0.6 * b), 0,
            Gfx.argb(mix(raw, ash, b), 0.5 * in * flick), FULL);
      } else {
        double k = (tt - BUILD) / 18.0;
        final double inv = 1 - clamp01(k);
        double e = ease(k);

        g.billboard(Gfx.alpha(Gfx.GLOW), ctr, 1.5 + 5 * e, 0, Gfx.argb(red, 0.8 * inv), FULL);
        g.sphere(Gfx.alpha(Gfx.WHITE), ctr, 0.9 * (1 - e) + 0.05, -Math.PI / 2, Math.PI / 2, 8, 14, 0f, 0f, 0f,
            q -> 0.97, 0x000000, FULL);

        g.band(Gfx.add(Gfx.RING), floor.add(0, 0.1, 0), Math.max(0, 3.8 * e - 1.2), 3.8 * e + 0.1, 44, 5f, 0f,
            ash, 0.7 * inv, 0.7 * inv, FULL);
        double e2 = ease(k - 0.15);
        if (e2 > 0)
          g.band(Gfx.add(Gfx.RING), floor.add(0, 0.14, 0), Math.max(0, 3.8 * e2 - 0.9), 3.8 * e2, 44, 5f, 0f,
              red, 0.6 * inv, 0.6 * inv, FULL);

        for (int i = 0; i < 8; i++) {
          double a = i * Math.PI * 2 / 8 + hash(i);
          double r = 0.3 + 2.0 * e * (0.5 + 0.5 * hash(i + 4));
          g.billboard(Gfx.alpha(Gfx.CLOUD), ctr.add(Math.cos(a) * r, -0.2 + 0.3 * (i % 3), Math.sin(a) * r),
              1.0 + 2.2 * e, a, Gfx.argb(0x222222, 0.55 * inv), FULL);
        }

        for (int i = 0; i < 12; i++) {
          double a = i * Math.PI * 2 / 12 + hash(i) * 0.4;
          double d = 0.5 + 2.2 * e * (0.5 + 0.5 * hash(i + 6));
          double y = 1.6 - 1.6 * k * k * (0.6 + 0.6 * hash(i + 2));
          g.billboard(Gfx.add(Gfx.SPARK), c.add(Math.cos(a) * d, Math.max(0.05, y), Math.sin(a) * d),
              0.3, tt * 0.2 + i, Gfx.argb(ash, 0.9 * inv), FULL);
        }
      }
    }

    private void accent(Gfx g, Vec3 c, final double tt, double b, int base, int light) {
      switch (idx) {
        case 0 -> {
          g.tube(Gfx.add(Gfx.STREAK), c, UP, 3.0 * ease(b * 2),
              q -> (0.5 + 0.2 * Math.sin(q * 10 - tt)) * (1 - q * 0.5), q -> 0.8 * (1 - q), 12, 10,
              tt * 0.25, -1.2, 2f, 2.5f, (float) (-tt * 0.4), base, FULL);
          for (int i = 0; i < 10; i++) {
            double s = frac(hash(i) + tt * 0.04);
            double a = hash(i + 9) * Math.PI * 2 + tt * 0.1;
            double r = 0.3 + 1.4 * (1 - b) * hash(i + 3);
            g.billboard(Gfx.add(Gfx.GLOW), c.add(Math.cos(a) * r, s * 3, Math.sin(a) * r),
                0.3 + 0.3 * hash(i + 7), 0, Gfx.argb(i % 2 == 0 ? light : base, 0.9 * (1 - s)), FULL);
          }
        }
        case 1 -> {
          for (int h = 0; h < 2; h++) {
            List<Vec3> pts = helix(c, UP, 3.0, 32, 3, tt * 0.4 + h * Math.PI,
                q -> 0.9 + 0.3 * Math.sin(q * 6 - tt * 0.3));
            g.ribbon(Gfx.add(Gfx.STREAK), pts, q -> 0.22, q -> 0.9 * Math.min(1, q * 6), 4f,
                (float) (-tt * 0.4), h == 0 ? light : base, FULL);
          }
          for (int k = 0; k < 3; k++) {
            double s = frac(b * 1.5 + k / 3.0);
            double r = 1.0 + 0.3 * Math.sin(tt * 0.3 + k);
            g.band(Gfx.add(Gfx.RING), c.add(0, s * 3, 0), Math.max(0, r - 0.35), r, 32, 4f, 0f, light,
                0.7 * Math.sin(Math.PI * s), 0.7 * Math.sin(Math.PI * s), FULL);
          }
        }
        case 2 -> {
          for (int h = 0; h < 3; h++) {
            double sg = h % 2 == 0 ? 1 : -1;
            List<Vec3> pts = helix(c, UP, 3.2, 30, 2.5 * sg, tt * 0.6 * sg + h * 2.1, q -> 0.3 + 1.0 * q);
            g.ribbon(Gfx.add(Gfx.STREAK), pts, q -> 0.35, q -> 0.8 * Math.min(1, q * 5) * (1 - q * 0.4), 3f,
                (float) (-tt * 0.3), h == 1 ? base : 0xFFFFFF, FULL);
          }
          for (int i = 0; i < 6; i++) {
            double a = tt * 0.2 + i * Math.PI / 3;
            g.billboard(Gfx.alpha(Gfx.CLOUD), c.add(Math.cos(a) * 1.5, 0.4 + 0.4 * i, Math.sin(a) * 1.5), 0.9, a,
                Gfx.argb(0xEEEEEE, 0.35), FULL);
          }
        }
        case 3 -> {
          var rock = Gfx.solid(Gfx.STONE);
          double rad = lost ? lerp(1.0, 3.0, smooth(b)) : lerp(3.0, 1.0, smooth(b));
          for (int i = 0; i < 8; i++) {
            double a = i * Math.PI * 2 / 8 + tt * 0.12;
            double y = 0.4 + 0.5 * (i % 3) + 0.1 * Math.sin(tt * 0.2 + i);
            Vec3 pp = c.add(Math.cos(a) * rad, y, Math.sin(a) * rad);
            double sz = 0.13 + 0.1 * hash(i);
            g.box(rock, pp, sz, sz, sz, tt * 0.07 + i, tt * 0.05, 0xE0E0E0, 1.0, g.lightAt(pp));
          }
          g.band(Gfx.alpha(Gfx.CLOUD), c.add(0, 0.1, 0), 0.5, 2.2, 24, 5f, 0f, 0xB5A58C, 0.4 * (1 - b), 0, FULL);
        }
        case 4 -> {
          for (int h = 0; h < 2; h++) {
            List<Vec3> pts = helix(c, UP, 3.0, 32, 3.0, tt * 0.3 + h * Math.PI,
                q -> 0.7 + 0.2 * Math.sin(q * 8 + tt * 0.2));
            g.ribbon(Gfx.alpha(Gfx.VINE), pts, q -> 0.22, q -> 0.95 * Math.min(1, q * 6), 6f, 0f,
                h == 0 ? light : base, FULL);
          }
          for (int i = 0; i < 12; i++) {
            double a = hash(i) * Math.PI * 2 + tt * 0.1;
            double r = 0.8 + 0.8 * hash(i + 3);
            double y = frac(hash(i + 5) + tt * 0.025) * 3.0;
            double edge = Math.sin(Math.PI * y / 3.0);
            g.billboard(Gfx.alpha(Gfx.LEAF), c.add(Math.cos(a) * r, y, Math.sin(a) * r), 0.35, tt * 0.2 + i,
                Gfx.argb(i % 2 == 0 ? base : light, edge), FULL);
          }
        }
        case 6 -> {
          for (int i = 0; i < 10; i++) {
            double a = tt * 0.12 + i * Math.PI * 2 / 10;
            double r = lerp(2.6, 1.0, smooth(b));
            double y = 0.3 + frac(hash(i) + tt * 0.02) * 2.6;
            g.billboard(Gfx.add(Gfx.CRYSTAL), c.add(Math.cos(a) * r, y, Math.sin(a) * r), 0.45, tt * 0.1 + i,
                Gfx.argb(i % 2 == 0 ? light : base, 0.95), FULL);
          }
        }
        case 7 -> {
          for (int k = 0; k < 3; k++) {
            double a = k * Math.PI * 2 / 3 + tt * 0.1;
            Vec3 from = c.add(Math.cos(a) * 1.4, 3.2, Math.sin(a) * 1.4);
            Vec3 d = new Vec3(-Math.cos(a) * 0.35, -1, -Math.sin(a) * 0.35);
            g.ribbon(Gfx.add(Gfx.BOLT), bolt(from, d, 3.2, k * 17 + (int) (tt * 0.5) * 5, 0.25), q -> 0.3, q -> 0.9,
                3f, 0f, light, FULL);
          }
        }
        case 8 -> {
          for (int h = 0; h < 2; h++) {
            List<Vec3> pts = helix(c, UP, 3.0, 32, 3, tt * 0.35 + h * Math.PI,
                q -> 0.8 + 0.2 * Math.sin(q * 6 - tt * 0.3));
            g.ribbon(Gfx.alpha(Gfx.CLOUD), pts, q -> 0.5, q -> 0.7 * Math.min(1, q * 6), 3f, 0f,
                h == 0 ? SHADOW_DARK : base, FULL);
          }
          for (int i = 0; i < 10; i++) {
            double a = hash(i) * Math.PI * 2 + tt * 0.1;
            g.billboard(Gfx.add(Gfx.GLOW),
                c.add(Math.cos(a) * 1.1, frac(hash(i + 5) + tt * 0.03) * 3, Math.sin(a) * 1.1),
                0.35, 0, Gfx.argb(LIGHT_GOLD, 0.9), FULL);
          }
        }
        default -> {
          for (int k = 0; k < 3; k++) {
            double rot = tt * (0.12 + 0.05 * k) * (k % 2 == 0 ? 1 : -1);
            g.flat(Gfx.add(Gfx.RUNE), c.add(0, 0.3 + k * 1.0, 0), 1.5 - 0.3 * k, rot,
                Gfx.argb(k == 1 ? light : base, 0.8 * ease(tt / 10)), FULL);
          }
          for (int i = 0; i < 6; i++) {
            double a = tt * 0.18 + i * Math.PI / 3;
            double r = 1.2 + 0.3 * Math.sin(tt * 0.2 + i);
            g.billboard(Gfx.add(Gfx.SPARK), c.add(Math.cos(a) * r, 0.5 + 0.4 * i, Math.sin(a) * r), 0.4,
                tt * 0.15, Gfx.argb(light, 0.9), FULL);
          }
        }
      }
    }
  }

  public static final class AllPowers extends FxEffect {
    private static final int BUILD = 50;

    public AllPowers(FxPayload p) {
      super(p, BUILD + 44);
    }

    @Override
    public void render(Gfx g, float pt) {
      final double tt = time(pt);
      Vec3 c = anchor(pt);
      Vec3 floor = c.add(0, 0.06, 0);
      Power[] all = Power.values();
      int n = all.length;

      if (tt < BUILD) {
        final double b = tt / BUILD;
        final double in = ease(tt / 10);
        Vec3 ctr = c.add(0, 1.2, 0);
        int cyc = all[(int) (tt / 5) % n].color;

        g.flat(Gfx.add(Gfx.RUNE), floor, 1.6 + 1.6 * (1 - smooth(b)), tt * 0.1, Gfx.argb(cyc, 0.9 * in), FULL);
        g.flat(Gfx.add(Gfx.RUNE), floor.add(0, 0.01, 0), 1.0 + 1.0 * (1 - smooth(b)), -tt * 0.16,
            Gfx.argb(0xFFFFFF, 0.6 * in), FULL);

        for (int j = 0; j < n; j++) {
          int col = all[j].color;
          double ang = tt * 0.14 + j * Math.PI * 2 / n;
          double r = lerp(3.4, 0.9, smooth(b));
          Vec3 bp = c.add(Math.cos(ang) * r, 0, Math.sin(ang) * r);
          double h = (1.8 + 1.6 * b) * in;
          Vec3 top = bp.add(0, h, 0);

          g.tube(Gfx.add(Gfx.STREAK), bp, UP, h, q -> 0.2 * (1 - q * 0.5), q -> 0.9 * (1 - q * 0.3), 8, 8,
              tt * 0.2, 1.0, 2f, 2f, (float) (-tt * 0.5), col, FULL);
          g.billboard(Gfx.add(Gfx.GLOW), top, 0.7, 0, Gfx.argb(tint(col, 0.4), 0.9 * in), FULL);
          g.ribbon(Gfx.add(Gfx.STREAK), List.of(top, top.lerp(ctr, 0.5).add(0, 0.3, 0), ctr), q -> 0.12,
              q -> 0.8 * b * (1 - q * 0.3), 2f, (float) (-tt * 0.5), col, FULL);

          double s = frac(b * 1.2 + j / (double) n);
          double rr = 3.8 * (1 - s) + 0.3;
          double a = 0.7 * Math.sin(Math.PI * s) * in;
          g.band(Gfx.add(Gfx.RING), floor.add(0, 0.1 + 0.02 * j, 0), Math.max(0, rr - 0.5), rr + 0.1, 40, 4f, 0f,
              col, a, a, FULL);
        }
        g.billboard(Gfx.add(Gfx.GLOW), ctr, 0.8 + 3.2 * b, 0, Gfx.argb(0xFFFFFF, 0.6 * in), FULL);
        g.billboard(Gfx.add(Gfx.SPARK), ctr, 0.6 + 1.6 * b, tt * 0.15, Gfx.argb(0xFFF3A0, 0.8 * in), FULL);
      } else {
        double fk = (tt - BUILD) / 44.0;
        final double inv = 1 - clamp01(fk);
        double e = ease(fk);
        Vec3 ctr = c.add(0, 1, 0);

        g.billboard(Gfx.add(Gfx.GLOW), ctr, 3 + 14 * e, 0, Gfx.argb(0xFFFFFF, inv), FULL);
        g.billboard(Gfx.add(Gfx.SPARK), ctr, 4 + 8 * e, tt * 0.15, Gfx.argb(0xFFF3A0, inv), FULL);
        g.tube(Gfx.add(Gfx.STREAK), floor, UP, 9 * ease(fk * 2),
            q -> 0.9 * (1 - q * 0.7) * (1 + 0.1 * Math.sin(q * 9 - tt)), q -> 0.8 * inv * (1 - q * 0.4), 16, 12,
            tt * 0.3, 1.5, 3f, 2f, (float) (-tt * 0.8), 0xFFFFFF, FULL);

        for (int j = 0; j < n; j++) {
          int col = all[j].color;
          double kj = fk - j * 0.05;
          if (kj > 0) {
            double r = 7.5 * ease(kj);
            double a = 0.9 * (1 - clamp01(kj));
            g.band(Gfx.add(Gfx.RING), floor.add(0, 0.1 + 0.04 * j, 0), Math.max(0, r - 1.2), r + 0.2, 56, 6f,
                0f, col, a, a, FULL);
          }
          double ang = j * Math.PI * 2 / n + tt * 0.05;
          double dist = 2.2 * e;
          g.tube(Gfx.add(Gfx.STREAK), c.add(Math.cos(ang) * dist, 0, Math.sin(ang) * dist), UP,
              5 * ease(fk * 2), q -> 0.3 * (1 - q * 0.6), q -> 0.85 * inv * (1 - q * 0.3), 8, 8, tt * 0.2, 1.0,
              2f, 2f, (float) (-tt * 0.6), col, FULL);

          double oa = tt * 0.2 + j * Math.PI * 2 / n;
          g.billboard(Gfx.add(Gfx.GLOW), c.add(Math.cos(oa) * 1.1, 2.5 + 0.1 * Math.sin(tt * 0.3 + j),
              Math.sin(oa) * 1.1), 0.6, 0, Gfx.argb(col, 1 - smooth((fk - 0.6) / 0.4)), FULL);
        }

        for (int i = 0; i < 18; i++) {
          double a = i * Math.PI * 2 / 18 + hash(i) * 0.2;
          double yv = (hash(i + 5) - 0.2) * 0.9;
          Vec3 d = new Vec3(Math.cos(a), yv, Math.sin(a)).normalize();
          double d1 = 6 * e, d0 = Math.max(0, d1 - 3);
          g.ribbon(Gfx.add(Gfx.STREAK),
              List.of(ctr.add(d.scale(d0)), ctr.add(d.scale((d0 + d1) / 2)), ctr.add(d.scale(d1))),
              q -> 0.14, q -> inv * q, 1f, 0f, all[i % n].color, FULL);
        }
      }
    }
  }

  public static final class Ritual extends FxEffect {
    private static final int BUILD = 100;
    private final int idx;
    private final boolean success;

    public Ritual(FxPayload p) {
      super(p, BUILD + 24);
      int v = Math.round(p.param());
      this.success = v < 10;
      this.idx = v % 10;
    }

    @Override
    public void render(Gfx g, float pt) {
      final double tt = time(pt);
      Vec3 floor = pos.add(0, 0.06, 0);
      Vec3 ctr = pos.add(0, 1.0, 0);
      final int base = Power.byIndex(idx).color;
      final int light = tint(base, 0.55);

      if (tt < BUILD) {
        final double b = tt / BUILD;
        final double in = ease(tt / 12);

        g.flat(Gfx.add(Gfx.RUNE), floor, 3.2, tt * 0.05, Gfx.argb(base, 0.9 * in), FULL);
        g.flat(Gfx.add(Gfx.RUNE), floor.add(0, 0.01, 0), 2.2, -tt * 0.09, Gfx.argb(light, 0.75 * in), FULL);
        g.flat(Gfx.add(Gfx.RUNE), floor.add(0, 0.02, 0), 1.3, tt * 0.16, Gfx.argb(0xFFFFFF, 0.7 * b * in), FULL);
        rings(g, floor, b * 2.5, false, 3.4, light, 0.8 * in);

        g.tube(Gfx.add(Gfx.CLOUD), floor, UP, 3.4, q -> (2.0 - 1.1 * b) * (0.45 + 0.55 * q),
            q -> 0.28 * in * Math.sin(Math.PI * Math.min(1, q * 1.05)), 16, 10, tt * 0.12, 2.0, 3f, 2f,
            (float) (-tt * 0.15), base, FULL);

        for (int h = 0; h < 2; h++) {
          List<Vec3> pts = helix(floor, UP, 3.0, 36, 3, tt * (0.25 + 0.4 * b) + h * Math.PI,
              q -> (1.8 - 1.0 * b) * (1 - 0.3 * q));
          g.ribbon(Gfx.add(Gfx.STREAK), pts, q -> 0.26, q -> 0.9 * in * Math.min(1, q * 6), 4f,
              (float) (-tt * 0.5), h == 0 ? base : light, FULL);
        }

        for (int n = 0; n < 14; n++) {
          double s0 = frac(hash(n) + tt * 0.03 * (0.8 + hash(n + 40)) * (1 + b));
          double baseA = hash(n + 80) * Math.PI * 2, ph = hash(n + 120) * 6;
          List<Vec3> pts = new ArrayList<>();
          for (int j = 0; j < 8; j++) {
            double s = Math.max(0, s0 - j * 0.03);
            double ang = baseA + s * 2.6 + tt * 0.05;
            double r = 0.3 + 3.6 * Math.pow(1 - s, 1.4);
            pts.add(floor.add(Math.cos(ang) * r, 0.2 + Math.abs(Math.sin(ph + s * 4)) * 0.9 * (1 - s),
                Math.sin(ang) * r));
          }
          final double head = Math.min(1, s0 * 6) * in;
          g.ribbon(Gfx.add(Gfx.STREAK), pts, q -> 0.12 * (1 - 0.7 * q), q -> 0.9 * (1 - q) * head, 2f, 0f,
              n % 2 == 0 ? base : light, FULL);
        }

        g.sphere(Gfx.alpha(Gfx.WHITE), ctr, (0.3 + 0.5 * b) * in, -Math.PI / 2, Math.PI / 2, 8, 14, 0f, 0f, 0f,
            q -> 0.97, 0x000000, FULL);
        double halo = (1.8 + 0.4 * Math.sin(tt * 0.5)) * (0.6 + 0.8 * b);
        g.billboard(Gfx.add(Gfx.GLOW), ctr, halo, 0, Gfx.argb(base, 0.7 * in), FULL);
        g.billboard(Gfx.add(Gfx.GLOW), ctr, halo * 0.5, 0, Gfx.argb(0xFFFFFF, 0.4 * b * in), FULL);
      } else {
        double fk = (tt - BUILD) / 24.0;
        final double inv = 1 - clamp01(fk);
        double e = ease(fk);

        if (success) {
          g.billboard(Gfx.add(Gfx.GLOW), ctr, 2 + 10 * e, 0, Gfx.argb(0xFFFFFF, inv), FULL);
          g.billboard(Gfx.add(Gfx.SPARK), ctr, 3 + 6 * e, tt * 0.2, Gfx.argb(light, inv), FULL);
          g.flat(Gfx.add(Gfx.RUNE), floor, 3.2, tt * 0.05, Gfx.argb(base, 0.9 * inv), FULL);
          g.band(Gfx.add(Gfx.RING), floor.add(0, 0.1, 0), Math.max(0, 5 * e - 1.4), 5 * e + 0.2, 48, 6f, 0f,
              base, 0.9 * inv, 0.9 * inv, FULL);
          double e2 = ease(fk - 0.12);
          if (e2 > 0)
            g.band(Gfx.add(Gfx.RING), floor.add(0, 0.14, 0), Math.max(0, 5 * e2 - 1.0), 5 * e2, 48, 6f, 0f,
                light, 0.7 * inv, 0.7 * inv, FULL);
          g.tube(Gfx.add(Gfx.STREAK), floor, UP, 6 * ease(fk * 2), q -> 0.8 * (1 - q * 0.6),
              q -> 0.9 * inv * (1 - q * 0.4), 14, 10, tt * 0.3, 1.0, 2f, 2f, (float) (-tt * 0.7), light, FULL);
          for (int i = 0; i < 14; i++) {
            double a = i * Math.PI * 2 / 14 + hash(i) * 0.3;
            Vec3 d = new Vec3(Math.cos(a), (hash(i + 5) - 0.3) * 0.8, Math.sin(a)).normalize();
            double d1 = 4.5 * e, d0 = Math.max(0, d1 - 2.2);
            g.ribbon(Gfx.add(Gfx.STREAK),
                List.of(ctr.add(d.scale(d0)), ctr.add(d.scale((d0 + d1) / 2)), ctr.add(d.scale(d1))),
                q -> 0.12, q -> inv * q, 1f, 0f, i % 2 == 0 ? 0xFFFFFF : light, FULL);
          }
          g.sphere(Gfx.alpha(Gfx.WHITE), ctr, 0.8 * (1 - ease(Math.min(1, fk * 3))), -Math.PI / 2, Math.PI / 2, 8,
              14, 0f, 0f, 0f, q -> 0.97, 0x000000, FULL);
        } else {
          g.flat(Gfx.add(Gfx.RUNE), floor, 3.2, tt * 0.05,
              Gfx.argb(0x555555, 0.8 * inv * (0.5 + 0.5 * Math.sin(tt * 2.5))), FULL);
          g.billboard(Gfx.add(Gfx.GLOW), ctr, 2.2 * (1 - e) + 0.3, 0, Gfx.argb(0x802020, inv), FULL);
          g.band(Gfx.add(Gfx.RING), floor.add(0, 0.1, 0), Math.max(0, 3.5 * e - 1.2), 3.5 * e, 40, 5f, 0f,
              0x666666, 0.7 * inv, 0.7 * inv, FULL);
          for (int i = 0; i < 8; i++) {
            double a = i * Math.PI * 2 / 8 + hash(i);
            double r = 0.3 + 2.2 * e * (0.5 + 0.5 * hash(i + 4));
            g.billboard(Gfx.alpha(Gfx.CLOUD), ctr.add(Math.cos(a) * r, 0.2 * i % 1.2 - 0.3, Math.sin(a) * r),
                1.0 + 2.5 * e, a, Gfx.argb(0x2A2A2A, 0.55 * inv), FULL);
          }
          g.sphere(Gfx.alpha(Gfx.WHITE), ctr, 0.8 * (1 - e), -Math.PI / 2, Math.PI / 2, 8, 14, 0f, 0f, 0f,
              q -> 0.97, 0x000000, FULL);
        }
      }
    }
  }

  public static void drawMarker(Gfx g, Vec3 p, boolean charged, double time) {
    Vec3 c = p.add(0, 0.06, 0);
    double half = charged ? 1.25 : 0.85;
    g.flat(Gfx.add(Gfx.RUNE), c, half, time * (charged ? 0.18 : 0.08), Gfx.argb(PSY_RED, charged ? 0.95 : 0.6), FULL);
    if (charged) {
      g.flat(Gfx.add(Gfx.RUNE), c.add(0, 0.01, 0), half * 0.6, -time * 0.25, Gfx.argb(PSY_VIOLET, 0.8), FULL);
      g.tube(Gfx.add(Gfx.STREAK), c, new Vec3(0, 1, 0), 1.6, q -> 0.5 * (1 - q * 0.4), q -> 0.5 * (1 - q), 12, 6,
          time * 0.2, 1.0, 2f, 2f, (float) (-time * 0.1), PSY_PINK, FULL);
      g.billboard(Gfx.add(Gfx.SPARK), c.add(0, 0.5, 0), 0.9, time * 0.15, Gfx.argb(AIR_WHITE, 0.9), FULL);
    } else {
      g.billboard(Gfx.add(Gfx.GLOW), c.add(0, 0.3, 0), 0.9, 0, Gfx.argb(PSY_RED, 0.5), FULL);
    }
  }

  private static final Vec3 UPV = new Vec3(0, 1, 0);

  public static void drawPreview(Gfx g, FxManager.PreviewKind kind, Vec3 p, Vec3 d, boolean charged, double time) {
    switch (kind) {
      case HEX -> drawMarker(g, p, charged, time);
      case BLINK -> drawBlink(g, p, d, charged, time);
      case BRIDGE -> drawBridge(g, p, d, charged, time);
      case WALL -> drawWall(g, p, d, charged, time);
      case NOVA -> drawRadius(g, p, SpellShapes.FIRE_NOVA_RADIUS, FIRE_MID, time);
      case TIDE -> drawRadius(g, p, SpellShapes.TIDAL_RADIUS, WATER_LIGHT, time);
      case BLOOM -> drawRadius(g, p, SpellShapes.BLOOM_RADIUS, LEAF_LIGHT, time);
      case VEIL -> drawRadius(g, p, SpellShapes.VEIL_RADIUS, SHADOW_VIOLET, time);
      case AIR -> drawAir(g, p, d, time);
    }
  }

  private static void drawRadius(Gfx g, Vec3 center, double r, int rgb, double time) {
    double a = 0.3 + 0.08 * Math.sin(time * 0.25);
    g.band(Gfx.add(Gfx.RING), center.add(0, 0.08, 0), Math.max(0, r - 0.2), r, 64, 8f,
        (float) (time * 0.01), rgb, a, a, FULL);
  }

  private static List<Vec3> airPath;
  private static long airPathTick = -1;

  private static List<Vec3> simulateAir(Minecraft mc, Vec3 start, Vec3 look) {
    List<Vec3> out = new ArrayList<>();
    Vec3 h = new Vec3(look.x, 0, look.z);
    h = h.lengthSqr() > 1.0E-4 ? h.normalize().scale(0.55) : Vec3.ZERO;
    Vec3 m = look.scale(1.2).add(0, 0.7, 0);
    Vec3 p = start.add(0, 0.9, 0);

    for (int i = 0; i < 70; i++) {
      double my = Math.max((m.y - 0.08) * 0.98, -0.06) + (look.y > 0 ? look.y * 0.02 : 0);
      m = new Vec3(m.x + (h.x - m.x) * 0.15, my, m.z + (h.z - m.z) * 0.15);
      Vec3 next = p.add(m);
      BlockHitResult hit = mc.level.clip(new ClipContext(p, next,
          ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, mc.player));
      if (hit.getType() == HitResult.Type.BLOCK) {
        out.add(hit.getLocation().subtract(start));
        break;
      }
      p = next;
      out.add(p.subtract(start));
    }
    return out;
  }

  private static void drawAir(Gfx g, Vec3 start, Vec3 look, double time) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.level == null || mc.player == null)
      return;

    long now = mc.level.getGameTime();
    if (airPath == null || airPathTick != now) {
      airPath = simulateAir(mc, start, look);
      airPathTick = now;
    }
    if (airPath.isEmpty())
      return;

    g.flat(Gfx.add(Gfx.RUNE), start.add(0, 0.06, 0), 0.9, time * 0.1, Gfx.argb(AIR_BLUE, 0.6), FULL);

    int n = airPath.size();
    for (int i = 1; i < n; i += 2) {
      double k = i / (double) n;
      double pulse = 0.8 + 0.2 * Math.sin(time * 0.4 - i * 0.5);
      g.billboard(Gfx.add(Gfx.GLOW), start.add(airPath.get(i)), 0.22 * (1 - 0.4 * k), 0,
          Gfx.argb(i % 4 == 1 ? AIR_WHITE : AIR_BLUE, 0.8 * (1 - 0.6 * k) * pulse), FULL);
    }

    Vec3 end = start.add(airPath.get(n - 1));
    g.billboard(Gfx.add(Gfx.GLOW), end, 0.9, 0, Gfx.argb(AIR_BLUE, 0.6), FULL);
    g.billboard(Gfx.add(Gfx.SPARK), end, 0.7, time * 0.15, Gfx.argb(AIR_WHITE, 0.8), FULL);
  }

  private static void drawWall(Gfx g, Vec3 pos, Vec3 look, boolean charged, double time) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.level == null)
      return;
    final double a = charged ? 0.5 : 0.22;
    for (SpellShapes.WallPoint wp : SpellShapes.wallPoints(pos, look)) {
      BlockPos ground = WorldEffects.findGround(mc.level, BlockPos.containing(wp.pos()));
      if (ground == null)
        continue;
      final double pulse = 0.85 + 0.15 * Math.sin(time * 0.4 - Math.abs(wp.w()) * 0.6);
      Vec3 c = new Vec3(ground.getX() + 0.5, ground.getY() + 0.03, ground.getZ() + 0.5);
      g.flat(Gfx.add(Gfx.WHITE), c, 0.45, 0, Gfx.argb(ROCK_TINT, a * pulse), FULL);
      if (charged)
        g.tube(Gfx.add(Gfx.STREAK), c, UPV, SpellShapes.WALL_HEIGHT, q -> 0.3,
            q -> 0.22 * (1 - q * 0.5) * pulse, 8, 4, time * 0.1, 0, 1f, 1f, 0f, ROCK_TINT, FULL);
    }
  }

  private static void drawBlink(Gfx g, Vec3 dest, Vec3 delta, boolean charged, double time) {
    double a = charged ? 0.95 : 0.55;
    Vec3 floor = dest.add(0, 0.06, 0);
    g.flat(Gfx.add(Gfx.RUNE), floor, charged ? 1.0 : 0.75, time * (charged ? 0.2 : 0.08),
        Gfx.argb(BOLT_YELLOW, a), FULL);
    if (charged)
      g.flat(Gfx.add(Gfx.RUNE), floor.add(0, 0.01, 0), 0.6, -time * 0.3, Gfx.argb(BOLT_WHITE, 0.8), FULL);

    g.tube(Gfx.add(Gfx.STREAK), dest, UPV, 1.8, q -> 0.38 * (1 - q * 0.3),
        q -> (charged ? 0.4 : 0.22) * (1 - q * 0.5), 10, 6, time * 0.2, 1.0, 2f, 2f, (float) (-time * 0.1),
        BOLT_YELLOW, FULL);
    g.billboard(Gfx.add(Gfx.SPARK), dest.add(0, 0.9, 0), 0.7, time * 0.15,
        Gfx.argb(BOLT_WHITE, charged ? 0.8 : 0.4), FULL);

    if (charged) {
      Vec3 from = dest.subtract(delta).add(0, 0.9, 0);
      Vec3 to = dest.add(0, 0.9, 0);
      Vec3 seg = to.subtract(from);
      if (seg.length() > 0.5) {
        List<Vec3> pts = bolt(from, seg, seg.length(), (int) (time * 0.5) * 7, 0.12);
        g.ribbon(Gfx.add(Gfx.BOLT), pts, q -> 0.1, q -> 0.55, (float) (seg.length() * 0.5), 0f,
            BOLT_YELLOW, FULL);
      }
    }
  }

  private static void drawBridge(Gfx g, Vec3 base, Vec3 dir, boolean charged, double time) {
    Minecraft mc = Minecraft.getInstance();
    if (mc.level == null)
      return;
    int bx = (int) Math.round(base.x), by = (int) Math.round(base.y), bz = (int) Math.round(base.z);
    double a = charged ? 0.55 : 0.25;
    Vec3 last = null;
    BlockPos baseBlock = new BlockPos(bx, by, bz);
    for (BridgeShape.Cell cell : BridgeShape.cells(baseBlock, dir)) {
      BlockPos pos = cell.pos();
      BlockState s = mc.level.getBlockState(pos);
      if (!(s.isAir() || s.canBeReplaced() || s.is(Blocks.WATER)))
        continue;
      double fadeS = 1 - cell.step() / 14.0;
      double pulse = 0.85 + 0.15 * Math.sin(time * 0.4 - cell.step() * 0.5);
      Vec3 c = new Vec3(pos.getX() + 0.5, pos.getY() + 1.03, pos.getZ() + 0.5);
      g.flat(Gfx.add(Gfx.WHITE), c, 0.45, 0, Gfx.argb(ICE_LIGHT, a * fadeS * pulse), FULL);
      if (cell.step() == BridgeShape.LENGTH)
        last = c;
    }
    Vec3 start = new Vec3(bx + 0.5, by + 1.05, bz + 0.5);
    g.flat(Gfx.add(Gfx.RUNE), start, charged ? 1.3 : 1.0, time * 0.1,
        Gfx.argb(ICE_MID, charged ? 0.8 : 0.45), FULL);
    if (last != null && charged)
      g.billboard(Gfx.add(Gfx.CRYSTAL), last.add(0, 0.5, 0), 0.8, time * 0.1, Gfx.argb(ICE_PALE, 0.8), FULL);
  }
}
