package com.wilkcraft.vaeltrix.net;

import com.wilkcraft.vaeltrix.Vaeltrix;
import io.netty.buffer.ByteBuf;
import net.minecraft.network.codec.ByteBufCodecs;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

public record SyncPayload(int power, int mana, int cd1, int cd2, int unlocked) implements CustomPacketPayload {
        public static final Type<SyncPayload> TYPE = new Type<>(
                        ResourceLocation.fromNamespaceAndPath(Vaeltrix.MODID, "sync"));
        public static final StreamCodec<ByteBuf, SyncPayload> STREAM_CODEC = StreamCodec.composite(
                        ByteBufCodecs.VAR_INT, SyncPayload::power,
                        ByteBufCodecs.VAR_INT, SyncPayload::mana,
                        ByteBufCodecs.VAR_INT, SyncPayload::cd1,
                        ByteBufCodecs.VAR_INT, SyncPayload::cd2,
                        ByteBufCodecs.VAR_INT, SyncPayload::unlocked,
                        SyncPayload::new);

        @Override
        public Type<? extends CustomPacketPayload> type() {
                return TYPE;
        }
}