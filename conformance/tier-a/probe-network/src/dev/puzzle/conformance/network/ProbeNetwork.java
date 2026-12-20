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
package dev.puzzle.conformance.network;

import dev.puzzle.platform.forge.family.network.ChannelService;
import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.NetworkDirection;
import dev.puzzle.platform.forge.family.network.PacketBuffer;
import dev.puzzle.platform.forge.family.network.SocketTransport;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.fml.common.Mod;
import net.minecraftforge.network.NetworkRegistry;
import net.minecraftforge.network.SimpleChannel;

import java.net.ServerSocket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * Tier A probe: Forge SimpleChannel register / encode / decode / handler round-trip, plus stage F
 * side gating, handshake and real TCP socket evidence.
 *
 * <p>First the legacy in-JVM loopback ping round-trip (unchanged baseline). Then a side-aware
 * channel reports its side and exercises version handshake accept / reject. Finally two independent
 * family endpoints are wired over a real localhost TCP socket; a C2S ping is answered by an S2C
 * pong, proving the byte round-trip outside the loopback queue.</p>
 *
 * <p><b>Honest scope</b>: the socket path here is an in-process pair over a real TCP loopback; it is
 * NOT wired to the Minecraft client/server Netty channel yet. Handlers run on the socket reader
 * thread. Two-process evidence is produced by {@code tools/network_transport_check.sh}.</p>
 */
@Mod("probe-network")
public final class ProbeNetwork {

    public static final SimpleChannel CHANNEL = NetworkRegistry.ChannelBuilder
            .named(ResourceLocation.fromNamespaceAndPath("probe-network", "main"))
            .networkProtocolVersion("1")
            .simpleChannel();

    public ProbeNetwork() {
        CHANNEL.registerMessage(0, ProbePing.class, ProbePing::encode, ProbePing::decode,
                (ping, ctx) -> {
                    ctx.setPacketHandled(true);
                    System.out.println("[probe-network] roundtrip ok seq=" + ping.sequence()
                            + " greeting=" + ping.greeting()
                            + " serverSide=" + ctx.isServerSide()
                            + " clientSide=" + ctx.isClientSide()
                            + " handled=" + ctx.getPacketHandled());
                });

        CHANNEL.sendToServer(new ProbePing(1, "puzzle-loopback"));
        System.out.println("[probe-network] constructed, channel=" + CHANNEL);

        reportSideAndHandshake();
        reportSocketRoundTrip();
    }

    // ------------------------------------------------------------------ side + handshake

    private void reportSideAndHandshake() {
        SimpleChannel sideServer = NetworkRegistry.ChannelBuilder
                .named(ResourceLocation.fromNamespaceAndPath("probe-network", "side"))
                .networkProtocolVersion("1")
                .side(LogicalSide.SERVER)
                .serverAcceptedVersions("1")
                .simpleChannel();
        System.out.println("[probe-network] side-aware channel side=" + sideServer.getSide()
                + " version=" + sideServer.getProtocolVersion());
        System.out.println("[probe-network] handshake accepted remote=1 -> "
                + sideServer.acceptsVersion("1"));
        System.out.println("[probe-network] handshake rejected remote=2 -> "
                + sideServer.acceptsVersion("2"));
    }

    // ------------------------------------------------------------------ socket round-trip

