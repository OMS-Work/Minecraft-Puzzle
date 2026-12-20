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
import dev.puzzle.platform.forge.family.config.ConfigSyncMessage;
import dev.puzzle.platform.forge.family.config.ConfigSyncService;
import dev.puzzle.platform.forge.family.network.ChannelService;
import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.MessageContext;
import dev.puzzle.platform.forge.family.network.NetworkDirection;
import dev.puzzle.platform.forge.family.network.QueueInboundDispatcher;
import dev.puzzle.platform.forge.family.network.SocketTransport;

import java.net.ServerSocket;
import java.util.List;
import java.util.Map;
import java.util.concurrent.CountDownLatch;
import java.util.concurrent.TimeUnit;
import java.util.concurrent.atomic.AtomicReference;

/**
 * Config-sync cross-endpoint self-test (w2-16 余项).
 *
 * <p>Spins up a real TCP loopback pair, attaches the SERVER and CLIENT config-sync endpoints to the
 * two {@link SocketTransport} ends, broadcasts a SERVER→CLIENT snapshot and asserts the decoded
 * message reaches the client applicator over the socket transport (origin {@code "socket"},
 * CLIENT side, S2C direction) with the snapshot intact. The inbound handler is routed through a
 * {@link QueueInboundDispatcher}: the task must stay queued until drained, then run on the draining
 * thread, mirroring the main-thread deferral contract.</p>
 *
 * <p><b>诚实限制</b>：这是独立进程间真实 TCP 字节往返，尚未接入 Minecraft 客户端/服务端 Netty
 * 通道；按单玩家收件人路由未实现；调度器为自测队列，真实连接上由 shim 层主线程调度器替换。</p>
 *
 * Run: java -cp build/classes:libs/*:<game jar> tools/kernel_selftest/PlatformForgeFamilyConfigSocketSelfTest.java
 */
public final class PlatformForgeFamilyConfigSocketSelfTest {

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

    public static void main(String[] args) throws Exception {
        System.out.println("[platform-forge-family-config-socket] config sync over socket loopback self-test");
        System.setProperty("puzzle.side", "server");

        try (ServerSocket ss = new ServerSocket(0)) {
            int port = ss.getLocalPort();
            ChannelService server = ConfigSyncService.endpoint(LogicalSide.SERVER);
            ChannelService client = ConfigSyncService.endpoint(LogicalSide.CLIENT);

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

            ConfigSyncService.attachTransport(serverTransport, LogicalSide.SERVER);
            ConfigSyncService.attachTransport(clientTransport, LogicalSide.CLIENT);

            // Queue dispatcher defers inbound handler execution until drain() on the main thread.
            QueueInboundDispatcher dispatcher = new QueueInboundDispatcher();
            client.setInboundDispatcher(dispatcher);

            AtomicReference<ConfigSyncMessage> captured = new AtomicReference<>();
            AtomicReference<MessageContext> capturedCtx = new AtomicReference<>();
            CountDownLatch latch = new CountDownLatch(1);
            ConfigSyncService.setApplicator((message, context) -> {
                captured.set(message);
                capturedCtx.set(context);
                latch.countDown();
            });

            Map<String, String> snapshot = ConfigSyncMessage.newSnapshot();
            snapshot.put("maxProbes", "7");
            snapshot.put("announceJoin", "true");
            ConfigSyncMessage sent = new ConfigSyncMessage("selftest-config", "SERVER",
                    "selftest-server.toml", snapshot);

            check("server endpoint carries the attached transport", server.transport() != null);
            ConfigSyncService.broadcastServerSync(List.of(sent));

            // The inbound task must be queued by the dispatcher, not run on the reader thread.
            boolean pending = awaitPending(dispatcher, 2_000);
            check("inbound handler deferred to main-thread queue", pending);
            check("handler not applied before drain", captured.get() == null);

            dispatcher.drain();
            boolean applied = latch.await(10, TimeUnit.SECONDS);
            check("config sync applied after drain", applied);

            ConfigSyncMessage received = captured.get();
            check("received message modId", received != null && "selftest-config".equals(received.modId()));
            check("received message type", received != null && "SERVER".equals(received.type()));
            check("received message fileName",
                    received != null && "selftest-server.toml".equals(received.fileName()));
            check("received snapshot keeps maxProbes",
                    received != null && "7".equals(received.snapshot().get("maxProbes")));
            check("received snapshot keeps announceJoin",
                    received != null && "true".equals(received.snapshot().get("announceJoin")));

            MessageContext context = capturedCtx.get();
            check("socket origin recorded", context != null && "socket".equals(context.origin()));
            check("client side recorded", context != null && context.side() == LogicalSide.CLIENT);
            check("S2C direction recorded",
                    context != null && context.direction() == NetworkDirection.SERVER_TO_CLIENT);
            check("handler ran on draining thread",
                    Thread.currentThread().getName().equals(dispatcher.executingThread()));

            serverTransport.close();
            clientTransport.close();
        }

        System.out.println("[platform-forge-family-config-socket] " + passed + " passed, " + failed + " failed");
        if (failed > 0) {
            System.exit(1);
        }
    }

    /** Poll the dispatcher queue until it holds a pending task or the timeout elapses. */
    private static boolean awaitPending(QueueInboundDispatcher dispatcher, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (dispatcher.hasPending()) {
                return true;
            }
            Thread.sleep(20);
        }
        return false;
    }
}
