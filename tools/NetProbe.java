/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * This program is free software: you can redistribute it and/or modify
 * it under the terms of the GNU Affero General Public License as published by
 * the Free Software Foundation, either version 3 of the License, or
 * (at your option) any later version.
 *
 * This program is distributed in the hope that it will be useful,
 * but WITHOUT ANY WARRANTY; without even the implied warranty of
 * MERCHANTABILITY or FITNESS FOR A PARTICULAR PURPOSE.  See the
 * GNU Affero General Public License for more details.
 *
 * You should have received a copy of the GNU Affero General Public License
 * along with this program.  If not, see <https://www.gnu.org/licenses/>.
 *
 *
 * Commercial license: see COMMERCIAL.md.
 * WIP / experimental: this project is incomplete; do not use for daily play.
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
