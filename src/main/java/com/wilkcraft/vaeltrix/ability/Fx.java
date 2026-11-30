package com.wilkcraft.vaeltrix.ability;

import net.minecraft.core.particles.DustColorTransitionOptions;
import net.minecraft.core.particles.DustParticleOptions;
import net.minecraft.core.particles.ParticleOptions;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.phys.Vec3;
import org.joml.Vector3f;

public final class Fx {
  private Fx() {
  }

  public static DustParticleOptions dust(float r, float g, float b, float size) {
    return new DustParticleOptions(new Vector3f(r, g, b), size);
  }

  public static DustColorTransitionOptions fade(float r1, float g1, float b1, float r2, float g2, float b2,
      float size) {
    return new DustColorTransitionOptions(new Vector3f(r1, g1, b1), new Vector3f(r2, g2, b2), size);
  }

  public static final DustColorTransitionOptions PSY = fade(0.9f, 0.08f, 0.25f, 0.55f, 0.1f, 0.9f, 1.4f);
  public static final DustColorTransitionOptions EMBER = fade(1.0f, 0.55f, 0.1f, 0.6f, 0.05f, 0.02f, 1.3f);
  public static final DustColorTransitionOptions AQUA = fade(0.6f, 0.9f, 1.0f, 0.1f, 0.4f, 1.0f, 1.2f);
  public static final DustColorTransitionOptions LEAF = fade(0.7f, 1.0f, 0.3f, 0.1f, 0.5f, 0.15f, 1.2f);

  public static void spiral(ServerLevel level, Vec3 base, double radius, double height, double phase,
      ParticleOptions p) {
    for (int i = 0; i < 6; i++) {
      double t = i / 6.0;
      double a = phase + t * Math.PI * 2;
      level.sendParticles(p, base.x + Math.cos(a) * radius, base.y + t * height, base.z + Math.sin(a) * radius,
          1, 0, 0, 0, 0);
    }
  }

  public static void helix(ServerLevel level, Vec3 from, Vec3 dir, double length, double radius,
      double turns, ParticleOptions p) {
    Vec3 d = dir.normalize();
    Vec3 up = Math.abs(d.y) > 0.95 ? new Vec3(1, 0, 0) : new Vec3(0, 1, 0);
    Vec3 right = d.cross(up).normalize();
    Vec3 upv = right.cross(d).normalize();
    int steps = (int) (length * 6);
    for (int i = 0; i <= steps; i++) {
      double t = i / (double) steps;
      double a = t * turns * Math.PI * 2;
      double r = radius * (0.4 + 0.6 * t);
      Vec3 pos = from.add(d.scale(t * length))
          .add(right.scale(Math.cos(a) * r))
          .add(upv.scale(Math.sin(a) * r));
      level.sendParticles(p, pos.x, pos.y, pos.z, 1, 0, 0, 0, 0);
    }
  }

  public static void ring(ServerLevel level, Vec3 center, double radius, ParticleOptions p) {
    int points = Math.max(12, (int) (radius * 10));
    for (int i = 0; i < points; i++) {
      double a = Math.PI * 2 * i / points;
      level.sendParticles(p, center.x + Math.cos(a) * radius, center.y, center.z + Math.sin(a) * radius,
          1, 0, 0.02, 0, 0.01);
    }
  }

  public static void shockwave(ServerLevel level, Vec3 center, int maxRadius, ParticleOptions p) {
    for (int r = 1; r <= maxRadius; r++) {
      final int radius = r;
      WorldEffects.later(level, r - 1, () -> ring(level, center, radius, p));
    }
  }

  public static void burst(ServerLevel level, Vec3 c, ParticleOptions p, int count, double speed) {
    level.sendParticles(p, c.x, c.y, c.z, count, 0.15, 0.15, 0.15, speed);
  }

  public static void stream(ServerLevel level, Vec3 from, Vec3 dir, double length, ParticleOptions p, double speed) {
    Vec3 d = dir.normalize();
    for (double t = 0.5; t <= length; t += 0.6) {
      Vec3 pos = from.add(d.scale(t));
      level.sendParticles(p, pos.x, pos.y, pos.z, 0, d.x, d.y, d.z, speed);
    }
  }
}