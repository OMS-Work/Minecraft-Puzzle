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
import dev.puzzle.platform.forge.family.network.ChannelService;
import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.NetworkDirection;
import dev.puzzle.platform.forge.family.network.PacketBuffer;
import dev.puzzle.platform.forge.family.network.SocketTransport;

import java.net.ServerSocket;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;

/**
 * 跨进程 / 跨 JVM 网络往返独立工具（阶段 F 目标 B 证据）。
 *
 * <p>用法：</p>
 * <ul>
 *   <li>{@code server <port>}：服务端进程，accept 一条连接，登记 C2S ping，收到后回 S2C pong；
 *       连接关闭后退出。</li>
 *   <li>{@code client <port>}：客户端进程，连接后发 ping，等待 pong；收到 pong 退出码 0，
 *       超时退出码 1。</li>
 *   <li>{@code self}：单进程内开一对本地套接字端点，复现双向往返（便于在无独立进程时自检）。</li>
 * </ul>
 *
 * <p><b>诚实限制</b>：本工具证明的是独立进程间真实 TCP 字节往返，尚未接入 Minecraft
 * 客户端/服务端 Netty 通道；处理器运行在套接字读取线程，主线程切回未做。</p>
 */
public final class NetworkSocketRoundTrip {

    private NetworkSocketRoundTrip() {
    }

    private record Ping(int seq, String text) {
        static void encode(Ping msg, PacketBuffer buf) {
            buf.writeVarInt(msg.seq());
            buf.writeString(msg.text());
        }

        static Ping decode(PacketBuffer buf) {
            return new Ping(buf.readVarInt(), buf.readString());
        }
    }

    private record Pong(int seq, String text) {
        static void encode(Pong msg, PacketBuffer buf) {
            buf.writeVarInt(msg.seq());
            buf.writeString(msg.text());
        }

        static Pong decode(PacketBuffer buf) {
            return new Pong(buf.readVarInt(), buf.readString());
        }
    }

    public static void main(String[] args) throws Exception {
        String mode = args.length > 0 ? args[0] : "self";
        switch (mode) {
            case "server" -> runServer(Integer.parseInt(args[1]));
            case "client" -> runClient(Integer.parseInt(args[1]));
            case "self" -> runSelf();
            default -> {
                System.err.println("unknown mode: " + mode);
                System.exit(2);
            }
        }
    }

    private static void runServer(int port) throws Exception {
        ServerSocket ss = new ServerSocket(port);
        ChannelService service = ChannelService.endpoint(
                "probe-network-tcp", "1", LogicalSide.SERVER);
        service.registerMessage(0, Ping.class, Ping::encode, Ping::decode, (msg, ctx) -> {
            System.out.println("[probe-network-tcp] server received ping seq=" + msg.seq()
                    + " direction=" + ctx.direction() + " origin=" + ctx.origin());
            service.sendToClient(new Pong(msg.seq(), msg.text()));
        }, NetworkDirection.CLIENT_TO_SERVER);
        service.registerMessage(1, Pong.class, Pong::encode, Pong::decode, (msg, ctx) -> {
            // server only sends the pong outbound
        }, NetworkDirection.SERVER_TO_CLIENT);
        System.out.println("[probe-network-tcp] server listening on port " + port);
        System.out.flush();
        SocketTransport transport = SocketTransport.accept(ss);
        service.attachTransport(transport);
        while (!transport.isClosed()) {
            Thread.sleep(200);
        }
        ss.close();
    }

    private static void runClient(int port) throws Exception {
        ChannelService service = ChannelService.endpoint(
                "probe-network-tcp", "1", LogicalSide.CLIENT);
        SocketTransport transport = SocketTransport.connect("127.0.0.1", port);
        service.attachTransport(transport);
        CountDownLatch latch = new CountDownLatch(1);
        service.registerMessage(0, Ping.class, Ping::encode, Ping::decode, (msg, ctx) -> {
            // client only sends the ping outbound
        }, NetworkDirection.CLIENT_TO_SERVER);
        service.registerMessage(1, Pong.class, Pong::encode, Pong::decode, (msg, ctx) -> {
            System.out.println("[probe-network-tcp] client received pong seq=" + msg.seq()
                    + " direction=" + ctx.direction() + " origin=" + ctx.origin());
            latch.countDown();
        }, NetworkDirection.SERVER_TO_CLIENT);
        service.sendToServer(new Ping(1, "puzzle-tcp-roundtrip"));
        boolean ok = latch.await(10, TimeUnit.SECONDS);
        System.out.println("[probe-network-tcp] client pong received=" + ok);
        transport.close();
        System.exit(ok ? 0 : 1);
    }

    private static void runSelf() throws Exception {
        try (ServerSocket ss = new ServerSocket(0)) {
            int port = ss.getLocalPort();
            ChannelService server = ChannelService.endpoint(
                    "probe-network-tcp", "1", LogicalSide.SERVER);
            ChannelService client = ChannelService.endpoint(
                    "probe-network-tcp", "1", LogicalSide.CLIENT);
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
            server.attachTransport(serverTransport);
            client.attachTransport(clientTransport);

            CountDownLatch pongLatch = new CountDownLatch(1);
            server.registerMessage(0, Ping.class, Ping::encode, Ping::decode, (msg, ctx) -> {
                System.out.println("[probe-network-tcp] server received ping seq=" + msg.seq()
                        + " direction=" + ctx.direction() + " origin=" + ctx.origin());
                server.sendToClient(new Pong(msg.seq(), msg.text()));
            }, NetworkDirection.CLIENT_TO_SERVER);
            server.registerMessage(1, Pong.class, Pong::encode, Pong::decode, (msg, ctx) -> {
                // server only sends the pong outbound
            }, NetworkDirection.SERVER_TO_CLIENT);
            client.registerMessage(0, Ping.class, Ping::encode, Ping::decode, (msg, ctx) -> {
                // client only sends the ping outbound
            }, NetworkDirection.CLIENT_TO_SERVER);
            client.registerMessage(1, Pong.class, Pong::encode, Pong::decode, (msg, ctx) -> {
                System.out.println("[probe-network-tcp] client received pong seq=" + msg.seq()
                        + " direction=" + ctx.direction() + " origin=" + ctx.origin());
                pongLatch.countDown();
            }, NetworkDirection.SERVER_TO_CLIENT);
            client.sendToServer(new Ping(1, "puzzle-tcp-roundtrip"));
            boolean ok = pongLatch.await(10, TimeUnit.SECONDS);
            System.out.println("[probe-network-tcp] self pong received=" + ok);
            serverTransport.close();
            clientTransport.close();
            System.exit(ok ? 0 : 1);
        }
    }
}
