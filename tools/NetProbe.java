/*
 * Puzzle — Minecraft 1.21.1 mod loader
 * Copyright (C) 2026 OMS Work!
 * SPDX-License-Identifier: AGPL-3.0-or-later
 * WIP / experimental: this project is incomplete; do not use for daily play.
 * Commercial license: see COMMERCIAL.md.
 */
import io.netty.buffer.Unpooled;
import net.fabricmc.fabric.impl.networking.PayloadChannel;
import net.fabricmc.fabric.impl.networking.WrappedPayloadCodec;
import net.minecraft.core.RegistryAccess;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;

/** Offline probe: registered payload types must survive encode -> decode through the wrapped codec. */
public final class NetProbe {

    record Payload(String text) implements CustomPacketPayload {
        static final CustomPacketPayload.Type<Payload> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("probe", "hello"));
        static final StreamCodec<FriendlyByteBuf, Payload> CODEC = StreamCodec.of(
                (buf, payload) -> buf.writeUtf(payload.text()),
                buf -> new Payload(buf.readUtf()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void main(String[] args) throws Exception {
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();

        PayloadChannel.registerCodec(Payload.TYPE, Payload.CODEC);
        WrappedPayloadCodec wrapped = new WrappedPayloadCodec(ClientboundCustomPayloadPacket.GAMEPLAY_STREAM_CODEC);

        RegistryFriendlyByteBuf buffer = new RegistryFriendlyByteBuf(Unpooled.buffer(), RegistryAccess.EMPTY);
        wrapped.encode(buffer, new ClientboundCustomPayloadPacket(new Payload("hi")));
        ClientboundCustomPayloadPacket decoded = wrapped.decode(buffer);

        System.out.println("decoded payload class: " + decoded.payload().getClass().getName());
        boolean survived = decoded.payload() instanceof Payload payload && "hi".equals(payload.text());
        System.out.println(survived ? "PAYLOAD SURVIVED" : "PAYLOAD LOST");
        if (!survived) {
            System.exit(1);
        }
    }
}
