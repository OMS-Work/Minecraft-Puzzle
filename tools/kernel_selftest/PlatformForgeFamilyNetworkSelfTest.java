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
 * Self-test for the P4 stage-F family network ChannelService (forge-block refactor plan §3.5 / §4.1):
 *   A. channel fetch-or-create + protocol-version conflict / blank rejection,
 *   B. register + encode/decode/handler round-trip payload consistency and direction/context,
 *   C. sendToClient / sendToServer direction recording,
 *   D. conflict detection: duplicate id, duplicate type, out-of-range id, unregistered send,
 *   E. multiple message types route to their own handlers,
 *   F. thread-safety: concurrent sends deliver every message,
 *   G. per-side gating: C2S handled on SERVER, S2C handled on CLIENT, wrong side rejected,
 *   H. protocol version handshake: match / mismatch reject / wildcard,
 *   I. real TCP socket transport: two endpoints round-trip ping/pong both directions,
 *   J. handled flag semantics.
 * Run: java -cp build/classes:libs/* tools/kernel_selftest/PlatformForgeFamilyNetworkSelfTest.java
 */
import dev.puzzle.platform.forge.family.network.ChannelService;
import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.MessageContext;
import dev.puzzle.platform.forge.family.network.NetworkDirection;
import dev.puzzle.platform.forge.family.network.ProtocolVersion;
import dev.puzzle.platform.forge.family.network.QueueInboundDispatcher;
import dev.puzzle.platform.forge.family.network.SocketTransport;

import java.util.ArrayList;
import java.util.Collections;
import java.util.List;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.ExecutorService;
import java.util.concurrent.Executors;
import java.util.concurrent.TimeUnit;

public final class PlatformForgeFamilyNetworkSelfTest {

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

    private record Echo(int value, String text) {
    }

    private record Other(int code) {
    }

    private record Ping(int seq, String text) {
        static void encode(Ping msg, dev.puzzle.platform.forge.family.network.PacketBuffer buf) {
            buf.writeVarInt(msg.seq());
            buf.writeString(msg.text());
        }

        static Ping decode(dev.puzzle.platform.forge.family.network.PacketBuffer buf) {
            return new Ping(buf.readVarInt(), buf.readString());
        }
    }

    private record Pong(int seq, String text) {
        static void encode(Pong msg, dev.puzzle.platform.forge.family.network.PacketBuffer buf) {
            buf.writeVarInt(msg.seq());
            buf.writeString(msg.text());
        }

        static Pong decode(dev.puzzle.platform.forge.family.network.PacketBuffer buf) {
            return new Pong(buf.readVarInt(), buf.readString());
        }
    }

