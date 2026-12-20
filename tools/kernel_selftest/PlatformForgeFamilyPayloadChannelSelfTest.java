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
 *
 * Self-test for the Forge 1.21.1 modern payload channel (longtail round w2-13):
 *   A. ChannelBuilder.payloadChannel() returns a PayloadConnection; every stage (configuration /
 *      login / play / any) opens a non-null PayloadProtocol.
 *   B. serverbound / clientbound flows register a payload type + codec + handler; build() produces
 *      a Channel preserving the name and protocol version.
 *   C. The public Forge payload bridge dispatches the registered payload to its handler with a
 *      CustomPayloadEvent.Context attached; payload content survives.
 *   D. The real Forge direction constants (PLAY_TO_CLIENT / PLAY_TO_SERVER) wrap the payload in the
 *      matching vanilla custom-payload packet.
 * Run: java -cp build/classes:libs/*:game.jar tools/kernel_selftest/PlatformForgeFamilyPayloadChannelSelfTest.java
 */
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.ForgePayloadBridge;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.payload.PayloadConnection;
import net.minecraftforge.network.payload.PayloadFlow;
import net.minecraftforge.network.payload.PayloadProtocol;

import java.util.ArrayList;
import java.util.List;

public final class PlatformForgeFamilyPayloadChannelSelfTest {

    private static int passed;
    private static int failed;

    private static void check(String name, boolean ok) {
        if (ok) {
            passed++;
            System.out.println("  ok   " + name);
        } else {
            failed++;
            System.out.println("  FAIL " + name);
        }
    }

    private record Probe(String text) implements CustomPacketPayload {
        static final CustomPacketPayload.Type<Probe> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("selftest", "probe"));
        static final StreamCodec<FriendlyByteBuf, Probe> CODEC = StreamCodec.of(
                (buf, payload) -> buf.writeUtf(payload.text()),
                buf -> new Probe(buf.readUtf()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    public static void main(String[] args) {
        // Vanilla registries must be bootstrapped before constructing payload Type keys.
        net.minecraft.SharedConstants.tryDetectVersion();
        net.minecraft.server.Bootstrap.bootStrap();

        ResourceLocation channelName =
                ResourceLocation.fromNamespaceAndPath("selftest", "payload-channel");

        // --- A. payloadChannel() + stage shape ---
        PayloadConnection<CustomPacketPayload> connection = ChannelBuilder.named(channelName)
                .networkProtocolVersion(7)
                .optional()
                .payloadChannel();
        check("payloadChannel() returns non-null connection", connection != null);
        check("configuration() opens a protocol", connection.configuration() != null);
        check("login() opens a protocol", connection.login() != null);
        check("play() opens a protocol", connection.play() != null);
        check("any() opens a protocol", connection.any() != null);

        // --- B. flow registration + build() ---
        List<Probe> received = new ArrayList<>();
        List<CustomPayloadEvent.Context> contexts = new ArrayList<>();

        PayloadProtocol<FriendlyByteBuf, CustomPacketPayload> protocol = connection.configuration();
        PayloadFlow<FriendlyByteBuf, CustomPacketPayload> serverbound = protocol.serverbound();
        check("serverbound() returns a flow", serverbound != null);

        PayloadFlow<FriendlyByteBuf, CustomPacketPayload> registered = serverbound.add(
                Probe.TYPE, Probe.CODEC, (msg, ctx) -> {
                    received.add(msg);
                    contexts.add(ctx);
                });
        check("add() returns the same flow for chaining", registered == serverbound);

        Channel<CustomPacketPayload> channel = protocol.clientbound().build();
        check("build() returns a channel", channel != null);
        check("channel name preserved", channelName.equals(channel.getName()));
        check("channel protocol version preserved", channel.getProtocolVersion() == 7);

        // --- C. bridge dispatch to handler with context ---
        boolean handled = ForgePayloadBridge.handle(new Probe("hello"));
        check("bridge dispatches the registered payload", handled);
        check("handler ran exactly once", received.size() == 1);
        check("payload content survives dispatch", "hello".equals(received.get(0).text()));
        check("context attached to handler", !contexts.isEmpty() && contexts.get(0) != null);
        check("handle() arrives on the client side", contexts.get(0).isClientSide());
        check("context defaults to unhandled", !contexts.get(0).getPacketHandled());

        // --- D. Forge direction constants wrap the matching vanilla packet ---
        Packet<?> clientPacket =
                NetworkDirection.PLAY_TO_CLIENT.buildPacket(channel, new Probe("c"));
        check("PLAY_TO_CLIENT wraps a ClientboundCustomPayloadPacket",
                clientPacket instanceof ClientboundCustomPayloadPacket);
        Packet<?> serverPacket =
                NetworkDirection.PLAY_TO_SERVER.buildPacket(channel, new Probe("s"));
        check("PLAY_TO_SERVER wraps a ServerboundCustomPayloadPacket",
                serverPacket instanceof ServerboundCustomPayloadPacket);

        System.out.println("[platform-forge-family-payload-channel] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
