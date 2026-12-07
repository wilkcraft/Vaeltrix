package com.wilkcraft.vaeltrix.net;

import com.wilkcraft.vaeltrix.Vaeltrix;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record FxPayload(int kind, double x, double y, double z, float dx, float dy, float dz,
    float param, int entity) implements CustomPacketPayload {

  public static final Type<FxPayload> TYPE = new Type<>(
      ResourceLocation.fromNamespaceAndPath(Vaeltrix.MODID, "fx"));

  public static final StreamCodec<ByteBuf, FxPayload> STREAM_CODEC = StreamCodec.of(
      (buf, p) -> {
        buf.writeByte(p.kind);
        buf.writeDouble(p.x);
        buf.writeDouble(p.y);
        buf.writeDouble(p.z);
        buf.writeFloat(p.dx);
        buf.writeFloat(p.dy);
        buf.writeFloat(p.dz);
        buf.writeFloat(p.param);
        buf.writeInt(p.entity);
      },
      buf -> new FxPayload(buf.readByte(), buf.readDouble(), buf.readDouble(), buf.readDouble(),
          buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readFloat(), buf.readInt()));

  @Override
  public Type<? extends CustomPacketPayload> type() {
    return TYPE;
  }
}