package com.wilkcraft.vaeltrix.ability;

import com.wilkcraft.vaeltrix.fx.FxType;
import com.wilkcraft.vaeltrix.net.FxPayload;
import net.minecraft.server.level.ServerLevel;
import net.minecraft.world.entity.Entity;
import net.minecraft.world.phys.Vec3;
import net.neoforged.neoforge.network.PacketDistributor;

public final class SpellFx {
  private static final double RANGE = 96.0;

  private SpellFx() {
  }

  public static void play(ServerLevel level, FxType type, Vec3 pos, Vec3 dir, float param, int entityId) {
    FxPayload p = new FxPayload(type.ordinal(), pos.x, pos.y, pos.z,
        (float) dir.x, (float) dir.y, (float) dir.z, param, entityId);
    PacketDistributor.sendToPlayersNear(level, null, pos.x, pos.y, pos.z, RANGE, p);
  }

  public static void play(ServerLevel level, FxType type, Vec3 pos, Vec3 dir, float param) {
    play(level, type, pos, dir, param, -1);
  }

  public static void at(ServerLevel level, FxType type, Vec3 pos, float param) {
    play(level, type, pos, new Vec3(0, 1, 0), param, -1);
  }

  public static void follow(ServerLevel level, FxType type, Entity e, float param) {
    play(level, type, e.position(), e.getLookAngle(), param, e.getId());
  }
}
