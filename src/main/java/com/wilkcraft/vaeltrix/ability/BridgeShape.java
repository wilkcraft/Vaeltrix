package com.wilkcraft.vaeltrix.ability;

import net.minecraft.core.BlockPos;
import net.minecraft.world.phys.Vec3;

import java.util.ArrayList;
import java.util.HashSet;
import java.util.List;
import java.util.Set;

public final class BridgeShape {
  public record Cell(BlockPos pos, int step) {
  }

  public static final int LENGTH = 10;

  private BridgeShape() {
  }

  public static List<Cell> cells(BlockPos base, Vec3 dir) {
    Vec3 side = new Vec3(-dir.z, 0, dir.x);
    Set<Long> seen = new HashSet<>();
    List<Cell> out = new ArrayList<>();
    for (double s = 0; s <= LENGTH; s += 0.25) {
      for (double w = -1.25; w <= 1.25; w += 0.25) {
        BlockPos pos = BlockPos.containing(
            base.getX() + 0.5 + dir.x * s + side.x * w,
            base.getY(),
            base.getZ() + 0.5 + dir.z * s + side.z * w);
        if (seen.add(pos.asLong()))
          out.add(new Cell(pos, (int) s));
      }
    }
    return out;
  }
}