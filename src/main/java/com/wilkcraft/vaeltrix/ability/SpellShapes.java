package com.wilkcraft.vaeltrix.ability;

import net.minecraft.world.level.ClipContext;
import net.minecraft.world.phys.BlockHitResult;
import net.minecraft.world.phys.HitResult;
import net.minecraft.world.phys.Vec3;
import net.minecraft.world.entity.player.Player;
import net.minecraft.world.level.Level;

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

  public static final double BLINK_RANGE = 12;

  public static Vec3 blinkDest(Level level, Player p) {
    Vec3 eye = p.getEyePosition();
    Vec3 look = p.getLookAngle();

    BlockHitResult wall = level.clip(new ClipContext(eye, eye.add(look.scale(BLINK_RANGE)),
        ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
    double max = wall.getType() == HitResult.Type.BLOCK
        ? Math.max(0, wall.getLocation().distanceTo(eye) - 0.6)
        : BLINK_RANGE;

    for (double d = max; d >= 0.5; d -= 0.5) {
      Vec3 t = eye.add(look.scale(d));

      BlockHitResult floor = level.clip(new ClipContext(t, t.add(0, -16, 0),
          ClipContext.Block.COLLIDER, ClipContext.Fluid.NONE, p));
      if (floor.getType() != HitResult.Type.BLOCK)
        continue;

      Vec3 dest = new Vec3(t.x, floor.getLocation().y + 0.001, t.z);
      if (dest.distanceToSqr(p.position()) < 1.0)
        continue;

      if (level.noCollision(p, p.getBoundingBox().move(dest.subtract(p.position()))))
        return dest;
    }
    return null;
  }

  private SpellShapes() {
  }
}