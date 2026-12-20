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
 * Self-test for the Forge 1.21.1 modern payload channel (longtail round w2-13 / w2-13b):
 *   A. ChannelBuilder.payloadChannel() returns a PayloadConnection; every stage (configuration /
 *      login / play / any) opens a non-null PayloadProtocol.
 *   B. serverbound / clientbound flows register a payload type + codec + handler; build() produces
 *      a Channel preserving the name and protocol version.
 *   C. The public Forge payload bridge dispatches the registered payload to its handler with a
 *      CustomPayloadEvent.Context attached; payload content survives.
 *   D. The real Forge direction constants wrap the payload in the matching vanilla custom-payload
 *      packet.
 *   E. Handler protocol: protocol(AttributeKey<CTX>, NetworkProtocol) opens a PayloadHandlerProtocol;
 *      a SimplePacket<CTX> payload is dispatched through its handle(CTX, Context) with the
 *      connection-bound context resolved.
 *   F. addMain vs network-thread dispatch: addMain entries are queued to the main-thread dispatcher;
 *      plain add entries run inline on the inbound thread.
 *   G. NetworkProtocol.buildPacket wraps the payload by direction (clientbound / serverbound).
 *   H. Channel-list handshake exchange: isRemotePresent reflects the negotiated remote channel list;
 *      the VersionTest predicate accepts matching/present and rejects mismatching/present; an
 *      optional missing channel is accepted by its test.
 * Run: java -cp build/classes:libs/*:game.jar tools/kernel_selftest/PlatformForgeFamilyPayloadChannelSelfTest.java
 */
import dev.puzzle.platform.forge.family.network.ChannelService;
import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.PacketBuffer;
import dev.puzzle.platform.forge.family.network.QueueInboundDispatcher;
import dev.puzzle.platform.forge.family.network.SocketTransport;
import io.netty.util.AttributeKey;
import net.minecraft.network.Connection;
import net.minecraft.network.FriendlyByteBuf;
import net.minecraft.network.RegistryFriendlyByteBuf;
import net.minecraft.network.codec.StreamCodec;
import net.minecraft.network.protocol.Packet;
import net.minecraft.network.protocol.PacketFlow;
import net.minecraft.network.protocol.common.ClientboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.ServerboundCustomPayloadPacket;
import net.minecraft.network.protocol.common.custom.CustomPacketPayload;
import net.minecraft.resources.ResourceLocation;
import net.minecraftforge.event.network.CustomPayloadEvent;
import net.minecraftforge.network.Channel;
import net.minecraftforge.network.ChannelBuilder;
import net.minecraftforge.network.ForgePayloadBridge;
import net.minecraftforge.network.HandshakePayload;
import net.minecraftforge.network.NetworkDirection;
import net.minecraftforge.network.NetworkProtocol;
import net.minecraftforge.network.PayloadChannelTestHooks;
import net.minecraftforge.network.payload.PayloadConnection;
import net.minecraftforge.network.payload.PayloadFlow;
import net.minecraftforge.network.payload.PayloadProtocol;
import net.minecraftforge.network.payload.handler.PayloadHandlerFlow;
import net.minecraftforge.network.payload.handler.PayloadHandlerProtocol;
import net.minecraftforge.network.simple.handler.SimplePacket;

import java.net.ServerSocket;
import java.util.ArrayList;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

public final class PlatformForgeFamilyPayloadChannelSelfTest {

    private static int passed;
    private static int failed;

    private static final List<HandlerProbe> HANDLER_RECEIVED = new ArrayList<>();
    private static final List<String> HANDLER_CTX = new ArrayList<>();
    private static final List<MainProbe> MAIN_RECEIVED = new ArrayList<>();
    private static final List<PlainProbe> PLAIN_RECEIVED = new ArrayList<>();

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