    public static void main(String[] args) throws Exception {
        System.out.println("[platform-forge-family-network] P4-F self-test");

        // --- A. channel fetch-or-create + protocol-version conflict ---
        ChannelService first = ChannelService.channel("selftest:net", "1");
        ChannelService second = ChannelService.channel("selftest:net", "1");
        check("fetch-or-create returns the same channel instance", first == second);
        check("channel id / protocol version exposed",
                "selftest:net".equals(first.channelId()) && "1".equals(first.protocolVersion()));

        boolean versionConflict = false;
        try {
            ChannelService.channel("selftest:net", "2");
        } catch (IllegalStateException expected) {
            versionConflict = true;
        }
        check("different protocol version on the same id conflicts", versionConflict);

        boolean blankRejected = false;
        try {
            ChannelService.channel("   ", "1");
        } catch (IllegalArgumentException expected) {
            blankRejected = true;
        }
        check("blank channel id rejected", blankRejected);

        // --- B. register + encode/decode/handler round-trip ---
        List<Echo> received = new ArrayList<>();
        List<MessageContext> contexts = new ArrayList<>();
        first.registerMessage(0, Echo.class,
                (msg, buf) -> {
                    buf.writeVarInt(msg.value());
                    buf.writeString(msg.text());
                },
                buf -> new Echo(buf.readVarInt(), buf.readString()),
                (msg, ctx) -> {
                    received.add(msg);
                    contexts.add(ctx);
                });

        check("message registered and counted",
                first.isRegistered(Echo.class) && first.messageCount() == 1);
        check("message id recorded", first.messageIds().contains(0));

        first.sendToServer(new Echo(7, "hello"));
        check("handler invoked exactly once", received.size() == 1);
        check("decoded payload matches the sent message",
                received.get(0).value() == 7 && "hello".equals(received.get(0).text()));
        check("direction recorded client -> server",
                contexts.get(0).direction() == NetworkDirection.CLIENT_TO_SERVER);
        check("origin is in-JVM loopback", "loopback".equals(contexts.get(0).origin()));
        check("sent / delivered counters match",
                first.sentCount() == 1 && first.deliveredCount() == 1);

        // --- C. sendToClient direction recording ---
        first.sendToClient(new Echo(8, "back"));
        check("second message delivered", received.size() == 2);
        check("direction recorded server -> client",
                contexts.get(1).direction() == NetworkDirection.SERVER_TO_CLIENT);

        // --- D. conflict detection ---
        boolean duplicateId = false;
        try {
            first.registerMessage(0, Other.class,
                    (msg, buf) -> buf.writeVarInt(msg.code()),
                    buf -> new Other(buf.readVarInt()),
                    (msg, ctx) -> {
                    });
        } catch (IllegalStateException expected) {
            duplicateId = true;
        }
        check("duplicate message id rejected", duplicateId);

        boolean duplicateType = false;
        try {
            first.registerMessage(1, Echo.class,
                    (msg, buf) -> {
                    },
                    buf -> new Echo(0, ""),
                    (msg, ctx) -> {
                    });
        } catch (IllegalStateException expected) {
            duplicateType = true;
        }
        check("duplicate message type rejected", duplicateType);

        boolean outOfRange = false;
        try {
            first.registerMessage(256, Other.class,
                    (msg, buf) -> buf.writeVarInt(msg.code()),
                    buf -> new Other(buf.readVarInt()),
                    (msg, ctx) -> {
                    });
        } catch (IllegalArgumentException expected) {
            outOfRange = true;
        }
        check("out-of-range message id rejected", outOfRange);

        boolean unregisteredSend = false;
        try {
            first.send(new Other(3));
        } catch (IllegalArgumentException expected) {
            unregisteredSend = true;
        }
        check("send of an unregistered message type rejected", unregisteredSend);

        // --- E. multiple message types route to their own handlers ---
        ChannelService grouped = ChannelService.channel("selftest:net2", "1");
        List<String> otherHits = new ArrayList<>();
        grouped.registerMessage(0, Echo.class,
                (msg, buf) -> {
                    buf.writeVarInt(msg.value());
                    buf.writeString(msg.text());
                },
                buf -> new Echo(buf.readVarInt(), buf.readString()),
                (msg, ctx) -> {
                });
        grouped.registerMessage(1, Other.class,
                (msg, buf) -> buf.writeVarInt(msg.code()),
                buf -> new Other(buf.readVarInt()),
                (msg, ctx) -> otherHits.add("other:" + msg.code()));
        grouped.send(new Other(42));
        check("second message type routes to its own handler",
                otherHits.size() == 1 && "other:42".equals(otherHits.get(0)));

        // --- F. thread safety: concurrent sends deliver every message ---
        ChannelService threaded = ChannelService.channel("selftest:net3", "1");
        List<Echo> threadedReceived = new ArrayList<>();
        threaded.registerMessage(0, Echo.class,
                (msg, buf) -> {
                    buf.writeVarInt(msg.value());
                    buf.writeString(msg.text());
                },
                buf -> new Echo(buf.readVarInt(), buf.readString()),
                (msg, ctx) -> {
                    synchronized (threadedReceived) {
                        threadedReceived.add(msg);
                    }
                });

        int threads = 8;
        int perThread = 25;
        ExecutorService pool = Executors.newFixedThreadPool(threads);
        CountDownLatch done = new CountDownLatch(threads);
        for (int t = 0; t < threads; t++) {
            final int index = t;
            pool.submit(() -> {
                try {
                    for (int i = 0; i < perThread; i++) {
                        threaded.send(new Echo(index * 100 + i, "t" + index));
                    }
                } finally {
                    done.countDown();
                }
            });
        }
        boolean joined = false;
        try {
            joined = done.await(10, TimeUnit.SECONDS);
        } catch (InterruptedException expected) {
            Thread.currentThread().interrupt();
        }
        pool.shutdown();
        check("concurrent send threads joined", joined);
        check("every concurrent message delivered",
                threadedReceived.size() == threads * perThread
                        && threaded.deliveredCount() == threads * perThread);

        // --- G. per-side gating: C2S handled on SERVER, S2C handled on CLIENT ---
        ChannelService sideServer = ChannelService.endpoint("selftest:side", "1", LogicalSide.SERVER);
        ChannelService sideClient = ChannelService.endpoint("selftest:side", "1", LogicalSide.CLIENT);

        List<Ping> serverPings = Collections.synchronizedList(new ArrayList<>());
        List<Ping> clientPings = Collections.synchronizedList(new ArrayList<>());
        List<Pong> clientPongs = Collections.synchronizedList(new ArrayList<>());
        List<Pong> serverPongs = Collections.synchronizedList(new ArrayList<>());
        sideServer.registerMessage(0, Ping.class, Ping::encode, Ping::decode,
                (msg, ctx) -> serverPings.add(msg), NetworkDirection.CLIENT_TO_SERVER);
        sideServer.registerMessage(1, Pong.class, Pong::encode, Pong::decode,
                (msg, ctx) -> serverPongs.add(msg), NetworkDirection.SERVER_TO_CLIENT);
        sideClient.registerMessage(0, Ping.class, Ping::encode, Ping::decode,
                (msg, ctx) -> clientPings.add(msg), NetworkDirection.CLIENT_TO_SERVER);
        sideClient.registerMessage(1, Pong.class, Pong::encode, Pong::decode,
                (msg, ctx) -> clientPongs.add(msg), NetworkDirection.SERVER_TO_CLIENT);

        // inbound C2S on the server side: accepted
        sideServer.sendToServer(new Ping(21, "server-side"));
        check("C2S message accepted on SERVER side",
                serverPings.size() == 1 && sideServer.deliveredCount() == 1 && sideServer.rejectedCount() == 0);

        // inbound C2S on the client side: rejected (wrong side)
        sideClient.sendToServer(new Ping(22, "client-side"));
        check("C2S message rejected on CLIENT side",
                clientPings.isEmpty() && sideClient.rejectedCount() == 1 && sideClient.deliveredCount() == 0);

        // inbound S2C on the client side: accepted
        sideClient.sendToClient(new Pong(23, "client-side-pong"));
        check("S2C message accepted on CLIENT side",
                clientPongs.size() == 1 && sideClient.deliveredCount() == 1);

        // inbound S2C on the server side: rejected (wrong side)
        sideServer.sendToClient(new Pong(24, "server-side-pong"));
        check("S2C message rejected on SERVER side",
                serverPongs.isEmpty() && sideServer.rejectedCount() == 1);

        // --- H. protocol version handshake ---
        ChannelService hsServer = ChannelService.endpoint(
                "selftest:handshake", "1", LogicalSide.SERVER, "1", "1");
        check("matching protocol version accepted", hsServer.acceptsVersion("1"));
        boolean mismatchRejected = false;
        try {
            hsServer.assertHandshake("2");
        } catch (IllegalStateException expected) {
            mismatchRejected = true;
        }
        check("mismatched protocol version rejected",
                mismatchRejected && !hsServer.acceptsVersion("2"));

        ChannelService hsWild = ChannelService.endpoint(
                "selftest:handshake-wild", "1", LogicalSide.CLIENT, "*", "1");
        check("wildcard accepted version matches any remote", hsWild.acceptsVersion("99"));

        // --- H2. Maven-style interval / list version expressions ---
        check("interval [1,2) accepts 1, rejects 2",
                ProtocolVersion.matches("[1,2)", "1") && !ProtocolVersion.matches("[1,2)", "2"));
        check("interval (,2] accepts 1, rejects 3",
                ProtocolVersion.matches("(,2]", "1") && !ProtocolVersion.matches("(,2]", "3"));
        check("interval (1,) accepts 2, rejects 1",
                ProtocolVersion.matches("(1,)", "2") && !ProtocolVersion.matches("(1,)", "1"));
        check("interval [1,) accepts 1", ProtocolVersion.matches("[1,)", "1"));
        check("interval [1,2] accepts 1 and 2",
                ProtocolVersion.matches("[1,2]", "1") && ProtocolVersion.matches("[1,2]", "2"));
        check("comma exact list matches one entry",
                ProtocolVersion.matches("1.21,1.22", "1.22")
                        && !ProtocolVersion.matches("1.21,1.22", "1.23"));
        check("dotted segment comparison is numeric",
                ProtocolVersion.compare("1.21.10", "1.21.9") > 0);

        // --- K. main-thread queue dispatcher: deferred until drain, runs on drain thread ---
        ChannelService queued = ChannelService.endpoint("selftest:queue", "1", LogicalSide.SERVER);
        QueueInboundDispatcher queueDispatcher = new QueueInboundDispatcher();
        queued.setInboundDispatcher(queueDispatcher);
        List<Echo> queuedReceived = Collections.synchronizedList(new ArrayList<>());
        queued.registerMessage(0, Echo.class,
                (msg, buf) -> {
                    buf.writeVarInt(msg.value());
                    buf.writeString(msg.text());
                },
                buf -> new Echo(buf.readVarInt(), buf.readString()),
                (msg, ctx) -> queuedReceived.add(msg));
        queued.sendToServer(new Echo(31, "deferred"));
        check("handler does not run before the queue drains",
                queueDispatcher.hasPending() && queuedReceived.isEmpty());
        queueDispatcher.drain();
        check("handler runs once after the queue drains",
                !queueDispatcher.hasPending() && queuedReceived.size() == 1
                        && queuedReceived.get(0).value() == 31
                        && "deferred".equals(queuedReceived.get(0).text()));
        check("handler ran on the drain thread",
                Thread.currentThread().getName().equals(queueDispatcher.executingThread()));

        // --- I. real TCP socket transport: two endpoints round-trip both directions ---
        ChannelService tcpServer = ChannelService.endpoint("selftest:tcp", "1", LogicalSide.SERVER);
        ChannelService tcpClient = ChannelService.endpoint("selftest:tcp", "1", LogicalSide.CLIENT);
        List<Ping> tcpPings = Collections.synchronizedList(new ArrayList<>());
        List<Pong> tcpPongs = Collections.synchronizedList(new ArrayList<>());
        List<MessageContext> tcpServerContexts = Collections.synchronizedList(new ArrayList<>());
        List<MessageContext> tcpClientContexts = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch pingLatch = new CountDownLatch(1);
        CountDownLatch pongLatch = new CountDownLatch(1);
        try (java.net.ServerSocket ss = new java.net.ServerSocket(0)) {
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

            tcpServer.registerMessage(0, Ping.class, Ping::encode, Ping::decode, (msg, ctx) -> {
                tcpPings.add(msg);
                tcpServerContexts.add(ctx);
                pingLatch.countDown();
                tcpServer.sendToClient(new Pong(msg.seq(), msg.text()));
            }, NetworkDirection.CLIENT_TO_SERVER);
            tcpServer.registerMessage(1, Pong.class, Pong::encode, Pong::decode, (msg, ctx) -> {
                // server only sends the pong outbound; no inbound pong handler on this side
            }, NetworkDirection.SERVER_TO_CLIENT);
            tcpClient.registerMessage(0, Ping.class, Ping::encode, Ping::decode, (msg, ctx) -> {
                // client only sends the ping outbound; no inbound ping handler on this side
            }, NetworkDirection.CLIENT_TO_SERVER);
            tcpClient.registerMessage(1, Pong.class, Pong::encode, Pong::decode, (msg, ctx) -> {
                tcpPongs.add(msg);
                tcpClientContexts.add(ctx);
                pongLatch.countDown();
            }, NetworkDirection.SERVER_TO_CLIENT);

            tcpClient.sendToServer(new Ping(9, "socket-hello"));
            boolean pingOk = pingLatch.await(5, TimeUnit.SECONDS);
            boolean pongOk = pongLatch.await(5, TimeUnit.SECONDS);
            check("socket transport: server accepted connection", !serverTransport.isClosed());
            check("socket transport: server received ping over TCP",
                    pingOk && tcpPings.size() == 1 && tcpPings.get(0).seq() == 9
                            && "socket-hello".equals(tcpPings.get(0).text())
                            && "socket".equals(tcpServerContexts.get(0).origin())
                            && tcpServerContexts.get(0).direction() == NetworkDirection.CLIENT_TO_SERVER);
            check("socket transport: client received pong over TCP",
                    pongOk && tcpPongs.size() == 1 && tcpPongs.get(0).seq() == 9
                            && "socket-hello".equals(tcpPongs.get(0).text())
                            && "socket".equals(tcpClientContexts.get(0).origin())
                            && tcpClientContexts.get(0).direction() == NetworkDirection.SERVER_TO_CLIENT);
            serverTransport.close();
            clientTransport.close();
        }

        // --- L. off-read-thread dispatch: an attached dispatcher runs the handler off the socket
        // reader thread (the real MC bridge attaches RealConnectionDispatcher; here an executor
        // stands in for the server/client main-thread scheduler).
        ChannelService offServer = ChannelService.endpoint("selftest:offload", "1", LogicalSide.SERVER);
        ChannelService offClient = ChannelService.endpoint("selftest:offload", "1", LogicalSide.CLIENT);
        ExecutorService offloadPool = Executors.newSingleThreadExecutor(runnable -> {
            Thread thread = new Thread(runnable, "puzzle-offload-dispatcher");
            thread.setDaemon(true);
            return thread;
        });
        offServer.setInboundDispatcher(offloadPool::execute);
        List<String> offHandlerThreads = Collections.synchronizedList(new ArrayList<>());
        CountDownLatch offLatch = new CountDownLatch(1);
        try (java.net.ServerSocket offSocket = new java.net.ServerSocket(0)) {
            int offPort = offSocket.getLocalPort();
            SocketTransport[] offServerHolder = new SocketTransport[1];
            Exception[] offAcceptError = new Exception[1];
            Thread offAccept = new Thread(() -> {
                try {
                    offServerHolder[0] = SocketTransport.accept(offSocket);
                } catch (Exception e) {
                    offAcceptError[0] = e;
                }
            });
            offAccept.setDaemon(true);
            offAccept.start();
            SocketTransport offClientTransport = SocketTransport.connect("127.0.0.1", offPort);
            offAccept.join(5_000);
            if (offAcceptError[0] != null) {
                throw new IllegalStateException("server accept failed", offAcceptError[0]);
            }
            SocketTransport offServerTransport = offServerHolder[0];
            offServer.attachTransport(offServerTransport);
            offClient.attachTransport(offClientTransport);

            offServer.registerMessage(0, Ping.class, Ping::encode, Ping::decode, (msg, ctx) -> {
                offHandlerThreads.add(Thread.currentThread().getName());
                offLatch.countDown();
            }, NetworkDirection.CLIENT_TO_SERVER);
            offClient.registerMessage(0, Ping.class, Ping::encode, Ping::decode,
                    (msg, ctx) -> { }, NetworkDirection.CLIENT_TO_SERVER);

            offClient.sendToServer(new Ping(33, "offload"));
            boolean offOk = offLatch.await(5, TimeUnit.SECONDS);
            check("offload dispatcher delivered the ping", offOk && offHandlerThreads.size() == 1);
            String handlerThread = offOk ? offHandlerThreads.get(0) : "<none>";
            check("handler ran off the socket reader thread",
                    offOk && !"puzzle-net-socket-reader".equals(handlerThread));
            System.out.println("  info reader-thread=puzzle-net-socket-reader handler-thread=" + handlerThread);
            offServerTransport.close();
            offClientTransport.close();
        }
        offloadPool.shutdown();

        // --- J. handled flag semantics ---
        MessageContext unhandled = new MessageContext(NetworkDirection.CLIENT_TO_SERVER, "socket");
        check("context defaults to unhandled", !unhandled.handled());
        check("withHandled(true) marks the packet handled", unhandled.withHandled(true).handled());

        System.out.println("[platform-forge-family-network] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }
}
