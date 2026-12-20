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
import dev.puzzle.platform.forge.family.attachment.AttachmentSyncService;
import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.SocketTransport;

import java.net.ServerSocket;

/**
 * 跨进程 / 跨 JVM 附件同步往返独立工具（阶段 E 目标 5 证据）。
 *
 * <p>与 {@code NetworkSocketRoundTrip} 复用同一条家族 {@code SocketTransport} 通道：服务端进程
 * 在 SERVER 侧端点挂上 TCP 传输，客户端进程在 CLIENT 侧端点挂上 TCP 传输；附件同步消息经
 * {@link AttachmentSyncService} 编解码后跨进程字节往返，接收端处理器把载荷应用到已登记的
 * owner。</p>
 *
 * <p>用法：</p>
 * <ul>
 *   <li>{@code server <port>}：服务端进程，accept 一条连接，等待一条附件同步消息并应用；</li>
 *   <li>{@code client <port>}：客户端进程，连接后发送一条附件同步消息，短暂等待后退出；</li>
 *   <li>{@code self}：单进程内开一对本地套接字端点，复现往返（便于在无独立进程时自检）。</li>
 * </ul>
 *
 * <p><b>诚实限制</b>：本工具证明的是独立进程间真实 TCP 字节往返，尚未接入 Minecraft
 * 客户端/服务端 Netty 通道；处理器运行在套接字读取线程，主线程切回未做；收件人仍为
 * 稳定 owner 引用，不做真实玩家路由。</p>
 */
public final class AttachmentSyncSocketRoundTrip {

    /** Stable owner reference shared between the two processes. */
    private static final String STABLE_REF = "probe-attachment-owner";
    private static final String SYNC_KEY = "probe:sync";
    private static final String SYNC_PAYLOAD = "socket-payload";

    private AttachmentSyncSocketRoundTrip() {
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
        System.setProperty("puzzle.side", "server");
        ServerSocket ss = new ServerSocket(port);
        SocketTransport transport = SocketTransport.accept(ss);
        AttachmentSyncService.attachTransport(transport, LogicalSide.SERVER);
        Object owner = new Object();
        AttachmentSyncService.registerOwner(owner, STABLE_REF);
        System.out.println("[probe-attachment-sync] server registered ref=" + STABLE_REF
                + " count=" + AttachmentSyncService.ownerCount());
        int before = AttachmentSyncService.appliedCount();
        System.out.println("[probe-attachment-sync] server listening on port " + port);
        System.out.flush();

        boolean applied = awaitApplied(before, 10_000);
        System.out.println("[probe-attachment-sync] attachment-sync origin=socket applied="
                + applied + " owner=" + STABLE_REF + " key=" + SYNC_KEY + " payload=" + SYNC_PAYLOAD
                + " unknown=" + AttachmentSyncService.lastUnknownOwnerRef());
        while (!transport.isClosed()) {
            Thread.sleep(200);
        }
        ss.close();
    }

    private static void runClient(int port) throws Exception {
        System.setProperty("puzzle.side", "client");
        SocketTransport transport = SocketTransport.connect("127.0.0.1", port);
        AttachmentSyncService.attachTransport(transport, LogicalSide.CLIENT);
        Object owner = new Object();
        AttachmentSyncService.registerOwner(owner, STABLE_REF);
        AttachmentSyncService.sendAttach(owner, SYNC_KEY, SYNC_PAYLOAD);
        System.out.println("[probe-attachment-sync] client sent key=" + SYNC_KEY
                + " payload=" + SYNC_PAYLOAD);
        Thread.sleep(500);
        transport.close();
    }

    private static void runSelf() throws Exception {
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

            AttachmentSyncService.attachTransport(serverTransport, LogicalSide.SERVER);
            AttachmentSyncService.attachTransport(clientTransport, LogicalSide.CLIENT);
            Object serverOwner = new Object();
            AttachmentSyncService.registerOwner(serverOwner, STABLE_REF);
            int before = AttachmentSyncService.appliedCount();

            Object clientOwner = new Object();
            AttachmentSyncService.registerOwner(clientOwner, STABLE_REF);
            AttachmentSyncService.sendAttach(clientOwner, SYNC_KEY, SYNC_PAYLOAD);

            boolean applied = awaitApplied(before, 10_000);
            System.out.println("[probe-attachment-sync] attachment-sync origin=socket applied="
                    + applied + " owner=" + STABLE_REF + " key=" + SYNC_KEY + " payload=" + SYNC_PAYLOAD);
            serverTransport.close();
            clientTransport.close();
            System.exit(applied ? 0 : 1);
        }
    }

    /** Poll the applied counter until it grows past {@code before} or the timeout elapses. */
    private static boolean awaitApplied(int before, long timeoutMs) throws InterruptedException {
        long deadline = System.currentTimeMillis() + timeoutMs;
        while (System.currentTimeMillis() < deadline) {
            if (AttachmentSyncService.appliedCount() > before) {
                return true;
            }
            Thread.sleep(50);
        }
        return false;
    }
}