    /** Handler-protocol packet: implements SimplePacket<String> and routes through handle(). */
    private record HandlerProbe(String text) implements CustomPacketPayload, SimplePacket<String> {
        static final CustomPacketPayload.Type<HandlerProbe> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("selftest", "handler-probe"));
        static final StreamCodec<FriendlyByteBuf, HandlerProbe> CODEC = StreamCodec.of(
                (buf, payload) -> buf.writeUtf(payload.text()),
                buf -> new HandlerProbe(buf.readUtf()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }

        @Override
        public boolean handle(String context, CustomPayloadEvent.Context event) {
            HANDLER_RECEIVED.add(this);
            HANDLER_CTX.add(context);
            return true;
        }
    }

    /** Main-thread entry registered through addMain. */
    private record MainProbe(String text) implements CustomPacketPayload {
        static final CustomPacketPayload.Type<MainProbe> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("selftest", "main-probe"));
        static final StreamCodec<FriendlyByteBuf, MainProbe> CODEC = StreamCodec.of(
                (buf, payload) -> buf.writeUtf(payload.text()),
                buf -> new MainProbe(buf.readUtf()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** Network-thread entry registered through plain add. */
    private record PlainProbe(String text) implements CustomPacketPayload {
        static final CustomPacketPayload.Type<PlainProbe> TYPE =
                new CustomPacketPayload.Type<>(ResourceLocation.fromNamespaceAndPath("selftest", "plain-probe"));
        static final StreamCodec<FriendlyByteBuf, PlainProbe> CODEC = StreamCodec.of(
                (buf, payload) -> buf.writeUtf(payload.text()),
                buf -> new PlainProbe(buf.readUtf()));

        @Override
        public CustomPacketPayload.Type<? extends CustomPacketPayload> type() {
            return TYPE;
        }
    }

    /** TCP ping carried over the neutral socket transport (family service, not MC Netty). */
    private record TcpPing(int seq, String text) {
        static void encode(TcpPing msg, PacketBuffer buf) {
            buf.writeVarInt(msg.seq());
            buf.writeString(msg.text());
        }

        static TcpPing decode(PacketBuffer buf) {
            return new TcpPing(buf.readVarInt(), buf.readString());
        }
    }

    /** TCP pong reply carried over the neutral socket transport. */
    private record TcpPong(int seq, String text) {
        static void encode(TcpPong msg, PacketBuffer buf) {
            buf.writeVarInt(msg.seq());
            buf.writeString(msg.text());
        }

        static TcpPong decode(PacketBuffer buf) {
            return new TcpPong(buf.readVarInt(), buf.readString());
        }
    }

    public static void main(String[] args) throws Exception {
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

        // --- E. handler protocol: AttributeKey + SimplePacket<CTX> ---
        AttributeKey<String> ctxKey = AttributeKey.valueOf("selftest:handler-ctx");
        ResourceLocation handlerRl = ResourceLocation.fromNamespaceAndPath("selftest", "handler-channel");
        PayloadConnection<CustomPacketPayload> handlerConnection = ChannelBuilder.named(handlerRl)
                .networkProtocolVersion(3)
                .payloadChannel();
        handlerConnection.setAttribute(ctxKey, "ctx-value");

        var handlerProtocol = handlerConnection.<String, HandlerProbe>configuration(ctxKey);
        check("protocol(AttributeKey, NetworkProtocol) opens a handler protocol", handlerProtocol != null);
        var handlerFlow = handlerProtocol.serverbound();
        check("handler protocol serverbound() returns a flow", handlerFlow != null);
        Channel<CustomPacketPayload> handlerChannel = handlerFlow
                .add(HandlerProbe.TYPE, HandlerProbe.CODEC)
                .build();
        check("handler protocol build() returns a channel", handlerChannel != null);
        check("handler channel preserves its name", handlerRl.equals(handlerChannel.getName()));

        boolean handlerDispatched = ForgePayloadBridge.handle(new HandlerProbe("hello-handler"));
        check("bridge dispatches the SimplePacket handler", handlerDispatched);
        check("SimplePacket.handle invoked exactly once", HANDLER_RECEIVED.size() == 1);
        check("connection-bound context reaches handle()", "ctx-value".equals(HANDLER_CTX.get(0)));
        check("handler packet content survives", "hello-handler".equals(HANDLER_RECEIVED.get(0).text()));

        // --- F. addMain vs network-thread dispatch ---
        QueueInboundDispatcher queue = new QueueInboundDispatcher();
        PayloadChannelTestHooks.setTestDispatcher(queue);
        ResourceLocation mainRl = ResourceLocation.fromNamespaceAndPath("selftest", "main-channel");
        PayloadConnection<CustomPacketPayload> mainConnection = ChannelBuilder.named(mainRl)
                .networkProtocolVersion(5)
                .payloadChannel();
        PayloadFlow<FriendlyByteBuf, CustomPacketPayload> mainFlow = mainConnection.configuration().serverbound();
        Channel<CustomPacketPayload> mainChannel = mainFlow
                .addMain(MainProbe.TYPE, MainProbe.CODEC, (msg, ctx) -> MAIN_RECEIVED.add(msg))
                .add(PlainProbe.TYPE, PlainProbe.CODEC, (msg, ctx) -> PLAIN_RECEIVED.add(msg))
                .build();
        check("main-thread channel built", mainChannel != null);

        ForgePayloadBridge.handle(new MainProbe("main"));
        check("addMain handler deferred to the main-thread queue",
                queue.hasPending() && MAIN_RECEIVED.isEmpty());
        ForgePayloadBridge.handle(new PlainProbe("plain"));
        check("network-thread handler runs inline", PLAIN_RECEIVED.size() == 1
                && "plain".equals(PLAIN_RECEIVED.get(0).text()));
        queue.drain();
        check("addMain handler runs once after the queue drains",
                !queue.hasPending() && MAIN_RECEIVED.size() == 1
                && "main".equals(MAIN_RECEIVED.get(0).text()));
        check("addMain marker recorded for the main entry",
                PayloadChannelTestHooks.isMainThreadHandler(mainChannel, MainProbe.TYPE.id()));
        check("addMain marker not recorded for the plain entry",
                !PayloadChannelTestHooks.isMainThreadHandler(mainChannel, PlainProbe.TYPE.id()));
        PayloadChannelTestHooks.setTestDispatcher(null);

        // --- G. NetworkProtocol.buildPacket by direction ---
        Packet<?> clientBuilt = NetworkProtocol.PLAY.buildPacket(PacketFlow.CLIENTBOUND, channel, new Probe("gb"));
        check("NetworkProtocol.buildPacket wraps ClientboundCustomPayloadPacket",
                clientBuilt instanceof ClientboundCustomPayloadPacket);
        Packet<?> serverBuilt = NetworkProtocol.PLAY.buildPacket(PacketFlow.SERVERBOUND, channel, new Probe("gs"));
        check("NetworkProtocol.buildPacket wraps ServerboundCustomPayloadPacket",
                serverBuilt instanceof ServerboundCustomPayloadPacket);

        // --- H. channel-list handshake exchange + VersionTest negotiation ---
        ResourceLocation negotiRl = ResourceLocation.fromNamespaceAndPath("selftest", "negotiation");
        PayloadConnection<CustomPacketPayload> negotiConnection = ChannelBuilder.named(negotiRl)
                .networkProtocolVersion(7)
                .acceptedVersions(Channel.VersionTest.exact(7))
                .payloadChannel();
        Channel<CustomPacketPayload> negotiChannel = negotiConnection.play().serverbound().build();
        Connection conn = new Connection(PacketFlow.CLIENTBOUND);
        ForgePayloadBridge.handleClientConnection(conn, new HandshakePayload(negotiRl.toString(), "7"));
        check("remote-present after the listed handshake", negotiChannel.isRemotePresent(conn));
        check("exact version match accepted by VersionTest",
                PayloadChannelTestHooks.acceptsRemote(negotiChannel, NetworkDirection.SERVER_TO_CLIENT, conn, 7));
        check("exact version mismatch rejected by VersionTest",
                !PayloadChannelTestHooks.acceptsRemote(negotiChannel, NetworkDirection.SERVER_TO_CLIENT, conn, 8));

        ResourceLocation absentRl = ResourceLocation.fromNamespaceAndPath("selftest", "absent");
        PayloadConnection<CustomPacketPayload> absentConnection = ChannelBuilder.named(absentRl)
                .optional()
                .acceptedVersions(Channel.VersionTest.ACCEPT_MISSING)
                .payloadChannel();
        Channel<CustomPacketPayload> absentChannel = absentConnection.play().serverbound().build();
        check("unlisted channel is not remote-present", !absentChannel.isRemotePresent(conn));
        check("optional missing channel accepted by its VersionTest",
                PayloadChannelTestHooks.acceptsRemote(absentChannel, NetworkDirection.SERVER_TO_CLIENT, conn, 1));

        // --- I. real TCP socket transport: client -> server ping, server -> client pong reply ---
        ChannelService tcpServer = ChannelService.endpoint("selftest:payload-tcp", "1", LogicalSide.SERVER);
        ChannelService tcpClient = ChannelService.endpoint("selftest:payload-tcp", "1", LogicalSide.CLIENT);
        List<TcpPing> tcpPings = new ArrayList<>();
        List<TcpPong> tcpPongs = new ArrayList<>();
        CountDownLatch pingLatch = new CountDownLatch(1);
        CountDownLatch pongLatch = new CountDownLatch(1);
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
            acceptThread.join(5_000);
            if (acceptError[0] != null) {
                throw new IllegalStateException("server accept failed", acceptError[0]);
            }
            SocketTransport serverTransport = serverHolder[0];
            tcpServer.attachTransport(serverTransport);
            tcpClient.attachTransport(clientTransport);

            tcpServer.registerMessage(0, TcpPing.class, TcpPing::encode, TcpPing::decode, (msg, ctx) -> {
                tcpPings.add(msg);
                pingLatch.countDown();
                tcpServer.sendToClient(new TcpPong(msg.seq(), msg.text()));
            }, dev.puzzle.platform.forge.family.network.NetworkDirection.CLIENT_TO_SERVER);
            tcpServer.registerMessage(1, TcpPong.class, TcpPong::encode, TcpPong::decode, (msg, ctx) -> {
                // server only sends the pong outbound
            }, dev.puzzle.platform.forge.family.network.NetworkDirection.SERVER_TO_CLIENT);
            tcpClient.registerMessage(0, TcpPing.class, TcpPing::encode, TcpPing::decode, (msg, ctx) -> {
                // client only sends the ping outbound
            }, dev.puzzle.platform.forge.family.network.NetworkDirection.CLIENT_TO_SERVER);
            tcpClient.registerMessage(1, TcpPong.class, TcpPong::encode, TcpPong::decode, (msg, ctx) -> {
                tcpPongs.add(msg);
                pongLatch.countDown();
            }, dev.puzzle.platform.forge.family.network.NetworkDirection.SERVER_TO_CLIENT);

            tcpClient.sendToServer(new TcpPing(9, "socket-hello"));
            boolean pingOk = pingLatch.await(5, TimeUnit.SECONDS);
            boolean pongOk = pongLatch.await(5, TimeUnit.SECONDS);
            check("socket transport: server received ping over TCP", pingOk && tcpPings.size() == 1
                    && tcpPings.get(0).seq() == 9 && "socket-hello".equals(tcpPings.get(0).text()));
            check("socket transport: client received pong reply over TCP", pongOk && tcpPongs.size() == 1
                    && tcpPongs.get(0).seq() == 9 && "socket-hello".equals(tcpPongs.get(0).text()));
            serverTransport.close();
            clientTransport.close();
        }

        System.out.println("[platform-forge-family-payload-channel] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
