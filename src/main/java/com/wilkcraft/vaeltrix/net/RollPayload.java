package com.wilkcraft.vaeltrix.net;

import com.wilkcraft.vaeltrix.Vaeltrix;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record RollPayload(int power) implements CustomPacketPayload {
  public static final Type<RollPayload> TYPE = new Type<>(
      ResourceLocation.fromNamespaceAndPath(Vaeltrix.MODID, "roll"));
  public static final StreamCodec<ByteBuf, RollPayload> STREAM_CODEC = ByteBufCodecs.VAR_INT.map(RollPayload::new,
      RollPayload::power);

  public static final int HOLD_TICKS = 50;

  public static int[] schedule(int power) {
    int steps = 24 + power;
    int[] t = new int[steps];
    int time = 10;
    for (int i = 0; i < steps; i++) {
      t[i] = time;
      time += 1 + i * i / 80;
    }
    return t;
  }

  public static int revealTick(int power) {
    int[] s = schedule(power);
    return s[s.length - 1] + 12;
  }

  public static int endTick(int power) {
    return revealTick(power) + HOLD_TICKS;
  }

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }
}