    private void reportSocketRoundTrip() {
        try (ServerSocket ss = new ServerSocket(0)) {
            int port = ss.getLocalPort();
            SocketTransport[] serverHolder = new SocketTransport[1];
            Exception[] acceptError = new Exception[1];
            Thread acceptThread = new Thread(() -> {
                try {
                    serverHolder[0] = SocketTransport.accept(ss);
                } catch (Exception e) {
                    acceptError[0] = e;
                }
            });
            acceptThread.setDaemon(true);
            acceptThread.start();
            SocketTransport clientTransport = SocketTransport.connect("127.0.0.1", port);
            acceptThread.join(2_000);
            if (acceptError[0] != null) {
                throw new IllegalStateException("server accept failed", acceptError[0]);
            }

            ChannelService server = ChannelService.endpoint(
                    "probe-network:socket", "1", LogicalSide.SERVER);
            ChannelService client = ChannelService.endpoint(
                    "probe-network:socket", "1", LogicalSide.CLIENT);
            server.attachTransport(serverHolder[0]);
            client.attachTransport(clientTransport);

            CountDownLatch pongLatch = new CountDownLatch(1);
            server.registerMessage(0, ProbeSocketPing.class, ProbeSocketPing::encode,
                    ProbeSocketPing::decode, (msg, ctx) -> {
                        System.out.println("[probe-network] socket C2S ping received seq="
                                + msg.sequence() + " direction=" + ctx.direction()
                                + " origin=" + ctx.origin());
                        server.sendToClient(new ProbeSocketPong(msg.sequence(), msg.greeting()));
                    }, NetworkDirection.CLIENT_TO_SERVER);
            server.registerMessage(1, ProbeSocketPong.class, ProbeSocketPong::encode,
                    ProbeSocketPong::decode, (msg, ctx) -> {
                        // server only sends the pong outbound
                    }, NetworkDirection.SERVER_TO_CLIENT);
            client.registerMessage(0, ProbeSocketPing.class, ProbeSocketPing::encode,
                    ProbeSocketPing::decode, (msg, ctx) -> {
                        // client only sends the ping outbound
                    }, NetworkDirection.CLIENT_TO_SERVER);
            client.registerMessage(1, ProbeSocketPong.class, ProbeSocketPong::encode,
                    ProbeSocketPong::decode, (msg, ctx) -> {
                        System.out.println("[probe-network] socket S2C pong received seq="
                                + msg.sequence() + " direction=" + ctx.direction()
                                + " origin=" + ctx.origin());
                        pongLatch.countDown();
                    }, NetworkDirection.SERVER_TO_CLIENT);

            client.sendToServer(new ProbeSocketPing(1, "probe-socket"));
            boolean ok = pongLatch.await(5, TimeUnit.SECONDS);
            System.out.println("[probe-network] socket round-trip complete=" + ok);
            serverHolder[0].close();
            clientTransport.close();
        } catch (Exception e) {
            System.out.println("[probe-network] socket round-trip error=" + e.getMessage());
        }
    }

    // ------------------------------------------------------------------ payloads

    /** Loopback probe payload: an integer sequence plus a greeting string (FBB codec). */
    public record ProbePing(int sequence, String greeting) {

        public static void encode(ProbePing message, FriendlyByteBuf buffer) {
            buffer.writeVarInt(message.sequence());
            buffer.writeUtf(message.greeting());
        }

        public static ProbePing decode(FriendlyByteBuf buffer) {
            return new ProbePing(buffer.readVarInt(), buffer.readUtf());
        }
    }

    /** Socket probe ping (family PacketBuffer codec). */
    public record ProbeSocketPing(int sequence, String greeting) {

        public static void encode(ProbeSocketPing message, PacketBuffer buffer) {
            buffer.writeVarInt(message.sequence());
            buffer.writeString(message.greeting());
        }

        public static ProbeSocketPing decode(PacketBuffer buffer) {
            return new ProbeSocketPing(buffer.readVarInt(), buffer.readString());
        }
    }

    /** Socket probe pong (family PacketBuffer codec). */
    public record ProbeSocketPong(int sequence, String greeting) {

        public static void encode(ProbeSocketPong message, PacketBuffer buffer) {
            buffer.writeVarInt(message.sequence());
            buffer.writeString(message.greeting());
        }

        public static ProbeSocketPong decode(PacketBuffer buffer) {
            return new ProbeSocketPong(buffer.readVarInt(), buffer.readString());
        }
    }
}
