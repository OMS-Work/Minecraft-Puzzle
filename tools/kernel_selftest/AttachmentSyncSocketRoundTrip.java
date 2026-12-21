/*
 * Minecraft Puzzle
 * Copyright (C) 2026 OMS Work!
 *
 * Licensed under the Apache License, Version 2.0 (the "License");
 * you may not use this file except in compliance with the License.
 * You may obtain a copy of the License at
 *
 *     http://www.apache.org/licenses/LICENSE-2.0
 *
 * Unless required by applicable law or agreed to in writing, software
 * distributed under the License is distributed on an "AS IS" BASIS,
 * WITHOUT WARRANTIES OR CONDITIONS OF ANY KIND, either express or implied.
 * See the License for the specific language governing permissions and
 * limitations under the License.
 *
 * WIP / experimental: this project is incomplete; do not use for daily play.
 */
import dev.puzzle.platform.forge.family.attachment.AttachmentSyncService;
import dev.puzzle.platform.forge.family.network.LogicalSide;
import dev.puzzle.platform.forge.family.network.SocketTransport;

import java.net.ServerSocket;

/** 跨进程 / 跨 JVM 附件同步往返独立工具（阶段 E 目标 5 证据）。 */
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
