package com.wilkcraft.vaeltrix.ability;

import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.List;

public final class SpellShapes {
  public static final double FIRE_NOVA_RADIUS = 5;
  public static final double TIDAL_RADIUS = 4;
  public static final double BLOOM_RADIUS = 4;
  public static final double VEIL_RADIUS = 6;

  public static final double WALL_DISTANCE = 3;
  public static final int WALL_HALF_WIDTH = 2;
  public static final int WALL_HEIGHT = 3;

  public record WallPoint(Vec3 pos, int w) {
  }

  public static List<WallPoint> wallPoints(Vec3 origin, Vec3 look) {
    Vec3 flat = new Vec3(look.x, 0, look.z);
    if (flat.lengthSqr() < 1.0E-4)
      return List.of();
    Vec3 dir = flat.normalize();
    Vec3 side = new Vec3(-dir.z, 0, dir.x);
    Vec3 center = origin.add(dir.scale(WALL_DISTANCE));
    List<WallPoint> out = new ArrayList<>();
    for (int w = -WALL_HALF_WIDTH; w <= WALL_HALF_WIDTH; w++)
      out.add(new WallPoint(center.add(side.scale(w)), w));
    return out;
  }

  private SpellShapes() {
  }
}