package com.wilkcraft.vaeltrix.client.fx;

import com.wilkcraft.vaeltrix.net.FxPayload;
import net.minecraft.client.Minecraft;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;

public abstract class FxEffect {
  protected static final Vec3 UP = new Vec3(0, 1, 0);

  protected final Vec3 pos;
  protected final Vec3 dir;
  protected final float param;
  protected final int entity;
  protected final int life;
  protected int age;

  protected FxEffect(FxPayload p, int life) {
    this.pos = new Vec3(p.x(), p.y(), p.z());
    Vec3 d = new Vec3(p.dx(), p.dy(), p.dz());
    this.dir = d.lengthSqr() > 1.0E-6 ? d.normalize() : UP;
    this.param = p.param();
    this.entity = p.entity();
    this.life = Math.max(1, life);
  }

  public void tick() {
    age++;
  }

  public boolean isDead() {
    return age >= life;
  }

  public abstract void render(Gfx g, float pt);

  protected double time(float pt) {
    return age + pt;
  }

  protected double prog(float pt) {
    return clamp01((age + pt) / life);
  }

  protected Entity entityObj() {
    Minecraft mc = Minecraft.getInstance();
    return entity >= 0 && mc.level != null ? mc.level.getEntity(entity) : null;
  }

  protected Vec3 anchor(float pt) {
    Entity e = entityObj();
    return e != null ? e.getPosition(pt) : pos;
  }

  protected static double clamp01(double x) {
    return x < 0 ? 0 : (x > 1 ? 1 : x);
  }

  protected static double ease(double x) {
    double t = 1 - clamp01(x);
    return 1 - t * t * t;
  }

  protected static double smooth(double x) {
    double t = clamp01(x);
    return t * t * (3 - 2 * t);
  }

  protected static double lerp(double a, double b, double t) {
    return a + (b - a) * t;
  }

  protected static double frac(double x) {
    return x - Math.floor(x);
  }

  protected static double hash(int k) {
    double s = Math.sin(k * 127.1 + 311.7) * 43758.5453;
    return s - Math.floor(s);
  }

  protected static Vec3 onCircle(Vec3 c, Vec3[] f, double ang, double r) {
    return c.add(f[0].scale(Math.cos(ang) * r)).add(f[1].scale(Math.sin(ang) * r));
  }
}
